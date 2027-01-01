/* Optional, bounded educational experiments. No production-engine timings or security claims. */
const AdvancedLab=(()=>{
 const R=EduReference,B=BigInt, mod=(a,m)=>Number(R.mod(B(a),B(m))), gcd=(a,b)=>Number(R.gcd(B(a),B(b))), prime=n=>n>=2&&R.trialPrime(B(n));
 const bounded=(n,lo=1,hi=100000)=>{if(!Number.isSafeInteger(n)||n<lo||n>hi)throw Error('range');return n};
 const seq=n=>Array.from({length:bounded(n,0,100000)},(_,i)=>i), ps=n=>R.eratosthenes(bounded(n,0)), factors=n=>R.factorSmall(B(bounded(n))), ds=n=>seq(bounded(n)).map(i=>i+1).filter(i=>n%i===0);
 const mu=n=>{const f=factors(n);return f.some(x=>x[1]>1)?0:(-1)**f.length}, phi=n=>Number(R.phi(B(n)));
 const sum=a=>a.reduce((s,x)=>s+x,0), pow=(a,e,m)=>R.power(B(a),B(e),B(m)), fdec=n=>factors(n).map(([p,e])=>p+'^'+e).join(' × '), fmt=x=>Number.isFinite(x)?+x.toPrecision(9):null;
 const li=x=>{if(x<2)throw Error('range');let a=Math.log(2),b=Math.log(x),h=(b-a)/512,s=0;for(let i=0;i<=512;i++){let u=a+i*h;s+=(i===0||i===512?1:i%2?4:2)*Math.exp(u)/u;}return s*h/3;};
 const interval=(a,b)=>{bounded(a,2);bounded(b,a);return R.segmented(a,b,256)};
 const density=(a,b)=>{let p=interval(a,b).length,h=b-a+1;return [a,b,p,fmt(h/Math.log((a+b)/2)),fmt(li(b)-li(Math.max(2,a-1)))]};
 const rows=(head,data)=>({head,data}), single=(head,...data)=>rows(head,[data]);
 const ec=(p,a,b)=>{bounded(p,3,101);if(!prime(p)||mod(4*a**3+27*b**2,p)===0)throw Error('curve');let A=B(a),C=B(b),N=B(p),pts=[null];for(let x=0;x<p;x++)for(let y=0;y<p;y++)if(mod(y*y-x*x*x-a*x-b,p)===0)pts.push([B(x),B(y)]);return {pts,add:(P,Q)=>R.ecAdd(P,Q,A,C,N),mul:(k,P)=>R.ecMul(B(k),P,A,C,N)}};
 const point=P=>P===null?null:P.map(B), ecOrder=(E,P)=>{for(let k=1;k<=E.pts.length;k++)if(E.mul(k,P)===null)return k;throw Error('order')};
 const evalPoly=(f,x,p)=>f.reduceRight((s,c)=>mod(s*x+c,p),0);
 function field(p,f){bounded(p,2,31);if(!prime(p)||f.length<2||f.length>6||f.at(-1)!==1)throw Error('field');let d=f.length-1,q=bounded(p**d,2,1024),digits=i=>seq(d).map(j=>Math.floor(i/p**j)%p),enc=a=>sum(a.map((v,i)=>mod(v,p)*p**i));const multiply=(u,v)=>{let a=digits(u),b=digits(v),z=Array(2*d-1).fill(0);for(let i=0;i<d;i++)for(let j=0;j<d;j++)z[i+j]=mod(z[i+j]+a[i]*b[j],p);for(let i=z.length-1;i>=d;i--)for(let j=0;j<d;j++)z[i-d+j]=mod(z[i-d+j]-z[i]*f[j],p);return enc(z.slice(0,d))};const power=(x,k)=>{let r=1;while(k){if(k%2)r=multiply(r,x);x=multiply(x,x);k=Math.floor(k/2)}return r};const order=x=>{if(!x||power(x,q-1)!==1)return 0;let k=q-1;for(const [f] of R.factorSmall(B(k))){let z=Number(f);while(k%z===0&&power(x,k/z)===1)k/=z}return k};return {q,d,digits,multiply,power,order,valid:seq(q).slice(1).every(x=>power(x,q-1)===1)}}
 function jacobi(a,n){if(n<=0||n%2===0)throw Error('odd');a=mod(a,n);let j=1;while(a){while(a%2===0){a/=2;if([3,5].includes(n%8))j=-j}if(a%4===3&&n%4===3)j=-j;[a,n]=[n%a,a]}return n===1?j:0}
 const val=(n,p)=>{bounded(n);if(!prime(p))throw Error('p');let e=0;while(n%p===0){n/=p;e++}return e};
 const factVal=(n,p)=>{bounded(n,0);if(!prime(p))throw Error('p');let e=0;while(n){n=Math.floor(n/p);e+=n}return e};
 const vbig=(n,p)=>{if(n===0n||!prime(p))throw Error('valuation');let e=0;while(n%B(p)===0n){n/=B(p);e++}return e};
 const mr=(n,a)=>{if(n<4||n%2===0)return {passes:prime(n),chain:[]};if(a>n-2)return {passes:null,chain:[]};return R.mrTrace(B(n),B(a))};
 const proof=(n,a)=>R.lucasCertificate(B(n),B(a));
 const pp=(n,k)=>B(n)**B(k);
 function run(type,p){
  // All fields are bounded before use, with stricter per-computation bounds below.
  const verify=(v,depth=0)=>{if(depth>3)throw Error('range');if(Array.isArray(v)){if(v.length>128)throw Error('range');v.forEach(x=>verify(x,depth+1));}else if(typeof v==='number'){if(!Number.isSafeInteger(v)||Math.abs(v)>2000000)throw Error('range')}else if(typeof v!=='string'||v.length>80)throw Error('input')};
  Object.values(p).forEach(v=>verify(v));const {n,a,b,m,L,R:hi}=p;
  switch(type){
   case 'linearCongruence':{let r=R.linear(B(a),B(b),B(m));return single(['a','b','m','x₀','Δx','#'],a,b,m,r?.x,r?.period,r?.count)}
   case 'crt':{let r=R.crt(p.residues.map(B),p.moduli.map(B));return single(['x₀','Δx'],r?.x,r?.period)}
   case 'modularPower':return single(['a','e','m','aᵉ mod m'],a,p.e,m,pow(a,p.e,m));
   case 'totient':return single(['n','φ(n)','MDC(a,n)','a^φ(n) mod n'],n,phi(n),gcd(a,n),pow(a,phi(n),n));
   case 'multiplicativeOrder':return single(['a','m','ordₘ(a)'],a,m,R.order(B(a),B(m)));
   case 'intervalCount':case 'segmentedSieve':{let q=interval(L,hi);return single(['L','R','π(R)−π(L−1)','p'],L,hi,q.length,q)}
   case 'primeGaps':{let q=ps(p.n??p.limit),g=q.slice(1).map((x,i)=>[q[i],x,x-q[i]]);return rows(['pᵢ','pᵢ₊₁','g'],g.slice(0,120))}
   case 'classCounts':return rows(['r','π(n;m,r)'],seq(bounded(m,2,100)).map(r=>[r,R.classCount(n,m,r)]));
   case 'ulam':{let s=bounded(p.size,3,31);if(s%2===0)throw Error('odd');return rows(seq(s).map(i=>i+1),MathLab.ulam(s).map(row=>row.map(v=>prime(v)?'● '+v:v)))}
   case 'chebyshev':{let t=R.thetaPsi(n);return single(['n','θ(n)','ψ(n)'],n,fmt(t.theta),fmt(t.psi))}
   case 'wheel':{let q=R.wheelCandidates(bounded(n),bounded(p.W,2,30030));return single(['W','φ(W)','r','#','n'],p.W,q.residues.length,q.residues,q.candidates.length,q.candidates.slice(0,200))}
   case 'sundaram':case 'atkin':{let q=R[type](bounded(n));return single(['n','π(n)','p','π(n)=πₑ(n)'],n,q.length,q.slice(0,200),q.join(',')===ps(n).join(','))}
   case 'sieveComparison':return rows(['n','πₑ','πₒ','πₛ','πₐ','πₑ=πₒ=πₛ=πₐ'],p.bounds.map(x=>{let q=[ps(x),R.oddSieve(x),R.sundaram(x),R.atkin(x)];return [x,...q.map(z=>z.length),q.every(z=>z.join(',')===q[0].join(','))]}));
   case 'trialTrace':case 'proofStatus':return rows(['n','p₁^e₁ × …','p?'],p.numbers.map(x=>[x,fdec(x),prime(x)]));
   case 'fermatTrace':return rows(['a','a^(n−1) mod n','MDC(a,n)','Fermat'],p.bases.map(x=>[x,pow(x,n-1,n),gcd(x,n),R.fermatTest(B(n),B(x))]));
   case 'korselt':return rows(['n','p₁^e₁ × …','Korselt'],p.numbers.map(x=>[x,fdec(x),R.carmichael(B(x))]));
   case 'millerRabinTrace':return rows(['n','a','d','s','xᵢ','MR'],p.numbers.map((x,i)=>{let r=mr(x,p.bases[i]);return [x,p.bases[i],r.d,r.s,r.chain,r.passes]}));
   case 'errorBound':return rows(['k','4⁻ᵏ'],p.rounds.map(k=>[bounded(k,1,512),4**(-k)]));
   case 'baseComparison':case 'primalityDifferentialAudit':return rows(['n',...p.bases.map(b=>'MR '+b),'p?'],(p.numbers??p.inputs).map(x=>[x,...p.bases.map(b=>mr(x,b).passes),prime(x)]));
   case 'lucasOrderCertificate':return single(['n','a','n−1','Lucas'],n,a,fdec(n-1),proof(n,a));
   case 'pocklingtonCertificate':return single(['n','F','F²>n','Pocklington'],n,p.F,p.F*p.F>n,R.pockCertificate(B(n),B(p.F),B(a)));
   case 'prattCertificate':{function cert(x){if(x===2)return {n:2n};let a=seq(bounded(x,2,1000)).slice(2).find(a=>proof(x,a));if(!a)return null;return {n:B(x),a:B(a),factors:factors(x-1).map(([q,e])=>({e,cert:cert(Number(q))}))}}let c=cert(n);if(c)c.a=B(a);return single(['n','a','Pratt'],n,a,!!c&&R.verifyPratt(c))}
   case 'binomialCongruences':return rows(['n','C(n,k) mod n'],p.numbers.map(x=>[x,seq(bounded(x,2,100)+1).map(k=>R.binomial(x,k)%B(x))]));
   case 'ellipticCurveCertificate':case 'ellipticPrimeCertificate':{let A=p.A??p.a,C=p.B??p.b,Q=(p.Q??p.P).map(B),q=p.q,z=R.ecMul(B(q),Q,B(A),B(C),B(n));return single(['n','P','q','qP','MDC(Δ,n)','q>(n¼+1)²','q prime'],n,Q,q,z===null?'∞':z,gcd(4*A**3+27*C**2,n),q>(n**.25+1)**2,prime(q))}
   case 'lucasLehmerTrace':return rows(['p','Mₚ','sᵢ','LL'],p.exponents.map(x=>{let r=R.llTrace(bounded(x,2,127));return[x,r.n,r.chain,r.prime]}));
   case 'pepinTest':return rows(['k','Fₖ','Pépin'],p.indices.map(k=>[bounded(k,0,8),R.fermatNumber(k),R.pepin(k)]));
   case 'safePrimePairs':return rows(['q','2q+1'],ps(bounded(p.maxQ)).filter(q=>prime(2*q+1)).map(q=>[q,2*q+1]));
   case 'primeConstellations':return rows(['p',...p.shifts.map(s=>'p+'+s)],ps(n).filter(x=>p.shifts.every(s=>prime(x+s))).map(x=>[x,...p.shifts.map(s=>x+s)]));
   case 'repunit':return rows(['b','k','R'],p.bases.flatMap(b=>p.lengths.map(k=>[bounded(b,2,36),bounded(k,1,32),R.repunit(B(b),k)])));
   case 'prothCertificate':return rows(['n','a','Proth'],p.numbers.map((x,i)=>[x,p.bases[i],R.proth(B(x),B(p.bases[i]))]));
   case 'arithmeticFunctions':return rows(['n','τ','σ','φ','μ'],p.numbers.map(x=>{let d=ds(x);return[x,d.length,sum(d),phi(x),mu(x)]}));
   case 'mobius':return rows(['n','μ(n)'],p.numbers.map(x=>[x,mu(x)]));
   case 'dirichletConvolution':{let f={one:()=>1,id:x=>x,phi,mu};return rows(['f','g','(f*g)(n)'],p.functions.flatMap(a=>p.functions.map(b=>[a,b,sum(ds(n).map(d=>f[a](d)*f[b](n/d)))])))}
   case 'mobiusInversion':return single(['n','Σφ(d)','Σμ(d)(n/d)','φ(n)'],n,sum(ds(n).map(phi)),sum(ds(n).map(d=>mu(d)*n/d)),phi(n));
   case 'squarefreeDensity':return rows(['N','#','#/N','6/π²'],p.limits.map(x=>{bounded(x,1,10000);let z=seq(x).filter(i=>mu(i+1)!==0).length;return[x,z,fmt(z/x),fmt(6/Math.PI**2)]}));
   case 'eulerProducts':return rows(['N','Σ n⁻ˢ','∏(1−p⁻ˢ)⁻¹'],p.bounds.map(x=>[x,fmt(sum(seq(x).map(i=>(i+1)**(-p.s)))),fmt(ps(x).reduce((s,q)=>s/(1-q**(-p.s)),1))]));
   case 'quadraticResidues':return single(['p','x² mod p'],p.p,[...new Set(seq(bounded(p.p,2,1000)).map(x=>mod(x*x,p.p)))].sort((a,b)=>a-b));
   case 'eulerCriterion':return rows(['a','a^((p−1)/2) mod p','(a/p)'],p.bases.map(x=>[x,pow(x,(p.p-1)/2,p.p),jacobi(x,p.p)]));
   case 'gaussLemma':{let r=seq((bounded(p.p,3,1001)-1)/2).map(i=>mod(a*(i+1),p.p)),c=r.filter(x=>x>p.p/2).length;return single(['r','ν','(−1)^ν'],r,c,(-1)**c)}
   case 'quadraticReciprocity':return rows(['p','q','(p/q)','(q/p)','product'],p.pairs.map(([x,y])=>[x,y,jacobi(x,y),jacobi(y,x),jacobi(x,y)*jacobi(y,x)]));
   case 'jacobiSymbol':return rows(['a','n','(a/n)'],p.pairs.map(([x,y])=>[x,y,jacobi(x,y)]));
   case 'tonelliShanks':{let P=bounded(p.p,3,100000);if(!prime(P)||P%2===0)throw Error('p');let A=B(mod(a,P)),q=P-1,s=0;while(q%2===0){q/=2;s++}if(A===0n)return single(['a','p','x'],a,P,0);if(jacobi(a,P)!==1)return single(['a','p','x'],a,P,null);let z=p.nonresidue;if(jacobi(z,P)!==-1)throw Error('z');let M=s,c=pow(z,q,P),t=pow(A,q,P),x=pow(A,(q+1)/2,P),trace=[];while(t!==1n){let i=1,v=t*t%B(P);while(v!==1n&&i<M){v=v*v%B(P);i++}if(i>=M)throw Error('invariant');let b=R.power(c,2n**B(M-i-1),B(P));M=i;c=b*b%B(P);t=t*c%B(P);x=x*b%B(P);trace.push([M,c,t,x])}return rows(['m','c','t','x'],[...trace,[M,c,t,x],[M,c,t,B(P)-x]])}
   case 'pollardPMinusOne':return rows(['B','MDC(a^M−1,n)'],p.bounds.map(k=>{let x=B(a);for(const q of ps(bounded(k,2,1000))){let v=q;while(v*q<=k)v*=q;x=pow(x,v,n)}return[k,R.gcd(x-1n,B(n))]}));
   case 'brentRho':{let N=B(n),y=B(p.seed),c=B(p.c),r=1,g=1n,x=0n,ys=0n,trace=[];const f=v=>(v*v+c)%N;while(g===1n&&r<=1024){x=y;for(let i=0;i<r;i++)y=f(y);for(let k=0;k<r&&g===1n;k+=16){ys=y;let q=1n;for(let j=0;j<Math.min(16,r-k);j++){y=f(y);q=q*(x-y)%N}g=R.gcd(q,N);trace.push([r,k,g])}r*=2}if(g===N){for(let j=0;j<1024;j++){ys=f(ys);g=R.gcd(x-ys,N);if(g>1n)break}}return rows(['r','k','g'],[...trace,[r,0,g]])}
   case 'quadraticSieveRelations':return rows(['x','x²−n','exponents','remainder'],p.x.map(x=>{let v=x*x-n;if(v<=0)throw Error('range');let e=p.factorBase.map(q=>{if(!prime(q))throw Error('p');let c=0;while(v%q===0){v/=q;c++}return c});return[x,x*x-n,e,v]}));
   case 'ecmTrace':{let Q=p.Q.map(B),N=B(n),A=B(p.A),C=B(p.B),x=null,trace=[];for(let i=1;i<=bounded(p.k,1,100);i++){if(x!==null){let d=x[0]===Q[0]?2n*x[1]:Q[0]-x[0],g=R.gcd(d,N);trace.push([i,g]);if(g>1n&&g<N)break}try{x=R.ecAdd(x,Q,A,C,N)}catch{break}}return rows(['k','MDC(den,n)'],trace.length?trace:[[1,1]])}
   case 'nfsToyMap':{let f=p.polynomial.reduceRight((s,c)=>s*p.m+c,0),v=sum(p.polynomial.map((c,i)=>c*a**i*(-b)**(p.polynomial.length-1-i)));return single(['f(m)','f(m) mod n','a−bm','N(a−bα)'],f,mod(f,n),a-b*p.m,v)}
   case 'factorizationStrategy':return rows(['n','p₁^e₁ × …','p?','Fermat','ρ'],p.numbers.map(x=>[x,fdec(x),prime(x),MathLab.fermat(B(x),100).factor,MathLab.rho(B(x),100).factor]));
   case 'candidateSampling':{let bits=bounded(p.bits,2,16),l=2**(bits-1),h=2**bits-1,q=interval(l,h),c=seq(h-l+1).map(i=>l+i).filter(x=>x%2&&x%p.smallPrime);return single(['b','L','R','#π','# candidates','π/(R−L+1)'],bits,l,h,q.length,c.length,fmt(q.length/(h-l+1)))}
   case 'toyRSA':case 'toyRSACRT':{let P=p.p,Q=p.q;if(!prime(P)||!prime(Q)||P===Q)throw Error('p');let N=P*Q,ph=(P-1)*(Q-1),d=p.d===undefined?R.inverse(B(p.e),B(ph)):B(p.d);if(d===null)throw Error('inverse');let c=p.cipher===undefined?pow(p.message,p.e,N):B(p.cipher),v=pow(c,d,N),u=R.crt([v%B(P),v%B(Q)],[B(P),B(Q)]);return single(['n','φ','d','c','m','CRT'],N,ph,d,c,v,u.x)}
   case 'toyDH':{if(!prime(p.p))throw Error('p');let A=pow(p.g,a,p.p),C=pow(p.g,b,p.p);return single(['A','B','Bᵃ','Aᵇ'],A,C,pow(C,a,p.p),pow(A,b,p.p))}
   case 'toySignature':{let s=pow(p.message,p.d,n);return single(['m','s','sᵉ mod n'],p.message,s,pow(s,p.e,n))}
   case 'securityAssurance':return rows(['n','factors','bits'],p.toyModuli.map(x=>[x,fdec(x),B(x).toString(2).length]));
   case 'linearDiophantine':{let r=R.egcd(B(a),B(b)),c=B(p.c);return single(['g','x₀','y₀'],r.g,c%r.g===0n?r.x*c/r.g:null,c%r.g===0n?r.y*c/r.g:null)}
   case 'frobenius':{if(gcd(a,b)!==1)throw Error('coprime');return single(['a','b','ab−a−b'],a,b,a*b-a-b)}
   case 'pythagoreanTriples':return rows(['m','n','a','b','c','MDC'],p.pairs.map(([m,n])=>[m,n,m*m-n*n,2*m*n,m*m+n*n,gcd(gcd(m*m-n*n,2*m*n),m*m+n*n)]));
   case 'pellEquation':{let x=1n,y=0n,D=B(p.D),u=B(p.x),v=B(p.y);return rows(['k','x','y','x²−Dy²'],seq(bounded(p.powers,1,30)).map((_,i)=>{[x,y]=[x*u+D*y*v,x*v+y*u];return[i+1,x,y,x*x-D*y*y]}))}
   case 'sumTwoSquares':return rows(['n','(x,y)'],p.numbers.map(x=>[x,seq(Math.floor(Math.sqrt(bounded(x)))+1).flatMap(a=>{let b=Math.sqrt(x-a*a);return Number.isInteger(b)&&a<=b?[[a,b]]:[]})]));
   case 'diophantineObstructions':return rows(['m','6 mod m','x²+y² mod m','6?'],p.moduli.map(m=>{let z=[...new Set(seq(bounded(m,2,100)).flatMap(x=>seq(m).map(y=>mod(x*x+y*y,m))))];return[m,6%m,z,z.includes(6%m)]}));
   case 'primeValuation':return rows(['n','vₚ(n)'],p.numbers.map(x=>[x,val(x,p.p)]));
   case 'factorialValuation':return rows(['p','vₚ(n!)'],p.primes.map(q=>[q,factVal(n,q)]));
   case 'kummerCarries':{let k=bounded(p.k,0,n),P=p.p,c=R.binomial(bounded(n,0,10000),k);if(!prime(P))throw Error('p');let a=k,b=n-k,carry=0,trace=[];while(a||b){let x=a%P,y=b%P,z=x+y+carry;carry=Math.floor(z/P);trace.push([x,y,z%P,carry]);a=Math.floor(a/P);b=Math.floor(b/P)}return rows(['kᵢ','(n−k)ᵢ','nᵢ','carry'],[...trace,[k,n-k,n,vbig(c,P)]])}
   case 'lucasPascal':{let P=p.p,k=bounded(p.k,0,n),x=n,y=k,prod=1n,trace=[];if(!prime(P))throw Error('p');while(x||y){let a=x%P,b=y%P,c=b<=a?R.binomial(a,b):0n;prod=prod*c%B(P);trace.push([a,b,c,prod]);x=Math.floor(x/P);y=Math.floor(y/P)}return rows(['nᵢ','kᵢ','C(nᵢ,kᵢ)','product mod p'],[...trace,[n,k,R.binomial(n,k),prod]])}
   case 'liftingExponent':return single(['a','b','n','p','vₚ(aⁿ−bⁿ)'],a,b,n,p.p,vbig(pp(a,bounded(n,1,1000))-pp(b,n),p.p));
   case 'henselLift':{let P=bounded(p.p,2,101),r=B(p.root),m=B(P),f=x=>p.polynomial.reduceRight((s,c)=>s*x+B(c),0n),out=[[m,r,f(r)%m]];for(let i=1;i<bounded(p.levels,1,8);i++){let next=m*B(P),roots=seq(P).map(j=>r+B(j)*m).filter(x=>f(x)%next===0n);if(roots.length!==1)throw Error('nonunique');r=roots[0];m=next;out.push([m,r,f(r)%m])}return rows(['m','r','f(r) mod m'],out)}
   case 'residueRing':return rows(['m','units','zero divisors'],p.moduli.map(m=>[m,seq(bounded(m,2,1000)).filter(x=>gcd(x,m)===1),seq(m).filter(x=>x>0&&gcd(x,m)>1)]));
   case 'polynomialRoots':return rows(['p','roots'],p.primes.map(p0=>[p0,seq(bounded(p0,2,1000)).filter(x=>evalPoly(p.coefficients,x,p0)===0)]));
   case 'finiteField':case 'frobeniusMap':case 'fieldPrimitiveElements':case 'polynomialIrreducibility':{let F=field(p.p,p.polynomial);if(type==='polynomialIrreducibility')return single(['p','f','q','irreducible'],p.p,p.polynomial,F.q,F.valid);if(!F.valid)throw Error('reducible');return rows(['x','xᵖ','ord(x)','primitive'],seq(F.q).map(x=>[F.digits(x),F.digits(F.power(x,p.p)),F.order(x),F.order(x)===F.q-1]))}
   case 'ellipticPoints':{let E=ec(p.p,a,b);return rows(['P'],E.pts.map(P=>[P===null?'∞':P]))}
   case 'ellipticAddition':{let E=ec(p.p,a,b);return single(['P','Q','P+Q'],p.P,p.Q,E.add(point(p.P),point(p.Q))??'∞')}
   case 'ellipticScalar':{let E=ec(p.p,a,b),P=point(p.P);return single(['k','P','kP','ord(P)'],p.k,P,E.mul(bounded(p.k,0,10000),P)??'∞',ecOrder(E,P))}
   case 'hassePointCount':return rows(['p','#E','|#E−p−1|','2√p'],p.primes.map(x=>{let E=ec(x,a,b);return[x,E.pts.length,Math.abs(E.pts.length-x-1),fmt(2*Math.sqrt(x))]}));
   case 'ellipticKeyExchange':{let E=ec(p.p,a,b),P=point(p.P),U=E.mul(p.u,P),V=E.mul(p.v,P);return single(['uP','vP','u(vP)','v(uP)'],U??'∞',V??'∞',E.mul(p.u,V)??'∞',E.mul(p.v,U)??'∞')}
   case 'chebyshevFunctions':case 'primeTheoremEquivalence':return rows(['x','π(x)','x/ln x','θ(x)/x','ψ(x)/x'],p.limits.map(x=>{let r=R.thetaPsi(bounded(x,2));return[x,ps(x).length,fmt(x/Math.log(x)),fmt(r.theta/x),fmt(r.psi/x)]}));
   case 'chebyshevBounds':{let x=bounded(n,1,1000),C=R.binomial(x*2,x);return single(['n','C(2n,n)','θ(2n)−θ(n)','ln C(2n,n)'],n,C,fmt(R.thetaPsi(2*n).theta-R.thetaPsi(n).theta),fmt(Math.log(Number(C))))}
   case 'logIntegral':return rows(['x','π(x)','x/ln x','Li₂(x)'],p.limits.map(x=>[x,ps(x).length,fmt(x/Math.log(x)),fmt(li(x))]));
   case 'reciprocalPrimes':return rows(['x','Σ 1/p'],p.limits.map(x=>[x,fmt(sum(ps(x).map(q=>1/q)))]));
   case 'mangoldtDirichlet':{let x=bounded(p.limit,2),z=0;for(const q of ps(x))for(let k=q;k<=x;k*=q)z+=Math.log(q)/k**p.s;return single(['x','s','Σ Λ(n)n⁻ˢ'],x,p.s,fmt(z))}
   case 'goldbachPairs':{let x=bounded(p.limit,4,10000),P=ps(x),S=new Set(P);return rows(['2n','G(2n)'],seq(Math.floor(x/2)-1).map(i=>{let v=4+2*i;return[v,P.filter(q=>q<=v/2&&S.has(v-q)).length]}))}
   case 'squareIntervals':return rows(['n','(n²,(n+1)²)','#'],seq(bounded(p.nMax,1,300)).map(i=>{let n=i+1,a=n*n+1,b=(n+1)**2-1;return[n,[a,b],interval(a,b).length]}));
   case 'polynomialPrimeValues':return rows(['n','f(n)','p?'],seq(bounded(p.nMax,1,1000)).map(n=>{let v=p.coefficients.reduceRight((s,c)=>s*n+c,0);if(!Number.isSafeInteger(v)||Math.abs(v)>1e8)throw Error('range');return[n,v,prime(v)]}));
   case 'zetaFiniteSum':{let t=p.t,k=bounded(p.terms,1),a=0,b=0;for(let j=1;j<=k;j++){let w=j**(-p.sigma),v=-t*Math.log(j);a+=w*Math.cos(v);b+=w*Math.sin(v)}return single(['N','Re ζ_N','Im ζ_N'],k,fmt(a),fmt(b))}
   case 'localPrimeDensity':return rows(['L','R','π','(R−L+1)/ln m','∫'],p.intervals.map(([a,b])=>density(a,b)));
   case 'bitIntervalAudit':return rows(['b','L','R','π','digits(L)','digits(R)'],p.bits.map(b=>{bounded(b,2,16);let L=2**(b-1),R=2**b-1;return[b,L,R,interval(L,R).length,String(L).length,String(R).length]}));
   case 'primeSamplingAudit':{let b=bounded(p.bits,2,16),N=bounded(p.trials,1,10000),L=2**(b-1),R=2**b-1,C=R-L+1,P=interval(L,R).length;let seen=0;for(let i=0;i<N;i++)if(prime(L+Math.floor(Math.random()*C)))seen++;return single(['b','trials','π/C','accepted','accepted/trials'],b,N,fmt(P/C),seen,fmt(seen/N))}
   case 'segmentedSieveComparison':{let [L,R0]=p.interval,ref=interval(L,R0);return rows(['B','π','match','p'],p.blockSizes.map(b=>{let q=R.segmented(L,R0,bounded(b,1,100000));return[b,q.length,q.join(',')===ref.join(','),q.slice(0,120)]}))}
   case 'benchmarkProtocol':return rows(['b','N','π','repetitions','median (ms)'],p.bits.map(b=>{bounded(b,2,16);let N=2**b-1,t=[],q;for(let i=0;i<bounded(p.repetitions,1,50);i++){let a=performance.now();q=ps(N);t.push(performance.now()-a)}return[b,N,q.length,p.repetitions,fmt(R.median(t))]}));
   case 'densityCapstone':return rows(['set','L','R','π','(R−L+1)/ln m','∫'],[...p.training.map(x=>['A',...density(...x)]),...p.holdout.map(x=>['B',...density(...x)])]);
   default:throw Error('unimplemented '+type);
  }
 }
 return {run};
})();

