#include "../app/src/main/cpp/ppf_engine.h"
#include "../app/src/main/cpp/ppf_random_window.h"
#include <chrono>
#include <iostream>
#include <fstream>
#include <random>
#include <thread>
#include <set>
#include <stdexcept>
using Clock=std::chrono::steady_clock;
void check(bool v,const char* m){if(!v)throw std::runtime_error(m);}
int main(int argc,char** argv){
 // Candidate-source unit validation, not a primality claim.
 ppf_window::Sieve sieve(262144);ppf_window::CandidateSource source(sieve,4096);
 std::mt19937 rng(20270101);unsigned calls=0;auto bytes=[&](std::vector<unsigned char>& b){for(auto& c:b)c=static_cast<unsigned char>(rng());calls++;};
 std::set<mpz_class> values;mpz_class n,base,last_base;unsigned attempts=0;
 for(int i=0;i<128;i++){check(source.next(n,[]{return true;},bytes,[&]{attempts++;}),"source stopped");check(mpz_sizeinbase(n.get_mpz_t(),2)==4096,"bad bits");check(mpz_odd_p(n.get_mpz_t()),"even");check(values.insert(n).second,"repeated candidate");base=n;ppf_window::align_base(base,4096);if(i==0)last_base=base;else check(base==last_base,"unexpected new window");}
 source.discard();check(source.next(n,[]{return true;},bytes,[&]{attempts++;}),"no new window");base=n;ppf_window::align_base(base,4096);check(base!=last_base&&calls==2,"window not renewed");check(!source.next(n,[]{return false;},bytes,[]{}),"cancel not honored");
 std::cout<<"PASS candidate window renewal exact bits and duplicates avoided in one window; candidates="<<attempts<<std::endl;
 // Explore the distribution of independent window starts (not the distribution
 // of prime outputs). A smaller sieve keeps this unit test inexpensive.
 ppf_window::Sieve light(199);ppf_window::CandidateSource many(light,4096);
 std::set<mpz_class> starts;std::vector<unsigned> bins(16);mpz_class top,previous;
 for(int i=0;i<2048;i++){
     many.discard();check(many.next(n,[]{return true;},bytes,[]{}),"no candidate");
     base=n;ppf_window::align_base(base,4096);check(starts.insert(base).second,"duplicate sampled window");
     if(i){mpz_class distance=base-previous;if(distance<0)distance=-distance;check(distance>2*ppf_window::width,"nearby sampled windows");}
     previous=base;mpz_fdiv_q_2exp(top.get_mpz_t(),base.get_mpz_t(),4091);bins.at(top.get_ui()-16)++;
 }
 std::cout<<"PASS 2048 sampled windows distinct, no neighboring consecutive windows; bins=";
 for(auto count:bins)std::cout<<count<<",";std::cout<<std::endl;
 const std::string path="build/periodicity-bench/window-engine-primes.txt";
 const int bits=argc>1?std::stoi(argv[1]):4096;
 auto start=Clock::now();ppf::iniciar_geracao_primos_gigantes_job(bits,1,4,path,true,true,false);
 while(!ppf::geracao_primos_gigantes_job_concluido()&&Clock::now()-start<std::chrono::seconds(90))std::this_thread::sleep_for(std::chrono::milliseconds(50));
 if(!ppf::geracao_primos_gigantes_job_concluido()){ppf::cancelar_geracao_primos_gigantes_job();throw std::runtime_error("smoke timeout");}
 std::ifstream f(path);std::string value;check(bool(f>>value),"no result");f.close();n=mpz_class(value,10);check(mpz_sizeinbase(n.get_mpz_t(),2)==static_cast<size_t>(bits) && mpz_probab_prime_p(n.get_mpz_t(),50)>0,"failed GMP50");std::cout<<"PASS actual application engine generated "<<bits<<" bits; GMP50 validated; seconds="<<std::chrono::duration<double>(Clock::now()-start).count()<<std::endl;
 ppf::iniciar_geracao_primos_gigantes_job(8192,50,4,path,true,true,false);std::this_thread::sleep_for(std::chrono::milliseconds(100));start=Clock::now();ppf::cancelar_geracao_primos_gigantes_job();std::cout<<"PASS native cancellation returned; seconds="<<std::chrono::duration<double>(Clock::now()-start).count()<<std::endl;
}
