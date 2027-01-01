#pragma once
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <vector>

namespace ppf {
// A word-aligned pre-sieve: 15015 words are a full period for the odd
// residues modulo 3,5,7,11,13; every bit identifies one odd integer.
class IntervalPacked13 {
    using I=std::int64_t; using U=std::uint64_t;
    static constexpr I period=15015, words=1<<13; // 524288 odd candidates
    std::vector<U> mask_;
    std::vector<int> bases_;
public:
    explicit IntervalPacked13(I hi):mask_(period+words) {
        for(int p:{3,5,7,11,13})
            for(I bit=(p-1)/2;bit<period*64;bit+=p) mask_[bit/64]|=U(1)<<(bit%64);
        std::memcpy(mask_.data()+period,mask_.data(),words*sizeof(U));
        I root=static_cast<I>(std::sqrt(static_cast<double>(hi)));
        while(root+1<=hi/(root+1)) ++root;
        while(root>0 && root>hi/root) --root;
        std::vector<bool> small(static_cast<size_t>(root+1));
        for(I p=3;p<=root;p+=2){if(small[p])continue;if(p>13)bases_.push_back(static_cast<int>(p));if(p<=root/p)for(I j=p*p;j<=root;j+=2*p)small[j]=true;}
    }
    template<class Active,class Visit>
    bool range(I lo,I hi,Active active,Visit visit)const{
        for(int p:{2,3,5,7,11,13}) if(lo<=p&&p<=hi)visit(p);
        if(hi<15)return active();
        I first=(std::max<I>(15,lo)|1)/2, last=(hi-1)/2;
        if(first>last)return active();
        std::vector<U> buf(words);
        I wfirst=first/64,wlast=last/64;
        for(I w=wfirst;w<=wlast;){
            if(!active())return false;
            I nw=std::min(words,wlast-w+1), base=w*64, low=2*base+1;
            I high=low+std::min(hi-low,2*(nw*64-1));
            std::memcpy(buf.data(),mask_.data()+w%period,static_cast<size_t>(nw)*sizeof(U));
            for(I p:bases_){
                if(p>high/p)break;
                I delta=(p-low%p)%p;
                if(p*p>low)delta=std::max(delta,p*p-low);
                if(delta>high-low)continue;
                if((low+delta)%2==0)delta+=p;
                for(I j=delta/2;j<nw*64;j+=p)buf[j/64]|=U(1)<<(j%64);
            }
            for(I j=0;j<nw;j++){
                U bits=~buf[j];
                while(bits){int bit=__builtin_ctzll(bits);I ix=base+j*64+bit;if(ix>=first&&ix<=last)visit(2*ix+1);bits&=bits-1;}
            }
            if(wlast-w<words)break;w+=words;
        }
        return active();
    }
};
}
