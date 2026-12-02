using System;
using PrimePro.Manhattan;

public static class ManhattanCampaignSmoke
{
    static int checks;
    static void Check(bool ok,string message) {if(!ok)throw new Exception(message);checks++;}
    public static void Main()
    {
        var run=new GroundMission();Check(run.Phase==GroundPhase.Briefing&&run.LocksDriving,"Briefing locks driving");
        Check(!run.Fire(false)&&!run.SkipRescue(),"No fighting/skipping from briefing");
        run.FreeDrive();Check(!run.LocksDriving&&!run.Fighting,"Free drive");
        run.Start();Check(run.Fighting&&run.Remaining==3&&run.Hull==100&&run.Shield==60,"Start battle");
        Check(run.Fire(true)&&run.Energy==64,"Pulse cost");Check(!run.Fire(true),"Pulse cooldown");
        run.Tick(6,false);Check(run.PulseCooldown==0&&run.Energy==100,"Energy and cooldown recovery");
        Check(run.Fire(false)&&!run.Fire(false),"Cannon cooldown");
        float time=run.Time;run.Tick(20,true);Check(run.Time==time,"Pause freezes battle");
        Check(run.DefeatEnemy(1,false),"Kill credited");Check(!run.DefeatEnemy(1,false)&&run.Remaining==2,"No duplicate kills");
        run.DefeatEnemy(2,false);run.DefeatEnemy(3,false);Check(run.Phase==GroundPhase.WaveTwo&&run.Remaining==4,"Second wave");
        for(int i=4;i<=7;i++)run.DefeatEnemy(i,false);
        Check(run.Phase==GroundPhase.Commander&&run.Remaining==3,"Commander and two escorts");
        run.DefeatEnemy(8,false);run.DefeatEnemy(9,false);Check(run.Fighting,"Cannot extract while a target remains");
        run.DefeatEnemy(10,true);Check(run.Phase==GroundPhase.Extraction&&run.Kills==10&&run.Score==3300,"Battle victory");
        float hp=run.Hull;run.Damage(999);Check(run.Hull==hp&&!run.Fire(false),"Extraction is safe");
        run.Tick(12.1f,false,false,true);Check(run.Phase==GroundPhase.Extraction,"Must reach extraction");
        run.Tick(2,false,true,false);Check(run.Phase==GroundPhase.Extraction,"Must stop");
        run.Tick(1,false,true,true);Check(run.Phase==GroundPhase.Extraction,"Boarding requires sustained stop");
        run.Tick(1,false,true,true);Check(run.Phase==GroundPhase.Boarding&&run.LocksDriving,"Boarding");
        run.Tick(3,false);Check(run.Phase==GroundPhase.Ascent,"Ascent");run.Tick(9,false);Check(run.Phase==GroundPhase.SpaceReady,"Ready for M1");
        run.Start();run.Damage(100);Check(run.Hull==60&&run.Shield==0,"Shield absorbs damage before hull");
        run.Damage(100);Check(run.Hull==60,"Damage grace");run.Tick(6,false);Check(run.Shield>0,"Shield regeneration");
        run.Repair();Check(run.Hull==85&&run.Shield<=60,"Repair limits");run.Tick(1,false);run.Damage(999);Check(run.Phase==GroundPhase.Defeat,"Defeat");
        run.Start();Check(run.Hull==100&&run.Kills==0&&run.Score==0&&run.DefeatEnemy(1,false),"Retry resets combat state");
        run.ResumeExtraction(3300);Check(run.Phase==GroundPhase.Extraction&&run.Score==3300,"Resume saved extraction");
        Check(!run.SkipRescue(),"Cannot skip travel to extraction");run.Tick(12.1f,false,true,true);Check(run.SkipRescue()&&run.Phase==GroundPhase.SpaceReady,"Skip allowed after boarding");
        for(int a=0;a<CityRoads.Count;a++)for(int b=0;b<CityRoads.Count;b++)
        {
            var point=CityRoads.Position(a);Check(CityRoads.Node(point.X,point.Z)==a,"Node round trip across expanded district");
            int[] path=CityRoads.Path(a,b);Check(path[0]==a&&path[path.Length-1]==b,"Path endpoints");
            Check(path.Length==Math.Abs(a%CityRoads.Width-b%CityRoads.Width)+Math.Abs(a/CityRoads.Width-b/CityRoads.Width)+1,"Shortest road path");
            for(int i=1;i<path.Length;i++)
            {
                var p=CityRoads.Position(path[i-1]);var q=CityRoads.Position(path[i]);
                Check(Math.Abs(p.X-q.X)+Math.Abs(p.Z-q.Z)==80,"Path stays on connected streets");
            }
        }
        Console.WriteLine("PASS: "+checks+" mission, rescue, road navigation checks. Runtime projectile hits and scene transition need Unity verification.");
    }
}
