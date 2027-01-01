#include "ppf_c_api.h"
#include "ppf_segmented_sieve.h"
#include <iostream>
#include <fstream>
#include <filesystem>
#include <thread>
#include <chrono>
#include <stdexcept>
void require(bool b,const char* m){if(!b)throw std::runtime_error(m);}
int main(){
    const char* path="build/proof-test/interval_stream.txt";
    auto* j=ppf_interval_job_create();
    int result=ppf_interval_job_write(j,1000000,2000000,path);
    require(result==1,"stream failed");
    require(ppf_interval_job_count(j)==70435,"wrong count");
    std::ifstream f(path,std::ios::binary);
    f.seekg(256);
    int64_t count=0,p;
    ppf::visit_interval_primes(1000000,2000000,[&](int64_t expected){
        require(bool(f>>p),"unexpected EOF");require(p==expected,"payload differs");++count;
    });
    require(!(f>>p),"extra numbers");
    f.close();ppf_interval_job_destroy(j);std::filesystem::remove(path);
    std::cout<<"stream exact: "<<count<<" primes\n";
    j=ppf_interval_job_create();
    result=ppf_interval_job_write(j,1,100000000,path);
    require(result==1,"parallel stream failed");
    require(ppf_interval_job_count(j)==5761455,"parallel wrong count");
    f.open(path,std::ios::binary); f.seekg(256); count=0;
    ppf::visit_interval_primes(1,100000000,[&](int64_t expected){
        require(bool(f>>p),"parallel unexpected EOF");require(p==expected,"parallel payload differs");++count;
    });
    require(!(f>>p),"parallel extra numbers");
    f.close();ppf_interval_job_destroy(j);std::filesystem::remove(path);
    std::cout<<"parallel stream exact: "<<count<<" primes\n";
    j=ppf_interval_job_create();
    std::thread cancel([&]{std::this_thread::sleep_for(std::chrono::milliseconds(20));ppf_interval_job_cancel(j);});
    result=ppf_interval_job_write(j,1,50000000000LL,path);cancel.join();
    require(result==0,"did not cancel");require(!std::filesystem::exists(path),"partial file remains");
    ppf_interval_job_destroy(j);
    std::cout<<"cancel cleanup passed\n";
}
