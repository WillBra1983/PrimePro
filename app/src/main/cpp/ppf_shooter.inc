// Included by ppf_arcade.cpp so Android and iOS use exactly the same simulation.
#include <vector>

namespace shooter {
constexpr float pi = 3.14159265359f;
struct Entity {
    int type = 0, variant = 0, value = 0;
    float x = 0, y = 0, vx = 0, vy = 0, radius = 0, hp = 0, maximum = 0;
    float age = 0, fire = 0, anchor = 0;
};
float bound(float v, float low, float high) { return std::max(low, std::min(high, v)); }
}

struct PPFShooter {
    int stage = 0, state = 0, score = 0, lives = 3, shield = 100, armor = 100;
    int weapon = 0, level = 1, pulses = 3, kills = 0, correct = 0, wrong = 0;
    int wave = -1, pod = -1, boss = 0, event = 0, eventSerial = 0;
    int notice = 0, noticeValue = 0;
    int report[24]{}; int reportCount = 0;
    uint32_t seed = 1, initialSeed = 1;
    float time = 0, x = 180, y = 520, targetX = 180, targetY = 520;
    float shot = 0, grace = 3, pulse = 0, bossTime = 0, accumulator = 0;
    float noticeTime = 0;
    std::array<shooter::Entity, PPF_SHOOTER_CAPACITY> entities{};
};

