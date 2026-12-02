using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build.Reporting;

namespace PrimePro.Space3D
{
    public static class SectorBuild
    {
        const string SceneFile = "Assets/SectorEntry.unity";

        [MenuItem("Prime War/Compilar preview Windows")]
        public static void Windows() => Build(BuildTarget.StandaloneWindows64, "Builds/Windows/ResgateEspacial.exe");

        [MenuItem("Prime War/Exportar projeto Android")]
        public static void Android()
        {
            bool previous = EditorUserBuildSettings.exportAsGoogleAndroidProject;
            try
            {
                EditorUserBuildSettings.exportAsGoogleAndroidProject = true;
                Build(BuildTarget.Android, "Builds/Android");
            }
            finally { EditorUserBuildSettings.exportAsGoogleAndroidProject = previous; }
        }

        [MenuItem("Prime War/Exportar projeto Xcode")]
        public static void IOS() => Build(BuildTarget.iOS, "Builds/iOS");

        static void Build(BuildTarget target, string destination)
        {
            if (!BuildPipeline.IsBuildTargetSupported(BuildPipeline.GetBuildTargetGroup(target), target))
                throw new InvalidOperationException("Install the Unity build module for " + target + ".");
            if (AssetDatabase.LoadAssetAtPath<SceneAsset>(SceneFile) == null)
                throw new FileNotFoundException("The export entry scene is missing or could not be imported.", SceneFile);
            Directory.CreateDirectory(Path.GetDirectoryName(destination));
            BuildReport report = BuildPipeline.BuildPlayer(new BuildPlayerOptions {
                scenes = new[] { SceneFile,"Assets/Manhattan/ManhattanDrive.unity" }, locationPathName = destination, target = target
            });
            if (report.summary.result != BuildResult.Succeeded)
                throw new InvalidOperationException("Unity build did not succeed: " + report.summary.result);
            UnityEngine.Debug.Log("Export completed: " + Path.GetFullPath(destination));
        }
    }
}
