using System;
using System.Collections;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class FreeFlightVerification
    {
        const BindingFlags Access=BindingFlags.Instance|BindingFlags.Public|BindingFlags.NonPublic;
        const string Output="Builds/FreeFlightVerification",Save="ppf.space3d.campaign.v1";
        static object Field(object o,string name)=>o.GetType().GetField(name,Access).GetValue(o);
        static void Set(object o,string name,object value)=>o.GetType().GetField(name,Access).SetValue(o,value);
        static object Call(object o,string name,params object[] args)=>o.GetType().GetMethod(name,Access).Invoke(o,args);
        static void Require(bool value,string message){if(!value)throw new InvalidOperationException(message);}
        static void Log(string text){File.AppendAllText(Path.Combine(Output,"events.txt"),text+"\n");Debug.Log(text);}
        public static void RunThenPlay(){Run();FlightPlayVerification.Begin();}
        public static void Run()
        {
            Require(Application.isBatchMode,"Use a separate batch editor.");Directory.CreateDirectory(Output);
            File.WriteAllText(Path.Combine(Output,"events.txt"),"");File.WriteAllText(Path.Combine(Output,"result.txt"),"RUNNING");
            bool existed=PlayerPrefs.HasKey(Save);string save=PlayerPrefs.GetString(Save,"");
            try
            {
                FlightVerification.Run();
                foreach(int n in new[]{2,3,13,17,19,23,29,31,37,41,97,997})Require(PrimeFlightMath.IsPrime(n),"Prime rejected: "+n);
                foreach(int n in new[]{-1,0,1,4,15,21,25,27,49,819})Require(!PrimeFlightMath.IsPrime(n),"Composite accepted: "+n);
                for(int body=0;body<3;body++)VerifyApproach(body);
                VerifyFlyPast();VerifyPrimeAndWeapons();
                File.WriteAllText(Path.Combine(Output,"result.txt"),"PASS: manual thrust visibly approaches and collides with three bodies; Earth goes behind ship; real shots destroy obstacles/enemies; prime/composite identification and report; auto fire cannot answer; mission gates");
                Log("Free flight and prime objectives verification passed.");
            }
            finally{if(existed)PlayerPrefs.SetString(Save,save);else PlayerPrefs.DeleteKey(Save);PlayerPrefs.Save();}
        }
        static SectorFlight NewGame(bool isolate)
        {
            EditorSceneManager.NewScene(NewSceneSetup.EmptyScene);
            var game=new GameObject("Free flight QA").AddComponent<SectorFlight>();
            var progress=new CampaignProgress{unlocked=0};progress.Validate();Set(game,"progress",progress);
            Call(game,"SetupPresentation");Call(game,"OpenMission",0,false);
            Set(game,"inertia",false);Set(game,"routePilot",false);Set(game,"approachBody",false);Set(game,"throttle",0f);
            if(isolate)
            {
                var enemies=(IList)Field(game,"opponents");foreach(var enemy in enemies)((Transform)Field(enemy,"body")).gameObject.SetActive(false);
                enemies.Clear();((IDictionary)Field(game,"targets")).Clear();
            }
            Physics.SyncTransforms();return game;
        }
        static void Step(SectorFlight game,int count){for(int i=0;i<count;i++)Call(game,"FixedUpdate");}
        static void TurnToward(SectorFlight game,Vector3 point)
        {
            var ship=(Transform)Field(game,"pilot");Set(game,"throttle",0f);
            for(int i=0;i<600&&Vector3.Angle(ship.forward,point-ship.position)>.2f;i++)
            {
                Vector3 local=ship.InverseTransformDirection(point-ship.position);
                float yaw=Mathf.Atan2(local.x,local.z)*Mathf.Rad2Deg;
                float pitch=Mathf.Atan2(local.y,new Vector2(local.x,local.z).magnitude)*Mathf.Rad2Deg;
                Set(game,"steer",new Vector2(Mathf.Clamp(yaw/15,-1,1),Mathf.Clamp(pitch/15,-1,1)));Step(game,1);
            }
            Set(game,"steer",Vector2.zero);Require(Vector3.Angle(ship.forward,point-ship.position)<1,"Manual turn cannot aim ship");
        }
        static void VerifyApproach(int index)
        {
            var game=NewGame(true);var bodies=(IList)Field(game,"celestialBodies");Require(bodies.Count==3,"Missing flyable celestial bodies");
            var body=bodies[index];var root=(Transform)Field(body,"Body");float radius=(float)Field(body,"Radius");string name=(string)Field(body,"Name");
            var collider=(Collider)Field(body,"Collider");Require(collider.enabled&&collider.gameObject.layer==8,"Planet is a non-colliding decoration");
            TurnToward(game,root.position);var camera=(Camera)Field(game,"cockpit");var ship=(Transform)Field(game,"pilot");
            float before=Vector3.Distance(ship.position,root.position);Vector3 cameraStart=camera.transform.position;
            Capture(game,index+"-before.png");Set(game,"throttle",1f);Step(game,200);
            float after=Vector3.Distance(ship.position,root.position);
            Require(before-after>200&&Vector3.Distance(cameraStart,camera.transform.position)>200,"Camera did not translate toward the body");
            Require(before/after>1.07f,"Body does not visibly grow during approach");Capture(game,index+"-approaching.png");
            int limit=0;
            while((int)Field(game,"celestialImpacts")==0&&limit++<1800)
            {
                // Clear any rock on the test line with the actual projectile system.
                if(Physics.SphereCast(ship.position,3,ship.forward,out var hit,90,1<<8)&&!ReferenceEquals(hit.collider,collider))
                    Call(game,"LaunchBolt",((Transform)Field(game,"muzzle")).position,(hit.point-((Transform)Field(game,"muzzle")).position).normalized,true,60,false,true);
                Step(game,1);
            }
            Require((int)Field(game,"celestialImpacts")>0,"Manual flight never reaches a surface: "+name);
            Require(Vector3.Distance(ship.position,root.position)>=radius+1.25f,"Ship passed inside planet: "+name);
            Require((int)Field(game,"hull")+(int)Field(game,"shield")<160,"Surface collision caused no damage");
            Capture(game,index+"-impact.png");Log($"PASS {name}: separation {before:0} → {after:0} m in 4 seconds; physical impact; camera moves with ship");
        }
        static void VerifyFlyPast()
        {
            var game=NewGame(true);var ship=(Transform)Field(game,"pilot");var earth=(Transform)Field(game,"planetBody");
            Capture(game,"flypast-before.png");Set(game,"throttle",1f);Step(game,660);
            Require(ship.InverseTransformPoint(earth.position).z< -200,"Earth follows the camera or never passes behind");
            Capture(game,"flypast-after.png");Log("PASS Earth passes behind the cockpit during forward manual thrust; no route/orbit autopilot");
        }
        static void Shoot(SectorFlight game,Vector3 point,bool identify,int count=5)
        {
            Physics.SyncTransforms();
            for(int i=0;i<count;i++)
            {
                var muzzle=(Transform)Field(game,"muzzle");Call(game,"LaunchBolt",muzzle.position,(point-muzzle.position).normalized,true,60,false,identify);
                for(int frame=0;frame<110;frame++)Call(game,"TickBolts",.02f);
            }
        }
        static void VerifyPrimeAndWeapons()
        {
            var game=NewGame(false);var ship=(Transform)Field(game,"pilot");
            var enemies=(IList)Field(game,"opponents");int start=enemies.Count;
            var enemy=enemies[1];
            for(int i=0;i<60;i++)Call(game,"FlyOpponent",enemy,.05f);
            bool returnedFire=false;foreach(var bolt in (IList)Field(game,"bolts"))returnedFire|=!(bool)Field(bolt,"player");
            Require(returnedFire,"Enemy never fires back: distance="+Vector3.Distance(ship.position,((Transform)Field(enemy,"body")).position)+" angle="+Vector3.Angle(((Transform)Field(enemy,"body")).forward,ship.position-((Transform)Field(enemy,"body")).position)+" cooldown="+Field(enemy,"cooldown"));
            var enemyBody=(Transform)Field(enemy,"body");Shoot(game,enemyBody.position,true);
            Require(enemies.Count<start,"Real shots did not destroy enemy");
            var rock=GameObject.CreatePrimitive(PrimitiveType.Sphere);rock.transform.position=ship.position+ship.forward*90;rock.transform.localScale=Vector3.one*12;rock.layer=8;
            Call(game,"RegisterObstacle",rock,12f,false,Vector3.zero);Physics.SyncTransforms();Shoot(game,rock.transform.position,true);
            Require(!rock.activeSelf&&(int)Field(game,"destroyedHazards")>0,"Real shots did not destroy obstacle");
            var signals=(IList)Field(game,"primeSignals");var first=signals[0];Shoot(game,((Transform)Field(first,"Body")).position,false);
            var report=(PrimeFlightReport)Field(game,"primeReport");Require(report.Answers.Count==0,"Automatic shots solved a prime for player");
            Shoot(game,((Transform)Field(first,"Body")).position,true);Require(report.Correct==1,"13 was not correctly identified");
            Shoot(game,((Transform)Field(signals[1],"Body")).position,true);Require(report.Wrong==1,"15 was not recorded as composite");
            Shoot(game,((Transform)Field(signals[2],"Body")).position,true);Require(report.Correct==2,"17 was not correctly identified");
            Call(game,"WinMission");Require(!(bool)Field(game,"won"),"Mission ended before required combat/prime objectives");
            // Isolate encounter gates from piloting; actual free thrust/collisions are checked above.
            ClearSquad(game);
            Set(game,"journeyLeg",2);Call(game,"TickCombat",.02f);Require((int)Field(game,"reinforcementCount")==1,"First reinforcement gate missing");ClearSquad(game);
            Set(game,"journeyLeg",3);Call(game,"TickCombat",.02f);Require((int)Field(game,"reinforcementCount")==2,"Second reinforcement gate missing");ClearSquad(game);
            Set(game,"journeyLeg",5);Call(game,"TickCombat",.02f);Require((bool)Field(game,"bossDeployed"),"Commander did not deploy");ClearSquad(game);
            Require((bool)Field(game,"commanderDefeated")&&!(bool)Field(game,"won"),"Missing primes should prevent extraction");
            Set(game,"throttle",1f);Step(game,420);Set(game,"throttle",0f);
            Shoot(game,((Transform)Field(signals[4],"Body")).position,true,12);Require(report.Correct==3,"Third prime could not be recovered after flying onward");
            Set(game,"journeyLeg",7);Call(game,"WinMission");Require((bool)Field(game,"won"),"Mission never finishes after all objectives");
            Require(report.Completed&&report.Missed.Count==5&&report.Accuracy==75,"Prime report totals incorrect");
            var progress=(CampaignProgress)Field(game,"progress");Require(progress.unlocked==1&&progress.primeStars[0]==2,"Prime mastery/unlock not recorded");
            var restored=JsonUtility.FromJson<CampaignProgress>(PlayerPrefs.GetString(Save));restored.Validate();
            Require(restored.lastPrimeReport.Correct==3&&restored.lastPrimeReport.Wrong==1,"Persistent identification report lost");
            File.WriteAllText(Path.Combine(Output,"prime-report.json"),JsonUtility.ToJson(report,true));
            Log("PASS enemy fires back; real projectiles destroy ships/rocks; auto shots cannot answer; all battle stages; 13/17/19 correct, 15 composite; report, medal and next mission saved");
        }
        static void ClearSquad(SectorFlight game)
        {
            var enemies=(IList)Field(game,"opponents");int tries=0;
            while(enemies.Count>0&&tries++<30)
            {
                object target=null;foreach(var enemy in enemies)if(!(bool)Field(enemy,"boss")){target=enemy;break;}
                if(target==null)target=enemies[0];Shoot(game,((Transform)Field(target,"body")).position,true,12);
            }
            Require(enemies.Count==0,"Squad cannot be defeated with projectiles");
        }
        static void Capture(SectorFlight game,string name)
        {
            var camera=(Camera)Field(game,"cockpit");var target=RenderTexture.GetTemporary(1280,720,24);var old=RenderTexture.active;
            try
            {
                camera.targetTexture=target;camera.aspect=1280f/720;Set(game,"displayRefresh",0f);Call(game,"RenderConsole");camera.Render();RenderTexture.active=target;
                var copy=new Texture2D(1280,720,TextureFormat.RGB24,false);copy.ReadPixels(new Rect(0,0,1280,720),0,0);copy.Apply();
                File.WriteAllBytes(Path.Combine(Output,name),copy.EncodeToPNG());UnityEngine.Object.DestroyImmediate(copy);
            }
            finally{camera.targetTexture=null;RenderTexture.active=old;RenderTexture.ReleaseTemporary(target);}
        }
    }
}
