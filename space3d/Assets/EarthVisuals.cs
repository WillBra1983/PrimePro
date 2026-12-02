using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        Cubemap urbanReflection;
        bool lightingCaptured;
        Light[] previousLights;bool[] previousEnabled;
        AmbientMode previousAmbient;Color previousSky,previousEquator,previousGround;
        DefaultReflectionMode previousReflectionMode;Texture previousReflection;
        float previousReflectionIntensity,previousShadowDistance;int previousAA;
        ShadowQuality previousShadows;ShadowResolution previousShadowResolution;
        void CaptureLighting()
        {
            if(lightingCaptured) return;lightingCaptured=true;
            previousLights=FindObjectsOfType<Light>();previousEnabled=new bool[previousLights.Length];
            for(int i=0;i<previousLights.Length;i++) previousEnabled[i]=previousLights[i].enabled;
            previousAmbient=RenderSettings.ambientMode;previousSky=RenderSettings.ambientSkyColor;
            previousEquator=RenderSettings.ambientEquatorColor;previousGround=RenderSettings.ambientGroundColor;
            previousReflectionMode=RenderSettings.defaultReflectionMode;
#if UNITY_6000_0_OR_NEWER
            previousReflection=RenderSettings.customReflectionTexture;
#else
            previousReflection=RenderSettings.customReflection;
#endif
            previousReflectionIntensity=RenderSettings.reflectionIntensity;previousShadowDistance=QualitySettings.shadowDistance;
            previousAA=QualitySettings.antiAliasing;previousShadows=QualitySettings.shadows;previousShadowResolution=QualitySettings.shadowResolution;
        }
        void RestoreLighting()
        {
            if(!lightingCaptured) return;lightingCaptured=false;
            for(int i=0;i<previousLights.Length;i++) if(previousLights[i]) previousLights[i].enabled=previousEnabled[i];
            RenderSettings.ambientMode=previousAmbient;RenderSettings.ambientSkyColor=previousSky;
            RenderSettings.ambientEquatorColor=previousEquator;RenderSettings.ambientGroundColor=previousGround;
            RenderSettings.defaultReflectionMode=previousReflectionMode;
#if UNITY_6000_0_OR_NEWER
            RenderSettings.customReflectionTexture=previousReflection;
#else
            RenderSettings.customReflection=previousReflection;
#endif
            RenderSettings.reflectionIntensity=previousReflectionIntensity;QualitySettings.shadowDistance=previousShadowDistance;
            QualitySettings.antiAliasing=previousAA;QualitySettings.shadows=previousShadows;QualitySettings.shadowResolution=previousShadowResolution;
        }
        void SetupUrbanLight()
        {
            CaptureLighting();
            foreach(var light in FindObjectsOfType<Light>())
                if(!light.transform.IsChildOf(transform)) light.enabled=false;
            var sun=Group("Sol • luz e sombras",Airborne?world:streetFrame).gameObject.AddComponent<Light>();
            sun.type=LightType.Directional;sun.color=new Color(1,.85f,.67f);sun.intensity=1.45f;
            sun.transform.rotation=Quaternion.LookRotation(-new Vector3(-.55f,.32f,.77f));sun.shadows=LightShadows.Soft;sun.shadowStrength=.7f;
            sun.shadowBias=.035f;sun.shadowNormalBias=.25f;
            bool constrained=Application.isMobilePlatform&&(SystemInfo.graphicsMemorySize<1536||SystemInfo.systemMemorySize<4096);
            if(constrained) sun.shadows=LightShadows.Hard;
            QualitySettings.shadowDistance=constrained?45:90;QualitySettings.shadows=ShadowQuality.All;
            QualitySettings.shadowResolution=constrained?ShadowResolution.Low:ShadowResolution.Medium;QualitySettings.antiAliasing=2;
            RenderSettings.ambientMode=AmbientMode.Trilight;
            RenderSettings.ambientSkyColor=new Color(.34f,.43f,.55f);
            RenderSettings.ambientEquatorColor=new Color(.3f,.32f,.34f);
            RenderSettings.ambientGroundColor=new Color(.16f,.15f,.14f);
            if(urbanReflection==null) urbanReflection=new Cubemap(32,TextureFormat.RGB24,false){name="Reflexo do céu urbano"};
            for(int face=0;face<6;face++)
            {
                var pixels=new Color[32*32];
                for(int y=0;y<32;y++) for(int x=0;x<32;x++)
                {
                    float elevation=face==2?1:face==3?0:y/31f;
                    pixels[y*32+x]=Color.Lerp(new Color(.35f,.32f,.27f),new Color(.36f,.51f,.68f),elevation);
                }
                urbanReflection.SetPixels(pixels,(CubemapFace)face);
            }
            urbanReflection.Apply(false,false);RenderSettings.defaultReflectionMode=DefaultReflectionMode.Custom;
            RenderSettings.customReflection=urbanReflection;RenderSettings.reflectionIntensity=.8f;
            roadPaint.SetFloat("_Detail",1);roadPaint.SetFloat("_Smoothness",.48f);
            metalPaint.SetFloat("_Metallic",.55f);metalPaint.SetFloat("_Smoothness",.55f);
            whitePaint.SetFloat("_Metallic",.25f);whitePaint.SetFloat("_Smoothness",.58f);
            tirePaint.SetFloat("_Smoothness",.12f);
        }
        Mesh SceneUV(MeshFilter source,Matrix4x4 matrix,bool facade)
        {
            var copy=Instantiate(source.sharedMesh);var vertices=copy.vertices;var normals=copy.normals;
            var uv=new Vector2[vertices.Length];
            for(int i=0;i<vertices.Length;i++)
            {
                var p=matrix.MultiplyPoint3x4(vertices[i]);var n=matrix.MultiplyVector(normals[i]).normalized;
                uv[i]=facade?new Vector2((Mathf.Abs(n.x)>.5f?p.z:p.x)/8f,p.y/12.8f):new Vector2(p.x,p.z)*.25f;
            }
            copy.uv=uv;return copy;
        }
    }
}
