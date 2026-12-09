using System;
using System.IO;
using System.Reflection;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class OrbitalVisualVerification
    {
        static void Require(bool value,string message){if(!value)throw new InvalidOperationException(message);}
        public static void Earth() => CaptureStages(new[]{0,SpaceCampaign.Earth});
        public static void Capture() => CaptureStages(new[]{0,1,2,3,4,5,6,SpaceCampaign.Earth,SpaceCampaign.Last});
        static void CaptureStages(int[] stages)
        {
            if (!Application.isBatchMode) throw new InvalidOperationException("Use a separate batch editor for this capture.");
            string output = Environment.GetEnvironmentVariable("PPF_ORBITAL_CAPTURES");
            if (string.IsNullOrEmpty(output)) throw new InvalidOperationException("Set PPF_ORBITAL_CAPTURES.");
            Directory.CreateDirectory(output);
            FlightVerification.Run();
            foreach (string resource in new[] { "JourneySky", "PlanetLimb", "OrbitalSurface", "VehicleFinish", "StellarPoint" })
            {
                var shader = Resources.Load<Shader>(resource);
                if (shader == null || ShaderUtil.ShaderHasError(shader))
                    throw new InvalidOperationException("Orbital shader unavailable: " + resource);
            }

            var type = typeof(SectorFlight);
            const BindingFlags instance = BindingFlags.Instance | BindingFlags.NonPublic;
            foreach (int stage in stages)
            {
                EditorSceneManager.NewScene(NewSceneSetup.EmptyScene);
                var game = new GameObject("Visual QA").AddComponent<SectorFlight>();
                type.GetField("progress", instance).SetValue(game, new CampaignProgress { unlocked = SpaceCampaign.Last });
                type.GetMethod("SetupPresentation", instance).Invoke(game, null);
                type.GetMethod("OpenMission", instance).Invoke(game, new object[] { stage, false });
                foreach(var renderer in game.GetComponentsInChildren<Renderer>())
                    foreach(var mat in renderer.sharedMaterials)
                        Require(mat&&mat.shader&&mat.shader.isSupported&&mat.shader.name!="Hidden/InternalErrorShader","Missing scenic material: "+renderer.name);
                var route=(Vector3[])type.GetField("journeyPoints",instance).GetValue(game);
                var mission=(SectorMission)type.GetField("mission",instance).GetValue(game);
                Require(route.Length==7&&route[6].z>=4800,"Long route missing");
                Require(type.GetField("consoleKeys",instance).GetValue(game) is System.Collections.ICollection controls&&controls.Count==16,"Live flight controls missing");
                var pilot=(Transform)type.GetField("pilot",instance).GetValue(game);
                var world=(Transform)type.GetField("journeyRoot",instance).GetValue(game);
                if(mission.Landscape>=2)
                {
                    var stars=(Material)type.GetField("stellarPaint",instance).GetValue(game);
                    Require(stars.renderQueue>2500,"Skybox overwrites the stars");
                }
                if(mission.Landscape<2)
                {
                    Require(world.GetComponentInChildren<MeshCollider>()!=null,"Earth terrain missing");
                    Require(world.Find("Nuvens do percurso")!=null,"Clouds missing");
                }
                // Preserve real absolute positions through a floating-origin shift, including route landmarks.
                var endpoint=world.TransformPoint(route[6]);
                pilot.position=new Vector3(2800,10,3100);var shift=pilot.position;
                type.GetMethod("RebaseWorld",instance).Invoke(game,null);
                Require(pilot.position.sqrMagnitude<.001f&&Vector3.Distance(world.TransformPoint(route[6]),endpoint-shift)<.01f,"Floating-origin route drift");
                Physics.SyncTransforms();
                // Actual AI translation over 20 seconds must advance along the journey, not circle an axis.
                var contacts=(System.Collections.IList)type.GetField("opponents",instance).GetValue(game);
                var contact=contacts[0];var ct=contact.GetType();
                var body=(Transform)ct.GetField("body").GetValue(contact);
                body.position=world.TransformPoint(new Vector3(0,0,250));body.rotation=Quaternion.identity;
                float start=world.InverseTransformPoint(body.position).z;
                type.GetField("elapsed",instance).SetValue(game,10f);
                for(int i=0;i<400;i++)type.GetMethod("FlyOpponent",instance).Invoke(game,new object[]{contact,.05f});
                Require(world.InverseTransformPoint(body.position).z-start>250,"Pursuit stayed in a small arena");
                type.GetMethod("OpenMission",instance).Invoke(game,new object[]{stage,false});
                var camera = (Camera)type.GetField("cockpit", instance).GetValue(game);
                var target = RenderTexture.GetTemporary(1280, 720, 24, RenderTextureFormat.ARGB32);
                var previous = RenderTexture.active;
                try
                {
                    camera.targetTexture = target;
                    camera.aspect = 1280f / 720f;
                    type.GetMethod("RenderConsole", instance).Invoke(game, null);
                    var keys=(System.Collections.IList)type.GetField("consoleKeys",instance).GetValue(game);
                    foreach(var key in keys)
                    {
                        var keyBody=(Transform)key.GetType().GetField("Body").GetValue(key);
                        Vector3 pixel=camera.WorldToScreenPoint(keyBody.TransformPoint(new Vector3(0,0,-.02f)));
                        var hit=type.GetMethod("KeyAt",instance).Invoke(game,new object[]{new Vector2(pixel.x,pixel.y)});
                        Require(ReferenceEquals(key,hit),"Console control not reachable: "+keyBody.name);
                    }
                    camera.Render();
                    RenderTexture.active = target;
                    var copy = new Texture2D(1280, 720, TextureFormat.RGB24, false);
                    copy.ReadPixels(new Rect(0, 0, 1280, 720), 0, 0);
                    copy.Apply();
                    int pink=0;foreach(var c in copy.GetPixels32())if(c.r>220&&c.b>220&&c.g<60)pink++;
                    Require(pink<20,"Missing material visible in capture");
                    File.WriteAllBytes(Path.Combine(output, $"{SpaceCampaign.Label(stage)}.png"), copy.EncodeToPNG());
                    UnityEngine.Object.DestroyImmediate(copy);
                    if(mission.Landscape==2)
                    {
                        var earth=(Transform)type.GetField("planetBody",instance).GetValue(game);
                        Vector3 visible=camera.WorldToViewportPoint(earth.position+Vector3.up*earth.localScale.x*.38f);
                        Require(visible.z>0&&visible.y>.45f&&visible.y<1,"Earth hidden behind dashboard");
                        const string key="ppf.space3d.campaign.v1";
                        bool hadSave=PlayerPrefs.HasKey(key);string save=PlayerPrefs.GetString(key,"");
                        try
                        {
                            type.GetField("impactGrace",instance).SetValue(game,9999f);
                            type.GetField("routePilot",instance).SetValue(game,true);
                            int steps=0;
                            while((int)type.GetField("journeyLeg",instance).GetValue(game)<7&&steps++<14000)
                                type.GetMethod("FixedUpdate",instance).Invoke(game,null);
                            Require((int)type.GetField("journeyLeg",instance).GetValue(game)==7,"Earth route never reaches extraction");
                            double distance=(double)type.GetField("flightDistance",instance).GetValue(game);
                            Require(distance>4500,"Flight rotates without travelling");
                            File.AppendAllText(Path.Combine(output,"flight-results.txt"),$"{SpaceCampaign.Label(stage)}: {distance:0} m travelled, 7/7 route legs, all 16 console hit targets reachable\n");
                            type.GetMethod("CompleteJourneyCombat",instance).Invoke(game,null);
                            Require(!(bool)type.GetField("won",instance).GetValue(game),"Route-only flight bypassed the prime objective");
                        }
                        finally{if(hadSave)PlayerPrefs.SetString(key,save);else PlayerPrefs.DeleteKey(key);PlayerPrefs.Save();}
                    }
                }
                finally
                {
                    camera.targetTexture = null;
                    RenderTexture.active = previous;
                    RenderTexture.ReleaseTemporary(target);
                }
            }
            Directory.CreateDirectory(output);
            File.WriteAllText(Path.Combine(output,"result.txt"),"PASS: long routes, Earth terrain/clouds, 16 live commands, moving pursuit, floating origin and scenic shaders");
            Debug.Log("Journey world and live flight controls verification passed.");
        }
    }
}
