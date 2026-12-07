using System.Collections.Generic;
using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Space3D
{
    // One small shared environment per world, never a cubemap render per vehicle/frame.
    public sealed class PremiumVehicleSurface : MonoBehaviour
    {
        Cubemap environment;
        ReflectionProbe probe;
        readonly List<Material> owned=new List<Material>();
        public static Material Make(string name,Color tint,float gloss,int style)
        {
            var shader=Resources.Load<Shader>("VehicleFinish");
            if(!shader)throw new System.InvalidOperationException("Missing VehicleFinish shader");
            var mat=new Material(shader){name=name,color=tint,enableInstancing=true};
            mat.mainTexture=Resources.Load<Texture2D>("Urban/VehicleSurfaces-v1");
            mat.SetFloat("_Style",style);mat.SetFloat("_Smoothness",gloss);mat.SetFloat("_Glossiness",gloss);
            mat.SetFloat("_Metallic",style==2?.82f:style==1?.45f:style>=4?.55f:0);
            mat.SetFloat("_TextureScale",style==0?3:style==3?2:1.5f);return mat;
        }
        public Material Owned(string name,Color tint,float gloss,int style)
        {var mat=Make(name,tint,gloss,style);owned.Add(mat);return mat;}
        public static PremiumVehicleSurface Attach(GameObject root,bool orbital=false)
        {
            var instance=root.GetComponent<PremiumVehicleSurface>();if(!instance)instance=root.AddComponent<PremiumVehicleSurface>();
            instance.EnsureEnvironment(orbital);return instance;
        }
        void EnsureEnvironment(bool orbital)
        {
            if(environment)return;
            const int size=64;
            environment=new Cubemap(size,TextureFormat.RGB24,true){name="Shared vehicle environment",wrapMode=TextureWrapMode.Clamp};
            for(int face=0;face<6;face++)
            {
                var pixels=new Color[size*size];
                for(int y=0;y<size;y++)for(int x=0;x<size;x++)
                {
                    float u=2f*(x+.5f)/size-1,v=2f*(y+.5f)/size-1;
                    Vector3 r=face==0?new Vector3(1,-v,-u):face==1?new Vector3(-1,-v,u):face==2?new Vector3(u,1,v):face==3?new Vector3(u,-1,-v):face==4?new Vector3(u,-v,1):new Vector3(-u,-v,-1);r.Normalize();
                    Color c=Color.Lerp(new Color(.14f,.18f,.23f),orbital?new Color(.28f,.34f,.47f):new Color(.55f,.7f,.84f),Mathf.Clamp01(r.y));
                    float azimuth=Mathf.Atan2(r.x,r.z),strip=Mathf.Pow(Mathf.Max(0,Mathf.Cos(azimuth*5)),24)*Mathf.SmoothStep(.05f,.5f,r.y);
                    c=Color.Lerp(c,new Color(.9f,.94f,1),strip*.72f);
                    float warm=Mathf.Pow(Mathf.Max(0,Vector3.Dot(r,new Vector3(-.45f,.6f,.3f).normalized)),32);
                    pixels[y*size+x]=Color.Lerp(c,new Color(1,.8f,.58f),warm*.8f);
                }
                environment.SetPixels(pixels,(CubemapFace)face);
            }
            environment.Apply(true,true);
            probe=new GameObject("Vehicle material lighting").AddComponent<ReflectionProbe>();probe.transform.SetParent(transform,false);
            probe.mode=ReflectionProbeMode.Custom;probe.customBakedTexture=environment;probe.size=Vector3.one*(orbital?30000:1200);probe.intensity=.8f;
            if(orbital)
            {
                AddSun("Spacecraft key light",new Color(.84f,.9f,1),1.1f,new Vector3(40,-35,0));
                AddSun("Spacecraft warm fill",new Color(1,.67f,.4f),.35f,new Vector3(15,140,0));
            }
        }
        public void SetDaylight(float daylight){if(probe)probe.intensity=Mathf.Lerp(.12f,.8f,daylight);}
        void AddSun(string name,Color color,float intensity,Vector3 angles)
        {
            var light=new GameObject(name).AddComponent<Light>();light.transform.SetParent(transform,false);light.type=LightType.Directional;
            light.color=color;light.intensity=intensity;light.shadows=LightShadows.None;light.transform.localRotation=Quaternion.Euler(angles);
        }
        void OnDestroy()
        {
            foreach(var mat in owned)if(mat)Release(mat);
            if(environment)Release(environment);
        }
        static void Release(Object item){if(Application.isPlaying)Destroy(item);else DestroyImmediate(item);}
    }
}
