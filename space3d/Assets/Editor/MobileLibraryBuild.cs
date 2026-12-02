using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class MobileLibraryBuild
    {
        public static void Export()
        {
            var target=NamedBuildTarget.Android;
            bool export=EditorUserBuildSettings.exportAsGoogleAndroidProject,bundle=EditorUserBuildSettings.buildAppBundle;
            var backend=PlayerSettings.GetScriptingBackend(target);
            var entry=PlayerSettings.Android.applicationEntry;
            var architecture=PlayerSettings.Android.targetArchitectures;
            var orientation=PlayerSettings.defaultInterfaceOrientation;
            var minimum=PlayerSettings.Android.minSdkVersion;
            var sdk=PlayerSettings.Android.targetSdkVersion;
            try
            {
                PlayerSettings.Android.applicationEntry=AndroidApplicationEntry.Activity;
                PlayerSettings.Android.targetArchitectures=AndroidArchitecture.ARM64;
                PlayerSettings.Android.minSdkVersion=AndroidSdkVersions.AndroidApiLevel25;
                PlayerSettings.Android.targetSdkVersion=(AndroidSdkVersions)35;
                PlayerSettings.defaultInterfaceOrientation=UIOrientation.LandscapeLeft;
                PlayerSettings.SetScriptingBackend(target,ScriptingImplementation.IL2CPP);
                EditorUserBuildSettings.exportAsGoogleAndroidProject=true;EditorUserBuildSettings.buildAppBundle=false;
                var report=BuildPipeline.BuildPlayer(new BuildPlayerOptions {
                    scenes=new[]{"Assets/SectorEntry.unity","Assets/Manhattan/ManhattanDrive.unity"},
                    target=BuildTarget.Android,locationPathName="Builds/AndroidLibrary",options=BuildOptions.AcceptExternalModificationsToPlayer});
                if(report.summary.result!=BuildResult.Succeeded)throw new InvalidOperationException("Unity library export failed: "+report.summary.result);
                if(!File.Exists("Builds/AndroidLibrary/unityLibrary/build.gradle"))throw new IOException("unityLibrary missing after export");
            }
            finally
            {
                PlayerSettings.Android.applicationEntry=entry;PlayerSettings.Android.targetArchitectures=architecture;
                PlayerSettings.Android.minSdkVersion=minimum;PlayerSettings.Android.targetSdkVersion=sdk;
                PlayerSettings.defaultInterfaceOrientation=orientation;PlayerSettings.SetScriptingBackend(target,backend);
                EditorUserBuildSettings.exportAsGoogleAndroidProject=export;EditorUserBuildSettings.buildAppBundle=bundle;
            }
        }
    }
}
