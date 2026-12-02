using System.IO;
using UnityEditor;

namespace PrimePro.Space3D
{
    sealed class OrbitalTextureImport : AssetPostprocessor
    {
        public override uint GetVersion() => 2;

        void OnPreprocessTexture()
        {
            if (!assetPath.StartsWith("Assets/Resources/Astro/", System.StringComparison.Ordinal)) return;
            string name = Path.GetFileNameWithoutExtension(assetPath);
            bool detailed = name == "Galaxy" || name == "EarthDay" || name == "JupiterCassini" ||
                name == "marsDetail" || name == "saturnDetail";
            int limit = detailed ? 4096 : 2048;
            var texture = (TextureImporter)assetImporter;
            texture.npotScale = TextureImporterNPOTScale.None;
            texture.maxTextureSize = limit;
            texture.mipmapEnabled = true;
            texture.sRGBTexture = name != "EarthClouds";
            texture.textureCompression = TextureImporterCompression.CompressedHQ;
            texture.crunchedCompression = false;
            // Include 2K cloud, night and moon maps in the mobile compression policy.
            SetQuality(texture, "Standalone", limit, TextureImporterFormat.BC7);
            SetQuality(texture, "Android", limit, TextureImporterFormat.ASTC_6x6);
            SetQuality(texture, "iPhone", limit, TextureImporterFormat.ASTC_6x6);
        }

        static void SetQuality(TextureImporter texture, string platform, int size, TextureImporterFormat format)
        {
            var settings = texture.GetPlatformTextureSettings(platform);
            settings.overridden = true;
            settings.maxTextureSize = size;
            settings.format = format;
            settings.compressionQuality = (int)TextureCompressionQuality.Best;
            texture.SetPlatformTextureSettings(settings);
        }
    }
}
