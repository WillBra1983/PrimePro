using System;
using PrimePro.Manhattan;

public static class ManhattanDriveTrainSmoke
{
    static int count;
    static void Check(bool ok,string message) {if(!ok)throw new Exception(message);count++;}
    public static void Main()
    {
        Check(DriveTrain.CanSelect(DriveSelector.Drive,DriveSelector.Reverse,0),"Reverse must engage at rest");
        Check(!DriveTrain.CanSelect(DriveSelector.Drive,DriveSelector.Reverse,8),"Reverse must not engage while moving forward");
        Check(!DriveTrain.CanSelect(DriveSelector.Reverse,DriveSelector.Drive,-3),"Drive must not engage while reversing");
        Check(!DriveTrain.CanSelect(DriveSelector.Drive,DriveSelector.Park,10),"Park must not engage at speed");
        Check(DriveTrain.CanSelect(DriveSelector.Drive,DriveSelector.Neutral,10),"Neutral must remain available");
        Check(DriveTrain.Torque(DriveSelector.Drive,true,1,0,0,false)>0,"Drive torque");
        Check(DriveTrain.Torque(DriveSelector.Reverse,true,1,0,0,false)<0,"Reverse torque");
        Check(DriveTrain.Torque(DriveSelector.Reverse,true,1,-5.6f,0,false)==0,"Reverse limiter");
        Check(DriveTrain.Torque(DriveSelector.Drive,true,1,31,0,false)==0,"Forward limiter");
        Check(DriveTrain.Torque(DriveSelector.Reverse,true,1,2,0,false)==0,"No reverse torque against forward motion");
        foreach(DriveSelector selector in Enum.GetValues(typeof(DriveSelector)))
        {
            Check(DriveTrain.Torque(selector,false,1,0,0,false)==0,"Engine off");
            Check(DriveTrain.Torque(selector,true,1,0,1,false)==0,"Brake overrides throttle");
            Check(DriveTrain.Torque(selector,true,1,0,0,true)==0,"Handbrake overrides throttle");
        }
        Check(DriveTrain.Torque(DriveSelector.Park,true,1,0,0,false)==0,"Park torque");
        Check(DriveTrain.Torque(DriveSelector.Neutral,true,1,0,0,false)==0,"Neutral torque");
        Check(DriveTrain.AutomaticGear(0)==1&&DriveTrain.AutomaticGear(25)==4,"Automatic forward gears");
        Check(DriveTrain.Rpm(DriveSelector.Drive,false,1,15)==0,"Engine off RPM");
        Check(DriveTrain.Rpm(DriveSelector.Neutral,true,1,0)>DriveTrain.Rpm(DriveSelector.Neutral,true,0,0),"Neutral revs");
        Check(DriveTrain.Torque(DriveSelector.Drive,true,2,0,0,false)==DriveTrain.Torque(DriveSelector.Drive,true,1,0,0,false),"Throttle clamp");
        Console.WriteLine("PASS: "+count+" drivetrain checks. Unity physics, text rendering and mobile performance require Editor/device validation.");
    }
}
