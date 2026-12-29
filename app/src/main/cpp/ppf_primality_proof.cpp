#include "ppf_c_api.h"
#include "ppf_ecpp_local.h"

#include <gmpxx.h>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <mutex>
#include <vector>
#include <stdexcept>
#include <map>
#include <sstream>
#include <cstring>
#include <cstdlib>

struct PPFPrimeProofJob {
    std::mutex mutex;
    std::condition_variable cv;
    std::atomic<int> method{0};
    std::atomic<int> phase{0}; // 0 screening, 1 proving, 2 waiting, 3 continued, 4 finished
    bool cancelled = false, unlimited = false, factoring = false;
    std::string factor_report;
    std::chrono::steady_clock::time_point deadline;
    int wait_ms;
    explicit PPFPrimeProofJob(int ms) : wait_ms(ms) {}
    bool checkpoint() {
        std::unique_lock<std::mutex> lock(mutex);
        if (cancelled) return false;
        if (!unlimited && std::chrono::steady_clock::now() >= deadline) {
            phase.store(factoring ? 6 : 2);
            cv.wait(lock, [&]{ return cancelled || unlimited; });
        }
        return !cancelled;
    }
};

namespace {
struct Stopped {};
void check(PPFPrimeProofJob& job) { if (!job.checkpoint()) throw Stopped{}; }
bool small_exact(const mpz_class& n) {
    uint64_t value = 0;
    size_t count = 0;
    mpz_export(&value, &count, -1, sizeof(value), 0, 0, n.get_mpz_t());
    return ppf_is_prime_u64(value);
}
bool pow_equal(const mpz_class& a, const mpz_class& e, const mpz_class& n,
               mpz_class& out, PPFPrimeProofJob& job) {
    check(job);
    mpz_powm(out.get_mpz_t(), a.get_mpz_t(), e.get_mpz_t(), n.get_mpz_t());
    check(job);
    return out == 1;
}
// Brent-style batched Pollard rho; the stack and polynomial state survive a pause.
mpz_class split(const mpz_class& n, PPFPrimeProofJob& job) {
    if (mpz_even_p(n.get_mpz_t())) return 2;
    if (mpz_perfect_square_p(n.get_mpz_t())) {
        mpz_class root; mpz_sqrt(root.get_mpz_t(),n.get_mpz_t()); return root;
    }
    // Pollard p-1 stage 1: cheaply detect factors whose predecessor is smooth.
    mpz_class a=2, g, delta;
    for(unsigned long p=2;p<=10000;++p) {
        if((p%64)==0) check(job);
        if(!ppf_is_prime_u64(p)) continue;
        unsigned long power=p;
        while(power<=10000/p) power*=p;
        mpz_powm_ui(a.get_mpz_t(),a.get_mpz_t(),power,n.get_mpz_t());
        if(p%64==1 || p==9973) {
            delta=a-1; mpz_gcd(g.get_mpz_t(),delta.get_mpz_t(),n.get_mpz_t());
            if(g>1 && g<n) return g;
            if(g==n) break;
        }
    }
    check(job);
    for (mpz_class c = 1; ; ++c) {
        mpz_class y = 2, x, ys, g = 1, product, diff;
        auto step = [&](mpz_class& v) { v = (v*v+c)%n; };
        for (size_t r = 1; g == 1 && r <= (1u<<20); r *= 2) {
            x = y;
            for (size_t i=0; i<r; ++i) { if (!(i%64)) check(job); step(y); }
            for (size_t k=0; k<r && g==1; k+=64) {
                check(job); ys=y; product=1;
                for (size_t i=0; i<64 && k+i<r; ++i) {
                    step(y); diff=x-y; product=(product*diff)%n;
                }
                mpz_gcd(g.get_mpz_t(),product.get_mpz_t(),n.get_mpz_t());
            }
        }
        if (g==n) {
            do { check(job); step(ys); diff=x-ys;
                 mpz_gcd(g.get_mpz_t(),diff.get_mpz_t(),n.get_mpz_t()); } while(g==1);
        }
        if (g>1 && g<n) return g;
        check(job);
    }
}
// Proof by Pocklington: only *proven* factors contribute to F, and F^2 > n.
// 0 composite, 1 not proved, 2 proved. No probable test is accepted as a proof.
int prove(const mpz_class& n, PPFPrimeProofJob& job, unsigned depth, bool screened = false) {
    check(job);
    if (n<2) return 0;
    if (mpz_sizeinbase(n.get_mpz_t(),2)<=64) { bool yes=small_exact(n);if(yes && depth==0) job.method.store(1);return yes?2:0; }
    if (depth>256) return 1;
    mpz_class nm=n-1, np=n+1;
    // Mersenne numbers admit an exact Lucas-Lehmer test.
    if (mpz_popcount(np.get_mpz_t())==1) {
        const auto p=mpz_scan1(np.get_mpz_t(),0);
        if (!ppf_is_prime_u64(p)) return 0;
        mpz_class s=4;
        for (mp_bitcnt_t i=0;i<p-2;++i) { check(job); s=(s*s-2)%n; if(s<0)s+=n; }
        if(s==0 && depth==0) job.method.store(3);
        return s==0?2:0;
    }
    int probable=screened ? 1 : mpz_probab_prime_p(n.get_mpz_t(),25);
    check(job);
    if (probable==0) return 0;
    if (probable==2) {if(depth==0)job.method.store(2);return 2;}
    // Fully account for the multiplicities of proven factors of n-1.
    mpz_class remaining=nm, F=1;
    std::vector<mpz_class> qs;
    for (unsigned long p=2;p<=10000;++p) {
        if ((p%64)==0) check(job);
        if (!ppf_is_prime_u64(p)) continue;
        if (!mpz_divisible_ui_p(remaining.get_mpz_t(),p)) continue;
        qs.emplace_back(p);
        do { mpz_divexact_ui(remaining.get_mpz_t(),remaining.get_mpz_t(),p); F*=p; }
        while(mpz_divisible_ui_p(remaining.get_mpz_t(),p));
        if (F*F>n) break;
    }
    if (F*F<=n && depth<32 && remaining>1 &&
        mpz_probab_prime_p(remaining.get_mpz_t(),15)==0) {
        if(ppf_ecpp::search(n,[&]{check(job);},[&](const mpz_class& q){
            return prove(q,job,depth+1,true)==2;
        })) {if(depth==0)job.method.store(5);return 2;}
    }
    std::vector<mpz_class> pending;
    if (remaining>1) pending.push_back(remaining);
    while (F*F<=n && !pending.empty()) {
        check(job);
        mpz_class q=std::move(pending.back()); pending.pop_back();
        if (q==1) continue;
        int verdict=0;
        if (mpz_probab_prime_p(q.get_mpz_t(),25)>0) verdict=prove(q,job,depth+1,true);
        check(job);
        if (verdict==2) { F*=q; qs.push_back(q); continue; }
        if (verdict==1) return 1;
        mpz_class d=split(q,job);
        pending.push_back(q/d); pending.push_back(d);
    }
    if (F*F<=n) return 1;
    for (const auto& q:qs) {
        mpz_class e=nm/q,b,g,c;
        bool witness=false;
        for (mpz_class a=2;a<n;++a) {
            if (!pow_equal(a,nm,n,c,job)) return 0;
            pow_equal(a,e,n,b,job);
            --b; mpz_gcd(g.get_mpz_t(),b.get_mpz_t(),n.get_mpz_t());
            if (g==1) { witness=true; break; }
            if (g!=n) return 0;
        }
        if(!witness) return 1;
    }
    if(depth==0)job.method.store(4);
    return 2;
}
}
extern "C" PPFPrimeProofJob* ppf_prime_proof_create(int wait_ms) {
    try { return new PPFPrimeProofJob(wait_ms>0?wait_ms:15000); } catch(...) { return nullptr; }
}
extern "C" int ppf_prime_proof_method(PPFPrimeProofJob* job){return job?job->method.load():0;}
extern "C" int ppf_prime_proof_phase(PPFPrimeProofJob* job) { return job?job->phase.load():4; }
extern "C" void ppf_prime_proof_continue(PPFPrimeProofJob* job) {
    if (!job) return;
    std::lock_guard<std::mutex> lock(job->mutex);
    job->unlimited=true;
    if(job->phase.load()==2) job->phase.store(3);
    else if(job->phase.load()==6) job->phase.store(7);
    job->cv.notify_all();
}
extern "C" void ppf_prime_proof_cancel(PPFPrimeProofJob* job) {
    if (!job) return;
    std::lock_guard<std::mutex> lock(job->mutex);
    job->cancelled=true; job->cv.notify_all();
}
extern "C" void ppf_prime_proof_destroy(PPFPrimeProofJob* job) { delete job; }
extern "C" int ppf_prime_proof_run(PPFPrimeProofJob* job, const char* input) {
    if (!job) return -1;
    int result=-1;
    bool probable=false;
    try {
        mpz_class n;
        if (input && n.set_str(input,10)==0 && n>=0) {
            if (n<2) result=3;
            else if (mpz_sizeinbase(n.get_mpz_t(),2)<=64) {result=small_exact(n)?2:0;if(result==2)job->method.store(1);}
            else {
                const int screen=mpz_probab_prime_p(n.get_mpz_t(),25);
                if(screen==0) result=0;
                else if(screen==2) {result=2;job->method.store(2);}
                else {
                    probable=true;
                    job->deadline=std::chrono::steady_clock::now()+std::chrono::milliseconds(job->wait_ms);
                    job->phase.store(1);
                    result=prove(n,*job,0,true);
                }
            }
        }
    } catch(const Stopped&) { result=probable?1:4; }
      catch(...) { result=probable?1:-1; }
    job->phase.store(4);
    return result;
}

