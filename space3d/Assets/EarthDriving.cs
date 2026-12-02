using System;

namespace PrimePro.Space3D
{
    // Adapted from the native cockpit's separate power/brake inputs, engine braking
    // and automatic five-speed thresholds. The native game itself is untouched.
    public static class EarthDriving
    {
        public static float Step(float speed,float power,float brake,float steer,float top,float seconds)
        {
            power=Math.Max(0,Math.Min(1,power));brake=Math.Max(0,Math.Min(1,brake));
            float target=power*(1-brake)*top;
            float grip=1-Math.Min(.28f,Math.Abs(steer)*.22f);
            float deceleration=1.8f+speed*.085f+brake*11f*grip;
            float rate=target>speed?7.5f:deceleration;
            return Math.Max(0,speed+Math.Max(-rate*seconds,Math.Min(rate*seconds,target-speed)));
        }
        public static int Gear(float speed)
        {
            float[] tops={12,23,36,48};int gear=1;
            while(gear<5&&speed>tops[gear-1]) gear++;return gear;
        }
        public static float StoppingDistance(float speed) => speed*speed/(2*12f);
    }

    public sealed class RoadPursuit
    {
        public int Deployed, Defeated, Escaped;
        public float QuietTime;
        public readonly int Waves;
        public RoadPursuit(int stage) { Waves=stage==0?3:4; }
        public bool Clear => Deployed>=Waves&&QuietTime>=6;
        public void Advance(float seconds,int active)
        {
            QuietTime=active==0&&Deployed>=Waves?QuietTime+seconds:0;
        }
    }
    public static class EarthAccess
    {
        public const float ParkingX=24;
        public static float RightEdge(float remaining)
            => remaining>=180?8:remaining< -55?Math.Max(8,32+(remaining+55)*.24f):remaining<=100?32:8+(180-remaining)*.3f;
        public static bool Parked(float x,float remaining) => Math.Abs(x-ParkingX)<=2&&Math.Abs(remaining)<=18;
    }
    public sealed class RoadBonuses
    {
        public int CleanPasses,Guards,Absorbed;
        public float Shield;
        public static bool Eligible(float clearance,float relativeSpeed,bool impacted)
            => !impacted&&clearance>=1.98f&&clearance<=3.8f&&relativeSpeed>6;
        public bool Pass(float clearance,float relativeSpeed,bool impacted)
        {
            if(!Eligible(clearance,relativeSpeed,impacted)) return false;
            CleanPasses++;
            if(CleanPasses%3!=0) return false;
            Guards++;Shield=4;return true;
        }
        public void Advance(float seconds) {Shield=Math.Max(0,Shield-Math.Max(0,seconds));}
    }

    public struct RoadFrame
    {
        public float X,Z,Yaw,Limit;
        public bool Approach;
    }
    // Distance is an odometer. The physical route loops back to the same entrance.
    public static class EarthReturn
    {
        public const float Radius=20,Past=180,Before=420;
        public static readonly float Arc=(float)Math.PI*Radius;
        public static readonly float Length=2*Arc+2*(Past+Before);
        public static RoadFrame Sample(float distance,float destination)
        {
            float start=destination+Past;
            if(distance<=start) return new RoadFrame {Z=distance,Approach=true,Limit=ApproachLimit(start-distance)};
            float s=(distance-start)%Length;
            if(s<Arc)
            {
                float angle=s/Radius;
                return new RoadFrame {X=-Radius+Radius*(float)Math.Cos(angle),Z=start+Radius*(float)Math.Sin(angle),Yaw=-angle*180/(float)Math.PI,Limit=8};
            }
            s-=Arc;
            if(s<Past+Before) return new RoadFrame {X=-2*Radius,Z=start-s,Yaw=-180,Limit=ApproachLimit(Past+Before-s)};
            s-=Past+Before;
            if(s<Arc)
            {
                float angle=(float)Math.PI+s/Radius;
                return new RoadFrame {X=-Radius+Radius*(float)Math.Cos(angle),Z=destination-Before+Radius*(float)Math.Sin(angle),Yaw=-angle*180/(float)Math.PI,Limit=8};
            }
            s-=Arc;
            return new RoadFrame {Z=destination-Before+s,Yaw=-360,Approach=true,Limit=ApproachLimit(Past+Before-s)};
        }
        static float ApproachLimit(float distance) => (float)Math.Sqrt(64+16*Math.Max(0,distance));
    }
}
