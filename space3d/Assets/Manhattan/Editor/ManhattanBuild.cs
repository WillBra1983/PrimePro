using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public static class ManhattanBuild
    {
        const string Scene = "Assets/Manhattan/ManhattanDrive.unity";
        const string SpaceScene="Assets/SectorEntry.unity";
        [MenuItem("Prime War/Manhattan/Compilar campanha completa Windows")]
        public static void Windows() => Build(BuildTarget.StandaloneWindows64,"Builds/Manhattan/Windows/OperacaoManhattan.exe");
        [MenuItem("Prime War/Manhattan/Configurar cenas da campanha")]
        public static void ConfigureCampaign()
        {
            var scenes=new System.Collections.Generic.List<EditorBuildSettingsScene> {new EditorBuildSettingsScene(Scene,true),new EditorBuildSettingsScene(SpaceScene,true)};
            foreach(var existing in EditorBuildSettings.scenes)if(existing.path!=Scene&&existing.path!=SpaceScene)scenes.Add(existing);
            EditorBuildSettings.scenes=scenes.ToArray();
        }
        [MenuItem("Prime War/Manhattan/Abrir cena")]
        public static void Open()
        {
            if(EditorApplication.isPlayingOrWillChangePlaymode)
            {
                EditorApplication.playModeStateChanged -= OpenAfterPlayMode;
                EditorApplication.playModeStateChanged += OpenAfterPlayMode;
                EditorApplication.isPlaying = false;
                return;
            }
            if(EditorSceneManager.SaveCurrentModifiedScenesIfUserWantsTo()) EditorSceneManager.OpenScene(Scene);
        }
        static void OpenAfterPlayMode(PlayModeStateChange state)
        {
            if(state != PlayModeStateChange.EnteredEditMode) return;
            EditorApplication.playModeStateChanged -= OpenAfterPlayMode;
            EditorApplication.delayCall += Open;
        }
        [MenuItem("Prime War/Manhattan/Build Android APK")]
        public static void Android() => Build(BuildTarget.Android,"Builds/Manhattan/Android/Manhattan.apk");
        [MenuItem("Prime War/Manhattan/Build Android AAB")]
        public static void AndroidAppBundle() => Build(BuildTarget.Android,"Builds/Manhattan/Android/Manhattan.aab",true);
        [MenuItem("Prime War/Manhattan/Exportar iOS Xcode")]
        public static void IOS() => Build(BuildTarget.iOS,"Builds/Manhattan/iOS");
        [MenuItem("Prime War/Manhattan/Capturar visão do motorista")]
        public static void CaptureCurrent()
        {
            var game=UnityEngine.Object.FindFirstObjectByType<ManhattanDrive>();
            if(game==null||game.DriverCamera==null)
            {
                Debug.LogWarning("Inicie a cena Manhattan com Play antes de capturar.");return;
            }
            Capture(game);
            Debug.Log("Captura da câmera: "+Path.GetFullPath("Tests/Manhattan-Driver.png"));
        }
        static void Build(BuildTarget target,string path,bool appBundle=false)
        {
            var group=BuildPipeline.GetBuildTargetGroup(target);
            var namedTarget=UnityEditor.Build.NamedBuildTarget.FromBuildTargetGroup(group);
            if(!BuildPipeline.IsBuildTargetSupported(group,target)) throw new InvalidOperationException("Instale no Unity Hub o módulo de build para "+target);
            var orientation=PlayerSettings.defaultInterfaceOrientation;
            var backend=PlayerSettings.GetScriptingBackend(namedTarget);
            var architectures=PlayerSettings.Android.targetArchitectures;
            var previousIdentifier=PlayerSettings.GetApplicationIdentifier(namedTarget);
            var previousAndroidTarget=PlayerSettings.Android.targetSdkVersion;
            bool export=EditorUserBuildSettings.exportAsGoogleAndroidProject;
            bool bundle=EditorUserBuildSettings.buildAppBundle;
            try
            {
                PlayerSettings.defaultInterfaceOrientation=UIOrientation.LandscapeLeft;
                if(target==BuildTarget.Android||target==BuildTarget.iOS)PlayerSettings.SetApplicationIdentifier(namedTarget,"com.primeprofast.manhattan.dev");
                PlayerSettings.SetScriptingBackend(namedTarget,target==BuildTarget.StandaloneWindows64?ScriptingImplementation.Mono2x:ScriptingImplementation.IL2CPP);
                if(target==BuildTarget.Android)
                {
                    PlayerSettings.Android.targetArchitectures=AndroidArchitecture.ARM64;
                    PlayerSettings.Android.targetSdkVersion=(AndroidSdkVersions)35;
                    EditorUserBuildSettings.exportAsGoogleAndroidProject=false;
                    EditorUserBuildSettings.buildAppBundle=appBundle;
                }
                Directory.CreateDirectory(Path.GetDirectoryName(path));
                if(AssetDatabase.LoadAssetAtPath<SceneAsset>(SpaceScene)==null)throw new FileNotFoundException("Cena espacial ausente",SpaceScene);
                var report=BuildPipeline.BuildPlayer(new BuildPlayerOptions {scenes=new[]{Scene,SpaceScene},target=target,locationPathName=path,options=BuildOptions.Development});
                if(report.summary.result!=BuildResult.Succeeded) throw new InvalidOperationException("Build falhou: "+report.summary.result);
            }
            finally
            {
                PlayerSettings.defaultInterfaceOrientation=orientation;
                PlayerSettings.SetScriptingBackend(namedTarget,backend);
                PlayerSettings.Android.targetArchitectures=architectures;
                PlayerSettings.Android.targetSdkVersion=previousAndroidTarget;
                PlayerSettings.SetApplicationIdentifier(namedTarget,previousIdentifier);
                EditorUserBuildSettings.exportAsGoogleAndroidProject=export;
                EditorUserBuildSettings.buildAppBundle=bundle;
            }
        }
        public static void Validate()
        {
            foreach(string shaderName in new[]{"VehicleFinish","CityFacade","ManhattanSurface","ManhattanSky","ManhattanMirror","ManhattanText","ManhattanLit","ManhattanWindshield"})
            {
                var shader=Resources.Load<Shader>(shaderName);
                if(shader==null||ShaderUtil.ShaderHasError(shader))throw new Exception("Shader inválido: "+shaderName);
            }
            if(AssetDatabase.LoadAssetAtPath<SceneAsset>(Scene)==null) throw new Exception("Cena ausente");
            EditorSceneManager.OpenScene(Scene);
            typeof(PrimePro.Space3D.SectorFlight).GetMethod("Launch",System.Reflection.BindingFlags.Static|System.Reflection.BindingFlags.NonPublic).Invoke(null,null);
            if(UnityEngine.Object.FindFirstObjectByType<PrimePro.Space3D.CampaignEntry>()!=null)
                throw new Exception("A campanha não deve iniciar na cena Manhattan");
            var game=new GameObject("Validation").AddComponent<ManhattanDrive>();
            game.Initialize();
            typeof(ManhattanDrive).GetMethod("EnterFreeDrive",System.Reflection.BindingFlags.Instance|System.Reflection.BindingFlags.NonPublic).Invoke(game,null);
            if(game.Car==null||game.DriverCamera==null||game.Car.GetComponentsInChildren<WheelCollider>().Length!=4)
                throw new Exception("Carro/câmera/suspensão inválidos");
            game.ResetCar();
            if(Vector3.Distance(game.Car.position,new Vector3(4,1,-115))>.01f) throw new Exception("Reset inválido");
            if(UnityEngine.Object.FindObjectsByType<ManhattanTraffic>(FindObjectsSortMode.None).Length!=10) throw new Exception("Tráfego inválido");
            var previousMode=Physics.simulationMode;
            try
            {
                Physics.simulationMode=SimulationMode.Script;
                var fixedUpdate=typeof(ManhattanDrive).GetMethod("FixedUpdate",System.Reflection.BindingFlags.Instance|System.Reflection.BindingFlags.NonPublic);
                var power=typeof(ManhattanDrive).GetField("power",System.Reflection.BindingFlags.Instance|System.Reflection.BindingFlags.NonPublic);
                var brake=typeof(ManhattanDrive).GetField("brake",System.Reflection.BindingFlags.Instance|System.Reflection.BindingFlags.NonPublic);
                Physics.SyncTransforms();
                for(int i=0;i<100;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                var start=game.Car.position;
                game.Car.Sleep(); // Regression: pulling away after the car has settled must wake it.
                power.SetValue(game,1f);
                for(int i=0;i<160;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                float speed=game.Car.linearVelocity.magnitude;
                if(speed<2||game.Car.position.z<start.z+2) throw new Exception("Carro não acelera: "+speed+" m/s");
                power.SetValue(game,0f);brake.SetValue(game,1f);
                for(int i=0;i<150;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                if(game.Car.linearVelocity.magnitude>speed*.5f) throw new Exception("Freios insuficientes");
                Debug.Log("MANHATTAN PHYSICS PASSED: acceleration="+speed+" m/s, braking="+game.Car.linearVelocity.magnitude+" m/s");
                game.ResetCar();brake.SetValue(game,0f);Physics.SyncTransforms();
                for(int i=0;i<100;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                float reverseStart=game.Car.position.z;
                if(!game.SelectGear(DriveSelector.Reverse))throw new Exception("Ré não selecionada em repouso");
                power.SetValue(game,1f);
                for(int i=0;i<100;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                if(game.SignedSpeed> -1||game.Car.position.z>reverseStart-1)throw new Exception("Movimento em ré inválido");
                if(game.SelectGear(DriveSelector.Drive))throw new Exception("Troca D/R permitida em movimento");
                game.ResetCar();game.SelectGear(DriveSelector.Park);power.SetValue(game,1f);Physics.SyncTransforms();
                for(int i=0;i<100;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
                if(Mathf.Abs(game.Car.position.z+115)>.5f)throw new Exception("Park não imobiliza o carro");
                Debug.Log("MANHATTAN REVERSE/PARK PASSED");
                game.ResetCar();Physics.SyncTransforms();
                for(int i=0;i<100;i++) {fixedUpdate.Invoke(game,null);Physics.Simulate(.02f);}
            }
            finally {Physics.simulationMode=previousMode;}
            Capture(game);
            Debug.Log("MANHATTAN VALIDATION PASSED: scene, driver camera, rigidbody, four wheels, reset, ten traffic cars.");
            UnityEngine.Object.DestroyImmediate(game.gameObject);
        }
        static void Capture(ManhattanDrive game)
        {
            var oldTarget=game.DriverCamera.targetTexture;
            float oldAspect=game.DriverCamera.aspect;
            var target=RenderTexture.GetTemporary(1280,720,24);
            var oldActive=RenderTexture.active;
            try
            {
                game.DriverCamera.targetTexture=target;
                game.DriverCamera.aspect=1280f/720;
                game.DriverCamera.Render();RenderTexture.active=target;
                var image=new Texture2D(1280,720,TextureFormat.RGB24,false);
                try
                {
                    image.ReadPixels(new Rect(0,0,1280,720),0,0);image.Apply();
                    Directory.CreateDirectory("Tests");File.WriteAllBytes("Tests/Manhattan-Driver.png",image.EncodeToPNG());
                }
                finally {UnityEngine.Object.DestroyImmediate(image);}
            }
            finally {game.DriverCamera.targetTexture=oldTarget;game.DriverCamera.aspect=oldAspect;RenderTexture.active=oldActive;RenderTexture.ReleaseTemporary(target);}
        }
    }
}
