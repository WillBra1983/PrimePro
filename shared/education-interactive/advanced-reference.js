const EduReference=(()=>{const module={exports:{}};
/* Educational bounded reference functions. These are independent of the Android/iOS GMP engine. */
const abs=n=>n<0n?-n:n;
function mod(a,m){if(m<1n)throw Error('modulus');return (a%m+m)%m}
function gcd(a,b){a=abs(a);b=abs(b);while(b)[a,b]=[b,a%b];return a}
function egcd(a,b){let A=abs(a),B=abs(b),x=1n,y=0n,u=0n,v=1n;while(B){let q=A/B;[A,B]=[B,A%B];[x,u]=[u,x-q*u];[y,v]=[v,y-q*v]}return {g:A,x:a<0n?-x:x,y:b<0n?-y:y}}
function inverse(a,m){if(m<2n)throw Error('modulus');let r=egcd(a,m);return r.g===1n?mod(r.x,m):null}
function linear(a,b,m){if(m<2n)throw Error('modulus');let d=gcd(a,m);if(b%d)return null;let p=m/d, x=p===1n?0n:mod(inverse(a/d,p)*(b/d),p);return {x,period:p,count:d}}
function crt(residues,moduli){if(residues.length!==moduli.length||!residues.length)throw Error('input');let x=0n,m=1n;for(let i=0;i<residues.length;i++){let n=moduli[i];if(n<2n)throw Error('modulus');let r=linear(m,residues[i]-x,n);if(!r)return null;x=mod(x+m*r.x,m*r.period);m*=r.period}return {x,period:m}}
function power(a,e,m){if(e<0n||m<2n)throw Error('domain');let r=1n,b=mod(a,m);while(e){if(e&1n)r=r*b%m;b=b*b%m;e>>=1n}return r}
function phi(n){if(n<1n||n>10000000n)throw Error('bounded');let r=n,v=n;for(let p=2n;p*p<=v;p++)if(v%p===0n){r=r/p*(p-1n);while(v%p===0n)v/=p}if(v>1n)r=r/v*(v-1n);return r}
function order(a,m){if(m<2n||m>1000000n||gcd(a,m)!==1n)return null;let r=1n;for(let k=1n;k<=phi(m);k++){r=r*mod(a,m)%m;if(r===1n)return k}throw Error('invariant')}
function factMod(n,m){let r=1n;for(let i=2n;i<=n;i++)r=r*i%m;return r}
function validateN(n,limit=1000000){if(!Number.isSafeInteger(n)||n<0||n>limit)throw Error('range')}
function eratosthenes(n){validateN(n);let a=new Uint8Array(n+1);a.fill(1,2);for(let p=2;p*p<=n;p++)if(a[p])for(let i=p*p;i<=n;i+=p)a[i]=0;return Array.from(a.keys()).filter(i=>a[i])}
function oddSieve(n){validateN(n);if(n<2)return [];let len=Math.max(0,Math.floor((n-3)/2)+1),a=new Uint8Array(len).fill(1);for(let i=0;i<len;i++){let p=2*i+3;if(p*p>n)break;if(a[i])for(let j=(p*p-3)/2;j<len;j+=p)a[j]=0}return [2,...Array.from(a.keys()).filter(i=>a[i]).map(i=>2*i+3)]}
function wheelCandidates(n,W=30){validateN(n);if(!Number.isSafeInteger(W)||W<2||W>1000000)throw Error('wheel');let residues=[];for(let r=0;r<W;r++)if(gcd(BigInt(r),BigInt(W))===1n)residues.push(r);let candidates=[];for(let b=0;b<=n;b+=W)for(let r of residues){let v=b+r;if(v>1&&v<=n)candidates.push(v)}return {residues,candidates}}
function segmented(L,R,B=1024){validateN(L,1e9);validateN(R,1e9);if(R<L||R-L>1000000||!Number.isSafeInteger(B)||B<1||B>1000000)throw Error('range');let base=eratosthenes(Math.floor(Math.sqrt(R))),out=[];for(let l=L;l<=R;l+=B){let r=Math.min(R,l+B-1),flags=new Uint8Array(r-l+1).fill(1);for(let p of base){let s=Math.max(p*p,p*Math.ceil(l/p));for(let k=s;k<=r;k+=p)flags[k-l]=0}for(let i=l;i<=r;i++)if(i>=2&&flags[i-l])out.push(i)}return out}
function sundaram(n){validateN(n);if(n<2)return [];let M=Math.floor((n-1)/2),a=new Uint8Array(M+1).fill(1);for(let i=1;i+i+2*i*i<=M;i++)for(let j=i;i+j+2*i*j<=M;j++)a[i+j+2*i*j]=0;let p=[2];for(let k=1;k<=M;k++)if(a[k])p.push(2*k+1);return p}
function atkin(n){validateN(n);let flags=new Uint8Array(n+1),r=Math.floor(Math.sqrt(n));for(let x=1;x<=r;x++)for(let y=1;y<=r;y++){let k=4*x*x+y*y;if(k<=n&&(k%12===1||k%12===5))flags[k]^=1;k=3*x*x+y*y;if(k<=n&&k%12===7)flags[k]^=1;k=3*x*x-y*y;if(x>y&&k<=n&&k%12===11)flags[k]^=1}for(let p=5;p*p<=n;p++)if(flags[p])for(let k=p*p;k<=n;k+=p*p)flags[k]=0;let out=[];if(n>=2)out.push(2);if(n>=3)out.push(3);for(let p=5;p<=n;p++)if(flags[p])out.push(p);return out}
function pi(n){return eratosthenes(n).length}
function classCount(n,m,a){if(m<2)throw Error('modulus');return eratosthenes(n).filter(p=>p%m===Number(mod(BigInt(a),BigInt(m)))).length}
function gaps(n){let a=eratosthenes(n);return a.slice(1).map((p,i)=>p-a[i])}
function thetaPsi(n){let theta=0,psi=0,powers=[];for(const p of eratosthenes(n)){theta+=Math.log(p);for(let v=p,e=1;v<=n;v*=p,e++){psi+=Math.log(p);if(e>=2)powers.push({p,e,v})}}return {theta,psi,powers}}
function median(values){let a=[...values].sort((x,y)=>x-y),m=Math.floor(a.length/2);return a.length%2?a[m]:(a[m-1]+a[m])/2}
module.exports={mod,gcd,egcd,inverse,linear,crt,power,phi,order,factMod,eratosthenes,oddSieve,wheelCandidates,segmented,sundaram,atkin,pi,classCount,gaps,thetaPsi,median};
// Additional bounded reference tools for M07–M09; no native performance claims.
function trialPrime(n){if(n<2n)return false;if(n===2n)return true;if(n%2n===0n)return false;for(let d=3n;d<=n/d;d+=2n)if(n%d===0n)return false;return true}
function factorSmall(n){if(n<1n||n>100000000000n)throw Error('educational bound');let r=[];for(let p=2n;p<=n/p;p+=p===2n?1n:2n){if(n%p)continue;let e=0;while(n%p===0n){n/=p;e++}r.push([p,e])}if(n>1n)r.push([n,1]);return r}
function fermatTest(n,a){if(n<2n||a<1n||a>=n)throw Error('domain');return gcd(a,n)===1n&&power(a,n-1n,n)===1n}
function mrTrace(n,a){if(n<5n||n%2n===0n||a<2n||a>n-2n)throw Error('odd n>=5 and admissible base');let d=n-1n,s=0;while(d%2n===0n){d/=2n;s++}let x=power(a,d,n),chain=[x];for(let i=1;i<s;i++){x=x*x%n;chain.push(x)}return {s,d,chain,passes:chain[0]===1n||chain.includes(n-1n)}}
function carmichael(n){if(n<4n||trialPrime(n))return false;return factorSmall(n).every(([p,e])=>e===1&&(n-1n)%(p-1n)===0n)}
function lucasCertificate(n,a){if(n===2n)return true;if(n<3n||n>100000000000n||a<2n||a>=n)return false;return power(a,n-1n,n)===1n&&factorSmall(n-1n).every(([q])=>power(a,(n-1n)/q,n)!==1n)}
function pockCertificate(n,F,base){if(n<=2n||F<2n||(n-1n)%F||F*F<=n)return false;return factorSmall(F).every(([q])=>{let a=typeof base==='function'?base(q):base;return power(a,n-1n,n)===1n&&gcd(power(a,(n-1n)/q,n)-1n,n)===1n})}
function verifyPratt(c){if(!c||typeof c.n!=='bigint'||c.n<2n)return false;if(c.n===2n)return true;if(!Array.isArray(c.factors)||typeof c.a!=='bigint'||c.a<2n||c.a>=c.n)return false;let prod=1n,seen=new Set();for(const f of c.factors){let q=f?.cert?.n,e=f?.e;if(typeof q!=='bigint'||q<2n||q>=c.n||!Number.isSafeInteger(e)||e<1||e>1024||seen.has(q)||!verifyPratt(f.cert))return false;seen.add(q);prod*=q**BigInt(e);if(prod>c.n-1n)return false;if(power(c.a,(c.n-1n)/q,c.n)===1n)return false}return prod===c.n-1n&&power(c.a,c.n-1n,c.n)===1n}
function binomial(n,k){if(!Number.isSafeInteger(n)||!Number.isSafeInteger(k)||n<0||k<0||k>n||n>10000)throw Error('range');k=Math.min(k,n-k);let c=1n;for(let j=1;j<=k;j++)c=c*BigInt(n-j+1)/BigInt(j);return c}
function ecOn(P,A,B,n){return P===null||mod(P[1]**2n-P[0]**3n-A*P[0]-B,n)===0n}
function ecAdd(P,Q,A,B,n){if(!ecOn(P,A,B,n)||!ecOn(Q,A,B,n))throw Error('point');if(P===null)return Q;if(Q===null)return P;let [x,y]=P,[u,v]=Q;if(x===u&&mod(y+v,n)===0n)return null;let den,num;if(x===u&&y===v){num=3n*x*x+A;den=2n*y}else{num=v-y;den=u-x}let inv=inverse(den,n);if(inv===null)throw Error('nonunit denominator');let w=mod(num*inv,n),z=mod(w*w-x-u,n),R=[z,mod(w*(x-z)-y,n)];if(!ecOn(R,A,B,n))throw Error('invariant');return R}
function ecMul(k,Q,A,B,n){if(k<0n)throw Error('range');let R=null;while(k){if(k&1n)R=ecAdd(R,Q,A,B,n);k>>=1n;if(k)Q=ecAdd(Q,Q,A,B,n)}return R}
function mersenne(p){if(!Number.isSafeInteger(p)||p<2||p>1024)throw Error('educational bound');return (1n<<BigInt(p))-1n}
function llTrace(p){if(!trialPrime(BigInt(p)))throw Error('prime exponent');let n=mersenne(p),chain=[4n];for(let i=1;i<=p-2;i++)chain.push(mod(chain.at(-1)**2n-2n,n));return {n,chain,prime:p===2||chain.at(-1)===0n}}
function fermatNumber(k){if(!Number.isInteger(k)||k<0||k>12)throw Error('educational bound');return (1n<<(1n<<BigInt(k)))+1n}
function pepin(k){const n=fermatNumber(k);return k===0||power(3n,(n-1n)/2n,n)===n-1n}
function repunit(b,k){if(b<2n||!Number.isSafeInteger(k)||k<1||k>1024)throw Error('educational bound');return (b**BigInt(k)-1n)/(b-1n)}
function proth(n,a){if(n<3n||n%2n===0n)return false;let k=n-1n,F=1n;while(k%2n===0n){k/=2n;F*=2n}return k<F&&power(a,(n-1n)/2n,n)===n-1n}
Object.assign(module.exports,{trialPrime,factorSmall,fermatTest,mrTrace,carmichael,lucasCertificate,pockCertificate,verifyPratt,binomial,ecOn,ecAdd,ecMul,mersenne,llTrace,fermatNumber,pepin,repunit,proth});

return module.exports;})();
