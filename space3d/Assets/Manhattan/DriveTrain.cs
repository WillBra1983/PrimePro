using System;

namespace PrimePro.Manhattan
{
    public enum DriveSelector { Park, Reverse, Neutral, Drive }
    // Pure drivetrain rules, also exercised without starting another Unity Editor.
    public static class DriveTrain
    {
        public static bool CanSelect(DriveSelector current,DriveSelector requested,float speed)
            => current==requested||requested==DriveSelector.Neutral||Math.Abs(speed)<.6f;
        public static int AutomaticGear(float speed)
            => speed<8?1:speed<15?2:speed<22?3:4;
        public static float Torque(DriveSelector selector,bool engine,float throttle,float speed,float serviceBrake,bool handbrake)
        {
            if(!engine||handbrake||serviceBrake>.05f||selector==DriveSelector.Park||selector==DriveSelector.Neutral) return 0;
            float direction=selector==DriveSelector.Reverse?-1:1;
            float limit=direction<0?5.5f:30;
            // Brake before pushing the drivetrain against the direction of travel.
            if(speed*direction<-.6f||Math.Abs(speed)>=limit) return 0;
            float torque=direction<0?680:950f/((AutomaticGear(Math.Abs(speed))-1)*.35f+1);
            return direction*Math.Max(0,Math.Min(1,throttle))*torque;
        }
        public static float Rpm(DriveSelector selector,bool engine,float throttle,float speed)
        {
            if(!engine) return 0;
            if(selector==DriveSelector.Neutral||selector==DriveSelector.Park) return 800+Math.Max(0,Math.Min(1,throttle))*4500;
            int gear=selector==DriveSelector.Reverse?1:AutomaticGear(Math.Abs(speed));
            return Math.Min(6200,800+Math.Abs(speed)*360/(1+(gear-1)*.62f)+throttle*450);
        }
    }
}
