#include "ppf_c_api.h"
#include <gmpxx.h>
#include <chrono>
#include <iostream>
#include <thread>
#include <atomic>
#include <stdexcept>

void require(bool b, const char* msg) { if(!b) throw std::runtime_error(msg); }
void expect(const std::string& n,int expected) {
    auto* j=ppf_prime_proof_create(15000);
    auto start=std::chrono::steady_clock::now();
    int res=ppf_prime_proof_run(j,n.c_str());
    double ms=std::chrono::duration<double,std::milli>(std::chrono::steady_clock::now()-start).count();
    ppf_prime_proof_destroy(j);
    std::cout << "bits/digits=" << n.size() << " verdict=" << res << " ms=" << ms << std::endl;
    require(res==expected,"unexpected proof verdict");
}
void pause_test(bool continueProof) {
    mpz_class n=(mpz_class(1)<<2203)-1;
    auto* j=ppf_prime_proof_create(1);
    std::atomic<int> result{-99};
    std::thread t([&]{result=ppf_prime_proof_run(j,n.get_str().c_str());});
    for(int i=0;i<10000 && ppf_prime_proof_phase(j)!=2 && result==-99;++i)
        std::this_thread::sleep_for(std::chrono::milliseconds(1));
    bool paused=ppf_prime_proof_phase(j)==2;
    std::this_thread::sleep_for(std::chrono::milliseconds(25));
    bool held=result==-99 && ppf_prime_proof_phase(j)==2;
    if(continueProof) ppf_prime_proof_continue(j); else ppf_prime_proof_cancel(j);
    t.join(); ppf_prime_proof_destroy(j);
    require(paused && held,"proof did not pause");
    require(result==(continueProof?2:1),"wrong continuation/cancel verdict");
    std::cout << "pause/" << (continueProof?"resume":"cancel") << " passed" << std::endl;
}
int main() {
    expect("0",3);expect("1",3);expect("2",2);expect("97",2);expect("341",0);
    expect("18446744073709551557",2);
    expect("18446744073709551629",2);
    expect("170141183460469231731687303715884105727",2);
    expect("340282366920938463463374607431768211297",2);
    mpz_class n=(mpz_class(1)<<127)-1; n*=n;
    expect(n.get_str(),0);
    pause_test(true);pause_test(false);
    std::cout << "all passed" << std::endl;
}
