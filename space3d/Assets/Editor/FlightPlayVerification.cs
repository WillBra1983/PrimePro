using System;
using System.Collections;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace PrimePro.Space3D
{
    // A test pilot supplies axes/fire only. The real Update/FixedUpdate, AI, damage,
    // projectiles, prime answers and mission progression run throughout Play Mode.
    [InitializeOnLoad]public static class FlightPlayVerification
    {
        const string Active="ppf.flightplay.active",Exiting="ppf.flightplay.exiting",Output="Builds/FlightPlayVerification",Save="ppf.space3d.campaign.v1";
        const BindingFlags Access=BindingFlags.Instance|BindingFlags.NonPublic|BindingFlags.Public;
        static SectorFlight game;static bool finishing;
        static object Field(object owner,string name)=>owner.GetType().GetField(name,Access).GetValue(owner);
        static void Set(object owner,string name,object value)=>owner.GetType().GetField(name,Access).SetValue(owner,value);
        static void Require(bool value,string message){if(!value)throw new Exception(message);}
        static FlightPlayVerification(){if(SessionState.GetBool(Exiting,false))EditorApplication.delayCall+=Exit;else if(SessionState.GetBool(Active,false))Attach();}
        static void Attach(){EditorApplication.update-=Watch;EditorApplication.update+=Watch;}
        public static void Begin()
        {
            Require(Application.isBatchMode,"Use batch editor.");Directory.CreateDirectory(Output);File.WriteAllText(Path.Combine(Output,"result.txt"),"RUNNING");File.WriteAllText(Path.Combine(Output,"events.txt"),"");
            SessionState.SetBool(Active,true);SessionState.SetBool(Exiting,false);SessionState.SetBool("ppf.flightplay.had",PlayerPrefs.HasKey(Save));
            File.WriteAllText(Path.Combine(Output,"prefs-backup.txt"),PlayerPrefs.GetString(Save,""));
            SessionState.SetFloat("ppf.flightplay.start",(float)EditorApplication.timeSinceStartup);SessionState.SetInt("ppf.flightplay.stage",0);
            EditorSceneManager.NewScene(NewSceneSetup.EmptyScene);Attach();EditorApplication.isPlaying=true;
        }
        static void Log(string text){File.AppendAllText(Path.Combine(Output,"events.txt"),text+"\n");}
        static void Watch()
        {
            if(finishing||!SessionState.GetBool(Active,false)||!EditorApplication.isPlaying)return;
            try
            {
                Require(EditorApplication.timeSinceStartup-SessionState.GetFloat("ppf.flightplay.start",0)<900,"Play test timed out");
                int stage=SessionState.GetInt("ppf.flightplay.stage",0);
                if(stage==0)
                {
                    var entry=UnityEngine.Object.FindFirstObjectByType<CampaignEntry>();if(!entry)return;
                    entry.RequestSpace(true);SessionState.SetInt("ppf.flightplay.stage",1);return;
                }
                if(!game)game=UnityEngine.Object.FindFirstObjectByType<SectorFlight>();if(!game)return;
                if(stage==1)
                {
                    game.VerificationControl=true;game.VerificationPower=.65f;Set(game,"inverted",false);Set(game,"inertia",false);Set(game,"paused",false);
                    SessionState.SetInt("ppf.flightplay.stage",2);Log("Started live M1; normal hull, shield and enemy damage; no position/rotation overrides");return;
                }
                var report=(PrimeFlightReport)Field(game,"primeReport");
                if(stage==3)
                {
                    if(Time.unscaledTime<SessionState.GetFloat("ppf.flightplay.capture",0))return;
                    File.WriteAllText(Path.Combine(Output,"prime-report.json"),JsonUtility.ToJson(report,true));
                    Finish(0,"PASS: real Play Mode M1 completed by axes/fire only, no invincibility/teleports, three prime recoveries, combat stages and final report");return;
                }
                Require((int)Field(game,"hull")>0,"Live battle lost: report="+report.Correct+" primes; leg="+Field(game,"journeyLeg"));
                if((bool)Field(game,"won"))
                {
                    Require(report.Correct>=3&&report.Completed,"Live mission ended without prime objective");
                    Require((float)Field(game,"elapsed")>35,"Mission ended before a meaningful flight");
                    Require((int)Field(game,"defeated")>=7,"Battle phases did not all run");
                    Log("Victory: "+Field(game,"elapsed")+" simulated seconds; hull="+Field(game,"hull")+" shield="+Field(game,"shield")+" primes="+report.Correct+" wrong="+report.Wrong);
                    game.VerificationFire=false;game.VerificationPower=0;Set(game,"primeReportOpen",true);
                    ScreenCapture.CaptureScreenshot(Path.GetFullPath(Path.Combine(Output,"report-screen.png")));
                    SessionState.SetFloat("ppf.flightplay.capture",Time.unscaledTime+4);SessionState.SetInt("ppf.flightplay.stage",3);return;
                }
                var ship=(Transform)Field(game,"pilot");var enemies=(IList)Field(game,"opponents");
                Vector3 goal;float speed;bool fire=false;
                object target=null;float nearest=float.PositiveInfinity;
                foreach(var enemy in enemies)
                {
                    if((bool)Field(enemy,"boss")&&enemies.Count>1)continue;
                    float gap=Vector3.Distance(ship.position,((Transform)Field(enemy,"body")).position);
                    if(gap<nearest){nearest=gap;target=enemy;}
                }
                if(target!=null)
                {
                    var root=(Transform)Field(target,"body");var v=(Vector3)Field(target,"velocity");
                    goal=ship.position+FlightMath.Aim(ship.position,root.position,v,420)*Mathf.Max(20,nearest);
                    speed=Mathf.Clamp(v.magnitude+(nearest-100)*.65f,25,150);
                    fire=Vector3.Angle(ship.forward,goal-ship.position)<12;
                }
                else if(report.Correct<3)
                {
                    var signals=(IList)Field(game,"primeSignals");object selected=null;float gap=float.PositiveInfinity;
                    foreach(var signal in signals)
                    {
                        if((bool)Field(signal,"Resolved")||!PrimeFlightMath.IsPrime((int)Field(signal,"Number")))continue;
                        float d=Vector3.Distance(ship.position,((Transform)Field(signal,"Body")).position);if(d<gap){gap=d;selected=signal;}
                    }
                    Require(selected!=null,"No remaining prime signal");goal=((Transform)Field(selected,"Body")).position;
                    speed=Mathf.Clamp((gap-110)*.7f,0,130);fire=gap<550&&Vector3.Angle(ship.forward,goal-ship.position)<6;
                }
                else
                {
                    var route=(Transform)Field(game,"journeyRoot");var points=(Vector3[])Field(game,"journeyPoints");int leg=(int)Field(game,"journeyLeg");
                    goal=route.TransformPoint(points[Mathf.Min(6,leg)]);speed=125;
                }
                Vector3 delta=goal-ship.position;
                if(Physics.SphereCast(ship.position,3,delta.normalized,out var hit,Mathf.Max(45,((Vector3)Field(game,"velocity")).magnitude*.6f),1<<8))
                {
                    if((bool)game.GetType().GetMethod("IsCelestial",Access).Invoke(game,new object[]{hit.collider}))
                    {delta=Vector3.ProjectOnPlane(delta.normalized,hit.normal)+hit.normal*.8f;speed=35;}
                    else fire=true;
                }
                var local=ship.InverseTransformDirection(delta);
                float yaw=Mathf.Atan2(local.x,local.z)*Mathf.Rad2Deg,pitch=Mathf.Atan2(local.y,new Vector2(local.x,local.z).magnitude)*Mathf.Rad2Deg;
                game.VerificationCommand=new Vector2(Mathf.Clamp(yaw/12,-.8f,.8f),Mathf.Clamp(pitch/12,-.8f,.8f));
                game.VerificationPower=Mathf.Abs(yaw)>65?.15f:speed/160;game.VerificationFire=fire;
                int milestone=report.Correct*100+(int)Field(game,"defeated")*10+(int)Field(game,"journeyLeg");
                if(milestone!=SessionState.GetInt("ppf.flightplay.milestone",-1))
                {SessionState.SetInt("ppf.flightplay.milestone",milestone);Log($"t={(float)Field(game,"elapsed"):0.0}, leg={Field(game,"journeyLeg")}, enemies={enemies.Count}, hull={Field(game,"hull")}, shield={Field(game,"shield")}, primes={report.Correct}");}
            }
            catch(Exception error){Finish(1,error.ToString());}
        }
        static void Restore()
        {
            string file=Path.Combine(Output,"prefs-backup.txt");if(!File.Exists(file))return;
            if(SessionState.GetBool("ppf.flightplay.had",false))PlayerPrefs.SetString(Save,File.ReadAllText(file));else PlayerPrefs.DeleteKey(Save);PlayerPrefs.Save();
        }
        static void Finish(int code,string message)
        {
            finishing=true;SessionState.SetBool(Active,false);SessionState.SetBool(Exiting,true);SessionState.SetInt("ppf.flightplay.exit",code);
            EditorApplication.update-=Watch;File.WriteAllText(Path.Combine(Output,"result.txt"),message);Restore();
            if(EditorApplication.isPlaying)EditorApplication.isPlaying=false;EditorApplication.delayCall+=Exit;
        }
        static void Exit(){if(EditorApplication.isPlayingOrWillChangePlaymode){EditorApplication.delayCall+=Exit;return;}Restore();SessionState.SetBool(Exiting,false);EditorApplication.Exit(SessionState.GetInt("ppf.flightplay.exit",1));}
    }
}
