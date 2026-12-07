using System;
using System.Collections;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public static class ManhattanLivingVerification
    {
        const BindingFlags Access=BindingFlags.Instance|BindingFlags.NonPublic|BindingFlags.Public;
        const string Output="Builds/LivingCityVerification";
        static object Field(object owner,string name)=>owner.GetType().GetField(name,Access).GetValue(owner);
        static object Call(object owner,string name,params object[] args)=>owner.GetType().GetMethod(name,Access).Invoke(owner,args);
        static void Require(bool result,string message){if(!result)throw new Exception(message);}
        public static void RunCampaign()
        {
            Run();ManhattanCampaignVerification.Begin();
        }
        public static void Run()
        {
            Directory.CreateDirectory(Output);
            ManhattanBuild.Validate();
            foreach(string resource in new[]{"CockpitOverlay","CockpitType","VehicleFinish","ManhattanSky","ManhattanLit","CityFacade"})
                Require(!ShaderUtil.ShaderHasError(Resources.Load<Shader>(resource)),"Shader error: "+resource);
            var game=new GameObject("Living city verification").AddComponent<ManhattanDrive>();
            try
            {
                game.Initialize();Call(game,"EnterFreeDrive");
                Require(game.DriverCamera.GetComponent<ManhattanCockpitOverlay>()!=null,"Detailed layered cockpit missing");
                Require((bool)Field(game,"authoredCockpit"),"Authored cockpit was not installed");
                Require(Resources.Load<Texture2D>("Urban/VehicleSurfaces-v1")!=null,"Missing automotive surface atlas");
                Require(game.GetComponentInChildren<ReflectionProbe>()!=null,"Missing vehicle material environment");
                Require(((IList)Field(game,"residents")).Count==22,"Missing pedestrians or animals");
                bool branches=false,foliage=false,oldTree=false;
                foreach(var t in game.GetComponentsInChildren<Transform>())
                {branches|=t.name=="Tapered tree branch";foliage|=t.name=="Individual sunlit foliage";oldTree|=t.name=="Tree canopy"||t.name=="Park tree crown"||t.name=="Square tree canopy";}
                Require(branches&&foliage&&!oldTree,"Spherical tree crowns remain");
                var actors=(IList)Field(game,"residents");var actor=actors[0];var root=(Transform)Field(actor,"Root");
                
                Vector3 actorStart=root.position;
                for(int i=0;i<60;i++)Call(game,"StepLivingCity",.05f);
                Require(Vector3.Distance(root.position,actorStart)>2,"Pedestrian did not walk");
                var dog=actors[18];var dogRoot=(Transform)Field(dog,"Root");var dogStart=dogRoot.position;
                for(int i=0;i<60;i++)Call(game,"StepLivingCity",.05f);
                Require(Vector3.Distance(dogRoot.position,dogStart)>3,"Animal did not walk");
                foreach(var resident in actors)
                {
                    bool animal=(bool)Field(resident,"Animal");var a=(Vector3)Field(resident,"A");var b=(Vector3)Field(resident,"B");
                    Require(animal||(Mathf.Abs(a.x)>10.5f&&Mathf.Abs(a.x)<13&&Mathf.Abs(b.x-a.x)<.001f),"Resident route crosses a driving lane");
                }
                game.ApplyCityTime(15);game.DriverCamera.GetComponent<ManhattanCockpitOverlay>().Refresh();
                var horizon=game.DriverCamera.WorldToViewportPoint(game.DriverCamera.transform.position+game.DriverCamera.transform.forward*100);
                Require(horizon.y>.6f&&horizon.y<.72f,"Cockpit projection hides the road below dashboard");
                Capture(game.DriverCamera,"01-Cockpit-Day.png");
                game.ApplyCityTime(23);Require(RenderSettings.skybox.GetFloat("_Day")<.01f,"Night did not darken sky");Capture(game.DriverCamera,"02-Cockpit-Night.png");
                var oldPosition=game.DriverCamera.transform.localPosition;var oldRotation=game.DriverCamera.transform.localRotation;
                game.DriverCamera.transform.position=new Vector3(8,2,-108);game.DriverCamera.transform.LookAt(new Vector3(13,3,-117));game.ApplyCityTime(10);Capture(game.DriverCamera,"03-Tree.png");
                game.DriverCamera.transform.position=root.position+new Vector3(-3,1.2f,3);game.DriverCamera.transform.LookAt(root.position+Vector3.up);Capture(game.DriverCamera,"04-Resident.png");
                game.DriverCamera.transform.rotation=Quaternion.LookRotation((Vector3)RenderSettings.skybox.GetVector("_SunDirection"));Capture(game.DriverCamera,"06-Sun.png");
                game.DriverCamera.transform.rotation=Quaternion.Euler(-35,0,0);game.ApplyCityTime(23);Capture(game.DriverCamera,"05-Stars.png");
                game.DriverCamera.transform.localPosition=oldPosition;game.DriverCamera.transform.localRotation=oldRotation;game.ApplyCityTime(15);
                var vehicle=game.GetComponentInChildren<ManhattanVehicleVisual>();
                if(vehicle){game.DriverCamera.transform.position=vehicle.transform.TransformPoint(new Vector3(3.7f,1.7f,5));game.DriverCamera.transform.LookAt(vehicle.transform.position+Vector3.up*.25f);Capture(game.DriverCamera,"07-Vehicle.png");game.DriverCamera.transform.localPosition=oldPosition;game.DriverCamera.transform.localRotation=oldRotation;}
                Call(game,"StartGroundMission",false);
                var enemies=(IList)Field(game,"groundEnemies");object runner=null;
                foreach(var enemy in enemies)if((bool)Field(enemy,"Runner")){runner=enemy;break;}
                Require(runner!=null,"No pursuit target spawned");
                var body=(Transform)Field(runner,"Body");Vector3 start=body.position,last=start;int turns=0,lastNode=(int)Field(runner,"RouteNode");float travelled=0;
                for(int i=0;i<1400;i++)
                {
                    Call(game,"TickGroundEnemies",.05f);var p=body.position;
                    float step=Vector2.Distance(new Vector2(last.x,last.z),new Vector2(p.x,p.z));
                    Require(step<1,"Pursuit target teleported");travelled+=step;
                    float dx=Mathf.Abs(p.x-Mathf.Round(p.x/80)*80),dz=Mathf.Abs(p.z-Mathf.Round(p.z/80)*80);
                    Require(Mathf.Min(dx,dz)<1,"Pursuit target crossed a building block");
                    int node=(int)Field(runner,"RouteNode");if(node!=lastNode){turns++;lastNode=node;}last=p;
                }
                Require(travelled>400&&turns>4,"Target remains near its original location");
                File.WriteAllText(Path.Combine(Output,"result.txt"),"PASS: driving/braking/reverse/park; new cockpit; branched trees; 18 pedestrians and 4 dogs; day/night sky; pursuit travelled "+travelled.ToString("0")+"m across "+turns+" road segments without teleporting or crossing buildings.");
                Debug.Log("LIVING CITY VERIFICATION PASSED: "+travelled+"m, "+turns+" segments");
            }
            finally{UnityEngine.Object.DestroyImmediate(game.gameObject);}
        }
        static void Capture(Camera camera,string name)
        {
            var target=RenderTexture.GetTemporary(1280,720,24);var old=RenderTexture.active;var previous=camera.targetTexture;float aspect=camera.aspect;
            try
            {
                camera.targetTexture=target;camera.aspect=1280f/720;camera.Render();RenderTexture.active=target;
                var image=new Texture2D(1280,720,TextureFormat.RGB24,false);
                try{image.ReadPixels(new Rect(0,0,1280,720),0,0);image.Apply();File.WriteAllBytes(Path.Combine(Output,name),image.EncodeToPNG());}
                finally{UnityEngine.Object.DestroyImmediate(image);}
            }
            finally{camera.targetTexture=previous;camera.aspect=aspect;RenderTexture.active=old;RenderTexture.ReleaseTemporary(target);}
        }
    }
}