namespace shooter {
uint32_t random(PPFShooter& g) { g.seed = g.seed * 1664525u + 1013904223u; return g.seed; }
void event(PPFShooter& g, int code) { g.event = code; ++g.eventSerial; }
Entity* add(PPFShooter& g, int type, float x, float y, float r, float hp, int variant = 0) {
    for (auto& e : g.entities) if (!e.type) {
        e = {}; e.type = type; e.x = x; e.y = y; e.anchor = x;
        e.radius = r; e.hp = e.maximum = hp; e.variant = variant;
        return &e;
    }
    return nullptr;
}
void explosion(PPFShooter& g, float x, float y, float radius) { add(g, 6, x, y, radius, .45f); }
void upgrade(PPFShooter& g, float x, float y, int variant) {
    if (auto* e = add(g, 5, x, y, 14, 1, variant)) e->vy = 55;
}
void destroy(PPFShooter& g, Entity& e) {
    const bool boss = e.type == 7;
    const float x = e.x, y = e.y, radius = e.radius;
    e.type = 0; ++g.kills; g.score += boss ? 1000 : 70;
    explosion(g, x, y, radius * 1.8f); event(g, boss ? 5 : 1);
    if (boss || g.kills % 7 == 0) upgrade(g, x, y, (g.kills / 7) % 3);
}
void damage(PPFShooter& g) {
    if (g.grace > 0) return;
    g.grace = 1.4f; event(g, 3); explosion(g, g.x, g.y, 30);
    if (g.shield > 0) g.shield = std::max(0, g.shield - 34);
    else g.armor = std::max(0, g.armor - 34);
    if (!g.armor) {
        --g.lives; g.level = std::max(1, g.level - 1); g.grace = 3;
        g.armor = 100; g.shield = 67;
        if (!g.lives) { g.state = 4; event(g, 7); }
    }
}
bool near(float x, float y, const Entity& e, float radius) {
    float dx=x-e.x, dy=y-e.y, r=radius+e.radius;
    return dx*dx+dy*dy < r*r;
}
void bullet(PPFShooter& g, float x, float y, float vx, float vy, int variant = 0) {
    if (auto* e=add(g, 3, x, y, variant ? 5 : 4, 1, variant)) { e->vx=vx; e->vy=vy; }
}
void aimed(PPFShooter& g, const Entity& e, float offset) {
    float angle=std::atan2(g.y-e.y,g.x-e.x)+offset;
    float speed=100+g.stage*14+std::min(45.f,g.time/5);
    bullet(g,e.x,e.y+10,std::cos(angle)*speed,std::sin(angle)*speed);
}
void spawnWave(PPFShooter& g, int wave) {
    const int pattern=(wave+g.stage)%4;
    if (pattern==3) {
        for(int i=0;i<2;++i) if(auto* e=add(g,1,70+i*220,-30,20,48+g.stage*8,2)) {
            e->vy=35; e->fire=2.5f;
        }
    } else {
        const int count=pattern==2?3:5;
        for(int i=0;i<count;++i) if(auto* e=add(g,1,45+i*(270.f/(count-1)),-25-i*32,pattern==2?18:13,pattern==2?32:16,pattern)) {
            e->vy=pattern==2?60:75+g.stage*8; e->fire=2.2f+i*.3f;
        }
    }
}
void spawnPods(PPFShooter& g, int index) {
    constexpr int primes[]={2,3,5,7,11,13,17,19,23,29,31,37};
    constexpr int composites[]={4,6,8,9,12,15,21,25,27,33,35,39};
    const bool flip=(random(g)&1)!=0;
    for(int i=0;i<2;++i) if(auto* e=add(g,4,105+i*150,-25,19,1)) {
        e->vy=42; e->value=((i==0)!=flip)?primes[index%12]:composites[index%12];
    }
    event(g,8);
}
void spawnBoss(PPFShooter& g) {
    g.boss=1; event(g,4);
    for(int i=0;i<3;++i) if(auto* e=add(g,7,90+i*90,-80, i==1?32:27,680+g.stage*180,i)) {
        e->fire=2+i*.4f; e->vy=32;
    }
}
void tick(PPFShooter& g, float dt) {
    g.time+=dt; g.grace=std::max(0.f,g.grace-dt); g.pulse=std::max(0.f,g.pulse-dt);
    g.noticeTime=std::max(0.f,g.noticeTime-dt);
    const float dx=g.targetX-g.x,dy=g.targetY-g.y,dist=std::sqrt(dx*dx+dy*dy);
    const float factor=dist>0?std::min(1.f,dt*470/dist):0;
    g.x+=dx*factor;g.y+=dy*factor;
    // First six seconds teach movement before any hostile fire is possible.
    if(g.time>=6 && g.time<150) {
        const int wave=int((g.time-6)/4.8f);
        if(wave>g.wave){g.wave=wave;spawnWave(g,wave);}
    }
    if(g.time>=14 && g.time<145) {
        int pod=int((g.time-14)/18);
        if(pod>g.pod){g.pod=pod;spawnPods(g,pod);}
    }
    if(g.time>=150 && !g.boss) spawnBoss(g);
    if(g.boss) g.bossTime+=dt;
    g.shot-=dt;
    if(g.shot<=0) {
        g.shot=g.weapon==1?.16f:.23f;
        const int count=g.weapon==0?1+g.level:2;
        for(int i=0;i<count;++i) if(auto* e=add(g,2,g.x+(i-(count-1)*.5f)*9,g.y-20,g.weapon==1?4:3,g.weapon==1?9:8,g.weapon)) {
            e->vy=g.weapon==2?-290:-490;
            e->vx=g.weapon==0?(i-(count-1)*.5f)*30:0;
        }
    }
    for(auto& e:g.entities) {
        if(!e.type)continue;
        e.age+=dt;
        if(e.type==6){e.hp-=dt;if(e.hp<=0)e.type=0;continue;}
        if(e.type==1) {
            e.x=e.anchor+std::sin(e.age*(e.variant==1?2.5f:1.4f))*(e.variant==1?32:12);
            e.fire-=dt;
            if(e.y>30 && e.y<420 && e.fire<=0) {
                aimed(g,e,0);if(e.variant==2){aimed(g,e,-.22f);aimed(g,e,.22f);}
                e.fire=2.8f-g.stage*.2f;
            }
        } else if(e.type==7) {
            e.x=e.anchor+std::sin(g.bossTime*.65f)*32;
            e.vy=e.y<95?32:0;e.fire-=dt;
            if(e.y>70 && e.fire<=0) {
                const int count=e.variant==1?7:3;
                if(g.stage==1) { for(int i=-1;i<=1;++i)aimed(g,e,i*.2f); }
                else for(int i=0;i<count;++i){
                    float a=g.stage==2 ? pi/2+(i-(count-1)*.5f)*.32f+std::sin(g.bossTime*.8f)*.65f
                        : pi/2+(i-(count-1)*.5f)*.22f+std::sin(g.bossTime)*.1f;
                    bullet(g,e.x,e.y+25,std::cos(a)*120,std::sin(a)*120,1);
                }
                e.fire=std::max(.7f,1.9f-g.stage*.15f-g.bossTime*.003f);
            }
        } else if(e.type==2 && e.variant==2) {
            Entity* target=nullptr;float best=1e9;
            for(auto& enemy:g.entities)if((enemy.type==1||enemy.type==7)&&enemy.y<e.y){float d=std::abs(enemy.x-e.x)+std::abs(enemy.y-e.y);if(d<best){best=d;target=&enemy;}}
            if(target)e.vx=bound((target->x-e.x)*3,-150,150);
        }
        e.x+=e.vx*dt;e.y+=e.vy*dt;
        if(e.y>690 || e.y< -180 || e.x< -60 || e.x>420){e.type=0;continue;}
        if(e.type==2) {
            for(auto& enemy:g.entities)if((enemy.type==1||enemy.type==7)&&near(e.x,e.y,enemy,e.radius)) {
                enemy.hp-=e.hp*(1+.22f*(g.level-1));e.type=0;
                if(enemy.hp<=0)destroy(g,enemy);break;
            }
        } else if(e.type==3 && near(g.x,g.y,e,6)) {e.type=0;damage(g);}
        else if((e.type==1||e.type==7)&&near(g.x,g.y,e,9)) {damage(g);if(e.type==1)destroy(g,e);}
        else if((e.type==4||e.type==5)&&near(g.x,g.y,e,15)) {
            if(e.type==4) {
                const bool prime=ppf_is_prime_u64(e.value);
                if(g.reportCount<24)g.report[g.reportCount++]=prime?e.value:-e.value;
                if(prime){++g.correct;g.score+=e.value*20;g.shield=std::min(100,g.shield+18);event(g,2);}
                else{++g.wrong;event(g,9);} // No life or score penalty: optional learning.
                g.notice=prime?1:2;g.noticeValue=e.value;g.noticeTime=2.5f;
            } else {
                if(e.variant==0)g.level=std::min(4,g.level+1);
                if(e.variant==1)g.shield=100;
                if(e.variant==2)g.armor=std::min(100,g.armor+40);
                event(g,2);
                g.notice=3+e.variant;g.noticeTime=2.5f;
            }
            e.type=0;
        }
    }
    if(g.boss && g.state==1) {
        bool alive=false;for(const auto& e:g.entities)if(e.type==7)alive=true;
        if(!alive){g.state=3;g.score+=g.lives*500+g.correct*100;event(g,6);}
    }
}
}

