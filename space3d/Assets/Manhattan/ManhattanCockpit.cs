using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        static readonly Vector3 RearMirrorCenter=new Vector3(.18f,1.46f,.52f);
        Transform speedNeedle,rpmNeedle;
        Transform CockpitMesh(string name,Transform parent,List<Vector3> vertices,List<int> triangles,Material material,List<Vector2> uv=null)
        {
            var mesh=new Mesh {name=name};mesh.SetVertices(vertices);mesh.SetTriangles(triangles,0);if(uv!=null)mesh.SetUVs(0,uv);mesh.RecalculateNormals();mesh.RecalculateBounds();districtMeshes.Add(mesh);
            var go=new GameObject(name);go.transform.SetParent(parent,false);go.AddComponent<MeshFilter>().sharedMesh=mesh;go.AddComponent<MeshRenderer>().sharedMaterial=material;return go.transform;
        }
        void CockpitBeam(string name,Transform parent,Vector3 a,Vector3 b,float width,Material material)
        {
            var part=Box(name,(a+b)*.5f,new Vector3(width,width,(b-a).magnitude),material,parent,false);part.transform.localRotation=Quaternion.LookRotation(b-a);
        }
        void BuildRefinedCockpit(Transform car)
        {
            foreach(var part in car.GetComponentsInChildren<Transform>())
                if(part.name=="Painel"||part.name=="Teto"||part.name=="Porta"||part.name=="Coluna A"||part==steeringWheel)
                {var renderer=part.GetComponent<Renderer>();if(renderer)renderer.enabled=false;}
            var leather=Mat("Cockpit • moulded leather",new Color(.045f,.055f,.065f),.14f);
            var headliner=Mat("Cockpit • fabric headliner",new Color(.16f,.17f,.18f),.08f);
            var satin=Mat("Cockpit • satin trim",new Color(.2f,.22f,.23f),.4f);
            var dial=Mat("Cockpit • instrument face",new Color(.012f,.018f,.025f),.08f);
            var marks=VehicleLamp("Cockpit • instrument markings",new Color(.7f,.78f,.8f));marks.SetColor("_EmissionColor",new Color(.17f,.22f,.24f));
            var needle=VehicleLamp("Cockpit • orange needles",new Color(.95f,.3f,.05f));needle.SetColor("_EmissionColor",new Color(.5f,.09f,.01f));
            BuildDashShell(car,leather);
            BuildInstrumentHood(car,leather,dial);
            speedNeedle=BuildDial(car,new Vector3(-.64f,.715f,.383f),.101f,dial,marks,needle);
            rpmNeedle=BuildDial(car,new Vector3(-.2f,.715f,.383f),.101f,dial,marks,needle);
            Label("0 km/h D1\n800 rpm",new Vector3(-.42f,.728f,.369f),Quaternion.Euler(0,180,0),.004f,car);
            speedDisplay=car.GetChild(car.childCount-1).GetComponent<TextMesh>();
            speedDisplay.fontSize=64;
            Box("Flush centre display",new Vector3(.22f,.53f,.19f),new Vector3(.25f,.085f,.008f),dial,car,false);
            Label("MANHATTAN\nFREE DRIVE",new Vector3(.22f,.535f,.183f),Quaternion.Euler(0,180,0),.0028f,car);
            modeDisplay=car.GetChild(car.childCount-1).GetComponent<TextMesh>();
            foreach(float x in new[]{-.84f,.16f,.5f})
            {
                Box("Recessed vent",new Vector3(x,.6f,.29f),new Vector3(.2f,.026f,.055f),dial,car,false);
                for(int i=0;i<4;i++)Box("Vent slat",new Vector3(x-.075f+i*.05f,.604f,.28f),new Vector3(.009f,.017f,.05f),satin,car,false);
            }
            BuildSteeringRim(leather,satin);
            foreach(int side in new[]{-1,1})
            {
                CockpitBeam("Raked A pillar",car,new Vector3(side*.95f,.63f,.95f),new Vector3(side*.83f,1.6f,.47f),.061f,headliner);
                CockpitBeam("Door window rail",car,new Vector3(side*.98f,.55f,-1.5f),new Vector3(side*.95f,.63f,.95f),.065f,leather);
                CockpitBeam("Roof side rail",car,new Vector3(side*.87f,1.58f,-1.6f),new Vector3(side*.83f,1.6f,.47f),.08f,headliner);
            }
            Box("Recessed headliner",new Vector3(0,1.66f,-.6f),new Vector3(1.77f,.055f,2.1f),headliner,car,false);
            for(int i=0;i<12;i++)
            {
                float x=-.83f+i*1.66f/12,next=x+1.66f/12;
                CockpitBeam("Windshield upper arch",car,new Vector3(x,1.6f,.47f+.05f*(1-x*x/.69f)),new Vector3(next,1.6f,.47f+.05f*(1-next*next/.69f)),.057f,headliner);
            }
            var glassShader=Resources.Load<Shader>("ManhattanWindshield");
            if(glassShader!=null)
            {
                var clearGlass=new Material(glassShader);materials.Add(clearGlass);BuildWindshield(car,clearGlass);
            }
            Box("Rearview mirror frame",RearMirrorCenter,new Vector3(.3f,.095f,.04f),leather,car,false);
            Box("Rearview mirror backing",RearMirrorCenter+Vector3.back*.022f,new Vector3(.275f,.075f,.003f),glass,car,false);
            CockpitBeam("Mirror mount",car,new Vector3(.18f,1.6f,.55f),RearMirrorCenter,.018f,satin);
            foreach(float x in new[]{-.46f,.34f})
            {
                var blade=Box("Windshield wiper",new Vector3(x,.665f,.97f),new Vector3(.42f,.012f,.017f),leather,car,false);blade.transform.localRotation=Quaternion.Euler(0,x*9,0);
            }
            DriverCamera.fieldOfView=62;
        }
        void BuildDashShell(Transform car,Material material)
        {
            Vector2[] section={new Vector2(.15f,-.08f),new Vector2(.44f,-.08f),new Vector2(.57f,.12f),new Vector2(.64f,.45f),new Vector2(.64f,.72f),new Vector2(.58f,1.02f),new Vector2(.24f,1.02f),new Vector2(.15f,-.08f)};
            var vertices=new List<Vector3>();var triangles=new List<int>();
            const int columns=24;
            for(int i=0;i<=columns;i++)
            {
                float u=-1+2f*i/columns;
                foreach(var p in section)vertices.Add(new Vector3(u*.98f,p.x+.035f*(1-u*u),p.y+.035f*u*u));
                if(i==0)continue;
                for(int j=0;j<section.Length-1;j++)
                {
                    int a=(i-1)*section.Length+j,b=i*section.Length+j;
                    triangles.AddRange(new[]{a,a+1,b,b,a+1,b+1});
                }
            }
            CockpitMesh("Continuous curved dashboard",car,vertices,triangles,material);
        }
        void BuildInstrumentHood(Transform car,Material cover,Material face)
        {
            var vertices=new List<Vector3>();var triangles=new List<int>();var front=new List<Vector3>{new Vector3(-.42f,.65f,.39f)};var frontTriangles=new List<int>();
            for(int i=0;i<=24;i++)
            {
                float a=Mathf.PI-i*Mathf.PI/24,x=-.42f+Mathf.Cos(a)*.41f,y=.65f+Mathf.Sin(a)*.21f;
                vertices.Add(new Vector3(x,y,.39f));vertices.Add(new Vector3(x,y,.77f));front.Add(new Vector3(x,y,.389f));
                if(i>0){int n=i*2;triangles.AddRange(new[]{n-2,n-1,n,n,n-1,n+1});frontTriangles.AddRange(new[]{0,i,i+1});}
            }
            CockpitMesh("Blended instrument cowl",car,vertices,triangles,cover);
            CockpitMesh("Recessed instrument panel",car,front,frontTriangles,face);
        }
        Transform BuildDial(Transform car,Vector3 p,float radius,Material face,Material marks,Material needle)
        {
            var vertices=new List<Vector3>{p};var triangles=new List<int>();
            for(int i=0;i<=32;i++){float a=i*Mathf.PI*2/32;vertices.Add(p+new Vector3(Mathf.Sin(a)*radius,Mathf.Cos(a)*radius,0));if(i>0)triangles.AddRange(new[]{0,i,i+1});}
            CockpitMesh("Round instrument dial",car,vertices,triangles,face);
            for(int i=0;i<=12;i++)
            {
                float angle=(140-i*280f/12)*Mathf.Deg2Rad;
                var tick=Box("Dial marking",p+new Vector3(-Mathf.Sin(angle)*radius*.86f,Mathf.Cos(angle)*radius*.86f,-.003f),new Vector3(.004f,i%3==0?.018f:.01f,.002f),marks,car,false);tick.transform.localRotation=Quaternion.Euler(0,0,angle*Mathf.Rad2Deg);
            }
            var pivot=new GameObject("Instrument needle").transform;pivot.SetParent(car,false);pivot.localPosition=p+Vector3.back*.005f;
            Box("Needle",new Vector3(0,radius*.35f,0),new Vector3(.004f,radius*.7f,.002f),needle,pivot,false);return pivot;
        }
        void BuildSteeringRim(Material leather,Material trim)
        {
            steeringWheel.localScale=Vector3.one;steeringWheel.localPosition=new Vector3(-.42f,.6f,-.02f);
            var vertices=new List<Vector3>();var triangles=new List<int>();const int ring=48,tube=8;
            for(int i=0;i<ring;i++)for(int j=0;j<tube;j++)
            {
                float a=i*Mathf.PI*2/ring,b=j*Mathf.PI*2/tube,r=.185f+Mathf.Cos(b)*.018f;
                vertices.Add(new Vector3(Mathf.Cos(a)*r,Mathf.Sin(a)*r,Mathf.Sin(b)*.018f));
                int n=i*tube+j,ni=((i+1)%ring)*tube+j,nj=i*tube+(j+1)%tube,nij=((i+1)%ring)*tube+(j+1)%tube;
                triangles.AddRange(new[]{n,ni,nj,nj,ni,nij});
            }
            CockpitMesh("Smooth leather steering rim",steeringWheel,vertices,triangles,leather);
            CombatPart(PrimitiveType.Sphere,"Steering airbag",steeringWheel,Vector3.zero,new Vector3(.14f,.095f,.055f),leather);
            CockpitBeam("Steering spoke",steeringWheel,new Vector3(-.17f,0,0),new Vector3(.17f,0,0),.025f,trim);
            CockpitBeam("Steering lower spoke",steeringWheel,Vector3.zero,new Vector3(0,-.17f,0),.028f,leather);
        }
        void BuildWindshield(Transform car,Material material)
        {
            var vertices=new List<Vector3>();var uv=new List<Vector2>();var triangles=new List<int>();const int columns=24,rows=4;
            for(int row=0;row<=rows;row++)for(int col=0;col<=columns;col++)
            {
                float t=(float)row/rows,u=-1+2f*col/columns;
                vertices.Add(new Vector3(Mathf.Lerp(.95f,.83f,t)*u,.64f+t*.96f,.95f-.48f*t+.07f*(1-u*u)));
                uv.Add(new Vector2((u+1)*.5f,t));
                if(row==0||col==0)continue;
                int n=row*(columns+1)+col,a=n-columns-2;triangles.AddRange(new[]{a,n-1,a+1,a+1,n-1,n});
            }
            var windscreen=CockpitMesh("Curved laminated windshield",car,vertices,triangles,material,uv);
            windscreen.GetComponent<Renderer>().shadowCastingMode=UnityEngine.Rendering.ShadowCastingMode.Off;windscreen.GetComponent<Renderer>().receiveShadows=false;
        }
    }
}
