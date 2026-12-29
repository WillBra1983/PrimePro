// Local, limited elliptic-curve primality prover. Original GMP implementation.
// Search uses only CM discriminants of class number one; a failed search proves nothing.
// Proof criterion: nonsingular curve modulo n, affine Q of proven prime order q,
// q > (n^(1/4)+1)^2 (Hasse bound for any prime divisor <= sqrt(n)).
#pragma once
#include <gmpxx.h>
#include <vector>
#include <utility>
#include <cstdint>

namespace ppf_ecpp {
inline mpz_class mod(mpz_class a,const mpz_class& n) { mpz_mod(a.get_mpz_t(),a.get_mpz_t(),n.get_mpz_t());return a; }
template<class Check> mpz_class power(const mpz_class& a,const mpz_class& e,const mpz_class& n,Check check) {
    check(); mpz_class r; mpz_powm(r.get_mpz_t(),a.get_mpz_t(),e.get_mpz_t(),n.get_mpz_t());check();return r;
}
template<class Check> bool sqrt_mod(const mpz_class& value,const mpz_class& n,mpz_class& root,Check check) {
    const mpz_class a=mod(value,n);
    if(a==0) {root=0;return true;}
    if(mpz_jacobi(a.get_mpz_t(),n.get_mpz_t())!=1) return false;
    const mpz_class nm=n-1;
    const auto s=mpz_scan1(nm.get_mpz_t(),0);
    if(s==1) {root=power(a,(n+1)/4,n,check);return mod(root*root,n)==a;}
    mpz_class d=nm>>s, z;
    for(z=2;z<130;++z) {
        check();
        if(mpz_jacobi(z.get_mpz_t(),n.get_mpz_t())==-1) break;
    }
    if(z==130) return false;
    mpz_class c=power(z,d,n,check), t=power(a,d,n,check), x=power(a,(d+1)/2,n,check);
    mp_bitcnt_t m=s;
    while(t!=1) {
        check();mpz_class b=t;mp_bitcnt_t i=0;
        while(b!=1 && i<m) {b=mod(b*b,n);++i;if((i%64)==0)check();}
        if(i==0 || i==m) return false;
        b=c;
        for(mp_bitcnt_t k=0;k<m-i-1;++k){b=mod(b*b,n);if((k%64)==0)check();}
        x=mod(x*b,n);c=mod(b*b,n);t=mod(t*c,n);m=i;
    }
    root=x;return mod(root*root,n)==a;
}
template<class Check> bool cornacchia(const mpz_class& n,unsigned d,mpz_class& u,mpz_class& v,Check check) {
    // For D=-4,-8 solve x^2+(|D|/4)y^2=n, otherwise solve u^2+|D|v^2=4n.
    const bool even=d==4||d==8;
    const unsigned k=even?d/4:d;
    mpz_class root;
    if(!sqrt_mod(-mpz_class(k),n,root,check))return false;
    const mpz_class target=even?n:mpz_class(4*n);
    for(int sign=0;sign<2;++sign) {
        mpz_class r=sign?n-root:root;
        for(unsigned j=0;j<(even?1u:4u);++j) {
            check();
            mpz_class b=r+j*n,a=target;
            if(!even && mpz_even_p(b.get_mpz_t()))continue;
            while(b!=0&&b*b>target){mpz_class c=a%b;a=b;b=c;}
            if(b==0)continue;
            mpz_class rest=target-b*b;
            if(rest<0||!mpz_divisible_ui_p(rest.get_mpz_t(),k))continue;
            rest/=k;
            if(!mpz_perfect_square_p(rest.get_mpz_t()))continue;
            mpz_sqrt(v.get_mpz_t(),rest.get_mpz_t());u=even?mpz_class(2*b):b;
            if(4*n==u*u+d*v*v)return true;
        }
    }
    return false;
}
struct Point {mpz_class x=0,y=0;bool infinity=true;};
struct Curve {mpz_class a,b;};
inline bool on_curve(const Point& p,const Curve& c,const mpz_class& n) {
    return !p.infinity && mod(p.y*p.y-p.x*p.x*p.x-c.a*p.x-c.b,n)==0;
}
inline bool nonsingular(const Curve& c,const mpz_class& n) {
    mpz_class disc=4*c.a*c.a*c.a+27*c.b*c.b,g;
    mpz_gcd(g.get_mpz_t(),disc.get_mpz_t(),n.get_mpz_t());return g==1;
}
inline bool add(const Point& p,const Point& q,const Curve& c,const mpz_class& n,Point& out) {
    if(p.infinity){out=q;return true;}if(q.infinity){out=p;return true;}
    mpz_class num,den,inv;
    if(p.x==q.x) {
        if(mod(p.y+q.y,n)==0){out=Point{};return true;}
        if(p.y!=q.y)return false;
        num=3*p.x*p.x+c.a;den=2*p.y;
    }else{num=q.y-p.y;den=q.x-p.x;}
    den=mod(den,n);
    if(!mpz_invert(inv.get_mpz_t(),den.get_mpz_t(),n.get_mpz_t()))return false;
    mpz_class slope=mod(num*inv,n),x=mod(slope*slope-p.x-q.x,n);
    mpz_class y=mod(slope*(p.x-x)-p.y,n);
    out={x,y,false};return true;
}
template<class Check> bool mul(Point base,const mpz_class& k,const Curve& c,const mpz_class& n,Point& out,Check check) {
    out=Point{};
    const size_t count=mpz_sizeinbase(k.get_mpz_t(),2);
    for(size_t i=0;i<count;++i){
        if((i%8)==0)check();
        Point temp;
        if(mpz_tstbit(k.get_mpz_t(),i)){
            if(!add(out,base,c,n,temp))return false;out=std::move(temp);
        }
        if(i+1<count){if(!add(base,base,c,n,temp))return false;base=std::move(temp);}
    }
    check();return true;
}
inline mpz_class threshold(const mpz_class& n) {
    mpz_class r;if(!mpz_root(r.get_mpz_t(),n.get_mpz_t(),4))++r;
    ++r;return r*r; // conservative integer upper bound
}
// q must be proven separately by caller. Verify arithmetic independently of CM guesses.
template<class Check> bool verify_step(const mpz_class& n,const mpz_class& m,const mpz_class& q,
                                        const Curve& c,const Point& p,Check check) {
    if(n<=3||mpz_even_p(n.get_mpz_t())||mpz_divisible_ui_p(n.get_mpz_t(),3)
       ||q<=threshold(n)||q>=n||m<=0||!mpz_divisible_p(m.get_mpz_t(),q.get_mpz_t())
       ||!nonsingular(c,n)||!on_curve(p,c,n))return false;
    Point r,zero;
    if(!mul(p,m/q,c,n,r,check)||r.infinity||!on_curve(r,c,n))return false;
    return mul(r,q,c,n,zero,check)&&zero.infinity;
}
inline const std::vector<unsigned>& small_primes() {
    static const auto p=[]{
        std::vector<bool> composite(10001,false);std::vector<unsigned> out;
        for(unsigned i=2;i<=10000;++i)if(!composite[i]){
            out.push_back(i);if(i<=10000/i)for(unsigned j=i*i;j<=10000;j+=i)composite[j]=true;
        }return out;
    }();return p;
}
template<class Check,class Prove> bool search(const mpz_class& n,Check check,Prove prove) {
    // Singular moduli for the nine imaginary quadratic orders of class number one.
    const std::pair<unsigned,const char*> params[]={{4,"1728"},{3,"0"},{7,"-3375"},{8,"8000"},
        {11,"-32768"},{19,"-884736"},{43,"-884736000"},{67,"-147197952000"},{163,"-262537412640768000"}};
    if(n<=3||mpz_even_p(n.get_mpz_t())||mpz_divisible_ui_p(n.get_mpz_t(),3))return false;
    const mpz_class bound=threshold(n);
    for(const auto& param:params){
        check();mpz_class u,v;
        if(!cornacchia(n,param.first,u,v,check))continue;
        std::vector<mpz_class> traces{u};
        if(param.first==4)traces.emplace_back(2*v);
        if(param.first==3){traces.emplace_back((u+3*v)/2);traces.emplace_back((u-3*v)/2);}
        std::vector<std::pair<mpz_class,mpz_class>> orders;
        for(const auto& t:traces)for(int sign:{-1,1}){
            mpz_class m=n+1+sign*t,q=m;
            unsigned i=0;
            for(auto p:small_primes()){
                if((++i%64)==0)check();
                while(mpz_divisible_ui_p(q.get_mpz_t(),p))mpz_divexact_ui(q.get_mpz_t(),q.get_mpz_t(),p);
                if(q<=bound)break;
            }
            if(q>bound&&q<n&&mpz_probab_prime_p(q.get_mpz_t(),15)>0)orders.emplace_back(m,q);
        }
        if(orders.empty())continue;
        std::vector<Curve> curves;
        if(param.first==3){for(unsigned i=1;i<=12;++i)curves.push_back({0,mpz_class(i)});}
        else if(param.first==4){for(unsigned i=1;i<=8;++i)curves.push_back({mpz_class(i),0});}
        else {
            mpz_class j(param.second),den=mod(1728-j,n),inv;
            if(!mpz_invert(inv.get_mpz_t(),den.get_mpz_t(),n.get_mpz_t()))continue;
            mpz_class k=mod(j*inv,n);
            curves.push_back({mod(3*k,n),mod(2*k,n)});
            for(mpz_class z=2;z<130;++z)if(mpz_jacobi(z.get_mpz_t(),n.get_mpz_t())==-1){
                curves.push_back({mod(3*k*z*z,n),mod(2*k*z*z*z,n)});break;
            }
        }
        for(const auto& order:orders)for(const auto& curve:curves){
            check();if(!nonsingular(curve,n))continue;
            for(unsigned x=1;x<=8;++x){
                mpz_class a=x,y;
                if(!sqrt_mod(a*a*a+curve.a*a+curve.b,n,y,check))continue;
                Point p{a,y,false};
                if(verify_step(n,order.first,order.second,curve,p,check)&&prove(order.second))return true;
                break; // bounded search, not a negative primality result
            }
        }
    }
    return false;
}
}
