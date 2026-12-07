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
        public static void Capture()
        {
            if (!Application.isBatchMode) throw new InvalidOperationException("Use a separate batch editor for this capture.");
            string output = Environment.GetEnvironmentVariable("PPF_ORBITAL_CAPTURES");
            if (string.IsNullOrEmpty(output)) throw new InvalidOperationException("Set PPF_ORBITAL_CAPTURES.");
            Directory.CreateDirectory(output);
            FlightVerification.Run();
            foreach (string asset in new[] { "Galaxy", "EarthDay", "EarthNight", "EarthClouds", "JupiterCassini", "marsDetail", "saturnDetail" })
            {
                var texture = Resources.Load<Texture2D>("Astro/" + asset);
                int width = asset == "EarthNight" || asset == "EarthClouds" ? 2048 : 4096;
                if (texture == null || texture.width != width || texture.height != width / 2)
                    throw new InvalidOperationException("Unexpected orbital texture dimensions: " + asset);
            }
            foreach (string resource in new[] { "DeepSky", "PlanetLimb", "OrbitalSurface", "VehicleFinish", "SaturnBands", "StellarPoint" })
            {
                var shader = Resources.Load<Shader>(resource);
                if (shader == null || ShaderUtil.ShaderHasError(shader))
                    throw new InvalidOperationException("Orbital shader unavailable: " + resource);
            }

            var type = typeof(SectorFlight);
            const BindingFlags instance = BindingFlags.Instance | BindingFlags.NonPublic;
            foreach (int stage in new[] { 4, 5, 7, SpaceCampaign.Earth })
            {
                EditorSceneManager.NewScene(NewSceneSetup.EmptyScene);
                var game = new GameObject("Visual QA").AddComponent<SectorFlight>();
                type.GetField("progress", instance).SetValue(game, new CampaignProgress { unlocked = SpaceCampaign.Last });
                type.GetMethod("SetupPresentation", instance).Invoke(game, null);
                type.GetMethod("OpenMission", instance).Invoke(game, new object[] { stage, false });
                var camera = (Camera)type.GetField("cockpit", instance).GetValue(game);
                var target = RenderTexture.GetTemporary(1280, 720, 24, RenderTextureFormat.ARGB32);
                var previous = RenderTexture.active;
                try
                {
                    camera.targetTexture = target;
                    camera.aspect = 1280f / 720f;
                    type.GetMethod("RenderConsole", instance).Invoke(game, null);
                    camera.Render();
                    RenderTexture.active = target;
                    var copy = new Texture2D(1280, 720, TextureFormat.RGB24, false);
                    copy.ReadPixels(new Rect(0, 0, 1280, 720), 0, 0);
                    copy.Apply();
                    File.WriteAllBytes(Path.Combine(output, $"{SpaceCampaign.Label(stage)}.png"), copy.EncodeToPNG());
                    UnityEngine.Object.DestroyImmediate(copy);
                }
                finally
                {
                    camera.targetTexture = null;
                    RenderTexture.active = previous;
                    RenderTexture.ReleaseTemporary(target);
                }
            }
            Debug.Log("Orbital texture, shader and capture checks passed.");
        }
    }
}
