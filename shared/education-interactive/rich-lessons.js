/* Educational, bounded computations; independent of the native C++/GMP engine. */
const MathLab=(()=>{
 const abs=n=>n<0n?-n:n, mod=(a,b)=>((a%b)+b)%b;
 function division(a,b){if(b<=0n)throw Error('domain');const r=mod(a,b);return [(a-r)/b,r]}
 function gcd(a,b){a=abs(a);b=abs(b);while(b)[a,b]=[b,a%b];return a}
 function euclid(a,b){let x=abs(a),y=abs(b),s=1n,t=0n,u=0n,v=1n,steps=[];while(y){let q=x/y,r=x%y;steps.push([x,y,q,r]);[x,y]=[y,r];[s,u]=[u,s-q*u];[t,v]=[v,t-q*v]}return {g:x,x:a<0n?-s:s,y:b<0n?-t:t,steps}}
 function isPrime(n){if(n<2n)return false;if(n%2n===0n)return n===2n;for(let d=3n;d*d<=n;d+=2n)if(n%d===0n)return false;return true}
 function factor(n){if(n<1n)throw Error('domain');let f=[];for(let d=2n;d*d<=n;d=d===2n?3n:d+2n){while(n%d===0n){f.push(d);n/=d}}if(n>1n)f.push(n);return f}
 function powers(f){const m=new Map;for(const p of f)m.set(p,(m.get(p)||0)+1);return [...m]}
 function divisorStats(n){const f=factor(n),p=powers(f);let tau=1n,sigma=1n;for(const [q,k] of p){tau*=BigInt(k+1);sigma*=(q**BigInt(k+1)-1n)/(q-1n)}return {f,p,tau,sigma}}
 function sieve(N){let a=Array(N+1).fill(true);a[0]=a[1]=false;for(let p=2;p*p<=N;p++)if(a[p])for(let k=p*p;k<=N;k+=p)a[k]=false;return a}
 function powmod(a,e,n){let r=1n;a=mod(a,n);while(e){if(e&1n)r=r*a%n;a=a*a%n;e>>=1n}return r}
 function mr(n,a){if(n<2n)return {pass:false,trace:[]};if(n===2n||n===3n)return {pass:true,trace:[]};if(n%2n===0n)return {pass:false,trace:[]};if(a<2n||a>n-2n)throw Error('base');let d=n-1n,s=0;while(d%2n===0n){d/=2n;s++}let x=powmod(a,d,n),trace=[x],pass=x===1n||x===n-1n;for(let i=1;i<s&&!pass;i++){x=x*x%n;trace.push(x);if(x===n-1n)pass=true;else if(x===1n)break}return {d,s,trace,pass}}
 function sqrt(n){if(n<0n)throw Error('domain');if(n<2n)return n;let x=n,y=(x+1n)/2n;while(y<x){x=y;y=(x+n/x)/2n}return x}
 function fermat(n,limit=1000){if(n%2n===0n)return {factor:2n,steps:[]};let a=sqrt(n);if(a*a<n)a++;let steps=[];for(let i=0;i<limit;i++,a++){let b2=a*a-n,b=sqrt(b2);steps.push([a,b2,b]);if(b*b===b2)return {factor:a-b,steps}}return {factor:null,steps}}
 function rho(n,limit=100){if(n%2n===0n)return {factor:2n,steps:[]};let x=2n,y=2n,f=z=>(z*z+1n)%n,steps=[];for(let i=0;i<limit;i++){x=f(x);y=f(f(y));let d=gcd(x-y,n);steps.push([x,y,d]);if(d>1n)return {factor:d<n?d:null,steps,collision:d===n}}return {factor:null,steps}}
 function ulam(size){let a=Array.from({length:size},()=>Array(size).fill(0)),x=(size-1)/2,y=x,i=1;let d=[[1,0],[0,-1],[-1,0],[0,1]],k=0; a[y][x]=1;for(let len=1;i<size*size;len++){for(let rep=0;rep<2&&i<size*size;rep++,k++){for(let j=0;j<len&&i<size*size;j++){x+=d[k%4][0];y+=d[k%4][1];a[y][x]=++i}}}return a}
 return {abs,mod,division,gcd,euclid,isPrime,factor,powers,divisorStats,sieve,powmod,mr,sqrt,fermat,rho,ulam};
})();

