using System;
using PrimePro.Space3D;

static class EarthSmoke
{
    static void Check(bool condition,string message) { if(!condition) throw new Exception("Earth: "+message); }
    public static void Run()
    {
        Check(EarthRoad.RearContact(0,-20,20),"rear-end crossing detected");
        Check(EarthRoad.FrontContact(0,20,-20),"swept bumper detects a high-speed crossing");
        Check(!EarthRoad.FrontContact(3,20,-20),"adjacent lane remains clear");
        Check(!EarthRoad.SweepsSide(0,0,0,1.98f),"front impact does not teleport driver sideways");
        Check(EarthRoad.SweepsSide(-5,5,0,1.98f),"side crossing blocked");
        Check(!EarthRoad.SweepsSide(-5,-3,0,1.98f),"separated side motion allowed");
        var blocked=new EarthRun(EarthCampaign.For(0));blocked.Advance(1,1,8);
        Check(blocked.Speed>0&&blocked.Speed<=8&&blocked.Distance==blocked.Speed,"traffic limits speed and route advance together");
        var stopped=new EarthRun(EarthCampaign.For(0));stopped.Advance(10,0);
        Check(stopped.Speed<.001f,"car accelerator at zero allows a full stop");
        float speed=EarthDriving.Step(0,1,0,0,50,1);
        Check(speed>0,"held accelerator launches from rest");
        Check(EarthDriving.Step(30,0,1,0,50,1)<EarthDriving.Step(30,0,0,0,50,1),"brake stronger than engine coast");
        Check(EarthDriving.Step(30,1,1,0,50,1)<30,"brake overrides power");
        Check(EarthDriving.Gear(0)==1&&EarthDriving.Gear(55)==5,"automatic gear progression");
        var chase=new RoadPursuit(0);chase.Advance(20,0);Check(!chase.Clear,"no false escape before waves");
        chase.Deployed=chase.Waves;chase.Advance(6.1f,0);Check(chase.Clear,"quiet interval clears pursuit");
        chase.Advance(.1f,1);Check(!chase.Clear,"returning threat cancels escape");
        Check(EarthAccess.RightEdge(200)==8&&EarthAccess.RightEdge(100)==32,"private access opens progressively");
        var bonus=new RoadBonuses();
        Check(!bonus.Pass(2.5f,10,true)&&!bonus.Pass(5,10,false),"collisions and distant traffic earn no bonus");
        bonus.Pass(2.5f,10,false);bonus.Pass(2.5f,10,false);
        Check(bonus.Pass(2.5f,10,false)&&bonus.Guards==1&&bonus.Shield==4,"three clean overtakes grant temporary defense");
        bonus.Advance(5);Check(bonus.Shield==0,"defense expires");
        var detour=new EarthRun(EarthCampaign.For(0));detour.Damage(12);detour.Score=127;detour.Kills=3;
        detour.Distance=detour.Operation.Distance+80;detour.TryDock(24,true,true,2);
        Check(!detour.Ended,"missed entrance remains playable even when stopped");
        detour.Advance(3,1);Check(!detour.Ended&&detour.Hull==88&&detour.Score==127&&detour.Kills==3,"return preserves mission state");
        Check(EarthAccess.RightEdge(-180)==8,"parking lateral range closes smoothly before the return curve");
        detour.Distance=detour.Operation.Distance+EarthReturn.Past+EarthReturn.Arc+EarthReturn.Past;
        detour.Speed=0;detour.TryDock(24,true,true,2);
        Check(!detour.Ended&&!detour.Road.Approach,"parallel return street cannot be mistaken for the reception bay");
        float start=detour.Operation.Distance+EarthReturn.Past;
        foreach(float boundary in new[]{start,start+EarthReturn.Arc,start+EarthReturn.Arc+600,start+2*EarthReturn.Arc+600,start+EarthReturn.Length})
        {
            var before=EarthReturn.Sample(boundary-.01f,detour.Operation.Distance);var after=EarthReturn.Sample(boundary+.01f,detour.Operation.Distance);
            Check(Math.Abs(before.X-after.X)<.03&&Math.Abs(before.Z-after.Z)<.03,"return route has no position jump");
        }
        detour.Distance=detour.Operation.Distance+EarthReturn.Length;
        detour.Speed=0;detour.TryDock(24,true,true,2);
        Check(detour.Won&&detour.Hull==88&&detour.Kills==3&&detour.Score==391,"same entrance reachable after a return");
        var second=EarthReturn.Sample(detour.Operation.Distance+2*EarthReturn.Length,detour.Operation.Distance);
        Check(second.Approach&&Math.Abs(second.Z-detour.Operation.Distance)<.01,"repeatable return after a second missed entrance");
        var dock=new EarthRun(EarthCampaign.For(0));dock.Distance=dock.Operation.Distance;dock.Speed=0;
        dock.TryDock(24,true,false,2);Check(!dock.Ended,"pursuers block entry");
        dock.TryDock(0,true,true,2);Check(!dock.Ended,"parking requires marked access lane");
        dock.TryDock(6.5f,true,true,2);Check(!dock.Ended,"street cannot complete arrival");
        dock.TryDock(24,true,true,2);Check(dock.Won,"secure stopped arrival completes road operation");
        for(int chapter=0;chapter<EarthCampaign.Count;chapter++)
        {
            Check(EarthStory.Scene(chapter,false).Length>=2&&EarthStory.Scene(chapter,true).Length>=2,"chapter scenes defined");
            foreach(bool ending in new[]{false,true}) foreach(var beat in EarthStory.Scene(chapter,ending))
                Check(!string.IsNullOrEmpty(beat.Speaker)&&!string.IsNullOrEmpty(beat.Text)&&beat.Text.Length<=280,"readable authored subtitle beat");
        }
        var radio=new EarthRadio(0);string first=radio.Message;radio.Advance(20);
        Check(radio.Message!=first&&radio.History.Count==2,"story advances through exchanges");
        radio.Recovered(21);int count=radio.History.Count;radio.Recovered(22);
        Check(radio.History.Count==count,"recovery exchange plays once");
        var progress=new EarthProgress();
        Check(!progress.Complete(1,100),"locked operation cannot be completed");
        int[] spaceBest=new CampaignProgress().best;
        for(int stage=0;stage<EarthCampaign.Count;stage++)
        {
            var operation=EarthCampaign.For(stage);
            Check(operation.Distance>0&&operation.Cruise>0&&!string.IsNullOrEmpty(operation.Debrief),"complete operation definition");
            var run=new EarthRun(operation);
            for(int data=0;data<operation.DataNeeded;data++) run.Recover();
            for(int kills=0;kills<operation.KillsNeeded;kills++) run.Defeat();
            run.Damage(10);
            for(int tick=0;tick<20000&&!run.Ended;tick++)
            {
                float remaining=operation.Distance-run.Distance;
                bool brake=operation.Vehicle==EarthVehicle.Car&&run.Speed>Math.Sqrt(Math.Max(0,(remaining-7)*20));
                if(operation.Vehicle==EarthVehicle.Car&&remaining<18) brake=true;
                run.Advance(.02f,brake?0:1,float.PositiveInfinity,brake?1:0);
                if(operation.Vehicle==EarthVehicle.Car) run.TryDock(24,brake,true,.02f);
            }
            Check(run.Won&&run.Ended&&(operation.Vehicle==EarthVehicle.Car?Math.Abs(run.Distance-operation.Distance)<=18:run.Distance>=operation.Distance),"successful route "+stage);
            float time=run.Time;int score=run.Score;
            run.Advance(10,1);run.Recover();run.Defeat();run.Damage(200);
            Check(run.Time==time&&run.Score==score&&run.Won,"result cannot change after victory");
            Check(progress.Complete(stage,score),"save victory");
            Check(progress.best[stage]==score,"save score");
            progress.Complete(stage,0);Check(progress.best[stage]==score,"replay cannot lower record");
            var missing=new EarthRun(operation);
            missing.Advance(operation.Distance/operation.Cruise*3,1);
            Check(operation.Vehicle==EarthVehicle.Car?!missing.Ended&&!missing.Won:missing.Ended&&!missing.Won,"distance alone cannot skip objective or fail missed car entrance "+stage);
        }
        Check(progress.completed&&progress.unlocked==5,"orbital transition unlocked");
        var dead=new EarthRun(EarthCampaign.For(0));dead.Damage(200);dead.Advance(100,1);
        Check(dead.Ended&&!dead.Won&&dead.Distance==0,"fatal damage ends route");
        var repair=new EarthRun(EarthCampaign.For(0));repair.Damage(30);repair.Recover();
        Check(repair.Hull==75&&repair.Data==1&&repair.Score==31,"module repairs and prime reward");
        repair.Advance(float.NaN,.7f);Check(repair.Distance==0,"invalid timestep ignored");
        var invalid=new EarthProgress { unlocked=999,selected=-4,best=new[]{-1} };invalid.Validate();
        Check(invalid.unlocked==5&&invalid.selected==0&&invalid.best.Length==6&&invalid.best[0]==0,"profile validation");
        Check(spaceBest.Length==SpaceCampaign.Count&&SpaceCampaign.Count==52,"space campaign preserved");
        Check(EarthCampaign.For(0).Vehicle==EarthVehicle.Car&&EarthCampaign.For(2).Vehicle==EarthVehicle.Aircraft&&
            EarthCampaign.For(4).Vehicle==EarthVehicle.Fighter&&EarthCampaign.For(5).Vehicle==EarthVehicle.Shuttle,"vehicle progression");
        Console.WriteLine("Earth route objectives, damage, progression, replay and vehicle checks passed.");
    }
}