namespace {
void factor_snapshot(PPFPrimeProofJob& job, const std::map<mpz_class,unsigned>& factors,
                     const mpz_class& remaining, bool complete) {
    std::ostringstream out;
    if(factors.empty()) out << "Nenhum fator primo comprovado encontrado.\n";
    else {
        out << "Fatores primos comprovados: ";
        bool first=true;
        for(const auto& item:factors) {
            if(!first) out << " x ";
            first=false; out << item.first;
            if(item.second>1) out << '^' << item.second;
        }
        out << '\n';
    }
    if(complete && remaining==1) out << "Fatora\u00e7\u00e3o completa.";
    else out << "Cofator ainda n\u00e3o decomposto: " << remaining << "\nFatora\u00e7\u00e3o parcial; podem existir fatores maiores.";
    std::lock_guard<std::mutex> lock(job.mutex);
    job.factor_report=out.str();
}
}
extern "C" char* ppf_factor_job_copy_report(PPFPrimeProofJob* job) {
    if(!job) return nullptr;
    std::lock_guard<std::mutex> lock(job->mutex);
    auto* out=static_cast<char*>(std::malloc(job->factor_report.size()+1));
    if(out) std::memcpy(out,job->factor_report.c_str(),job->factor_report.size()+1);
    return out;
}
extern "C" int ppf_factor_job_run(PPFPrimeProofJob* job,const char* input,int quick_ms) {
    if(!job) return -1;
    mpz_class n, remaining;
    std::map<mpz_class,unsigned> factors;
    int result=-1;
    bool valid=false;
    try {
        if(!input || n.set_str(input,10)!=0 || n<2) throw std::invalid_argument("invalid");
        remaining=n; valid=true;
        factor_snapshot(*job,factors,remaining,false);
        {
            std::lock_guard<std::mutex> lock(job->mutex);
            job->factoring=true; job->unlimited=false;
            job->deadline=std::chrono::steady_clock::now()+std::chrono::milliseconds(quick_ms>0?quick_ms:3000);
            job->phase.store(5);
        }
        // Factor only using verified primes. The remaining product is exact at every checkpoint.
        for(unsigned long p=2;p<=10000;++p) {
            if((p%32)==0) check(*job);
            if(!ppf_is_prime_u64(p)) continue;
            while(mpz_divisible_ui_p(remaining.get_mpz_t(),p)) {
                mpz_divexact_ui(remaining.get_mpz_t(),remaining.get_mpz_t(),p);
                ++factors[mpz_class(p)];
                // Update before checkpoints, retaining progress even if user cancels.
                if(remaining==1 || (factors[mpz_class(p)]%64)==0) {
                    factor_snapshot(*job,factors,remaining,remaining==1);
                    check(*job);
                }
            }
            if(factors.count(mpz_class(p))) factor_snapshot(*job,factors,remaining,remaining==1);
            if(remaining==1) break;
        }
        std::vector<mpz_class> pending;
        if(remaining>1) pending.push_back(remaining);
        while(!pending.empty()) {
            check(*job);
            mpz_class q=std::move(pending.back()); pending.pop_back();
            if(q==1) continue;
            int screen=mpz_probab_prime_p(q.get_mpz_t(),25);
            check(*job);
            int verdict=screen==2?2:(screen==1?prove(q,*job,0,true):0);
            if(verdict==1) break; // Never assert unproved factors.
            if(verdict==2) {
                ++factors[q]; mpz_divexact(remaining.get_mpz_t(),remaining.get_mpz_t(),q.get_mpz_t());
                factor_snapshot(*job,factors,remaining,remaining==1);
            } else {
                mpz_class d=split(q,*job);
                pending.push_back(q/d); pending.push_back(d);
            }
        }
        result=remaining==1?2:1;
    } catch(const Stopped&) { result=valid?(remaining==1?2:1):-1; }
      catch(...) { result=valid?1:-1; }
    if(valid) factor_snapshot(*job,factors,remaining,result==2);
    job->phase.store(4);
    return result;
}