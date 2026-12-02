using System;
using PrimePro.Manhattan;

public static class ManhattanButtonSmoke
{
    static int checks;
    static void Check(bool valid,string message) {if(!valid)throw new Exception(message);checks++;}
    public static void Main()
    {
        var pedal=new HeldButton();
        Check(!pedal.Sample(),"Idle pedal");
        pedal.Observe(true);pedal.Observe(false);
        Check(pedal.Sample(),"A click released between physics ticks must still reach physics");
        Check(!pedal.Sample(),"Released click must not stick");
        pedal.Observe(true);
        Check(pedal.Sample()&&pedal.Sample(),"Held pedal must survive multiple physics ticks");
        pedal.Observe(false);Check(!pedal.Sample(),"Release stops held pedal");
        pedal.Observe(true);pedal.Clear();Check(!pedal.Sample(),"Pause/focus loss cancels pending press");
        var gas=new HeldButton();var steer=new HeldButton();gas.Observe(true);steer.Observe(true);
        Check(gas.Sample()&&steer.Sample(),"Two held controls must remain independent");
        steer.Observe(false);Check(!steer.Sample()&&gas.Sample(),"Releasing steering must preserve accelerator");
        gas.Clear();Check(!gas.Sample(),"Reset cancels held accelerator");
        pedal.Observe(true);pedal.Observe(false);pedal.Sample();pedal.Observe(true);pedal.Observe(false);
        Check(pedal.Sample(),"A second click must work after releasing the first");
        Console.WriteLine("PASS: "+checks+" held-control regression checks. GUI event routing and device touch still require Play Mode validation.");
    }
}
