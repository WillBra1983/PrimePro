using UnityEngine;
using UnityEditor;
namespace PrimePro.Space3D
{
    sealed class CockpitTextureImport : AssetPostprocessor
    {
        void OnPreprocessTexture()
        {
            if(!assetPath.StartsWith("Assets/Resources/Cockpit/"))return;
            var t=(TextureImporter)assetImporter;t.textureType=TextureImporterType.Default;t.textureShape=TextureImporterShape.Texture2D;
            t.sRGBTexture=true;t.alphaIsTransparency=true;t.mipmapEnabled=true;t.npotScale=TextureImporterNPOTScale.None;
            t.maxTextureSize=assetPath.Contains("Wheel")?1024:2048;t.isReadable=false;
            foreach(string platform in new[]{"Standalone","iPhone","Android"})
            {
                var p=t.GetPlatformTextureSettings(platform);p.overridden=true;p.maxTextureSize=t.maxTextureSize;
                p.format=platform=="Standalone"?TextureImporterFormat.BC7:TextureImporterFormat.ASTC_6x6;t.SetPlatformTextureSettings(p);
            }
        }
    }
}
