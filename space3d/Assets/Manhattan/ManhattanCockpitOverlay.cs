using System.Collections.Generic;
using UnityEngine;
using PrimePro.Space3D;
namespace PrimePro.Manhattan
{
    [ExecuteAlways]
    public sealed class ManhattanCockpitOverlay : MonoBehaviour
    {
        ManhattanDrive owner;Camera view;
        Transform art,wheel;
        Texture2D interior,steering;
        Material artPaint,wheelPaint,typePaint,mirrorPaint;
        readonly List<Mesh> meshes=new List<Mesh>();
        readonly List<Transform> mirrors=new List<Transform>();
        readonly List<Vector4> mirrorRegions=new List<Vector4>();
        readonly List<TextMesh> texts=new List<TextMesh>();
        float width,height,worldHeight,lastMirrorDay=-1;
        int originalMask;
        public bool Visible {get;private set;}
        const int Layer=14;
        public void Setup(ManhattanDrive game)
        {
            owner=game;view=GetComponent<Camera>();originalMask=view.cullingMask;
            interior=Resources.Load<Texture2D>("Cockpit/TacticalInterior-v1");steering=Resources.Load<Texture2D>("Cockpit/TacticalWheel-v1");
            if(!interior||!steering)throw new System.InvalidOperationException("Missing detailed cockpit layers");
            artPaint=Paint(interior,4000);wheelPaint=Paint(steering,4020);mirrorPaint=Paint(Texture2D.blackTexture,3990);
            art=Quad("Detailed tactical cockpit",artPaint,new Rect(0,0,1,1));wheel=Quad("Animated tactical steering wheel",wheelPaint,new Rect(0,0,1,1));
            // Native image coordinates, measured against the transparent glass openings.
            AddMirror(new Vector4(.739f,.095f,.19f,.086f),new Rect(.04f,0,.92f,1));
            AddMirror(new Vector4(.012f,.405f,.063f,.126f),new Rect(0,0,.2f,1));
            AddMirror(new Vector4(.952f,.405f,.043f,.145f),new Rect(.87f,0,.13f,1));
            typePaint=new Material(Resources.Load<Shader>("CockpitType"));
            for(int i=0;i<8;i++)CreateText();
            Layout();
        }
        Material Paint(Texture texture,int queue)
        {return new Material(Resources.Load<Shader>("CockpitOverlay")){mainTexture=texture,renderQueue=queue};}
        Transform Quad(string name,Material material,Rect uv)
        {
            var mesh=new Mesh{name=name};mesh.vertices=new[]{new Vector3(-.5f,-.5f,0),new Vector3(.5f,-.5f,0),new Vector3(-.5f,.5f,0),new Vector3(.5f,.5f,0)};
            mesh.uv=new[]{new Vector2(uv.xMin,uv.yMin),new Vector2(uv.xMax,uv.yMin),new Vector2(uv.xMin,uv.yMax),new Vector2(uv.xMax,uv.yMax)};
            mesh.triangles=new[]{0,2,1,1,2,3};mesh.RecalculateBounds();meshes.Add(mesh);
            var part=new GameObject(name).transform;part.SetParent(transform,false);part.gameObject.layer=Layer;
            part.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;var renderer=part.gameObject.AddComponent<MeshRenderer>();renderer.sharedMaterial=material;
            renderer.shadowCastingMode=UnityEngine.Rendering.ShadowCastingMode.Off;renderer.receiveShadows=false;return part;
        }
        void AddMirror(Vector4 region,Rect uv){mirrors.Add(Quad("Rear view glass",mirrorPaint,uv));mirrorRegions.Add(region);}
        void CreateText()
        {
            var go=new GameObject("Live cockpit instrument");go.transform.SetParent(transform,false);go.layer=Layer;
            var text=go.AddComponent<TextMesh>();text.font=GameFont.Shared;text.fontSize=64;text.characterSize=1;text.anchor=TextAnchor.MiddleCenter;text.alignment=TextAlignment.Center;
            go.GetComponent<Renderer>().sharedMaterial=typePaint;text.color=new Color(.35f,.94f,.95f);texts.Add(text);
        }
        Vector3 At(float x,float y,float z=.17f)=>new Vector3((x-.5f)*width*(z/.18f),(-worldHeight*.5f+(1-y)*height-worldHeight*.15f)*(z/.18f),z);
        void SetText(int index,string content,float x,float y,float size)
        {
            var text=texts[index];if(text.text!=content)text.text=content;
            text.transform.localPosition=At(x,y);
            float measured=text.GetComponent<Renderer>().localBounds.size.y;int lines=1;foreach(char c in content)if(c=='\n')lines++;
            text.transform.localScale=Vector3.one*(height*size*lines*(.17f/.18f)/Mathf.Max(measured,.01f));
        }
        void OnPreCull(){if(owner)Layout();}
        public void Refresh(){if(owner)Layout();}
        void Layout()
        {
            if(!owner||!view||!art)return;
            Visible=owner.HybridForwardView;
            foreach(var text in texts)text.gameObject.SetActive(Visible);
            art.gameObject.SetActive(Visible);wheel.gameObject.SetActive(Visible);foreach(var mirror in mirrors)mirror.gameObject.SetActive(Visible);
            view.cullingMask=Visible?(originalMask&~(1<<12))|(1<<Layer):originalMask&~(1<<Layer);
            if(!Visible){view.ResetProjectionMatrix();return;}
            var projection=Matrix4x4.Perspective(view.fieldOfView,view.aspect,view.nearClipPlane,view.farClipPlane);projection.m12=-.30f;view.projectionMatrix=projection;
            const float depth=.18f;
            worldHeight=2*depth*Mathf.Tan(view.fieldOfView*.5f*Mathf.Deg2Rad);
            float viewportWidth=worldHeight*view.aspect;
            width=viewportWidth;height=worldHeight;
            art.localPosition=At(.5f,.5f,depth);art.localScale=new Vector3(width,height,1);
            float diameter=height*.61f*(.175f/.18f);
            wheel.localPosition=At(.399f,.835f,.175f);wheel.localScale=new Vector3(diameter,diameter,1);
            wheel.localRotation=Quaternion.Euler(0,0,-owner.HybridSteering*65);
            float day=owner.HybridDaylight;
            var tint=Color.Lerp(new Color(.42f,.49f,.64f,1),Color.white,day);artPaint.color=tint;wheelPaint.color=tint;
            bool refresh=Mathf.Abs(day-lastMirrorDay)>.08f;if(refresh)lastMirrorDay=day;
            owner.RefreshHybridRearView(refresh);mirrorPaint.mainTexture=owner.HybridRearView?owner.HybridRearView:Texture2D.blackTexture;
            for(int i=0;i<mirrors.Count;i++)
            {
                var p=mirrorRegions[i];mirrors[i].localPosition=At(p.x+p.z*.5f,p.y+p.w*.5f,depth+.001f);mirrors[i].localScale=new Vector3(width*p.z*(.181f/.18f),height*p.w*(.181f/.18f),1);
            }
            SetText(0,owner.HybridSpeed,.382f,.655f,.065f);
            SetText(1,"km/h",.382f,.704f,.015f);
            SetText(2,owner.HybridGear,.295f,.67f,.03f);
            SetText(3,owner.HybridRpm+" RPM",.475f,.675f,.018f);
            SetText(4,owner.HybridWeapon,.725f,.615f,.019f);
            SetText(5,owner.HybridSystems,.725f,.668f,.022f);
            SetText(6,"PRIME WAR",.725f,.713f,.012f);
            SetText(7,"",.5f,.5f,.01f);
            typePaint.mainTexture=GameFont.Shared.material.mainTexture;
        }
        void OnDestroy()
        {
            if(view){view.cullingMask=originalMask;view.ResetProjectionMatrix();}
            foreach(var mesh in meshes)Free(mesh);
            foreach(var m in new[]{artPaint,wheelPaint,typePaint,mirrorPaint})if(m)Free(m);
        }
        static void Free(Object item){if(Application.isPlaying)Destroy(item);else DestroyImmediate(item);}
    }
    public sealed partial class ManhattanDrive
    {
        ManhattanCockpitOverlay detailedCockpit;
        internal bool HybridForwardView=>!cameraBoarded&&Mathf.Abs(Mathf.DeltaAngle(DriverCamera.transform.localEulerAngles.y,0))<8&&!lookBack&&!Input.GetKey(KeyCode.Z)&&!Input.GetKey(KeyCode.X)&&!Input.GetKey(KeyCode.B);
        internal float HybridSteering=>steer;
        internal float HybridDaylight=>RenderSettings.skybox&&RenderSettings.skybox.HasProperty("_Day")?RenderSettings.skybox.GetFloat("_Day"):1;
        internal string HybridSpeed=>Mathf.RoundToInt(Mathf.Abs(SignedSpeed)*3.6f).ToString();
        internal string HybridGear=>GearLabel();
        internal string HybridRpm=>Mathf.RoundToInt(EngineRpm).ToString();
        internal string HybridWeapon=>ground!=null&&ground.Fighting?GroundWeaponName:"SISTEMAS";
        internal string HybridSystems=>ground!=null&&ground.Fighting?"BLINDAGEM  "+Mathf.CeilToInt(ground.Hull)+"%\nESCUDO  "+Mathf.CeilToInt(ground.Shield)+"  •  ENERGIA  "+Mathf.CeilToInt(ground.Energy):"MOTOR  "+(engineRunning?"LIGADO":"DESLIGADO")+"\n"+(Selector==DriveSelector.Reverse?"MARCHA A RÉ":"PRONTO PARA DIRIGIR");
        internal Texture HybridRearView=>mirrorTexture;
        internal void RefreshHybridRearView(bool force=false)
        {
            if(!mirrorCamera||!mirrorTexture||cameraBoarded)return;
            float now=Application.isPlaying?Time.unscaledTime:(float)System.DateTime.UtcNow.TimeOfDay.TotalSeconds;
            if(!force&&now<nextMirrorFrame)return;nextMirrorFrame=now+(profile==0?.5f:.14f);
            mirrorCamera.cullingMask&=~(1<<14);mirrorCamera.targetTexture=mirrorTexture;mirrorCamera.Render();
        }
        void SetupDetailedCockpit()
        {
            DriverCamera.transform.localRotation=Quaternion.identity;
            detailedCockpit=DriverCamera.gameObject.AddComponent<ManhattanCockpitOverlay>();detailedCockpit.Setup(this);
        }
    }
}
