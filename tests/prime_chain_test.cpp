#include "../app/src/main/cpp/ppf_c_api.h"
#include <array>
#include <cassert>
#include <cstdio>
#include <vector>
using State=std::array<int64_t,64>;
static State read(PPFChain* g){State s{};ppf_chain_snapshot(g,s.data(),int(s.size()));return s;}
static std::vector<int64_t> values(const State& s){std::vector<int64_t> result;for(int i=0;i<20;++i)if(s[1]&(1<<i))result.push_back(s[16+i]);return result;}
static State custom(PPFChain* g,std::initializer_list<std::pair<int,int64_t>> cells){auto s=read(g);s[1]=0;for(int i=16;i<36;++i)s[i]=0;for(auto c:cells){s[1]|=1<<c.first;s[16+c.first]=c.second;}assert(ppf_chain_restore(g,s.data(),64));return read(g);}
int main(){
    auto* g=ppf_chain_create(81);const auto initial=read(g);
    int32_t path[]={17,16,12,13,14,15};
    assert(ppf_chain_drag(g,path,6)==1);auto s=read(g);assert(s[9]==24&&s[2]==0&&s[3]==0);
    auto all=values(s);bool found=false;for(auto v:all)if(v==24)found=true;assert(found);
    assert(ppf_chain_action(g,0));auto undone=read(g);assert(undone[1]==initial[1]&&undone[6]==initial[6]);
    for(int i=16;i<43;++i)assert(undone[i]==initial[i]);
    int32_t distant[]={12,17};auto before=read(g);assert(ppf_chain_drag(g,distant,2)==-1&&read(g)==before);
    int32_t revisit[]={12,13,12};assert(ppf_chain_drag(g,revisit,3)==-1&&read(g)==before);
    int32_t unequal[]={17,18};assert(ppf_chain_drag(g,unequal,2)==-1&&read(g)==before);
    custom(g,{{16,24},{19,7}});assert(ppf_chain_pair(g,16,19)==2);s=read(g);assert(s[9]==31&&s[2]==31&&s[3]==1);
    custom(g,{{16,6},{19,-1}});assert(ppf_chain_pair(g,16,19)==2);assert(read(g)[9]==5);
    custom(g,{{16,24},{19,9}});before=read(g);assert(ppf_chain_pair(g,16,19)==3);s=read(g);assert(s[9]==33&&s[2]==before[2]);for(auto v:values(s))assert(v!=24);
    custom(g,{{16,1},{19,-1}});before=read(g);assert(ppf_chain_pair(g,16,19)==3);s=read(g);assert(s[9]==0&&s[2]==before[2]);
    custom(g,{{16,0},{17,0}});int32_t zeroPath[]={16,17};assert(ppf_chain_drag(g,zeroPath,2)==1);s=read(g);bool zero=false;for(int i=0;i<20;++i)if((s[1]&(1<<i))&&s[16+i]==0)zero=true;assert(zero);
    custom(g,{{16,-4},{17,-4}});int32_t negative[]={16,17};assert(ppf_chain_drag(g,negative,2)==1&&read(g)[9]==-8);
    custom(g,{{16,INT64_C(1000000000000)},{17,INT64_C(1000000000000)}});before=read(g);assert(ppf_chain_drag(g,negative,2)==-2&&read(g)==before);assert(ppf_chain_pair(g,16,17)==-2);
    s=before;s[16]=INT64_MAX;assert(!ppf_chain_restore(g,s.data(),64));
    assert(ppf_chain_action(g,2));s=read(g);assert(s[2]==0&&s[3]==0);
    ppf_chain_destroy(g);puts("Adjacent chain and prime-pair tests passed");
}
