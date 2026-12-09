using System;
using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    [Serializable] public sealed class PrimeFlightAnswer {public int Number;public bool Correct;}
    [Serializable] public sealed class PrimeFlightReport
    {
        public int Stage,Required;public bool Completed;
        public List<PrimeFlightAnswer> Answers=new List<PrimeFlightAnswer>();
        public List<int> Missed=new List<int>();
        public int Correct {get{int n=0;foreach(var a in Answers)if(a.Correct)n++;return n;}}
        public int Wrong => Answers.Count-Correct;
        public int Accuracy => Answers.Count==0?0:Mathf.RoundToInt(Correct*100f/Answers.Count);
        public int Stars => !Completed?0:Correct>=6&&Wrong==0?3:Wrong<=1?2:1;
    }
    public static class PrimeFlightMath
    {
        public static int Factor(int n){if(n<2)return 1;for(int d=2;d<=n/d;d++)if(n%d==0)return d;return n;}
        public static bool IsPrime(int n)=>n>=2&&Factor(n)==n;
    }
    public sealed partial class SectorFlight
    {
        const int PrimeSignalMask=1<<13;
        sealed class PrimeSignal {public int Number;public Transform Body;public Collider Collider;public bool Resolved;}
        readonly List<PrimeSignal> primeSignals=new List<PrimeSignal>(12);
        readonly Dictionary<Collider,PrimeSignal> primeSignalHits=new Dictionary<Collider,PrimeSignal>();
        PrimeSignal primeAim;
        int selectedSignal;
        PrimeFlightReport primeReport;
        bool primeReportSaved,primeReportOpen;
        Vector2 primeReportScroll;
        Material signalPaint;
        int PrimeRequired => stage>=20?4:3;
        bool PrimeGoalReady => primeReport!=null&&primeReport.Correct>=PrimeRequired;
        void BuildPrimeSignals()
        {
            primeSignals.Clear();primeSignalHits.Clear();primeAim=null;primeReportSaved=primeReportOpen=false;selectedSignal=0;
            primeReport=new PrimeFlightReport{Stage=stage,Required=PrimeRequired};
            if(!signalPaint)signalPaint=Paint(.85f,.6f,.18f,.8f);
            bool[] pattern={true,false,true,false,true,true,true,false,true,true,true,false};
            var values=new int[12];int prime=13+stage*7,composite=prime;
            for(int i=0;i<values.Length;i++)
            {
                if(pattern[i]){while(!PrimeFlightMath.IsPrime(prime))prime++;values[i]=prime++;}
                else {while(composite%2==0||PrimeFlightMath.IsPrime(composite))composite++;values[i]=composite++;}
            }
            for(int i=0;i<values.Length;i++)
            {
                int group=i/3,lane=(i+stage)%3;
                Vector3 point=JourneyLocal(480+group*mission.RouteLength*.22f)+new Vector3((lane-1)*54,18+(lane==1?16:0),0);
                var root=Anchor("Sinal numerado "+values[i],journeyRoot,point);root.gameObject.layer=13;
                var collider=root.gameObject.AddComponent<SphereCollider>();collider.radius=12;
                var disc=Shape(PrimitiveType.Cylinder,root,Vector3.zero,new Vector3(23,.55f,23),signalPaint);
                disc.transform.localRotation=Quaternion.Euler(90,0,0);
                var label=Anchor("Número",root,new Vector3(0,0,-.8f)).gameObject.AddComponent<TextMesh>();
                label.font=GameFont.Shared;label.GetComponent<MeshRenderer>().sharedMaterial=GameFont.Shared.material;
                label.fontSize=64;label.characterSize=1;label.anchor=TextAnchor.MiddleCenter;label.alignment=TextAlignment.Center;label.text=values[i].ToString();label.color=new Color(.03f,.05f,.08f);
                var bounds=label.GetComponent<Renderer>().localBounds.size;
                label.transform.localScale=Vector3.one*(15/Mathf.Max(.01f,bounds.x));
                var signal=new PrimeSignal{Number=values[i],Body=root,Collider=collider};primeSignals.Add(signal);primeSignalHits.Add(collider,signal);
            }
        }
        void StepPrimeSignals()
        {
            foreach(var signal in primeSignals)
                if(!signal.Resolved)signal.Body.rotation=Quaternion.LookRotation(signal.Body.position-cockpit.transform.position,cockpit.transform.up);
        }
        void TrackPrimeAim()
        {
            primeAim=null;if(!autoAim)return;
            float best=7;
            foreach(var signal in primeSignals)
            {
                if(signal.Resolved)continue;Vector3 delta=signal.Body.position-muzzle.position;
                float angle=Vector3.Angle(pilot.forward,delta);
                if(delta.magnitude>650||angle>=best)continue;
                if(Physics.Linecast(muzzle.position,signal.Body.position,ObstacleMask|EnemyMask))continue;
                best=angle;primeAim=signal;
            }
            if(primeAim!=null){lockedTarget=null;aimDirection=(primeAim.Body.position-muzzle.position).normalized;aimDistance=Vector3.Distance(primeAim.Body.position,muzzle.position);}
        }
        bool HitPrimeSignal(Collider collider,bool intentional)
        {
            if(!primeSignalHits.TryGetValue(collider,out var signal))return false;
            // Automatic fire can fight ships, but cannot answer a number challenge for the player.
            if(!intentional||signal.Resolved)return true;
            signal.Resolved=true;signal.Body.gameObject.SetActive(false);primeSignalHits.Remove(collider);
            bool correct=PrimeFlightMath.IsPrime(signal.Number);
            primeReport.Answers.Add(new PrimeFlightAnswer{Number=signal.Number,Correct=correct});
            if(correct){score=SpaceCampaign.ScoreAfter(score,75);shield=Mathf.Min(60,shield+8);Notify(signal.Number+" é primo • núcleo recuperado • "+primeReport.Correct+" / "+PrimeRequired);PlayCue(pickupCue);}
            else {score=Mathf.Max(0,score-25);int factor=PrimeFlightMath.Factor(signal.Number);Notify(signal.Number+" = "+factor+" × "+signal.Number/factor+" • sinal composto");PlayCue(alertCue);}
            return true;
        }
        void FinalizePrimeRun(bool completed)
        {
            if(primeReport==null||primeReportSaved)return;primeReportSaved=true;primeReport.Completed=completed;
            primeReport.Missed.Clear();foreach(var signal in primeSignals)if(!signal.Resolved&&PrimeFlightMath.IsPrime(signal.Number))primeReport.Missed.Add(signal.Number);
            progress.lastPrimeReport=primeReport;
            if(completed)progress.primeStars[stage]=Mathf.Max(progress.primeStars[stage],primeReport.Stars);
        }
        void NextPrimeSignal()
        {
            for(int step=1;step<=primeSignals.Count;step++)
            {int next=(selectedSignal+step)%primeSignals.Count;if(!primeSignals[next].Resolved){selectedSignal=next;return;}}
        }
        void DrawPrimeFlightHud(float x,float y,float unit)
        {
            if(primeReport==null)return;
            GUI.Label(new Rect(x,y,270,18),"PRIMOS "+primeReport.Correct+" / "+PrimeRequired+" • dispare só nos primos",micro);
            if(primeAim!=null)GUI.Label(new Rect(x,y+18,270,18),"Sinal "+primeAim.Number+" • TIRO para identificar",micro);
            else if(primeSignals.Count>0)
            {
                if(primeSignals[selectedSignal].Resolved)NextPrimeSignal();var signal=primeSignals[selectedSignal];
                if(!signal.Resolved)DrawHeading(new Rect(x,y+18,270,22),pilot.InverseTransformPoint(signal.Body.position),"Sinal "+signal.Number,NavigationGold);
            }
            if(GUI.Button(new Rect(x,y+44,145,26),"Sinal seguinte",button))NextPrimeSignal();
        }
        void DrawPrimeReport(float x,float y)
        {
            GUI.Label(new Rect(x+18,y+12,330,26),"RELATÓRIO DOS PRIMOS",caption);
            GUI.Label(new Rect(x+18,y+42,330,18),$"{primeReport.Correct} acertos • {primeReport.Wrong} compostos • {primeReport.Accuracy}% precisão",micro);
            float height=(primeReport.Answers.Count+primeReport.Missed.Count)*24+8;
            primeReportScroll=GUI.BeginScrollView(new Rect(x+18,y+65,330,128),primeReportScroll,new Rect(0,0,305,height));
            float line=0;foreach(var answer in primeReport.Answers)
            {
                int d=PrimeFlightMath.Factor(answer.Number);
                string text=answer.Correct?answer.Number+" • primo recuperado":answer.Number+" • composto: "+d+" × "+answer.Number/d;
                GUI.Label(new Rect(0,line,300,22),text,micro);line+=24;
            }
            foreach(int value in primeReport.Missed){GUI.Label(new Rect(0,line,300,22),value+" • primo não recuperado",micro);line+=24;}
            GUI.EndScrollView();
            if(GUI.Button(new Rect(x+18,y+207,330,32),"Voltar ao resultado",button))primeReportOpen=false;
        }
    }
}