const labels={
 'pt-BR':'Estudos de teoria dos números|Idioma|Módulo|Aula|Progresso|Leitura concluída|Questões objetivas|Desafios progressivos|Ver dica|Ver solução|Conferi minha resposta|Laboratório interativo|Referências|Calcular|Reiniciar|Eliminar múltiplos de|Primos|Compostos|Não é primo nem composto|Restantes|Correto|Tente novamente|Entrada inválida ou fora do limite.|Número|Divisor|Limite|Base|Expoente|Lista de primos|Fator|Sem fator próprio encontrado; inconclusivo.|Passos|Coprimos|Não coprimos|Passou nesta base (não é prova)|Testemunha de composição|Resultado exato|Primo|Composto|Aproximação|Espiral de Ulam|Curso concluído|Resumo de conclusão — sem certificação externa|Você concluiu todas as atividades deste currículo.|Mostrar progresso|Limpar progresso|Confirma apagar seu progresso local?|Protótipo educacional offline; cálculos limitados, independentes do motor nativo.|Quociente|Resto|Conferir|Atividades|Nível|Comparar com|Válido apenas para inteiros positivos|Fermat|Mersenne|Inconclusivo|Perfeito|Não perfeito|Dígitos|Classe módulo 4|Múltiplos eliminados|Concluído|Começar|Ler|Rever|Divisão|Visualização|MDC|MMC|Soma dos divisores|Número de divisores|Fatores primos',
 'en':'Number theory studies|Language|Module|Lesson|Progress|Reading complete|Multiple-choice questions|Progressive challenges|Show hint|Show solution|I checked my answer|Interactive laboratory|References|Calculate|Reset|Eliminate multiples of|Primes|Composites|Neither prime nor composite|Remaining|Correct|Try again|Invalid input or outside the limit.|Number|Divisor|Limit|Base|Exponent|List of primes|Factor|No proper factor found; inconclusive.|Steps|Coprime|Not coprime|Passed this base (not a proof)|Composite witness|Exact result|Prime|Composite|Approximation|Ulam spiral|Course completed|Completion summary — no external accreditation|You completed all activities in this curriculum.|Show progress|Clear progress|Erase your local progress?|Offline educational prototype; bounded calculations independent of the native engine.|Quotient|Remainder|Check|Activities|Level|Compare with|Valid only for positive integers|Fermat|Mersenne|Inconclusive|Perfect|Not perfect|Digits|Class modulo 4|Multiples eliminated|Completed|Start|Read|Review|Division|Visualization|GCD|LCM|Sum of divisors|Number of divisors|Prime factors',
 'es':'Estudios de teoría de números|Idioma|Módulo|Lección|Progreso|Lectura completada|Preguntas de opción múltiple|Desafíos progresivos|Ver pista|Ver solución|Revisé mi respuesta|Laboratorio interactivo|Referencias|Calcular|Reiniciar|Eliminar múltiplos de|Primos|Compuestos|Ni primo ni compuesto|Restantes|Correcto|Intenta de nuevo|Entrada inválida o fuera del límite.|Número|Divisor|Límite|Base|Exponente|Lista de primos|Factor|Sin factor propio; no concluyente.|Pasos|Coprimos|No coprimos|Pasó esta base (no es prueba)|Testigo de composición|Resultado exacto|Primo|Compuesto|Aproximación|Espiral de Ulam|Curso completado|Resumen de finalización — sin acreditación externa|Completaste todas las actividades de este currículo.|Mostrar progreso|Borrar progreso|¿Borrar tu progreso local?|Prototipo educativo sin conexión; cálculos limitados, independientes del motor nativo.|Cociente|Resto|Comprobar|Actividades|Nivel|Comparar con|Válido solo para enteros positivos|Fermat|Mersenne|No concluyente|Perfecto|No perfecto|Cifras|Clase módulo 4|Múltiplos eliminados|Completado|Empezar|Leer|Revisar|División|Visualización|MCD|MCM|Suma de divisores|Número de divisores|Factores primos',
 'fr':'Études de théorie des nombres|Langue|Module|Leçon|Progression|Lecture terminée|Questions à choix multiples|Défis progressifs|Voir l’indice|Voir la solution|J’ai vérifié ma réponse|Laboratoire interactif|Références|Calculer|Réinitialiser|Éliminer les multiples de|Nombres premiers|Composés|Ni premier ni composé|Restants|Correct|Réessayez|Entrée invalide ou hors limite.|Nombre|Diviseur|Limite|Base|Exposant|Liste des premiers|Facteur|Aucun facteur propre trouvé ; non concluant.|Étapes|Premiers entre eux|Non premiers entre eux|Réussi pour cette base (pas une preuve)|Témoin de composition|Résultat exact|Premier|Composé|Approximation|Spirale d’Ulam|Cours terminé|Bilan de réussite — sans accréditation externe|Vous avez terminé toutes les activités de ce cursus.|Voir la progression|Effacer la progression|Effacer votre progression locale ?|Prototype éducatif hors connexion ; calculs bornés, indépendants du moteur natif.|Quotient|Reste|Vérifier|Activités|Niveau|Comparer à|Valable uniquement pour les entiers positifs|Fermat|Mersenne|Non concluant|Parfait|Non parfait|Chiffres|Classe modulo 4|Multiples éliminés|Terminé|Commencer|Lire|Revoir|Division|Visualisation|PGCD|PPCM|Somme des diviseurs|Nombre de diviseurs|Facteurs premiers',
 'zh-Hans':'数论学习|语言|模块|课程|进度|完成阅读|选择题|分级挑战|查看提示|查看解答|我已核对答案|互动实验室|参考资料|计算|重置|筛去倍数：|质数|合数|既非质数也非合数|剩余|正确|再试一次|输入无效或超出范围。|数值|除数|上限|底数|指数|质数列表|因数|未找到真因数；不确定。|步骤|互质|不互质|通过此底数测试（不是证明）|合数见证|精确结果|质数|合数|近似|乌拉姆螺旋|课程已完成|完成记录——无外部认证|您已完成本课程所有活动。|查看进度|清除进度|确认清除本地学习进度？|离线教学原型；有界计算，独立于原生引擎。|商|余数|核对|活动|级别|比较对象|仅适用于正整数|费马|梅森|不确定|完全数|非完全数|数位|模4的剩余类|已筛去倍数|已完成|开始|学习|复习|除法|可视化|最大公因数|最小公倍数|因数之和|因数个数|质因数',
 'hi':'संख्या सिद्धांत अध्ययन|भाषा|मॉड्यूल|पाठ|प्रगति|पठन पूर्ण|बहुविकल्पीय प्रश्न|क्रमिक चुनौतियाँ|संकेत देखें|समाधान देखें|मैंने उत्तर की जाँच की|संवादात्मक प्रयोगशाला|संदर्भ|गणना करें|रीसेट|इनके गुणज हटाएँ|अभाज्य|भाज्य|न अभाज्य न भाज्य|शेष|सही|फिर प्रयास करें|अमान्य इनपुट या सीमा से बाहर।|संख्या|भाजक|सीमा|आधार|घात|अभाज्यों की सूची|गुणनखंड|उचित गुणनखंड नहीं मिला; अनिर्णीत।|चरण|सह-अभाज्य|सह-अभाज्य नहीं|इस आधार पर सफल (प्रमाण नहीं)|भाज्यता का साक्षी|सटीक परिणाम|अभाज्य|भाज्य|सन्निकटन|उलाम सर्पिल|पाठ्यक्रम पूर्ण|पूर्णता सारांश — बाहरी मान्यता नहीं|आपने इस पाठ्यक्रम की सभी गतिविधियाँ पूरी कीं।|प्रगति देखें|प्रगति मिटाएँ|स्थानीय प्रगति मिटाएँ?|ऑफलाइन शैक्षिक प्रोटोटाइप; मूल इंजन से स्वतंत्र सीमित गणना।|भागफल|शेषफल|जाँचें|गतिविधियाँ|स्तर|इससे तुलना|केवल धनात्मक पूर्णांकों के लिए मान्य|फ़र्मा|मर्सेन|अनिर्णीत|पूर्ण संख्या|पूर्ण संख्या नहीं|अंक|मापांक 4 का वर्ग|हटाए गए गुणज|पूर्ण|आरंभ|पढ़ें|दोहराएँ|भाग|दृश्यांकन|म.स.प.|ल.स.प.|भाजकों का योग|भाजकों की संख्या|अभाज्य गुणनखंड'
};
const K='heading lang module lesson progress read quiz challenges hint solution checked lab refs calc reset eliminate primes composites neither remaining correct retry invalid number divisor limit base exponent list factor none steps coprime notCoprime pass witness exact prime composite approx ulam complete summary congrat showProgress clear confirm disclaimer quotient remainder check activities level compare positive fermat mersenne inconclusive perfect notPerfect digits class4 removed done start reading review division visual gcd lcm sigma tau factors'.split(' ');

