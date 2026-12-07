using UnityEditor;
namespace PrimePro.Space3D
{
    sealed class VehicleTextureImport : AssetPostprocessor
    {
        public override uint GetVersion()=>1;
        void OnPreprocessTexture()
        {
            if(assetPath!="Assets/Resources/Urban/VehicleSurfaces-v1.png")return;
            var importer=(TextureImporter)assetImporter;importer.textureType=TextureImporterType.Default;importer.textureShape=TextureImporterShape.Texture2D;importer.sRGBTexture=true;importer.mipmapEnabled=true;importer.maxTextureSize=1024;
            importer.isReadable=false;importer.textureCompression=TextureImporterCompression.CompressedHQ;
            foreach(string platform in new[]{"Standalone","iPhone","Android"})
            {
                var settings=importer.GetPlatformTextureSettings(platform);settings.overridden=true;settings.maxTextureSize=1024;
                settings.format=platform=="Standalone"?TextureImporterFormat.BC7:TextureImporterFormat.ASTC_6x6;
                importer.SetPlatformTextureSettings(settings);
            }
        }
    }
}
