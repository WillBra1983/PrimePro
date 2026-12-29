#include "ppf_c_api.h"
#include "ppf_ecpp_local.h"
#include <gmpxx.h>
#include <iostream>
#include <thread>
#include <atomic>
#include <chrono>
#include <cstdlib>
#include <stdexcept>

void require(bool b,const char* msg){if(!b)throw std::runtime_error(msg);}
bool prove64(const mpz_class& q){
    if(mpz_sizeinbase(q.get_mpz_t(),2)>64)return false;
    uint64_t v=0;size_t count=0;mpz_export(&v,&count,-1,sizeof(v),0,0,q.get_mpz_t());
    return ppf_is_prime_u64(v);
}
std::string snapshot(PPFPrimeProofJob* j){
    char* s=ppf_factor_job_copy_report(j);std::string result=s?s:"";std::free(s);return result;
}
void factor_pause(bool resume){
    mpz_class n=mpz_class("32416190071")*mpz_class("32416187567")*2;
    auto* j=ppf_prime_proof_create(15000);std::atomic<int> status{-99};
    std::thread worker([&]{status=ppf_factor_job_run(j,n.get_str().c_str(),1);});
    for(int i=0;i<10000&&status==-99&&ppf_prime_proof_phase(j)!=6;++i)
        std::this_thread::sleep_for(std::chrono::milliseconds(1));
    bool paused=ppf_prime_proof_phase(j)==6;
    std::string partial=snapshot(j);
    if(resume)ppf_prime_proof_continue(j);else ppf_prime_proof_cancel(j);
    worker.join();auto final=snapshot(j);ppf_prime_proof_destroy(j);
    require(paused,"factor phase never paused");
    require(partial.find("Cofator")!=std::string::npos,"missing partial cofactor");
    require(status==(resume?2:1),"unexpected factor result");
    if(resume)require(final.find("32416190071")!=std::string::npos&&final.find("32416187567")!=std::string::npos,"missing verified factors");
    std::cout<<"factor pause/"<<(resume?"resume":"cancel")<<": "<<final<<"\n";
}
int main(){
    int proved=0;
    mpz_class n=mpz_class(1)<<64;
    for(int i=0;i<16;++i){
        mpz_nextprime(n.get_mpz_t(),n.get_mpz_t());
        bool yes=ppf_ecpp::search(n,[]{},prove64);
        if(yes)++proved;
        std::cout<<"ECPP "<<n<<" "<<yes<<"\n";
        mpz_class composite=n*mpz_class(101);
        require(!ppf_ecpp::search(composite,[]{},prove64),"accepted composite");
    }
    require(proved>0,"no elliptic proof found");
    std::cout<<"ECPP proven "<<proved<<"/16\n";
    for(auto s:{"360","1000000016000000063","18446744073709551615"}){
        auto* job=ppf_prime_proof_create(15000);
        // These fixtures should all finish within the 3-second rapid-factor window.
        int r=ppf_factor_job_run(job,s,3000);
        require(r==2,"small factorization failed");
        std::cout<<s<<": "<<snapshot(job)<<"\n";
        ppf_prime_proof_destroy(job);
    }
    factor_pause(true);factor_pause(false);
    std::cout<<"all passed\n";
}