const richText=k=>labels[lang].split("|")[K.indexOf(k)]||k;
function renderRichLab(parent,lab,remember){
 const M=MathLab, T=richText, el=elem, add=(p,...nodes)=>{p.append(...nodes);return p}, btn=(s,f,cls)=>{const b=el('button',s,cls);b.type='button';b.onclick=f;return b}, inputs={},controls=el('div',undefined,'controls'),result=el('div',undefined,'labResult'),type=lab.type,p=lab.params;
 const input=(key,label,v,lim)=>{let wrap=el('label',label),i=el('input');i.value=v;i.type='text';i.inputMode=key==='list'?'text':'numeric';i.autocomplete='off';i.maxLength=lim||104;add(wrap,i);controls.append(wrap);inputs[key]=i;return i};
 const n=(key,min,max)=>{let s=inputs[key].value.trim().replace(/^−/,'-');if(!/^[+-]?\d+$/.test(s)||s.length>102)throw Error();let x=BigInt(s);if(min!==undefined&&x<min||max!==undefined&&x>max)throw Error();return x};
 const complete=()=>remember(lab.id);
 const ptext=(s,cls)=>result.append(el('p',s,cls));
 const table=(head,rows)=>{let t=el('table'),tr=el('tr');head.forEach(h=>tr.append(el('th',h)));t.append(tr);rows.forEach(row=>{let tr=el('tr');row.forEach(x=>tr.append(el('td',String(x))));t.append(tr)});let wrap=el('div',undefined,'tablewrap');wrap.append(t);result.append(wrap)};
 const factorText=f=>f.length?f.join(' × '):'1';
 const tree=(value,depth=0)=>{let div=el('div',undefined,'node'),f=M.factor(value);div.append(el('span',String(value),f.length===1?'leaf':''));if(f.length>1){let children=el('div',undefined,'children');children.append(tree(f[0],depth+1),tree(value/f[0],depth+1));div.append(children)}return div};
 const reportError=()=>{result.replaceChildren(el('p',T('invalid'),'bad'))};
 const setup=(calc)=>{controls.append(btn(T('calc'),()=>{result.replaceChildren();try{calc();complete()}catch{reportError()}}));parent.append(controls,result)};
 if(type==='sieve'){
   input('n',T('limit'),p.n??p.limit,4);let alive=[],N=0,prime=0,grid=el('div',undefined,'grid sieve'),msg=el('p'),last=el('p'),step=btn('',()=>advance()),start=btn(T('reset'),()=>reset());
   const render=()=>{grid.replaceChildren(...Array.from({length:N},(_,i)=>{let k=i+1,c=el('span',String(k),k===1?'excluded':!alive[k]?'crossed':prime===0?'prime':k===prime?'current':'candidate');c.title=String(k);return c}));let count=alive.filter(Boolean).length;msg.textContent=T('remaining')+': '+count+(prime===0?' · '+T('primes')+': '+count:'');step.textContent=prime?T('eliminate')+' '+prime:'✓ '+T('done');step.disabled=!prime};
   function reset(){try{N=Number(n('n',2n,1024n));alive=Array(N+1).fill(true);alive[0]=alive[1]=false;prime=N>=4?2:0;last.textContent='1: '+T('neither');result.replaceChildren(msg,last,grid);render();if(!prime)complete()}catch{N=0;alive=[];prime=0;step.disabled=true;reportError()}}
   function advance(){let x=prime;if(!x)return;let c=0;for(let k=x*x;k<=N;k+=x)if(alive[k]){alive[k]=false;c++}last.textContent=T('removed')+': '+c+' ('+x+')';prime=0;for(let i=x+1;i*i<=N;i++)if(alive[i]){prime=i;break}render();if(!prime)complete()}
   controls.append(start,step);parent.append(controls,result);add(result,msg,last,grid);reset();return;
 }
 if(type==='primeGrid'){input('n',T('limit'),p.n,4);setup(()=>{let N=Number(n('n',2n,1000n)),a=M.sieve(N),g=el('div',undefined,'grid');for(let k=1;k<=N;k++)g.append(el('span',String(k),k===1?'excluded':a[k]?'prime':'crossed'));ptext(T('primes')+': '+a.filter(Boolean).length+' · '+T('composites')+': '+(N-1-a.filter(Boolean).length));result.append(g);ptext('1: '+T('neither'))});return}
 if(type==='trial'){input('n',T('number'),p.n,8);setup(()=>{let v=n('n',0n,10000000n);ptext(v+' — '+(v<2n?T('neither'):M.isPrime(v)?T('prime'):T('composite')),'big');if(v>1n){ptext(T('factors')+': '+factorText(M.factor(v)));let d=M.sqrt(v),r=[];for(let i=2n;i<=d&&i<102n;i++)r.push([i,v%i]);ptext('√'+v+' ≈ '+Math.sqrt(Number(v)).toFixed(3));table([T('divisor'),T('remainder')],r)}});return}
 if(type==='euclid'){input('a','a',p.a);input('b','b',p.b);setup(()=>{let a=n('a'),b=n('b');if(a===0n&&b===0n)throw Error();let r=M.euclid(a,b);ptext(T('gcd')+'('+a+', '+b+') = '+r.g,'big');ptext(r.g===1n?T('coprime'):T('notCoprime'));table(['a','b','q','r'],r.steps);ptext(a+' × ('+r.x+') + '+b+' × ('+r.y+') = '+(a*r.x+b*r.y));ptext('x = '+r.x+'; y = '+r.y)});return}
 if(type==='factorTree'){input('n',T('number'),p.n,8);input('compare',T('compare'),p.compare||84,8);setup(()=>{let v=n('n',1n,10000000n),w=n('compare',1n,10000000n),s=M.divisorStats(v),t=M.divisorStats(w);let tw=el('div',undefined,'treewrap');tw.append(tree(v));result.append(tw);ptext(v+' = '+factorText(s.f),'big');ptext(T('tau')+' τ = '+s.tau+' · '+T('sigma')+' σ = '+s.sigma);ptext(w+' = '+factorText(t.f));let ps=[...new Set([...s.p.map(x=>x[0]),...t.p.map(x=>x[0])])].sort((a,b)=>a<b?-1:1);table(['p',String(v),String(w),'min','max'],ps.map(q=>{let a=s.p.find(x=>x[0]===q)?.[1]||0,b=t.p.find(x=>x[0]===q)?.[1]||0;return[q,a,b,Math.min(a,b),Math.max(a,b)]}));let g=M.gcd(v,w);ptext(T('gcd')+' = '+g+' · '+T('lcm')+' = '+v/g*w)});return}
 if(type==='euclidProduct'){input('list',T('list'),p.list,80);setup(()=>{let parts=inputs.list.value.split(/[,; ]+/);if(parts.length<1||parts.length>8||parts.some(s=>!/^\d{1,4}$/.test(s)))throw Error();let a=parts.map(BigInt);if(a.some(v=>!M.isPrime(v))||new Set(a).size!==a.length)throw Error();let N=a.reduce((x,y)=>x*y,1n)+1n;ptext(a.join(' × ')+' + 1 = '+N,'big');table(['p','N mod p'],a.map(v=>[v,N%v]));if(N<=10000000n)ptext(T('factors')+': '+factorText(M.factor(N))+' · '+(M.isPrime(N)?T('prime'):T('composite')))});return}
 if(type==='mersenne'||type==='perfect'){input('p',T('exponent'),p.p,2);setup(()=>{let v=n('p',2n,type==='perfect'?13n:20n),m=2n**v-1n,pr=M.isPrime(m);ptext('M'+v+' = '+m+' · '+(pr?T('prime'):T('composite')),'big');ptext(T('factors')+': '+factorText(M.factor(m)));if(type==='perfect'){let t=2n**(v-1n)*m,s=(2n**v-1n)*M.divisorStats(m).sigma;ptext(t+' · '+(s===2n*t?T('perfect'):T('notPerfect')),'big');ptext('σ('+t+') = '+s+'; 2n = '+2n*t)}else{let a=[];for(let k=0;k<=5;k++){let f=2n**(2n**BigInt(k))+1n;a.push([k,f,M.isPrime(f)?T('prime'):T('composite')])}table([T('fermat')+' n','Fₙ',T('exact')],a)}});return}
 if(type==='distribution'){input('n',T('limit'),p.n,6);setup(()=>{let N=Number(n('n',10n,100000n)),a=M.sieve(N),counts=[];for(let x=10;x<=N;x*=10)counts.push(x);if(counts.at(-1)!==N)counts.push(N);let rows=counts.map(x=>{let pi=a.slice(0,x+1).filter(Boolean).length,ap=x/Math.log(x);return[x,pi,ap.toFixed(2),(pi/ap).toFixed(4)]});table(['x','π(x)','x/ln(x)','π(x)/(x/ln(x))'],rows);let c=[1,3].map(r=>a.reduce((sum,v,i)=>sum+(v&&i%4===r?1:0),0));ptext(T('class4')+': 1 → '+c[0]+'; 3 → '+c[1]);result.append(el('h4',T('ulam')+' (21 × 21)'));let grid=el('div',undefined,'ulam');let primes=M.sieve(441);for(let v of M.ulam(21).flat()){let c=el('span','',primes[v]?'dot':'');c.title=String(v);grid.append(c)}result.append(grid);ptext(T('primes')+' ●','good')});return}
 if(type==='primality'){input('n',T('number'),p.n,8);input('base',T('base'),p.base??2,8);setup(()=>{let v=n('n',2n,10000000n),a=n('base',2n,10000000n),r=M.mr(v,a);ptext('Miller–Rabin: '+(r.pass?T('pass'):T('witness')),'big');if(r.d!==undefined){ptext(v+' − 1 = 2^'+r.s+' × '+r.d);table([T('steps'),'a^(2^i·d) mod n'],r.trace.map((v,i)=>[i,v]))}ptext(T('exact')+': '+(M.isPrime(v)?T('prime'):T('composite'))+' · '+factorText(M.factor(v)))});return}
 if(type==='division'){input('a','a',p.a);input('b','d',p.b);setup(()=>{let a=n('a'),b=n('b',1n),[q,r]=M.division(a,b);ptext(a+' = '+b+' × ('+q+') + '+r,'big');ptext(T('quotient')+' = '+q+' · '+T('remainder')+' = '+r);ptext('0 ≤ '+r+' < '+b)});return}
 if(type==='congruence'){input('a','a',p.a);input('b','b',p.b);input('m','m',p.m);setup(()=>{let a=n('a'),b=n('b'),m=n('m',1n),r=M.mod(a,m),s=M.mod(b,m);ptext(a+(r===s?' ≡ ':' ≢ ')+b+' (mod '+m+')','big');ptext(a+' mod '+m+' = '+r+'; '+b+' mod '+m+' = '+s);if(m<=40n){let g=el('div',undefined,'grid');for(let i=0n;i<m;i++)g.append(el('span',String(i),i===r||i===s?'prime':'candidate'));result.append(g)}});return}
 if(type==='fermat'||type==='rho'){input('n',T('number'),p.n,8);setup(()=>{let v=n('n',3n,10000000n),r=type==='fermat'?M.fermat(v):M.rho(v);if(r.factor&&r.factor>1n&&r.factor<v)ptext(v+' = '+r.factor+' × '+v/r.factor,'big');else ptext(T('none'),'big');ptext(T('steps')+': '+r.steps.length);let rows=r.steps.map((a,i)=>[i+1,...a]);table(type==='fermat'?['#','a','a²−n','⌊√(a²−n)⌋']:['#','x','y',T('gcd')],rows);ptext(T('exact')+': '+(M.isPrime(v)?T('prime'):T('composite'))+' · '+factorText(M.factor(v)))});return}
}
function richToggle(parent,label,content){
 const d=add(parent,'details');add(d,'summary',label);add(d,'p',content,'preserve');return d;
}
function renderRichQuestions(parent,l){
 const block=add(parent,'div',undefined,'rich-quiz');
 for(const [i,q] of l.assessment.questions.entries()){
  const card=add(block,'div',undefined,'exercise');
  add(card,'h3',(i+1)+'. '+q.prompt);
  const feedback=elem('p',state.activities[q.id]?richText('correct')+' — '+q.explanation:'','feedback');
  q.options.forEach((o,j)=>button(card,String.fromCharCode(65+j)+'. '+o,()=>{
   if(j===q.correctIndex){rememberActivity(q.id);feedback.textContent=richText('correct')+' — '+q.explanation;feedback.className='feedback good'}
   else{feedback.textContent=richText('retry');feedback.className='feedback bad'}
  },'choice'));
  richToggle(card,richText('hint'),q.hint);card.append(feedback);
 }
}
function renderRichLesson(parent,l){
 const art=add(parent,'div',undefined,'rich-lesson');
 add(art,'p',l.estimatedMinutes+' min','muted');
 for(const sec of l.sections.filter(s=>s.id!=='laboratory')){
  const box=add(art,'section');add(box,'h3',sec.heading);add(box,'p',sec.text,'preserve');
 }
 const read=button(art,(state.activities[l.id+'-READ']?'✓ ':'')+richText('read'),()=>{
  rememberActivity(l.id+'-READ');read.textContent='✓ '+richText('read');
 },'primary');
 const labBox=add(art,'section');add(labBox,'h3',richText('lab'));add(labBox,'p',l.sections.find(s=>s.id==='laboratory').text,'preserve');add(labBox,'small',t('labdisclaimer'));
 const labStatus=add(labBox,'p',state.activities[l.lab.id]?'✓ '+richText('done'):'','good');
 renderRichLab(labBox,l.lab,id=>{rememberActivity(id);labStatus.textContent='✓ '+richText('done')});
 if(l.extendedLab)renderAdvancedLab(labBox,l.extendedLab);
 if(l.enrichments?.length){const extra=add(art,'section');add(extra,'h3',t('enrichment'));for(const e of l.enrichments){const d=richToggle(extra,e.title,e.text);add(d,'p',e.question,'question');richToggle(d,t('reveal'),e.answer)}}
 const quiz=add(art,'section');add(quiz,'h3',richText('quiz'));renderRichQuestions(quiz,l);
 const challenges=add(art,'section');add(challenges,'h3',richText('challenges'));
 for(const c of l.assessment.challenges){
  const box=add(challenges,'div',undefined,'exercise');add(box,'h3',c.title);add(box,'p',c.prompt,'preserve');
  richToggle(box,richText('hint'),c.hint);
  const solution=richToggle(box,richText('solution'),c.solution);
  const b=button(solution,(state.activities[c.id]?'✓ ':'')+richText('checked'),()=>{
   rememberActivity(c.id);b.textContent='✓ '+richText('checked');
  });
 }
 const refs=add(art,'details');add(refs,'summary',richText('refs'));
 for(const ref of l.references){
  const match=ref.match(/https?:\/\/\S+$/);const p=add(refs,'p',match?ref.slice(0,match.index):ref);
  if(match){const a=add(p,'a',match[0]);a.href=match[0];a.target='_self';a.rel='noopener noreferrer'}
 }
}
