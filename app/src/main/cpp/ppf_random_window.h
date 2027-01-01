#pragma once
#include <gmpxx.h>
#include <algorithm>
#include <cstdint>
#include <limits>
#include <stdexcept>
#include <vector>

namespace ppf_window {
// A partition of the exact B-bit odd integers into uniformly selectable
// aligned windows. No previous prime, history, or result is retained.
constexpr unsigned exponent=14;
constexpr unsigned width=1u<<exponent;
struct Group { unsigned long modulus=1; std::vector<unsigned> primes; };
class Sieve {
    std::vector<Group> groups_;
public:
    explicit Sieve(unsigned bound){
        std::vector<bool> composite(static_cast<size_t>(bound)+1);
        Group g;
        for(unsigned p=3;p<=bound;p+=2){
            if(composite[p])continue;
            if(p<=bound/p)for(unsigned j=p*p;j<=bound;j+=2*p)composite[j]=true;
            if(g.modulus>std::numeric_limits<unsigned long>::max()/p){groups_.push_back(std::move(g));g=Group{};}
            g.modulus*=p;g.primes.push_back(p);
        }
        if(!g.primes.empty())groups_.push_back(std::move(g));
    }
    // base is odd and greater than every sieve prime. Each group is a product
    // of distinct primes. One big-number remainder supplies all their phases.
    template<class Active> bool mark(const mpz_class& base,std::vector<unsigned char>& mask,Active active)const{
        mask.assign(width,0);
        unsigned group_id=0;
        for(const auto& g:groups_){
            if((group_id++&63u)==0 && !active())return false;
            const auto rem=mpz_fdiv_ui(base.get_mpz_t(),g.modulus);
            for(unsigned p:g.primes){
                unsigned r=static_cast<unsigned>(rem%p),d=r?p-r:0;
                if(d&1u)d+=p;
                for(unsigned j=d/2;j<width;j+=p)mask[j]=1;
            }
        }
        return active();
    }
};
inline void align_base(mpz_class& base,int bits){
    if(bits<=static_cast<int>(exponent+1))throw std::invalid_argument("window requires larger bit length");
    mpz_fdiv_q_2exp(base.get_mpz_t(),base.get_mpz_t(),exponent+1);
    mpz_mul_2exp(base.get_mpz_t(),base.get_mpz_t(),exponent+1);
    mpz_setbit(base.get_mpz_t(),bits-1);
    mpz_setbit(base.get_mpz_t(),0);
}
// A random offset and odd stride permute the power-of-two window exactly.
// Each offset has equal marginal probability, with no modulo-rejection bias.
inline unsigned index(unsigned start,unsigned stride,unsigned rank){return (start+stride*rank)&(width-1);}

// Worker-local source. Random bytes are supplied by the existing platform RNG.
// Discard the entire window after each probable-prime hit, including duplicate
// hits, so two accepted primes never intentionally come from the same search.
class CandidateSource {
    const Sieve& sieve_;
    int bits_;
    unsigned rank_=width, start_=0, stride_=1;
    mpz_class base_;
    std::vector<unsigned char> mask_, random_;
public:
    CandidateSource(const Sieve& sieve,int bits):sieve_(sieve),bits_(bits),random_((bits+7)/8+4) {}
    void discard() { rank_=width; }
    template<class Active,class Bytes,class Attempt>
    bool next(mpz_class& candidate,Active active,Bytes bytes,Attempt attempt) {
        while(active()) {
            if(rank_==width) {
                bytes(random_);
                const size_t n=random_.size()-4;
                random_[0]&=static_cast<unsigned char>(255u>>((8-bits_%8)%8));
                mpz_import(base_.get_mpz_t(),n,1,1,0,0,random_.data());
                align_base(base_,bits_);
                std::uint32_t word=0;
                for(size_t i=n;i<random_.size();++i) word=(word<<8)|random_[i];
                start_=word&(width-1);
                stride_=1u|((word>>exponent)&(width-1));
                if(!sieve_.mark(base_,mask_,active)) return false;
                rank_=0;
            }
            const unsigned j=index(start_,stride_,rank_++);
            attempt();
            if(mask_[j])continue;
            mpz_add_ui(candidate.get_mpz_t(),base_.get_mpz_t(),2u*j);
            return active();
        }
        return false;
    }
};
}
