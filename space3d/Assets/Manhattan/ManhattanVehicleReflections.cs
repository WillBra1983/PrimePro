using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Cubemap vehicleEnvironment;
        void SetupVehicleReflections()
        {
            // A small authored environment avoids per-frame cubemap renders on mobile.
            const int size=64;
            vehicleEnvironment=new Cubemap(size,TextureFormat.RGBA32,true){name="Urban daylight • shared reflection",wrapMode=TextureWrapMode.Clamp};
            for(int face=0;face<6;face++)
            {
                var pixels=new Color[size*size];
                for(int y=0;y<size;y++)for(int x=0;x<size;x++)
                {
                    float u=2f*(x+.5f)/size-1,v=2f*(y+.5f)/size-1;
                    Vector3 ray=face==0?new Vector3(1,-v,-u):face==1?new Vector3(-1,-v,u):face==2?new Vector3(u,1,v):face==3?new Vector3(u,-1,-v):face==4?new Vector3(u,-v,1):new Vector3(-u,-v,-1);
                    ray.Normalize();float horizon=Mathf.Atan2(ray.x,ray.z);
                    Color color=Color.Lerp(new Color(.68f,.72f,.74f),new Color(.27f,.48f,.7f),Mathf.Clamp01(ray.y));
                    if(ray.y<0)color=Color.Lerp(new Color(.32f,.34f,.35f),new Color(.13f,.14f,.15f),-ray.y);
                    float skyline=.18f+.21f*Mathf.Abs(Mathf.Sin(horizon*7));
                    if(ray.y>0&&ray.y<skyline)
                    {
                        float window=Mathf.Pow(Mathf.Abs(Mathf.Sin(horizon*70)),12);
                        color=Color.Lerp(new Color(.21f,.25f,.28f),new Color(.67f,.71f,.73f),window*.8f);
                    }
                    float sun=Mathf.Pow(Mathf.Max(0,Vector3.Dot(ray,new Vector3(-.4f,.65f,-.6f).normalized)),110);
                    pixels[y*size+x]=Color.Lerp(color,new Color(1,.95f,.83f),sun);
                }
                vehicleEnvironment.SetPixels(pixels,(CubemapFace)face);
            }
            vehicleEnvironment.Apply(true,true);
            var probe=new GameObject("Shared urban vehicle reflections").AddComponent<ReflectionProbe>();probe.transform.SetParent(transform,false);
            probe.mode=ReflectionProbeMode.Custom;probe.customBakedTexture=vehicleEnvironment;probe.size=new Vector3(620,150,620);probe.center=Vector3.up*35;probe.intensity=1;probe.importance=1;
        }
    }
}
