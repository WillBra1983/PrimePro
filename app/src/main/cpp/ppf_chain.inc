namespace chain {
constexpr int64_t limit = INT64_C(1000000000000);
struct Data {
    int64_t values[20]{}, next[3]{}, score=0, a=0, b=0, sum=0;
    uint32_t mask=0, seed=1;
    int primes=0, turns=0, kind=0;
};
bool occupied(const Data& d,int i){return i>=0&&i<20&&(d.mask&(1u<<i));}
uint32_t random(Data& d){d.seed=d.seed*1664525u+1013904223u;return d.seed;}
int64_t draw(Data& d){
    const int stage=std::min(10,d.primes/5);
    const uint32_t ticket=random(d)%16;
    if(ticket<9)return INT64_C(2) << ((ticket/3+stage/2)%15);
    if(ticket<12)return 3+2*int64_t(random(d)%(4+stage*3));
    return -(1+2*int64_t(random(d)%(1+stage)));
}
int64_t take(Data& d){int64_t v=d.next[0];d.next[0]=d.next[1];d.next[1]=d.next[2];d.next[2]=draw(d);return v;}
void settle(Data& d){
    for(int col=0;col<4;++col){int write=4;for(int row=4;row>=0;--row){int i=row*4+col;if(occupied(d,i)){int64_t v=d.values[i];d.mask&=~(1u<<i);d.values[i]=0;int dest=write--*4+col;d.values[dest]=v;d.mask|=1u<<dest;}}}
}
void refill(Data& d){
    int count=0;for(int i=0;i<20;++i)if(occupied(d,i))++count;
    while(count<20){int heights[4]{};int minimum=5;
        for(int c=0;c<4;++c){for(int r=0;r<5;++r)if(occupied(d,r*4+c))++heights[c];minimum=std::min(minimum,heights[c]);}
        int candidates[4],available=0;for(int c=0;c<4;++c)if(heights[c]==minimum)candidates[available++]=c;
        // LCG low bits correlate with draw's random calls; use high bits and
        // always replenish the shortest columns before stacking another tile.
        int col=candidates[(random(d)>>16)%uint32_t(available)],slot=-1;
        for(int r=4;r>=0;--r)if(!occupied(d,r*4+col)){slot=r*4+col;break;}
        if(slot<0)break;d.values[slot]=take(d);d.mask|=1u<<slot;++count;
    }
}
Data initial(uint32_t seed){Data d;d.seed=seed?seed:1;const int64_t start[]={2,-1,7,2,4,4,4,4,4,4,6,8};
    for(int i=0;i<12;++i){d.values[8+i]=start[i];d.mask|=1u<<(8+i);}
    for(auto& n:d.next)n=draw(d);refill(d);return d;
}
}
struct PPFChain {chain::Data now,previous;bool undo=false;};
PPFChain* ppf_chain_create(uint32_t seed){auto* g=new PPFChain;g->now=chain::initial(seed);return g;}
void ppf_chain_destroy(PPFChain* g){delete g;}
void ppf_chain_snapshot(const PPFChain* g,int64_t* out,int count){
    if(!g||!out||count<64)return;std::fill(out,out+count,INT64_C(0));const auto& d=g->now;
    out[0]=1;out[1]=d.mask;out[2]=d.score;out[3]=d.primes;out[4]=1+d.primes/5;out[5]=d.turns;out[6]=d.seed;
    out[7]=d.a;out[8]=d.b;out[9]=d.sum;out[10]=d.kind;out[11]=g->undo;out[12]=5-d.primes%5;
    std::copy(std::begin(d.values),std::end(d.values),out+16);std::copy(std::begin(d.next),std::end(d.next),out+40);
    out[44]=-1;out[45]=-1;
    for(int a=0;a<20;++a)if(chain::occupied(d,a))for(int b=a+1;b<20;++b)if(chain::occupied(d,b)){
        int64_t sum=d.values[a]+d.values[b];if(sum>=2&&sum<=chain::limit&&ppf_is_prime_u64(uint64_t(sum))){out[44]=a;out[45]=b;return;}}
}
bool ppf_chain_restore(PPFChain* g,const int64_t* in,int count){
    if(!g||!in||count!=64||in[0]!=1||in[1]<0||in[1]>=(1<<20)||in[2]<0||in[3]<0||in[3]>1000000||in[5]<0||in[5]>10000000||in[6]<0||uint64_t(in[6])>UINT32_MAX)return false;
    chain::Data d;d.mask=uint32_t(in[1]);d.score=in[2];d.primes=int(in[3]);d.turns=int(in[5]);d.seed=uint32_t(in[6]);
    int occupied=0;
    for(int i=0;i<20;++i){if(in[16+i]<-chain::limit||in[16+i]>chain::limit)return false;d.values[i]=in[16+i];if(chain::occupied(d,i))++occupied;}
    if(occupied<2)return false;
    for(int i=0;i<3;++i){if(in[40+i]<-chain::limit||in[40+i]>chain::limit)return false;d.next[i]=in[40+i];}
    // Repair saved boards from earlier builds without losing existing values
    // or scores. Holes compact vertically and empty positions receive new tiles.
    chain::settle(d);chain::refill(d);g->now=d;g->undo=false;return true;
}
int ppf_chain_drag(PPFChain* g,const int32_t* path,int count){
    if(!g||!path||count<2||count>20)return -1;auto& d=g->now;uint32_t visited=0;int64_t sum=0;
    for(int n=0;n<count;++n){int i=path[n];if(!chain::occupied(d,i)||(visited&(1u<<i))||d.values[i]!=d.values[path[0]])return -1;
        if(n>0){int prev=path[n-1];if(std::abs(i/4-prev/4)+std::abs(i%4-prev%4)!=1)return -1;}
        visited|=1u<<i;sum+=d.values[i];
    }
    if(sum<-chain::limit||sum>chain::limit)return -2;
    g->previous=d;g->undo=true;d.a=d.values[path[0]];d.b=count;d.sum=sum;d.kind=1;
    d.mask&=~visited;for(int i=0;i<20;++i)if(visited&(1u<<i))d.values[i]=0;
    const int target=path[count-1];d.values[target]=sum;d.mask|=1u<<target;++d.turns;
    chain::settle(d);chain::refill(d);return 1;
}
int ppf_chain_pair(PPFChain* g,int first,int second){
    if(!g||first==second||!chain::occupied(g->now,first)||!chain::occupied(g->now,second))return -1;
    auto& d=g->now;const int64_t a=d.values[first],b=d.values[second],sum=a+b;
    if(sum<-chain::limit||sum>chain::limit)return -2;
    const bool prime=sum>=2&&ppf_is_prime_u64(uint64_t(sum));
    if(prime&&d.score>std::numeric_limits<int64_t>::max()-sum)return -2;
    g->previous=d;g->undo=true;
    d.a=a;d.b=b;d.sum=sum;d.kind=prime?2:3;
    d.mask&=~(1u<<first);d.values[first]=0;
    d.mask&=~(1u<<second);d.values[second]=0;
    if(prime){d.score+=sum;++d.primes;}
    ++d.turns;chain::settle(d);chain::refill(d);return prime?2:3;
}
bool ppf_chain_action(PPFChain* g,int action){
    if(!g)return false;
    if(action==0){if(!g->undo)return false;g->now=g->previous;g->undo=false;return true;}
    if(action==2){g->now=chain::initial(g->now.seed);g->undo=false;return true;}
    if(action!=1)return false;
    g->previous=g->now;g->undo=true;
    int64_t values[20];int count=0;for(int i=0;i<20;++i)if(chain::occupied(g->now,i))values[count++]=g->now.values[i];
    for(int i=count-1;i>0;--i){int j=int(chain::random(g->now)%uint32_t(i+1));std::swap(values[i],values[j]);}
    g->now.mask=0;std::fill(std::begin(g->now.values),std::end(g->now.values),INT64_C(0));
    for(int i=0;i<count;++i){int dest=20-count+i;g->now.values[dest]=values[i];g->now.mask|=1u<<dest;}
    chain::settle(g->now);g->now.kind=0;return true;
}
