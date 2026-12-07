using System;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;
using PrimePro.Space3D;

namespace PrimePro.Manhattan
{
    // Runs in one Editor, through real Play Mode and the actual runtime scene transition.
    [InitializeOnLoad]
    public static class ManhattanCampaignVerification
    {
        const string Active="ppf.verify.campaign.active",Exiting="ppf.verify.campaign.exiting";
        const BindingFlags Access=BindingFlags.Instance|BindingFlags.NonPublic|BindingFlags.Public;
        const string Output="Builds/CampaignVerification";
        static bool finishing;
        [Serializable]sealed class PrefBackup
        {
            public bool SpaceExists,EarthExists,ClearExists,ScoreExists;
            public string Space,Earth;
            public int Clear,Score;
        }
        static ManhattanCampaignVerification()
        {
            if(SessionState.GetBool(Exiting,false))EditorApplication.delayCall+=Exit;
            else if(SessionState.GetBool(Active,false))Attach();
        }
        static void Attach()
        {EditorApplication.update-=Watch;EditorApplication.update+=Watch;Application.logMessageReceived-=OnLog;Application.logMessageReceived+=OnLog;}
        static void OnLog(string message,string stack,LogType type)
        {
            if(finishing||!SessionState.GetBool(Active,false))return;
            if(type==LogType.Exception||type==LogType.Error)
            {File.AppendAllText(Path.Combine(Output,"errors.txt"),message+"\n"+stack+"\n");SessionState.SetBool("ppf.verify.error",true);}
        }
        public static void Begin()
        {
            if(!Application.isBatchMode)throw new InvalidOperationException("Use batch mode with the interactive Editor closed.");
            MobileIOSBuild.ValidateRuntimeAssets();
            Require(GameScreen.ClampSafeArea(Rect.zero,1600,740)==new Rect(0,0,1600,740),"Empty iOS safe area must use screen bounds");
            Require(GameScreen.ClampSafeArea(new Rect(0,59,390,760),1600,740)==new Rect(0,0,1600,740),"Stale portrait safe area must not hide landscape UI");
            var notch=new Rect(59,21,1482,719);
            Require(GameScreen.ClampSafeArea(notch,1600,740)==notch,"Valid notch insets must be preserved");
            Require(GameScreen.ClampSafeArea(new Rect(-10,-10,1620,760),1600,740)==new Rect(0,0,1600,740),"Safe area must stay inside screen");
            Require(GameScreen.ClampSafeArea(new Rect(float.NaN,0,100,100),1600,740)==new Rect(0,0,1600,740),"Invalid safe area must use screen bounds");
            Directory.CreateDirectory(Output);
            string cancellation=Path.Combine(Output,"cancel.request");if(File.Exists(cancellation))File.Delete(cancellation);
            File.WriteAllText(Path.Combine(Output,"events.txt"),"Starting campaign verification\n");
            File.WriteAllText(Path.Combine(Output,"result.txt"),"RUNNING");File.WriteAllText(Path.Combine(Output,"errors.txt"),"");
            var backup=new PrefBackup {
                SpaceExists=PlayerPrefs.HasKey("ppf.space3d.campaign.v1"),Space=PlayerPrefs.GetString("ppf.space3d.campaign.v1"),
                EarthExists=PlayerPrefs.HasKey(CampaignEntry.EarthKey),Earth=PlayerPrefs.GetString(CampaignEntry.EarthKey),
                ClearExists=PlayerPrefs.HasKey("ppf.manhattan.campaign.cleared.v1"),Clear=PlayerPrefs.GetInt("ppf.manhattan.campaign.cleared.v1"),
                ScoreExists=PlayerPrefs.HasKey("ppf.manhattan.campaign.score.v1"),Score=PlayerPrefs.GetInt("ppf.manhattan.campaign.score.v1")};
            File.WriteAllText(Path.Combine(Output,"prefs-backup.json"),JsonUtility.ToJson(backup,true));
            SessionState.SetBool(Active,true);SessionState.SetBool(Exiting,false);SessionState.SetBool("ppf.verify.error",false);
            SessionState.SetBool("ppf.verify.battleCapture",false);SessionState.SetBool("ppf.verify.ascentCapture",false);
            SessionState.SetFloat("ppf.verify.started",(float)EditorApplication.timeSinceStartup);SetStage(0);
            ManhattanBuild.ConfigureCampaign();
            EditorSceneManager.OpenScene("Assets/Manhattan/ManhattanDrive.unity");Attach();EditorApplication.isPlaying=true;
        }
        static void SetStage(int stage)
        {SessionState.SetInt("ppf.verify.stage",stage);SessionState.SetFloat("ppf.verify.stageTime",(float)EditorApplication.timeSinceStartup);SessionState.SetFloat("ppf.verify.stageSimTime",Time.time);}
        static object Field(object owner,string name) => owner.GetType().GetField(name,Access).GetValue(owner);
        static void Set(object owner,string name,object value) => owner.GetType().GetField(name,Access).SetValue(owner,value);
        static void Call(object owner,string name,params object[] args) => owner.GetType().GetMethod(name,Access).Invoke(owner,args);
        static void Log(string message) {File.AppendAllText(Path.Combine(Output,"events.txt"),message+"\n");Debug.Log("CAMPAIGN QA: "+message);}
        static void Require(bool condition,string message) {if(!condition)throw new Exception(message);}
        static void Watch()
        {
            if(finishing||!SessionState.GetBool(Active,false))return;
            try
            {
                double now=EditorApplication.timeSinceStartup;
                if(now-SessionState.GetFloat("ppf.verify.started",0)>900)throw new Exception("Campaign verification timed out");
                if(File.Exists(Path.Combine(Output,"cancel.request")))throw new OperationCanceledException("Verification cancelled before editing");
                if(SessionState.GetBool("ppf.verify.error",false))throw new Exception("Unity runtime error; see errors.txt");
                if(!EditorApplication.isPlaying||EditorApplication.isCompiling)return;
                int stage=SessionState.GetInt("ppf.verify.stage",0);float elapsed=(float)now-SessionState.GetFloat("ppf.verify.stageTime",0);
                if(stage==5&&SceneManager.GetActiveScene().name==CityCampaignTravel.SpaceScene)
                {
                    var space=UnityEngine.Object.FindFirstObjectByType<SectorFlight>();
                    if(space==null)return;
                    Require((int)Field(space,"stage")==0,"Handoff did not select M1");
                    var camera=(Camera)Field(space,"cockpit");if(camera==null||!camera.enabled)return;
                    Require((bool)Field(space,"started"),"M1 initialization did not complete");
                    Require(GameFont.Shared!=null&&GameFont.Shared.material!=null,"Embedded game font is unavailable");
                    SaveFrame(camera,"05-M1.png");Log("PASS: rescue loaded SectorEntry and opened mission index 0 (M1)");
                    MobileAppEntry.RequestCampaign();SetStage(6);return;
                }
                if(stage==6)
                {
                    var entry=CampaignEntry.Instance;
                    if(entry!=null&&(bool)Field(entry,"front"))
                    {
                        Require(((Camera)Field(entry,"frontCamera")).enabled,"Unified campaign menu has no enabled camera");
                        Log("PASS: single mobile campaign entry returns to central; embedded font loaded");
                        Finish(0,"PASS: movement, braking, real combat, rescue, M1 initialization, embedded font and unified campaign menu");return;
                    }
                    if(elapsed>10)throw new Exception("Unified campaign entry did not reach central menu");
                    return;
                }
                var game=UnityEngine.Object.FindFirstObjectByType<ManhattanDrive>();if(game==null||game.Car==null)return;
                var run=(GroundMission)Field(game,"ground");
                if(stage==0)
                {
                    Call(game,"EnterFreeDrive");Set(game,"profile",0);Call(game,"ApplyProfile");
                    SessionState.SetFloat("ppf.verify.startZ",game.Car.position.z);Set(game,"VerificationThrottle",true);SessionState.SetInt("ppf.verify.stepStart",game.VerificationPhysicsSteps);SetStage(1);Log("Driving test started");
                }
                else if(stage==1&&game.VerificationPhysicsSteps-SessionState.GetInt("ppf.verify.stepStart",0)>=150)
                {
                    Require(game.Car.position.z>SessionState.GetFloat("ppf.verify.startZ",0)+3,"Vehicle did not move forward");
                    SaveFrame(game.DriverCamera,"08-Cockpit-Driving.png");
                    float speed=game.Car.linearVelocity.magnitude;Require(speed>1,"No forward speed");SessionState.SetFloat("ppf.verify.speed",speed);
                    Set(game,"VerificationThrottle",false);Set(game,"VerificationBrake",true);SessionState.SetInt("ppf.verify.stepStart",game.VerificationPhysicsSteps);SetStage(2);Log("PASS: driving at "+speed.ToString("0.00")+" m/s");
                }
                else if(stage==2&&game.VerificationPhysicsSteps-SessionState.GetInt("ppf.verify.stepStart",0)>=150)
                {
                    Require(game.Car.linearVelocity.magnitude<SessionState.GetFloat("ppf.verify.speed",1)*.5f,"Brakes did not slow vehicle: speed="+game.Car.linearVelocity.magnitude+" initial="+SessionState.GetFloat("ppf.verify.speed",1)+" steps="+game.VerificationPhysicsSteps);
                    Set(game,"VerificationBrake",false);SaveFrame(game.DriverCamera,"01-City.png");
                    VerifyWeaponPatterns(game);CaptureVisualChanges(game);Call(game,"StartGroundMission",false);
                    Set(game,"autoGroundFire",true);SetStage(3);Log("PASS: braking; combat begun with real projectiles");
                }
                else if(stage==3)
                {
                    // Weapon/mission regression follows mobile targets; physical driving
                    // is covered in stages 1/2/4 and route continuity in LivingVerification.
                    FollowCombatTarget(game,now);
                    if(elapsed>2&&!SessionState.GetBool("ppf.verify.battleCapture",false))
                    {SaveFrame(game.DriverCamera,"02-Battle.png");SessionState.SetBool("ppf.verify.battleCapture",true);}
                    Require(run.Phase!=GroundPhase.Defeat,"Autofire battle was lost; inspect balance/targeting");
                    if(elapsed>450)throw new Exception("Combat stalled at "+run.Phase+" targets="+run.Remaining+" hull="+run.Hull);
                    if(run.Phase==GroundPhase.Extraction)
                    {
                        Require(run.Kills==10&&run.Score==3300,"Incomplete combat victory");Log("PASS: all ten enemies defeated, commander shield/escorts passed; hull="+run.Hull);
                        // Isolate and physically drive the park entrance, rather than teleporting to the pad.
                        game.Car.position=new Vector3(82,1.2f,40);game.Car.rotation=Quaternion.Euler(0,90,0);game.Car.linearVelocity=Vector3.zero;game.Car.angularVelocity=Vector3.zero;game.Car.WakeUp();Physics.SyncTransforms();
                        Set(game,"VerificationThrottle",true);SetStage(4);
                    }
                }
                else if(stage==4)
                {
                    float error=120-game.Car.position.x,speed=game.Car.linearVelocity.magnitude;
                    var requested=error<0?DriveSelector.Reverse:DriveSelector.Drive;
                    if(game.Selector!=requested&&speed<.3f)game.SelectGear(requested);
                    float desired=Mathf.Min(4.5f,Mathf.Abs(error)*.5f);
                    bool aligned=game.Selector==requested;
                    Set(game,"VerificationThrottle",aligned&&Mathf.Abs(error)>2.5f&&speed<desired);
                    Set(game,"VerificationBrake",!aligned||Mathf.Abs(error)<=2.5f||speed>desired+.4f);
                    if(elapsed>150)throw new Exception("Park extraction failed: position="+game.Car.position+" speed="+game.Car.linearVelocity.magnitude+" phase="+run.Phase);
                    if(run.Phase==GroundPhase.Boarding)
                    {
                        Require(game.Car.position.x>110,"Vehicle did not traverse park ramp");Set(game,"VerificationThrottle",false);Set(game,"VerificationBrake",false);
                        SaveFrame(game.DriverCamera,"03-Rescue.png");Log("PASS: park driveway and boarding zone; pos="+game.Car.position);SetStage(5);
                    }
                }
                else if(stage==5&&run.Phase==GroundPhase.Ascent&&!SessionState.GetBool("ppf.verify.ascentCapture",false))
                {
                    Require((bool)Field(game,"cameraBoarded"),"Player camera did not board the transport");SaveFrame(game.DriverCamera,"04-Ascent.png");SessionState.SetBool("ppf.verify.ascentCapture",true);Log("PASS: player boarded rescue ship");
                }
            }
            catch(Exception error) {Finish(2,error.ToString());}
        }
        static void FollowCombatTarget(ManhattanDrive game,double now)
        {
            if(now-SessionState.GetFloat("ppf.verify.follow",0)<1.5)return;
            var enemies=(System.Collections.IList)Field(game,"groundEnemies");object target=null;
            foreach(var enemy in enemies)
            {
                if((int)Field(enemy,"Health")<=0)continue;
                if(target==null||((bool)Field(target,"Boss")&&!(bool)Field(enemy,"Boss")))target=enemy;
            }
            if(target==null)return;SessionState.SetFloat("ppf.verify.follow",(float)now);
            Vector3 p=((Transform)Field(target,"Body")).position;
            float x=Mathf.Round(p.x/80)*80,z=Mathf.Round(p.z/80)*80;
            var seat=Mathf.Abs(p.x-x)<Mathf.Abs(p.z-z)?new Vector3(x+4,1,p.z-22):new Vector3(p.x-22,1,z+4);
            game.Car.position=seat;game.Car.rotation=Quaternion.LookRotation(new Vector3(p.x-seat.x,0,p.z-seat.z));
            game.Car.linearVelocity=Vector3.zero;game.Car.angularVelocity=Vector3.zero;Physics.SyncTransforms();
        }
        static void VerifyWeaponPatterns(ManhattanDrive game)
        {
            var bolts=(System.Collections.IList)Field(game,"groundBolts");
            int[] counts={1,2,5};
            for(int mode=0;mode<3;mode++)
            {
                int before=bolts.Count;Set(game,"groundWeapon",mode);Call(game,"ShootGround",false);
                Require(bolts.Count-before==counts[mode],"Incorrect projectile count for weapon "+mode);
            }
            int previous=bolts.Count;Call(game,"ShootGround",true);
            Require(bolts.Count==previous+1,"Pulse projectile missing");
            Set(game,"groundWeapon",0);Call(game,"ClearGroundWorld");
            Log("PASS: cannon, twin, spread and pulse projectile patterns");
        }
        static void CaptureVisualChanges(ManhattanDrive game)
        {
            var camera=game.DriverCamera;var position=camera.transform.localPosition;var rotation=camera.transform.localRotation;
            try
            {
                var vehicle=game.GetComponentInChildren<ManhattanVehicleVisual>();
                if(vehicle)
                {
                    camera.transform.position=vehicle.transform.position+new Vector3(5,2,-6);
                    camera.transform.LookAt(vehicle.transform.position+Vector3.up*.25f);SaveFrame(camera,"06-Vehicle.png");
                }
                camera.transform.position=new Vector3(-40,16,-88);camera.transform.LookAt(new Vector3(-40,1,-35));SaveFrame(camera,"07-BattleSquare.png");
            }
            finally {camera.transform.localPosition=position;camera.transform.localRotation=rotation;}
        }
        static void SaveFrame(Camera camera,string name)
        {
            var target=RenderTexture.GetTemporary(1280,720,24);var old=RenderTexture.active;var oldTarget=camera.targetTexture;float aspect=camera.aspect;
            try
            {
                camera.targetTexture=target;camera.aspect=1280f/720;camera.Render();RenderTexture.active=target;
                var image=new Texture2D(1280,720,TextureFormat.RGB24,false);
                try {image.ReadPixels(new Rect(0,0,1280,720),0,0);image.Apply();File.WriteAllBytes(Path.Combine(Output,name),image.EncodeToPNG());}
                finally {UnityEngine.Object.DestroyImmediate(image);}
            }
            finally {camera.targetTexture=oldTarget;camera.aspect=aspect;RenderTexture.active=old;RenderTexture.ReleaseTemporary(target);}
        }
        static void RestorePrefs()
        {
            string file=Path.Combine(Output,"prefs-backup.json");if(!File.Exists(file))return;var b=JsonUtility.FromJson<PrefBackup>(File.ReadAllText(file));
            if(b.SpaceExists)PlayerPrefs.SetString("ppf.space3d.campaign.v1",b.Space);else PlayerPrefs.DeleteKey("ppf.space3d.campaign.v1");
            if(b.EarthExists)PlayerPrefs.SetString(CampaignEntry.EarthKey,b.Earth);else PlayerPrefs.DeleteKey(CampaignEntry.EarthKey);
            if(b.ClearExists)PlayerPrefs.SetInt("ppf.manhattan.campaign.cleared.v1",b.Clear);else PlayerPrefs.DeleteKey("ppf.manhattan.campaign.cleared.v1");
            if(b.ScoreExists)PlayerPrefs.SetInt("ppf.manhattan.campaign.score.v1",b.Score);else PlayerPrefs.DeleteKey("ppf.manhattan.campaign.score.v1");PlayerPrefs.Save();
        }
        static void Finish(int code,string message)
        {
            if(finishing)return;finishing=true;SessionState.SetBool(Active,false);EditorApplication.update-=Watch;Application.logMessageReceived-=OnLog;
            RestorePrefs();File.WriteAllText(Path.Combine(Output,"result.txt"),message);Log(message);
            SessionState.SetInt("ppf.verify.exitCode",code);SessionState.SetBool(Exiting,true);
            if(EditorApplication.isPlaying)EditorApplication.isPlaying=false;
            EditorApplication.delayCall+=Exit;
        }
        static void Exit()
        {
            if(EditorApplication.isPlayingOrWillChangePlaymode) {EditorApplication.delayCall+=Exit;return;}
            RestorePrefs();SessionState.SetBool(Exiting,false);EditorApplication.Exit(SessionState.GetInt("ppf.verify.exitCode",2));
        }
    }
}
