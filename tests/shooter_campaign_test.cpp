#include "../app/src/main/cpp/ppf_c_api.h"
#include <array>
#include <cassert>
#include <cmath>
#include <cstdio>

using Snapshot = std::array<float, PPF_SHOOTER_SNAPSHOT>;
static Snapshot read(PPFShooter* g) { Snapshot s{}; ppf_shooter_snapshot(g,s.data(),int(s.size())); return s; }

static void contracts() {
    auto* g=ppf_shooter_create(-1,42);auto s=read(g);
    assert(s[0]==0 && s[1]==0 && s[6]==3 && s[11]==3);
    ppf_shooter_step(g,50);assert(read(g)[2]==0); // Intro is genuinely paused.
    ppf_shooter_action(g,7);assert(read(g)[1]==0); // Cannot skip without winning.
    ppf_shooter_action(g,0);
    ppf_shooter_move(g,999,-100);
    for(int i=0;i<300;++i)ppf_shooter_step(g,1./60);
    s=read(g);assert(s[0]==1 && s[2]>4.9 && s[3]<=338 && s[4]>=160);
    for(int i=0;i<int(s[20]);++i)assert(int(s[64+i*8])!=1); // Gentle opening.
    ppf_shooter_action(g,1);const auto paused=read(g);
    ppf_shooter_step(g,10);ppf_shooter_action(g,2);assert(read(g)==paused);
    ppf_shooter_action(g,0);
    for(int i=0;i<4;++i)ppf_shooter_action(g,2);
    assert(read(g)[11]==0); // Inventory never becomes negative.
    ppf_shooter_action(g,5);assert(read(g)[9]==2);
    ppf_shooter_action(g,6);s=read(g);assert(s[0]==0&&s[2]==0&&s[11]==3&&s[9]==0);
    ppf_shooter_destroy(g);
    g=ppf_shooter_create(99,0);assert(read(g)[1]==2);ppf_shooter_destroy(g);
}

static void timing() {
    auto* a=ppf_shooter_create(0,9);auto* b=ppf_shooter_create(0,9);
    ppf_shooter_action(a,0);ppf_shooter_action(b,0);
    for(int i=0;i<600;++i)ppf_shooter_step(a,1./60);
    for(int i=0;i<300;++i)ppf_shooter_step(b,1./30);
    assert(read(a)==read(b)); // Same simulation at both refresh rates.
    ppf_shooter_destroy(a);ppf_shooter_destroy(b);
}

static void prime_rescue() {
    // Same deterministic pair, test both lanes. Every capsule is optional;
    // a wrong choice is recorded without ending or blocking the mission.
    bool correct=false,wrong=false;
    for(float lane:{105.f,255.f}) {
        auto* g=ppf_shooter_create(0,53197);ppf_shooter_action(g,0);
        ppf_shooter_move(g,lane,160);
        for(int i=0;i<60*21;++i)ppf_shooter_step(g,1./60);
        const auto s=read(g);
        assert(s[0]==1 && s[23]>=1 && s[2]>20);
        if(s[13]>0){correct=true;assert(s[32]>0 && ppf_is_prime_u64(int(s[32])));}
        if(s[14]>0){wrong=true;assert(s[32]<0 && !ppf_is_prime_u64(int(-s[32])));}
        ppf_shooter_destroy(g);
    }
    assert(correct&&wrong);
}

// Play through the real simulation, without debug immunity or forced victory.
static void campaign(int stage) {
    auto* g=ppf_shooter_create(stage,53197);ppf_shooter_action(g,0);
    bool sawPod=false,sawBoss=false;int frames=0;
    for(;frames<60*300;++frames) {
        auto s=read(g);if(s[0]!=1)break;
        float targetX=180,targetY=520,best=-1e20f;
        // Prefer firing lanes but score candidate destinations by predicted danger.
        for(int ix=0;ix<13;++ix)for(int iy=0;iy<7;++iy) {
            float x=30+ix*25.f,y=330+iy*36.f;
            float value=-std::abs(x-s[3])*.10f-std::abs(y-s[4])*.08f;
            for(int i=0;i<int(s[20]);++i) {
                const auto* e=s.data()+64+i*8;int kind=int(e[0]);
                if(kind==3) {
                    float d=std::hypot(x-e[1],y-e[2]);
                    value-=2000.f/(1+d*d/25.f);
                } else if(kind==1||kind==7) {
                    float d=std::hypot(x-e[1],y-e[2]);value-=800/(1+d*d/100);
                    if(e[2]<y)value+=35.f/(1+std::abs(x-e[1])*.1f);
                } else if(kind==4) {sawPod=true;}
            }
            if(value>best){best=value;targetX=x;targetY=y;}
        }
        ppf_shooter_move(g,targetX,targetY);
        if(s[15]>0){sawBoss=true;if(s[11]>0&&s[16]<s[17]*.8f)ppf_shooter_action(g,2);}
        ppf_shooter_step(g,1./60);
    }
    auto end=read(g);
    std::printf("Mission %d: state %.0f, %.1fs, lives %.0f, kills %.0f, boss %d\n",stage+1,end[0],end[2],end[6],end[12],int(sawBoss));
    assert(sawPod && sawBoss && end[2]>=150 && end[0]==3);
    if(stage<2){ppf_shooter_action(g,7);auto next=read(g);assert(next[1]==stage+1&&next[0]==0&&next[6]==3);}
    ppf_shooter_destroy(g);
}
int main(){contracts();timing();prime_rescue();for(int stage=0;stage<3;++stage)campaign(stage);puts("Shooter campaign tests passed");}