function renderAdvancedLab(parent,lab){
 const section=add(parent,'details',undefined,'advanced-lab');add(section,'summary',t('advancedLab'));add(section,'p',t('labdisclaimer'),'muted');
 const inputs=add(section,'div',undefined,'controls'),fields={};
 for(const [key,value] of Object.entries(lab.params)){
  const l=add(inputs,'label',t('advanced_'+key)===('advanced_'+key)?key:t('advanced_'+key)),input=add(l,'input');input.type='text';input.value=JSON.stringify(value);input.maxLength=4000;input.autocomplete='off';fields[key]=input;
 }
 const out=add(section,'div',undefined,'labResult');const run=()=>{
  out.replaceChildren();
  try {
   const params=Object.fromEntries(Object.entries(fields).map(([k,v])=>[k,JSON.parse(v.value)]));
   const result=AdvancedLab.run(lab.type,params);
   const fmt=v=>v===undefined||v===null?'—':typeof v==='boolean'?(v?'✓':'✗'):Array.isArray(v)?v.map(x=>Array.isArray(x)?'('+fmt(x)+')':fmt(x)).join(', '):String(v);
   add(out,'h4',t('advancedResult'));const wrap=add(out,'div',undefined,'tablewrap'),table=add(wrap,'table'),tr=add(table,'tr');result.head.forEach(v=>add(tr,'th',t('advanced_'+v)===('advanced_'+v)?v:t('advanced_'+v)));
   for(const row of result.data.slice(0,200)){let tr=add(table,'tr');row.forEach(v=>add(tr,'td',fmt(v)))}
   add(out,'p',result.data.length>200?'200 / '+result.data.length:t('advancedDone'),'muted');
  }catch{add(out,'p',t('advancedInvalid'),'bad')}
 };
 const actions=add(section,'div',undefined,'line');button(actions,t('runAdvanced'),run,'primary advanced-run');button(actions,t('resetAdvanced'),()=>{for(const [k,v] of Object.entries(lab.params))fields[k].value=JSON.stringify(v);out.replaceChildren()});
}
