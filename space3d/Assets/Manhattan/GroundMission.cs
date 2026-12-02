using System;
using System.Collections.Generic;

namespace PrimePro.Manhattan
{
    public enum GroundPhase {Briefing,FreeDrive,WaveOne,WaveTwo,Commander,Extraction,Boarding,Ascent,SpaceReady,Defeat}
    public sealed class GroundMission
    {
        public GroundPhase Phase {get;private set;}=GroundPhase.Briefing;
        public float Hull {get;private set;}=100;
        public float Shield {get;private set;}=60;
        public float Energy {get;private set;}=100;
        public float Time {get;private set;}
        public float PhaseTime {get;private set;}
        public float PulseCooldown {get;private set;}
        public int Remaining {get;private set;}
        public int Kills {get;private set;}
        public int Score {get;private set;}
        public bool Fighting => Phase==GroundPhase.WaveOne||Phase==GroundPhase.WaveTwo||Phase==GroundPhase.Commander;
        public bool LocksDriving => Phase==GroundPhase.Briefing||Phase==GroundPhase.Boarding||Phase==GroundPhase.Ascent||Phase==GroundPhase.SpaceReady||Phase==GroundPhase.Defeat;
        float shotCooldown,damageGrace,sinceDamage,boardingHold;
        readonly HashSet<int> defeated=new HashSet<int>();
        void Enter(GroundPhase phase,int count=0) {Phase=phase;PhaseTime=0;Remaining=count;}
        public void Start()
        {
            Hull=100;Shield=60;Energy=100;Time=PulseCooldown=shotCooldown=damageGrace=sinceDamage=boardingHold=0;Kills=Score=0;defeated.Clear();Enter(GroundPhase.WaveOne,3);
        }
        public void FreeDrive() {Enter(GroundPhase.FreeDrive);}
        public void ResumeExtraction(int score)
        {Start();Score=Math.Max(0,score);Kills=10;Enter(GroundPhase.Extraction);}
        public void Tick(float dt,bool paused,bool inZone=false,bool stopped=false)
        {
            if(paused||dt<=0||float.IsNaN(dt)||float.IsInfinity(dt))return;
            if(!Fighting&&Phase!=GroundPhase.Extraction&&Phase!=GroundPhase.Boarding&&Phase!=GroundPhase.Ascent)return;
            Time+=dt;PhaseTime+=dt;shotCooldown=Math.Max(0,shotCooldown-dt);PulseCooldown=Math.Max(0,PulseCooldown-dt);damageGrace=Math.Max(0,damageGrace-dt);sinceDamage+=dt;
            Energy=Math.Min(100,Energy+18*dt);
            if(Fighting&&sinceDamage>5)Shield=Math.Min(60,Shield+4*dt);
            if(Phase==GroundPhase.Extraction)
            {
                boardingHold=inZone&&stopped&&PhaseTime>=12?boardingHold+dt:0;
                if(boardingHold>=2)Enter(GroundPhase.Boarding);
            }
            else if(Phase==GroundPhase.Boarding&&PhaseTime>=3)Enter(GroundPhase.Ascent);
            else if(Phase==GroundPhase.Ascent&&PhaseTime>=9)Enter(GroundPhase.SpaceReady);
        }
        public bool Fire(bool pulse)
        {
            if(!Fighting)return false;
            if(pulse)
            {if(PulseCooldown>0||Energy<36)return false;Energy-=36;PulseCooldown=6;return true;}
            if(shotCooldown>0||Energy<5)return false;
            Energy-=5;shotCooldown=.18f;return true;
        }
        public void Damage(float amount)
        {
            if(!Fighting||amount<=0||damageGrace>0)return;
            float absorbed=Math.Min(Shield,amount);Shield-=absorbed;Hull=Math.Max(0,Hull-(amount-absorbed));damageGrace=.35f;sinceDamage=0;
            if(Hull<=0)Enter(GroundPhase.Defeat);
        }
        public void Repair() {if(Fighting){Hull=Math.Min(100,Hull+25);Shield=Math.Min(60,Shield+20);}}
        public bool DefeatEnemy(int id,bool commander)
        {
            if(!Fighting||!defeated.Add(id))return false;
            Kills++;Score+=commander?1500:200;Remaining=Math.Max(0,Remaining-1);
            if(Remaining==0)
            {
                if(Phase==GroundPhase.WaveOne)Enter(GroundPhase.WaveTwo,4);
                else if(Phase==GroundPhase.WaveTwo)Enter(GroundPhase.Commander,3);
                else Enter(GroundPhase.Extraction);
            }
            return true;
        }
        public bool SkipRescue()
        {
            if(Phase!=GroundPhase.Boarding&&Phase!=GroundPhase.Ascent)return false;
            Enter(GroundPhase.SpaceReady);return true;
        }
    }
    public static class CityRoads
    {
        public const int Radius=3, Width=Radius*2+1, Count=Width*Width;
        public const float RoadEnd=280, Boundary=290;
        public static int Node(float x,float z)
        {
            int ix=Math.Max(-Radius,Math.Min(Radius,(int)Math.Round(x/80f))),iz=Math.Max(-Radius,Math.Min(Radius,(int)Math.Round(z/80f)));
            return (iz+Radius)*Width+ix+Radius;
        }
        public static TrialPoint Position(int node) => new TrialPoint((node%Width-Radius)*80,(node/Width-Radius)*80);
        public static int[] Path(int start,int end)
        {
            if(start<0||start>=Count||end<0||end>=Count)throw new ArgumentOutOfRangeException();
            var parent=new int[Count];for(int i=0;i<Count;i++)parent[i]=-1;
            var queue=new Queue<int>();queue.Enqueue(start);parent[start]=start;
            while(queue.Count>0)
            {
                int node=queue.Dequeue();if(node==end)break;
                int[] candidates={node%Width>0?node-1:-1,node%Width<Width-1?node+1:-1,node>=Width?node-Width:-1,node<Count-Width?node+Width:-1};
                foreach(int next in candidates)if(next>=0&&parent[next]<0){parent[next]=node;queue.Enqueue(next);}
            }
            var path=new List<int>();for(int n=end;;n=parent[n]){path.Add(n);if(n==start)break;}path.Reverse();return path.ToArray();
        }
    }
}
