#include "ppf_c_api.h"
#include "ppf_segmented_sieve.h"
#include "ppf_interval_parallel.h"
#include "ppf_interval_packed.h"
#include <atomic>
#include <chrono>
#include <fstream>
#include <sstream>
#include <iomanip>
#include <filesystem>
#include <cstdio>
#include <stdexcept>

struct PPFIntervalJob {
    std::atomic<bool> cancelled{false};
    std::atomic<int64_t> count{0};
};
namespace {
struct Stop {};
struct Disk {};
constexpr uintmax_t reserve_bytes=16*1024*1024;
void check_space(const std::filesystem::path& file) {
    std::error_code ec;
    auto available=std::filesystem::space(file.parent_path(),ec);
    if(!ec && available.available<reserve_bytes)throw Disk{};
}
}
extern "C" PPFIntervalJob* ppf_interval_job_create() {
    try{return new PPFIntervalJob;}catch(...){return nullptr;}
}
extern "C" void ppf_interval_job_cancel(PPFIntervalJob* job){if(job)job->cancelled.store(true);}
extern "C" void ppf_interval_job_destroy(PPFIntervalJob* job){delete job;}
extern "C" int64_t ppf_interval_job_count(PPFIntervalJob* job){return job?job->count.load():0;}
extern "C" int ppf_interval_job_write(PPFIntervalJob* job,int64_t lower,int64_t upper,const char* path) {
    if(!job||!path||lower<1||lower>upper||upper>50000000000LL)return -2;
    const auto start=std::chrono::steady_clock::now();
    const std::filesystem::path file=std::filesystem::u8path(path);
    bool created=false;
    try{
        if(job->cancelled.load())throw Stop{};
        check_space(file);
        std::ofstream out(file,std::ios::binary|std::ios::trunc);
        if(!out)throw std::runtime_error("open");
        created=true;
        // Reserve a fixed prefix for the final count/time; no second file or whole-list allocation.
        constexpr size_t header_size=256;
        out << std::string(header_size-1,' ') << '\n';
        std::string buffer;buffer.reserve(128*1024);
        size_t written_since_check=0;
        int64_t count=0;
        auto flush=[&]{
            if(job->cancelled.load())throw Stop{};
            out.write(buffer.data(),static_cast<std::streamsize>(buffer.size()));
            if(!out)throw std::runtime_error("write");
            written_since_check+=buffer.size();buffer.clear();
            if(written_since_check>=8*1024*1024){check_space(file);written_since_check=0;}
        };
        if(upper-std::max<int64_t>(lower,2)+1>=ppf::interval_parallel_threshold) {
            const bool complete=ppf::interval_parallel_text<ppf::IntervalPacked13>(lower,upper,true,
                [&]{return !job->cancelled.load(std::memory_order_relaxed);},
                [&](const ppf::IntervalTextChunk& chunk){
                    if(count && chunk.count) buffer.push_back(' ');
                    buffer.append(chunk.text);
                    count+=chunk.count;
                    flush(); job->count.store(count);
                });
            if(!complete) throw Stop{};
        } else ppf::visit_interval_primes(lower,upper,[&](int64_t p) {
            if((count%1024)==0){if(job->cancelled.load())throw Stop{};job->count.store(count);}
            if(count)buffer.push_back(' ');
            char digits[24];char* end=digits+sizeof(digits);char* at=end;
            do{*--at=static_cast<char>('0'+p%10);p/=10;}while(p);
            buffer.append(at,end);
            ++count;
            // Break lines for readability in simple text viewers.
            if(count%16==0)buffer.push_back('\n');
            if(buffer.size()>=128*1024)flush();
        });
        flush();
        const double seconds=std::chrono::duration<double>(std::chrono::steady_clock::now()-start).count();
        std::ostringstream header;
        header<<"Tempo: "<<std::fixed<<std::setprecision(3)<<seconds<<" segundos\nTotal de primos encontrados: "<<count
              <<"\nNumeros primos de "<<lower<<" ate "<<upper<<":\n";
        std::string text=header.str();if(text.size()>=header_size)throw std::runtime_error("header");
        if(job->cancelled.load())throw Stop{};
        out.seekp(0);out<<text<<std::string(header_size-1-text.size(),' ')<<'\n';out.flush();
        if(!out)throw std::runtime_error("write header");
        out.close();if(!out)throw std::runtime_error("close");
        job->count.store(count);return 1;
    }catch(const Stop&){if(created)std::remove(path);return 0;}
     catch(const Disk&){if(created)std::remove(path);return -3;}
     catch(...){if(created)std::remove(path);return -1;}
}
