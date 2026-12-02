using UnityEditor;
namespace PrimePro.Space3D
{
    sealed class UrbanTextureImport:AssetPostprocessor
    {
        void OnPreprocessTexture()
        {
            if(!assetPath.StartsWith("Assets/Resources/Urban/")) return;
            var importer=(TextureImporter)assetImporter;
            importer.maxTextureSize=1024;importer.mipmapEnabled=true;importer.isReadable=false;
            importer.sRGBTexture=true;importer.textureCompression=TextureImporterCompression.CompressedHQ;
            foreach(string platform in new[]{"Standalone","Android","iPhone"})
            {
                var settings=importer.GetPlatformTextureSettings(platform);settings.overridden=true;
                settings.maxTextureSize=1024;settings.format=platform=="Standalone"?TextureImporterFormat.BC7:TextureImporterFormat.ASTC_6x6;
                importer.SetPlatformTextureSettings(settings);
            }
        }
    }
}
