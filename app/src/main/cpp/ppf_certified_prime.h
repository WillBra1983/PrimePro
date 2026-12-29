#pragma once

// Experimental recursive Pocklington generator (shared-q Maurer variant).
// Samples admissible R uniformly conditional on q; not uniform over all primes.
#include <gmpxx.h>
#include <algorithm>
#include <atomic>
#include <exception>
#include <mutex>
#include <numeric>
#include <stdexcept>
#include <thread>
#include <vector>

namespace ppf_certified {
struct Proof {
    std::vector<mpz_class> chain; // exact small prime, then n=2*q*R+1
    int worker = 0;
};

inline bool small_prime(unsigned long n) {
    if (n < 2 || (n % 2 == 0 && n != 2)) return false;
    for (unsigned long d = 3; d <= n / d; d += 2)
        if (n % d == 0) return false;
    return true;
}

template<class Bytes> mpz_class below(const mpz_class& limit, Bytes bytes) {
    if (limit <= 1) return 0;
    mpz_class max = limit - 1, result;
    const size_t bits = mpz_sizeinbase(max.get_mpz_t(), 2);
    std::vector<unsigned char> buf((bits + 7) / 8);
    do {
        bytes(buf);
        buf[0] &= static_cast<unsigned char>(255u >> (buf.size()*8-bits));
        mpz_import(result.get_mpz_t(), buf.size(), 1, 1, 0, 0, buf.data());
    } while (result >= limit);
    return result;
}

constexpr unsigned long W = 15015;
struct Wheel {
    std::vector<unsigned long> residues;
    mpz_class first, count;
    mpz_class rank(const mpz_class& x) const {
        mpz_class blocks;
        auto r = mpz_fdiv_q_ui(blocks.get_mpz_t(), x.get_mpz_t(), W);
        blocks *= static_cast<unsigned long>(residues.size());
        blocks += static_cast<unsigned long>(std::lower_bound(residues.begin(),residues.end(),r)-residues.begin());
        return blocks;
    }
    Wheel(const mpz_class& step, const mpz_class& lo, const mpz_class& hi) {
        auto s = mpz_fdiv_ui(step.get_mpz_t(), W);
        for (unsigned long r=0; r<W; ++r)
            if (std::gcd((s*r+1)%W,W)==1) residues.push_back(r);
        first=rank(lo); count=rank(hi+1)-first;
        if (count<=0) throw std::logic_error("Empty certified search range");
    }
    template<class Bytes> mpz_class sample(Bytes bytes) const {
        mpz_class ordinal=first+below(count,bytes), r;
        auto i=mpz_fdiv_q_ui(r.get_mpz_t(),ordinal.get_mpz_t(),static_cast<unsigned long>(residues.size()));
        r*=W; r+=residues[i]; return r;
    }
};

inline const mpz_class& product() {
    static const mpz_class p=[] {
        mpz_class x; mpz_primorial_ui(x.get_mpz_t(),65536);
        mpz_divexact_ui(x.get_mpz_t(),x.get_mpz_t(),2*W); return x;
    }();
    return p;
}

// Independent verifier: never relies on the wheel, GMP probable-prime result,
// or the construction of R. Each ancestor is proven before its child.
template<class Active> bool verify(const Proof& proof, Active active) {
    if (proof.chain.empty() || !active()) return false;
    const auto& leaf=proof.chain.front();
    if (leaf<2 || mpz_sizeinbase(leaf.get_mpz_t(),2)>32 || !small_prime(leaf.get_ui())) return false;
    for (size_t i=1;i<proof.chain.size();++i) {
        if (!active()) return false;
        const auto& q=proof.chain[i-1]; const auto& n=proof.chain[i];
        mpz_class nm=n-1,e,g,b,c,a=2;
        if (n<=q || q*q<=n || !mpz_divisible_p(nm.get_mpz_t(),q.get_mpz_t())) return false;
        e=nm/q;
        mpz_powm(b.get_mpz_t(),a.get_mpz_t(),e.get_mpz_t(),n.get_mpz_t());
        if (!active()) return false;
        mpz_powm(c.get_mpz_t(),a.get_mpz_t(),nm.get_mpz_t(),n.get_mpz_t());
        if (c!=1 || !active()) return false;
        --b; mpz_gcd(g.get_mpz_t(),b.get_mpz_t(),n.get_mpz_t());
        if (g!=1) return false;
    }
    return active();
}

template<class Active,class Bytes,class Attempt>
Proof generate(int bits,int workers,Active active,Bytes bytes,Attempt attempt) {
    if (!active()) return {};
    if (bits<=32) {
        const mpz_class low=mpz_class(1)<<(bits-1), count=low/2;
        while (active()) {
            mpz_class n=low+2*below(count,bytes)+1; attempt();
            if (small_prime(n.get_ui())) return {{n},0};
        }
        return {};
    }
    auto proof=generate((bits+1)/2+1,workers,active,bytes,attempt);
    if (proof.chain.empty() || !active()) return {};
    const mpz_class q=proof.chain.back(), step=2*q;
    const mpz_class low=mpz_class(1)<<(bits-1),high=(mpz_class(1)<<bits)-1;
    const mpz_class lo=(low+step-2)/step,hi=(high-1)/step;
    if (q*q<=high) throw std::logic_error("Invalid Pocklington factor");
    const Wheel wheel(step,lo,hi);
    mpz_class modulus=product(),inv;
    if (mpz_divisible_p(modulus.get_mpz_t(),q.get_mpz_t()))
        mpz_divexact(modulus.get_mpz_t(),modulus.get_mpz_t(),q.get_mpz_t());
    if (!mpz_invert(inv.get_mpz_t(),step.get_mpz_t(),modulus.get_mpz_t()))
        throw std::logic_error("Invalid affine filter");
    std::atomic<bool> stop{false};
    std::mutex mutex;
    mpz_class winner=0;
    int winner_id=0;
    std::exception_ptr error;
    std::vector<std::thread> pool;
    auto run=[&](int id) {
        try {
            mpz_class r,n,a=2,b,c,g,e,shifted;
            while (!stop.load() && active()) {
                r=wheel.sample(bytes); attempt();
                shifted=r+inv; mpz_gcd(g.get_mpz_t(),shifted.get_mpz_t(),modulus.get_mpz_t());
                if (g!=1) continue;
                n=step*r+1;
                if (mpz_probab_prime_p(n.get_mpz_t(),2)==0 || stop.load() || !active()) continue;
                e=2*r; mpz_powm(b.get_mpz_t(),a.get_mpz_t(),e.get_mpz_t(),n.get_mpz_t());
                if (stop.load() || !active()) break;
                mpz_powm(c.get_mpz_t(),b.get_mpz_t(),q.get_mpz_t(),n.get_mpz_t());
                if (c!=1) continue;
                --b; mpz_gcd(g.get_mpz_t(),b.get_mpz_t(),n.get_mpz_t());
                if (g==1 && active()) {
                    std::lock_guard<std::mutex> lock(mutex);
                    if (winner==0 && !stop.load()) { winner=n; winner_id=id; stop.store(true); }
                }
            }
        } catch (...) {
            std::lock_guard<std::mutex> lock(mutex);
            if (!error) error=std::current_exception();
            stop.store(true);
        }
    };
    try {
        pool.reserve(workers);
        for (int i=0;i<workers;++i) pool.emplace_back(run,i);
    } catch (...) {
        stop.store(true);
        for (auto& t:pool) t.join();
        throw;
    }
    for (auto& t:pool) t.join();
    if (error) std::rethrow_exception(error);
    if (winner==0 || !active()) return {};
    proof.chain.push_back(winner); proof.worker=winner_id;
    return proof;
}
} // namespace ppf_certified
