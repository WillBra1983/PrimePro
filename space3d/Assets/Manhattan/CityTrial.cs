using System;

namespace PrimePro.Manhattan
{
    public struct TrialPoint
    {
        public float X,Z;
        public TrialPoint(float x,float z) {X=x;Z=z;}
    }
    // Progression reads position; it never applies forces or changes vehicle settings.
    public sealed class CityTrial
    {
        readonly TrialPoint[] points;
        readonly float radius;
        TrialPoint previous;
        public int Next {get;private set;}
        public int Count => points.Length;
        public bool Active {get;private set;}
        public bool Finished {get;private set;}
        public float Elapsed {get;private set;}
        public float Penalty {get;private set;}
        public float Total => Elapsed+Penalty;
        public TrialPoint Target => points[Math.Min(Next,points.Length-1)];
        public CityTrial(TrialPoint[] route,float captureRadius=7)
        {
            if(route==null||route.Length<2||captureRadius<=0)throw new ArgumentException("Invalid route");
            points=(TrialPoint[])route.Clone();radius=captureRadius;
        }
        public void Start(float x,float z)
        {Next=0;Elapsed=Penalty=0;Finished=false;Active=true;previous=new TrialPoint(x,z);}
        public void Cancel() {Active=false;Finished=false;}
        public void AddCollisionPenalty() {if(Active)Penalty+=3;}
        public bool Advance(float x,float z,float seconds,bool paused)
        {
            if(!Active)return false;
            var current=new TrialPoint(x,z);
            if(paused) {previous=current;return false;}
            Elapsed+=Math.Max(0,seconds);
            float dx=x-previous.X,dz=z-previous.Z,length=dx*dx+dz*dz;
            // Reject repositioning rather than counting checkpoints crossed by a reset/teleport.
            if(length>400) {previous=current;return false;}
            var target=Target;
            float t=length>0?Math.Max(0,Math.Min(1,((target.X-previous.X)*dx+(target.Z-previous.Z)*dz)/length)):0;
            float ex=previous.X+t*dx-target.X,ez=previous.Z+t*dz-target.Z;
            previous=current;
            if(ex*ex+ez*ez>radius*radius)return false;
            Next++;
            if(Next==points.Length) {Active=false;Finished=true;}
            return true;
        }
    }
}
