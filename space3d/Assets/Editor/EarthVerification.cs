using System;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class EarthVerification
    {
        static string outputRoot;
        static void SaveFrame(Camera camera,string name,int width=1280,int height=720)
        {
            var previous=RenderTexture.active;var oldTarget=camera.targetTexture;float oldAspect=camera.aspect;
            var target=RenderTexture.GetTemporary(width,height,24,RenderTextureFormat.ARGB32);
            try
            {
                camera.targetTexture=target;camera.aspect=(float)width/height;camera.Render();RenderTexture.active=target;
                var copy=new Texture2D(width,height,TextureFormat.RGB24,false);
                try {copy.ReadPixels(new Rect(0,0,width,height),0,0);copy.Apply();File.WriteAllBytes(Path.Combine(outputRoot,name),copy.EncodeToPNG());}
                finally {UnityEngine.Object.DestroyImmediate(copy);}
            }
            finally {camera.targetTexture=oldTarget;camera.aspect=oldAspect;RenderTexture.active=previous;RenderTexture.ReleaseTemporary(target);}
        }
        static void VerifyRoadAttack(EarthOperations game)
        {
            game.Open(0,null);const BindingFlags access=BindingFlags.Instance|BindingFlags.NonPublic;var type=typeof(EarthOperations);
            type.GetMethod("StartOperation",access).Invoke(game,null);
            var run=(EarthRun)type.GetField("run",access).GetValue(game);run.Speed=42;run.Distance=300;
            type.GetField("throttle",access).SetValue(game,1f);type.GetField("nextTraffic",access).SetValue(game,9999f);
            type.GetMethod("SpawnPursuer",access).Invoke(game,null);
            var pursuit=(RoadPursuit)type.GetField("pursuit",access).GetValue(game);pursuit.Deployed=pursuit.Waves;
            var contacts=(System.Collections.IList)type.GetField("contacts",access).GetValue(game);
            foreach(object c in contacts)
            {
                var ct=c.GetType();if(!(bool)ct.GetField("Active").GetValue(c)||(int)ct.GetField("Kind").GetValue(c)!=3) continue;
                ct.GetField("Position").SetValue(c,new Vector3(0,0,-35));ct.GetField("FireAt").SetValue(c,0f);
            }
            foreach(var sound in game.GetComponents<AudioSource>()) sound.mute=true;
            for(int tick=0;tick<650;tick++)
            {
                type.GetMethod("FixedUpdate",access).Invoke(game,null);
                if(tick%20==0) type.GetMethod("UpdatePresentation",access).Invoke(game,new object[]{.4f});
                if(tick==40) type.GetMethod("UpdatePresentation",access).Invoke(game,new object[]{0f});
                if(tick==40) SaveFrame((Camera)type.GetField("view",access).GetValue(game),"Road-Attack.png");
            }
            if(run.Hull>=100||pursuit.Defeated<1||!pursuit.Clear) throw new InvalidOperationException("Road attack/ally counterattack/escape failed: hull="+run.Hull+" defeated="+pursuit.Defeated+" clear="+pursuit.Clear);
            Debug.Log("Road hostile fire, allied counterattack and escape passed: hull="+run.Hull+" defeated="+pursuit.Defeated);
        }

        static void VerifyReturn(EarthOperations game)
        {
            game.Open(0,null);const BindingFlags access=BindingFlags.Instance|BindingFlags.NonPublic;var type=typeof(EarthOperations);
            type.GetMethod("StartOperation",access).Invoke(game,null);
            foreach(var sound in game.GetComponents<AudioSource>()) sound.mute=true;
            var run=(EarthRun)type.GetField("run",access).GetValue(game);run.Distance=run.Operation.Distance+60;run.Speed=20;run.Hull=83;run.Score=211;run.Kills=3;
            var pursuit=(RoadPursuit)type.GetField("pursuit",access).GetValue(game);pursuit.Deployed=pursuit.Waves;pursuit.QuietTime=10;
            type.GetField("nextTraffic",access).SetValue(game,999999f);
            var camera=(Camera)type.GetField("view",access).GetValue(game);bool captured=false;
            for(int tick=0;tick<12000&&!run.Ended;tick++)
            {
                bool secondApproach=run.Distance>run.Operation.Distance+500&&run.Road.Approach;
                float remaining=run.ArrivalRemaining;
                bool brake=secondApproach&&(run.Speed>Mathf.Sqrt(Mathf.Max(0,(remaining-7)*20))||remaining<18);
                float target=secondApproach&&remaining<180?24:0;
                var position=(Vector3)type.GetField("playerPosition",access).GetValue(game);
                type.GetField("throttle",access).SetValue(game,brake?0f:1f);type.GetField("brakeInput",access).SetValue(game,brake?1f:0f);
                type.GetField("filtered",access).SetValue(game,new Vector2(Mathf.Clamp((target-position.x)*.5f,-1,1),0));
                type.GetMethod("FixedUpdate",access).Invoke(game,null);
                if(tick%20==0) type.GetMethod("UpdatePresentation",access).Invoke(game,new object[]{.4f});
                if(!captured&&!run.Road.Approach&&run.Road.Yaw< -45&&run.Road.Yaw> -140)
                {
                    type.GetMethod("UpdatePresentation",access).Invoke(game,new object[]{0f});SaveFrame(camera,"Return-Drive.png");captured=true;
                }
            }
            if(!run.Won||run.Hull!=83||run.Kills!=3||run.Distance<run.Operation.Distance+1000||!captured)
                throw new InvalidOperationException("Return trip failed: distance="+run.Distance+" hull="+run.Hull+" won="+run.Won);
            Debug.Log("Missed entrance, physical return and successful second approach passed without losing mission state: distance="+run.Distance+" hull="+run.Hull+" score="+run.Score);
        }

        static void VerifyRoadBonuses(EarthOperations game)
        {
            game.Open(0,null);const BindingFlags access=BindingFlags.Instance|BindingFlags.NonPublic;var type=typeof(EarthOperations);
            var contacts=(System.Collections.IList)type.GetField("contacts",access).GetValue(game);
            foreach(object c in contacts) if((int)c.GetType().GetField("Kind").GetValue(c)==1) throw new InvalidOperationException("Road collectible pool should be absent");
            var run=(EarthRun)type.GetField("run",access).GetValue(game);
            var bonus=(RoadBonuses)type.GetField("roadBonus",access).GetValue(game);
            for(int i=0;i<3;i++) bonus.Pass(2.5f,10,false);
            type.GetMethod("Hurt",access).Invoke(game,new object[]{9f,true});
            if(run.Hull!=100||bonus.Absorbed!=1) throw new InvalidOperationException("Earned defense did not absorb hostile fire");
            type.GetMethod("Hurt",access).Invoke(game,new object[]{18f,false});
            if(run.Hull!=82) throw new InvalidOperationException("Defense incorrectly removed collision damage");
            Debug.Log("Road collectible removal, earned projectile defense and physical collision damage passed");
        }

        static void VerifyRoute(EarthOperations game,int stage)
        {
            const BindingFlags access=BindingFlags.Instance|BindingFlags.NonPublic;
            var type=typeof(EarthOperations);
            var run=(EarthRun)type.GetField("run",access).GetValue(game);
            type.GetMethod("StartOperation",access).Invoke(game,null);
            type.GetField("autoFire",access).SetValue(game,true);
            var contacts=(System.Collections.IList)type.GetField("contacts",access).GetValue(game);
            var fixedStep=type.GetMethod("FixedUpdate",access);
            var presentation=type.GetMethod("UpdatePresentation",access);
            for(int tick=0;tick<15000&&!run.Ended;tick++)
            {
                var position=(Vector3)type.GetField("playerPosition",access).GetValue(game);
                float wantedX=0,wantedY=0,nearest=10000;
                foreach(object c in contacts)
                {
                    var ct=c.GetType();
                    if(!(bool)ct.GetField("Active").GetValue(c)||(int)ct.GetField("Kind").GetValue(c)!=1) continue;
                    var target=(Vector3)ct.GetField("Position").GetValue(c);
                    if(target.z<5||target.z>=nearest) continue;
                    nearest=target.z;wantedX=target.x;
                    float baseline=(float)type.GetProperty("BaseAltitude",access).GetValue(game,null);
                    wantedY=target.y-baseline;
                }
                if(stage<2)
                {
                    float remaining=stage<2?run.ArrivalRemaining:run.Operation.Distance-run.Distance;
                    bool brake=run.Speed>Mathf.Sqrt(Mathf.Max(0,(remaining-7)*20)) || remaining<18;
                    type.GetField("throttle",access).SetValue(game,brake?0f:1f);
                    type.GetField("brakeInput",access).SetValue(game,brake?1f:0f);
                    type.GetField("supportRequested",access).SetValue(game,true);

                    if(run.Data>=EarthCampaign.For(stage).DataNeeded) wantedX=position.x<=0?-7.5f:7.5f;
                    float bestCost=float.PositiveInfinity,bestLane=wantedX;
                    foreach(float lane in new[]{-7.5f,0f,7.5f})
                    {
                        float cost=Mathf.Abs(lane-wantedX)*.4f+Mathf.Abs(lane-position.x)*.2f;
                        foreach(object c in contacts)
                        {
                            var ct=c.GetType();if(!(bool)ct.GetField("Active").GetValue(c)||(int)ct.GetField("Kind").GetValue(c)!=0) continue;
                            var obstacle=(Vector3)ct.GetField("Position").GetValue(c);
                            if(obstacle.z < -8 || obstacle.z>75) continue;
                            if(Mathf.Abs(obstacle.x-lane)<2.4f) cost+=(80-Mathf.Max(0,obstacle.z))*10;
                            if(Mathf.Abs(obstacle.z)<25&&EarthRoad.SweepsSide(position.x,lane,obstacle.x,2.1f)) cost+=800;
                        }
                        if(cost<bestCost) {bestCost=cost;bestLane=lane;}
                    }
                    wantedX=remaining<180?24:remaining<400?7.5f:bestLane;
                }
                type.GetField("filtered",access).SetValue(game,new Vector2(Mathf.Clamp((wantedX-position.x)*.5f,-1,1),Mathf.Clamp((wantedY-position.y)*.5f,-1,1)));
                fixedStep.Invoke(game,null);
                if(tick%20==0) presentation.Invoke(game,new object[]{.4f});
            }
            if(stage<2&&run.Won&&((Vector3)type.GetField("playerPosition",access).GetValue(game)).x<20) throw new InvalidOperationException("Arrival remained on public road");
            if(!run.Won) throw new InvalidOperationException("Autopilot failed operation "+stage+": hull="+run.Hull+" data="+run.Data+" kills="+run.Kills+" distance="+run.Distance);
            Debug.Log("Earth playable route passed: "+(stage+1)+" hull="+run.Hull+" data="+run.Data+" kills="+run.Kills);
        }

        static void VerifySolidTraffic(EarthOperations game)
        {
            game.Open(0,null);
            foreach(var sound in game.GetComponents<AudioSource>()) sound.mute=true;
            const BindingFlags access=BindingFlags.Instance|BindingFlags.NonPublic;
            var type=typeof(EarthOperations);var run=(EarthRun)type.GetField("run",access).GetValue(game);
            type.GetMethod("StartOperation",access).Invoke(game,null);
            run.Speed=32;type.GetField("throttle",access).SetValue(game,1f);
            type.GetField("nextTraffic",access).SetValue(game,9999f);
            type.GetMethod("SpawnContact",access).Invoke(game,new object[]{0});
            var contacts=(System.Collections.IList)type.GetField("contacts",access).GetValue(game);
            object obstacle=null;
            foreach(object c in contacts)
                if((bool)c.GetType().GetField("Active").GetValue(c)&&(int)c.GetType().GetField("Kind").GetValue(c)==0) {obstacle=c;break;}
            var field=obstacle.GetType().GetField("Position");field.SetValue(obstacle,new Vector3(0,0,8));
            for(int i=0;i<150;i++) type.GetMethod("FixedUpdate",access).Invoke(game,null);
            var position=(Vector3)field.GetValue(obstacle);
            if(run.Hull>=100||position.z<4.6f||run.Speed>8.01f||!(bool)obstacle.GetType().GetField("Active").GetValue(obstacle))
                throw new InvalidOperationException("Solid traffic failed: hull="+run.Hull+" z="+position.z+" speed="+run.Speed);
            Debug.Log("Earth solid bumper collision passed: hull="+run.Hull+" clearance="+position.z+" speed="+run.Speed);
            game.Open(0,null);run=(EarthRun)type.GetField("run",access).GetValue(game);run.Speed=0;
            type.GetField("throttle",access).SetValue(game,0f);type.GetMethod("StartOperation",access).Invoke(game,null);
            type.GetField("nextTraffic",access).SetValue(game,9999f);type.GetMethod("SpawnContact",access).Invoke(game,new object[]{0});
            contacts=(System.Collections.IList)type.GetField("contacts",access).GetValue(game);
            foreach(object c in contacts)
                if((bool)c.GetType().GetField("Active").GetValue(c)&&(int)c.GetType().GetField("Kind").GetValue(c)==0) {obstacle=c;break;}
            field=obstacle.GetType().GetField("Position");field.SetValue(obstacle,new Vector3(0,0,-8));
            for(int i=0;i<150;i++) type.GetMethod("FixedUpdate",access).Invoke(game,null);
            position=(Vector3)field.GetValue(obstacle);
            if(run.Hull>=100||position.z> -4.6f||run.Speed>.01f) throw new InvalidOperationException("Rear traffic crossed stopped player");
            Debug.Log("Earth rear collision and stationary brake passed: hull="+run.Hull+" clearance="+position.z);
        }

        [MenuItem("Prime War/Verificar e capturar prólogo terrestre")]
        public static void Capture()
        {
            if(EditorApplication.isPlaying) throw new InvalidOperationException("Saia do Play antes da verificação isolada.");
            string output=Environment.GetEnvironmentVariable("PPF_EARTH_CAPTURES");
            if(string.IsNullOrEmpty(output)) output=Path.GetFullPath("Builds/EarthVerification");
            Directory.CreateDirectory(output);outputRoot=output;
            Debug.Log("Game preview zoom API available: "+GamePreview.CanNormalizeZoom());
            foreach(string resource in new[]{"TerraSurface","TerraGlow","TerraSky","StellarPoint","CityFacade","VehicleScreen","RoadLabel"})
            {
                AssetDatabase.ImportAsset("Assets/Resources/"+resource+".shader",ImportAssetOptions.ForceUpdate);
                var shader=Resources.Load<Shader>(resource);
                if(shader==null||ShaderUtil.ShaderHasError(shader)) throw new InvalidOperationException("Shader error: "+resource);
            }
            bool oldFog=RenderSettings.fog;var oldMode=RenderSettings.fogMode;var oldColor=RenderSettings.fogColor;float oldDensity=RenderSettings.fogDensity;
            var oldAmbientMode=RenderSettings.ambientMode;var oldSky=RenderSettings.ambientSkyColor;
            var oldEquator=RenderSettings.ambientEquatorColor;var oldGround=RenderSettings.ambientGroundColor;
            var oldReflectionMode=RenderSettings.defaultReflectionMode;
#if UNITY_6000_0_OR_NEWER
            var oldReflection=RenderSettings.customReflectionTexture;
#else
            var oldReflection=RenderSettings.customReflection;
#endif
            float oldIntensity=RenderSettings.reflectionIntensity,oldShadowDistance=QualitySettings.shadowDistance;
            var oldShadows=QualitySettings.shadows;var oldResolution=QualitySettings.shadowResolution;int oldAA=QualitySettings.antiAliasing;
            var lights=UnityEngine.Object.FindObjectsOfType<Light>();var enabled=new bool[lights.Length];for(int i=0;i<lights.Length;i++) enabled[i]=lights[i].enabled;
            var oldTarget=RenderTexture.active;
            var gameObject=new GameObject("Verificação isolada do prólogo");
            try
            {
                var game=gameObject.AddComponent<EarthOperations>();
                VerifyReturn(game);
                VerifyRoadBonuses(game);
                VerifySolidTraffic(game);
                VerifyRoadAttack(game);
                const BindingFlags fields=BindingFlags.Instance|BindingFlags.NonPublic;
                for(int stage=0;stage<EarthCampaign.Count;stage++)
                {
                    game.Open(stage,null);
                    foreach(var sound in game.GetComponents<AudioSource>()) sound.mute=true;
                    VerifyRoute(game,stage);
                    if(stage<2)
                    {
                        var hub=(Transform)typeof(EarthOperations).GetField("hubInterior",fields).GetValue(game);
                        if(hub==null||!hub.gameObject.activeSelf) throw new InvalidOperationException("Missing secure building interior");
                        typeof(EarthOperations).GetMethod("UpdateStoryScene",fields).Invoke(game,new object[]{4f});
                        SaveFrame((Camera)typeof(EarthOperations).GetField("view",fields).GetValue(game),"SafeHouse-"+(stage+1).ToString("00")+".png");
                        Debug.Log("Road arrival and building story scene passed: "+(stage+1));
                    }
                    game.Open(stage,null);
                    var run=(EarthRun)typeof(EarthOperations).GetField("run",fields).GetValue(game);
                    run.Distance=stage==5?EarthCampaign.For(stage).Distance*.85f:150;
                    typeof(EarthOperations).GetMethod("UpdatePresentation",fields).Invoke(game,new object[]{0f});
                    var camera=(Camera)typeof(EarthOperations).GetField("view",fields).GetValue(game);
                    if(stage==0)
                    {
                        foreach(int remaining in new[]{550,350,240,200,100,10})
                        {
                            run.Distance=run.Operation.Distance-remaining;
                            typeof(EarthOperations).GetField("playerPosition",fields).SetValue(game,new Vector3(remaining>180?6:remaining>50?18:24,0,0));
                            typeof(EarthOperations).GetMethod("UpdatePresentation",fields).Invoke(game,new object[]{0f});
                            SaveFrame(camera,"Road-Access-"+remaining+".png");
                            if(remaining==240) SaveFrame(camera,"Signs-640.png",640,360);
                        }
                        run.Distance=150;typeof(EarthOperations).GetField("playerPosition",fields).SetValue(game,Vector3.zero);
                        typeof(EarthOperations).GetMethod("UpdatePresentation",fields).Invoke(game,new object[]{0f});
                    }
                    if(stage==0) SaveFrame(camera,"Street-Sample-640.png",640,360);
                    var target=RenderTexture.GetTemporary(1280,720,24,RenderTextureFormat.ARGB32);
                    try
                    {
                        camera.targetTexture=target;camera.aspect=1280f/720f;camera.Render();RenderTexture.active=target;
                        var image=new Texture2D(1280,720,TextureFormat.RGB24,false);
                        try
                        {
                            image.ReadPixels(new Rect(0,0,1280,720),0,0);image.Apply();
                            File.WriteAllBytes(Path.Combine(output,"Earth-"+(stage+1).ToString("00")+".png"),image.EncodeToPNG());
                        }
                        finally { UnityEngine.Object.DestroyImmediate(image); }
                    }
                    finally { camera.targetTexture=null;RenderTexture.active=oldTarget;RenderTexture.ReleaseTemporary(target); }
                }
                Debug.Log("Earth shaders and six operation captures passed: "+output);
            }
            finally
            {
                RenderSettings.defaultReflectionMode=oldReflectionMode;
#if UNITY_6000_0_OR_NEWER
                RenderSettings.customReflectionTexture=oldReflection;
#else
                RenderSettings.customReflection=oldReflection;
#endif
                RenderSettings.reflectionIntensity=oldIntensity;
                UnityEngine.Object.DestroyImmediate(gameObject);
                RenderSettings.ambientMode=oldAmbientMode;RenderSettings.ambientSkyColor=oldSky;RenderSettings.ambientEquatorColor=oldEquator;RenderSettings.ambientGroundColor=oldGround;
                QualitySettings.shadowDistance=oldShadowDistance;QualitySettings.shadows=oldShadows;QualitySettings.shadowResolution=oldResolution;QualitySettings.antiAliasing=oldAA;
                for(int i=0;i<lights.Length;i++) if(lights[i]) lights[i].enabled=enabled[i];
                RenderSettings.fog=oldFog;RenderSettings.fogMode=oldMode;RenderSettings.fogColor=oldColor;RenderSettings.fogDensity=oldDensity;
                RenderTexture.active=oldTarget;
            }
        }
    }
}
