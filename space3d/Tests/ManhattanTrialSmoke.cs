using System;
using PrimePro.Manhattan;

public static class ManhattanTrialSmoke
{
    static int checks;
    static void Check(bool ok,string message) {if(!ok)throw new Exception(message);checks++;}
    public static void Main()
    {
        var route=new[]{new TrialPoint(0,0),new TrialPoint(10,0),new TrialPoint(10,10)};
        var trial=new CityTrial(route,1);
        Check(!trial.Active&&!trial.Finished,"Initial free drive");
        trial.Start(-5,0);Check(trial.Active&&trial.Next==0,"Start");
        Check(!trial.Advance(-2,0,1,false)&&trial.Next==0,"Do not collect a distant checkpoint");
        Check(trial.Advance(2,0,.2f,false)&&trial.Next==1,"Collect checkpoint crossed between frames");
        Check(!trial.Advance(2,10,1,false)&&trial.Next==1,"Checkpoints must be collected in order");
        Check(trial.Advance(10,0,.1f,false)&&trial.Next==2,"Second checkpoint");
        trial.AddCollisionPenalty();Check(trial.Penalty==3,"Impact penalty");
        float elapsed=trial.Elapsed;
        Check(!trial.Advance(10,10,5,true)&&trial.Next==2&&trial.Elapsed==elapsed,"Pause freezes clock and progression");
        Check(trial.Advance(10,10,1,false)&&trial.Finished&&!trial.Active,"Finish");
        Check(Math.Abs(trial.Total-trial.Elapsed-3)<.001f,"Total includes penalty");
        trial.AddCollisionPenalty();Check(trial.Penalty==3,"No penalty after finishing");
        trial.Cancel();Check(!trial.Active&&!trial.Finished,"Cancel");
        trial.Start(-5,0);Check(trial.Next==0&&trial.Elapsed==0&&trial.Penalty==0,"Restart clears the previous result");
        Check(!trial.Advance(100,0,1,false)&&trial.Next==0,"Teleport does not sweep through checkpoints");
        trial.Cancel();Check(!trial.Advance(0,0,1,false),"Cancelled trial cannot progress");
        route[0]=new TrialPoint(200,200);trial.Start(-2,0);
        Check(trial.Target.X==0&&trial.Target.Z==0,"Route is copied rather than modified externally");
        bool invalid=false;try {new CityTrial(new[]{new TrialPoint(0,0)});}catch(ArgumentException){invalid=true;}
        Check(invalid,"Reject incomplete course");
        Console.WriteLine("PASS: "+checks+" trial progression checks. Unity rendering and route driving require Play Mode validation.");
    }
}
