#pragma once
#include "ppf_segmented_sieve.h"
#include <atomic>
#include <array>
#include <cstring>
#include <exception>
#include <future>
#include <limits>
#include <string>
#include <thread>

namespace ppf {
// Parallel pre-sieve: odd-index period 3*5*7*11*13. No prime history.
// The remaining base primes mark composites exactly; jobs are consumed in order.
class IntervalMask13 {
    using I = std::int64_t;
    static constexpr I period = 15015, block = 1 << 17;
    std::vector<unsigned char> mask_;
    std::vector<int> bases_;
public:
    explicit IntervalMask13(I upper) : mask_(period + block) {
        for (int p : {3,5,7,11,13})
            for (I j=(p-1)/2; j<period; j+=p) mask_[j]=1;
        for (I n=period;n<(I)mask_.size();) {
            I k=std::min(n,(I)mask_.size()-n);
            std::memcpy(mask_.data()+n,mask_.data(),static_cast<size_t>(k)); n+=k;
        }
        I root=static_cast<I>(std::sqrt(static_cast<double>(upper)));
        while(root+1<=upper/(root+1)) ++root;
        while(root>0 && root>upper/root) --root;
        std::vector<bool> small(static_cast<size_t>(root+1));
        for(I p=3;p<=root;p+=2) {
            if(small[p]) continue;
            if(p>13) bases_.push_back(static_cast<int>(p));
            if(p<=root/p) for(I j=p*p;j<=root;j+=2*p) small[j]=true;
        }
    }
    template<class Active,class Visit>
    bool range(I lo,I hi,Active active,Visit visit) const {
        for(int p : {2,3,5,7,11,13}) if(lo<=p && p<=hi) visit(p);
        std::vector<unsigned char> buf(static_cast<size_t>(block));
        for(I low=std::max<I>(15,lo)|1;low<=hi;) {
            if(!active()) return false;
            I high=low+std::min(hi-low,2*(block-1)), n=(high-low)/2+1;
            std::memcpy(buf.data(),mask_.data()+((low-1)/2)%period,static_cast<size_t>(n));
            for(I p:bases_) {
                if(p>high/p) break;
                // Work with offsets, avoiding overflow near the integer boundary.
                I delta=(p-low%p)%p;
                if(p*p>low) delta=std::max(delta,p*p-low);
                if(delta>high-low) continue;
                if((low+delta)%2==0) delta+=p;
                for(I j=delta/2;j<n;j+=p) buf[j]=1;
            }
            for(I j=0;j<n;++j) if(!buf[j]) visit(low+2*j);
            if(hi-low<2*block) break;
            low+=2*block;
        }
        return active();
    }
};
struct IntervalTextChunk { std::string text; std::int64_t count=0; };
inline void interval_append_decimal(std::string& out,std::int64_t p) {
    char digits[24]; char* end=digits+sizeof(digits); char* at=end;
    do {*--at=static_cast<char>('0'+p%10);p/=10;} while(p);
    out.append(at,end);
}
// Conservative crossover: small reports retain the proven serial path.
constexpr std::int64_t interval_parallel_threshold=50000000;
constexpr std::int64_t interval_job_width=1LL<<21;
// Bounded waves: up to 8 independent text chunks, no full-list buffer in the
// stream path. Consumer handles disk I/O on the caller, never on workers.
// Active must be safe for concurrent calls. Exceptions are propagated only
// after all workers of the wave have finished (future destruction joins).
template<class Sieve=IntervalMask13,class Active,class Consume>
bool interval_parallel_text(std::int64_t lo,std::int64_t hi,bool lines,Active active,Consume consume,unsigned workers=8) {
    if(lo>hi || hi<2) return true;
    lo=std::max<std::int64_t>(lo,2);
    if(!active()) return false;
    if(hi-lo+1<interval_parallel_threshold && workers==8) {
        IntervalTextChunk c;
        visit_interval_primes(lo,hi,[&](std::int64_t p){
            if(!active()) return;
            if(c.count) c.text.push_back(' ');
            interval_append_decimal(c.text,p);
            if(lines && (c.count+1)%16==0) c.text.push_back('\n');
            ++c.count;
        });
        if(!active()) return false;
        consume(c); return true;
    }
    Sieve sieve(hi);
    workers=std::max(1u,std::min(8u,workers));
    std::int64_t next=lo;
    for(;;) {
        if(!active()) return false;
        std::vector<std::future<IntervalTextChunk>> wave;
        wave.reserve(workers);
        bool exhausted=false;
        for(unsigned i=0;i<workers && !exhausted;++i) {
            auto a=next, b=a+std::min(hi-a,interval_job_width-1);
            exhausted=b==hi;
            if(!exhausted) next=b+1;
            wave.push_back(std::async(std::launch::async,[&,a,b] {
                IntervalTextChunk c; c.text.reserve(1<<20);
                sieve.range(a,b,active,[&](std::int64_t p){
                    if(c.count) c.text.push_back(' ');
                    interval_append_decimal(c.text,p);
                    if(lines && (c.count+1)%16==0) c.text.push_back('\n');
                    ++c.count;
                });
                return c;
            }));
        }
        for(auto& future:wave) {
            auto c=future.get();
            if(!active()) return false;
            if(c.count) consume(c);
        }
        if(exhausted) return true;
    }
}
}
