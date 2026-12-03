using System;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class MobileIOSBuild
    {
        public static void Export()
        {
            ValidateRuntimeAssets();
            var target=NamedBuildTarget.iOS;
            var backend=PlayerSettings.GetScriptingBackend(target);
            var minimum=PlayerSettings.iOS.targetOSVersionString;
            var sdk=PlayerSettings.iOS.sdkVersion;
            var orientation=PlayerSettings.defaultInterfaceOrientation;
            var stripEngineCode=PlayerSettings.stripEngineCode;
            try
            {
                PlayerSettings.SetScriptingBackend(target,ScriptingImplementation.IL2CPP);
                PlayerSettings.iOS.targetOSVersionString="16.0";
                PlayerSettings.iOS.sdkVersion=iOSSdkVersion.DeviceSDK;
                PlayerSettings.defaultInterfaceOrientation=UIOrientation.LandscapeLeft;
                // Worlds create built-in primitives at runtime. Native stripping cannot
                // infer the colliders required internally by CreatePrimitive on iOS.
                PlayerSettings.stripEngineCode=false;
                var report=BuildPipeline.BuildPlayer(new BuildPlayerOptions {
                    scenes=new[]{"Assets/SectorEntry.unity","Assets/Manhattan/ManhattanDrive.unity"},
                    target=BuildTarget.iOS,locationPathName="Builds/iOSLibrary",options=BuildOptions.None});
                if(report.summary.result!=BuildResult.Succeeded)throw new InvalidOperationException("iOS Unity export failed: "+report.summary.result);
            }
            finally
            {
                PlayerSettings.SetScriptingBackend(target,backend);
                PlayerSettings.iOS.targetOSVersionString=minimum;PlayerSettings.iOS.sdkVersion=sdk;
                PlayerSettings.defaultInterfaceOrientation=orientation;
                PlayerSettings.stripEngineCode=stripEngineCode;
                AssetDatabase.SaveAssets();
            }
        }
        public static void ValidateRuntimeAssets()
        {
            const string path="Assets/Resources/Fonts/Inter-Regular.ttf";
            var font=AssetDatabase.LoadAssetAtPath<Font>(path);
            var importer=AssetImporter.GetAtPath(path) as TrueTypeFontImporter;
            if(font==null||importer==null||!importer.includeFontData)
                throw new InvalidOperationException("A fonte embarcada precisa conter seus dados no build: "+path);
        }
    }
}