PPFShooter* ppf_shooter_create(int stage,uint32_t seed) {
    auto* g=new PPFShooter;g->stage=std::max(0,std::min(PPF_SHOOTER_STAGES-1,stage));g->seed=g->initialSeed=seed?seed:1;return g;
}
void ppf_shooter_destroy(PPFShooter* g){delete g;}
void ppf_shooter_move(PPFShooter* g,float x,float y){if(!g||g->state!=1)return;g->targetX=shooter::bound(x,22,338);g->targetY=shooter::bound(y,160,590);}
void ppf_shooter_step(PPFShooter* g,double seconds){
    if(!g||g->state!=1||!(seconds>0))return;
    g->accumulator+=float(std::min(.1,seconds));
    while(g->accumulator>=1.f/60 && g->state==1){shooter::tick(*g,1.f/60);g->accumulator-=1.f/60;}
}
void ppf_shooter_action(PPFShooter* g,int action){
    if(!g)return;
    if(action==0&&(g->state==0||g->state==2)){g->state=1;g->accumulator=0;}
    else if(action==1&&g->state==1)g->state=2;
    else if(action==2&&g->state==1&&g->pulses>0){
        --g->pulses;g->pulse=.65f;g->grace=2;shooter::event(*g,5);
        for(auto& e:g->entities){if(e.type==3)e.type=0;else if(e.type==1||e.type==7){e.hp-=80;if(e.hp<=0)shooter::destroy(*g,e);}}
    }else if(action>=3&&action<=5)g->weapon=action-3;
    else if(action==6||(action==7&&g->state==3&&g->stage<PPF_SHOOTER_STAGES-1)){
        const int stage=g->stage+(action==7);const uint32_t seed=g->initialSeed;
        *g=PPFShooter{};g->stage=stage;g->seed=g->initialSeed=seed;
    }
}
void ppf_shooter_snapshot(const PPFShooter* g,float* out,int count){
    if(!g||!out||count<PPF_SHOOTER_SNAPSHOT)return;
    std::fill(out,out+count,0.f);
    float bossHp=0,bossMax=0;int n=0;
    for(const auto& e:g->entities)if(e.type){
        auto* p=out+PPF_SHOOTER_HEADER+n++*8;
        p[0]=float(e.type);p[1]=e.x;p[2]=e.y;p[3]=e.radius;p[4]=e.hp;p[5]=e.maximum;p[6]=float(e.variant);p[7]=float(e.value);
        if(e.type==7){bossHp+=e.hp;bossMax+=e.maximum;}
    }
    float header[]={float(g->state),float(g->stage),g->time,g->x,g->y,float(g->score),float(g->lives),float(g->shield),float(g->armor),float(g->weapon),float(g->level),float(g->pulses),float(g->kills),float(g->correct),float(g->wrong),float(g->boss),bossHp,bossMax,g->grace,g->pulse,float(n),float(g->event),float(g->eventSerial),float(g->reportCount)};
    std::copy(std::begin(header),std::end(header),out);
    out[24]=float(g->notice);out[25]=g->noticeTime;out[26]=float(g->noticeValue);
    if(g->boss)out[17]=float(3*(680+g->stage*180));
    for(int i=0;i<g->reportCount;++i)out[32+i]=float(g->report[i]);
}
