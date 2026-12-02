namespace PrimePro.Manhattan
{
    // Preserve a short press until physics has sampled it, independently of render rate.
    public sealed class HeldButton
    {
        public bool Held {get;private set;}
        bool pending;
        public void Observe(bool pressed)
        {
            if(pressed&&!Held)pending=true;
            Held=pressed;
        }
        public bool Sample()
        {
            bool result=Held||pending;pending=false;return result;
        }
        public void Clear() {Held=false;pending=false;}
    }
}
