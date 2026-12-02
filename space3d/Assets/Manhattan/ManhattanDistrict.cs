using System.Collections.Generic;
using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        readonly List<Mesh> districtMeshes=new List<Mesh>();
        Material[] districtFacades;
        Material curb,metal,leaf,wood,white,storeSign,lamp;
        Transform districtRoot;
        TextMesh speedDisplay,modeDisplay;
        Material readableTextMaterial;
        Font districtFont;
        static void Release(Object obj)
        {
            if(Application.isPlaying) Destroy(obj); else DestroyImmediate(obj);
        }
        static void RemoveCollider(Collider collider)
        {
            collider.enabled=false;
            Release(collider);
        }
        Material Surface(string name,Color color,float kind)
        {
            var shader=Resources.Load<Shader>("ManhattanSurface");
            var material=shader!=null?new Material(shader):Mat(name,color);
            if(shader!=null) { material.name=name; material.color=color; materials.Add(material); }
            material.SetFloat("_Kind",kind);material.enableInstancing=true;
            return material;
        }
        void SetupDistrictMaterials()
        {
            asphalt=Surface("Asfalto • agregado e reparos",new Color(.16f,.17f,.18f),0);
            concrete=Surface("Calçada • juntas e variação",new Color(.55f,.54f,.5f),1);
            curb=Mat("Granito",new Color(.48f,.48f,.46f));
            metal=Mat("Ferro pintado",new Color(.065f,.08f,.083f),.45f);
            leaf=Mat("Folhagem",new Color(.22f,.31f,.12f));
            wood=Mat("Madeira",new Color(.27f,.17f,.09f));
            white=Mat("Sinalização branca",new Color(.87f,.88f,.82f));
            storeSign=Mat("Letreiro verde",new Color(.035f,.15f,.12f));
            lamp=Mat("Luminária",new Color(.9f,.87f,.67f));
            lamp.EnableKeyword("_EMISSION");lamp.SetColor("_EmissionColor",new Color(.6f,.5f,.27f));
            districtFacades=new Material[4];
            var atlas=Resources.Load<Texture2D>("Urban/Facades-v1");
            var shader=Resources.Load<Shader>("CityFacade");
            Vector4[] tiles={new Vector4(0,.5f,.5f,.5f),new Vector4(.5f,.5f,.5f,.5f),new Vector4(0,0,.5f,.5f),new Vector4(.5f,0,.5f,.5f)};
            for(int i=0;i<4;i++)
            {
                // The existing photo atlas is original project artwork; no third-party game imagery.
                var m=shader!=null&&GraphicsSettings.currentRenderPipeline==null?new Material(shader):new Material(glass);
                m.name="Fachada atlas "+i; m.color=Color.white;m.mainTexture=atlas;
                if(m.HasProperty("_AtlasRect")) m.SetVector("_AtlasRect",tiles[i]);
                else {m.mainTextureScale=new Vector2(.5f,.5f);m.mainTextureOffset=new Vector2(tiles[i].x,tiles[i].y);}
                m.enableInstancing=true;materials.Add(m);districtFacades[i]=m;
            }
        }
        GameObject Detail(string name,Vector3 p,Vector3 size,Material material,bool collide=false)
            => Box(name,p,size,material,districtRoot,collide);
        void Label(string text,Vector3 p,Quaternion rotation,float size,Transform parent)
        {
            var go=new GameObject(text);go.transform.SetParent(parent,false);go.transform.localPosition=p;go.transform.localRotation=rotation*Quaternion.Euler(0,180,0);
            var tm=go.AddComponent<TextMesh>();tm.text=text;tm.fontSize=48;tm.characterSize=size;
            tm.anchor=TextAnchor.MiddleCenter;tm.alignment=TextAlignment.Center;tm.color=new Color(.92f,.9f,.78f);
            if(districtFont==null)districtFont=Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf");
            tm.font=districtFont;
            if(readableTextMaterial==null)
            {
                var shader=Resources.Load<Shader>("ManhattanText");
                if(shader!=null) {readableTextMaterial=new Material(shader);materials.Add(readableTextMaterial);}
            }
            if(readableTextMaterial!=null)
            {
                readableTextMaterial.mainTexture=districtFont.material.mainTexture;
                tm.GetComponent<MeshRenderer>().sharedMaterial=readableTextMaterial;
            }
        }
        void CreateCity()
        {
            districtRoot=new GameObject("District • architecture et rues").transform;districtRoot.SetParent(transform,false);
            Detail("Fondation",new Vector3(0,-.35f,0),new Vector3(590,.5f,590),concrete,true);
            for(int n=-CityRoads.Radius;n<=CityRoads.Radius;n++)
            {
                float p=n*80;
                Detail("Avenue",new Vector3(p,0,0),new Vector3(20,.1f,580),asphalt,true);
                Detail("Cross street",new Vector3(0,.012f,p),new Vector3(580,.1f,20),asphalt,true);
                for(int s=-280;s<280;s+=8)
                {
                    if(Mathf.Abs(s-Mathf.Round(s/80f)*80)<16) continue;
                    foreach(float offset in new[]{-.22f,.22f}) Detail("Double yellow",new Vector3(p+offset,.075f,s),new Vector3(.12f,.015f,8),paint);
                    Detail("Lane divider",new Vector3(p+5,.08f,s),new Vector3(.12f,.015f,3),white);
                    Detail("Lane divider",new Vector3(s,.085f,p),new Vector3(3,.015f,.14f),white);
                }
                for(int j=-CityRoads.Radius;j<=CityRoads.Radius;j++)
                {
                    for(int k=-5;k<=5;k++) foreach(int side in new[]{-1,1})
                    {
                        Detail("Crosswalk",new Vector3(p+k*1.5f,.09f,j*80+side*13),new Vector3(.65f,.02f,3),white);
                        Detail("Crosswalk",new Vector3(p+side*13,.095f,j*80+k*1.5f),new Vector3(3,.02f,.65f),white);
                    }
                    Detail("Stop line",new Vector3(p+5,.09f,j*80-16),new Vector3(9,.02f,.4f),white);
                    StreetCorner(p,j*80);
                }
            }
            var random=new System.Random(1847);
            for(int x=-3;x<3;x++) for(int z=-3;z<3;z++)
            {
                float cx=x*80+40,cz=z*80+40;
                if((x==-1&&z==-1)||(x==1&&z==-2)||(x==-3&&z==1)){BuildBattleSquare(cx,cz,x==-3);continue;}
                Detail("Raised sidewalk",new Vector3(cx,.12f,cz),new Vector3(60,.3f,60),concrete,true);
                foreach(int side in new[]{-1,1})
                {
                    if(x==1&&z==0&&side==-1)
                    {
                        foreach(int end in new[]{-1,1})Detail("Park entrance curb",new Vector3(cx+side*29.8f,.18f,cz+end*17),new Vector3(.3f,.28f,26),curb,true);
                    }
                    else Detail("Curb",new Vector3(cx+side*29.8f,.18f,cz),new Vector3(.3f,.28f,60),curb,true);
                    Detail("Curb",new Vector3(cx,.18f,cz+side*29.8f),new Vector3(60,.28f,.3f),curb,true);
                }
                if(x==1&&z==0) {BuildRescuePark(cx,cz);continue;}
                for(int a=-1;a<=1;a+=2) for(int b=-1;b<=1;b+=2)
                {
                    bool hero=(x==-1||x==0)&&z>=-2&&z<=0;
                    float h=hero?18+random.Next(8)*4:40+random.Next(55);
                    Building(new Vector3(cx+a*14,.28f,cz+b*14),24,h,24,random.Next(3)==0?0:1,hero,random.Next(100));
                }
            }
            // Detail the three blocks along the initial avenue, with clear sight lines at crossings.
            for(int z=-148;z<=68;z+=24) if(Mathf.Abs(z-Mathf.Round(z/80f)*80)>20)
                foreach(int side in new[]{-1,1}) Streetscape(side,z);
            foreach(int side in new[]{-1,1})
            {
                Detail("Boundary",new Vector3(side*290,1,0),new Vector3(1,2,580),curb,true);
                Detail("Boundary",new Vector3(0,1,side*290),new Vector3(580,2,1),curb,true);
            }
            AddCityLife();
            FinishCityBoundary();
            // Only immutable geometry is batched. Signals, traffic and the player stay dynamic.
            var batch=new List<GameObject>();
            foreach(var filter in districtRoot.GetComponentsInChildren<MeshFilter>())batch.Add(filter.gameObject);
            StaticBatchingUtility.Combine(batch.ToArray(),districtRoot.gameObject);
            CreateDistrictTraffic();
        }
        void Building(Vector3 basePosition,float width,float height,float depth,int finish,bool detailed,int seed)
        {
            var building=new GameObject("Building • "+seed).transform;building.SetParent(districtRoot,false);building.localPosition=basePosition;
            var collider=building.gameObject.AddComponent<BoxCollider>();collider.center=new Vector3(0,height/2,0);collider.size=new Vector3(width,height,depth);
            FacadeShell(building,width,height,depth,districtFacades[finish],4);
            FacadeShell(building,width+.1f,4,depth+.1f,districtFacades[2],0);
            Box("Cornice",new Vector3(0,height+.1f,0),new Vector3(width+.7f,.45f,depth+.7f),curb,building,false);
            Box("Setback roof",new Vector3(0,height+1.5f,0),new Vector3(width*.65f,2.6f,depth*.65f),curb,building,false);
            if(!detailed) return;
            for(float y=4.2f;y<height;y+=4)
                Box("Stone stringcourse",new Vector3(0,y,0),new Vector3(width+.25f,.13f,depth+.25f),curb,building,false);
            foreach(int side in new[]{-1,1})
            {
                for(float offset=-9;offset<=9;offset+=6)
                {
                    // Keep the photographic shop bays visible; opaque blue slabs hid the atlas.
                    if(Mathf.Abs(offset)<1)Box("Entrance door",new Vector3(side*(width/2+.08f),1.5f,offset),new Vector3(.07f,2.4f,1.15f),glass,building,false);
                    Box("Shop transom",new Vector3(side*(width/2+.17f),2.95f,offset),new Vector3(.16f,.08f,3.95f),metal,building,false);
                    Box("Door jamb",new Vector3(side*(width/2+.17f),1.7f,offset+1.95f),new Vector3(.16f,3,.12f),metal,building,false);
                    Box("Handle",new Vector3(side*(width/2+.24f),1.3f,offset),new Vector3(.1f,.5f,.045f),white,building,false);
                }
                Box("Shop canopy",new Vector3(side*(width/2+.85f),3.3f,0),new Vector3(1.8f,.22f,14),storeSign,building,false);
                string[] shopNames={"HUDSON COFFEE","WESTSIDE MARKET","RIVER BOOKS","AVENUE DELI"};
                Label(shopNames[seed%shopNames.Length],new Vector3(side*(width/2+1.77f),3.15f,0),Quaternion.Euler(0,side>0?90:-90,0),.09f,building);
            }
            if(seed%3==0)
            {
                var tank=GameObject.CreatePrimitive(PrimitiveType.Cylinder);tank.name="Rooftop water tank";tank.transform.SetParent(building,false);tank.transform.localPosition=new Vector3(0,height+5,0);tank.transform.localScale=new Vector3(3.4f,2,3.4f);tank.GetComponent<Renderer>().sharedMaterial=wood;RemoveCollider(tank.GetComponent<Collider>());
                foreach(float dx in new[]{-1.3f,1.3f}) Box("Tank support",new Vector3(dx,height+2,0),new Vector3(.15f,3,2.8f),metal,building,false);
            }
        }
        void FacadeShell(Transform parent,float w,float h,float d,Material material,float ground)
        {
            var vertices=new List<Vector3>();var uv=new List<Vector2>();var triangles=new List<int>();
            Vector3[] starts={new Vector3(-w/2,ground,-d/2),new Vector3(w/2,ground,d/2),new Vector3(-w/2,ground,d/2),new Vector3(w/2,ground,-d/2)};
            Vector3[] rights={Vector3.right*w,Vector3.left*w,Vector3.back*d,Vector3.forward*d};
            for(int i=0;i<4;i++)
            {
                int n=vertices.Count;Vector3 up=Vector3.up*(h-ground);
                vertices.Add(starts[i]);vertices.Add(starts[i]+rights[i]);vertices.Add(starts[i]+up);vertices.Add(starts[i]+rights[i]+up);
                float u=rights[i].magnitude/12f,v=(h-ground)/12f;
                uv.Add(Vector2.zero);uv.Add(new Vector2(u,0));uv.Add(new Vector2(0,v));uv.Add(new Vector2(u,v));
                triangles.AddRange(new[]{n,n+2,n+1,n+2,n+3,n+1});
            }
            var mesh=new Mesh {name="Facade UV • 12m modules"};mesh.SetVertices(vertices);mesh.SetUVs(0,uv);mesh.SetTriangles(triangles,0);mesh.RecalculateNormals();mesh.RecalculateBounds();districtMeshes.Add(mesh);
            var shell=new GameObject("Textured architecture");shell.transform.SetParent(parent,false);shell.AddComponent<MeshFilter>().sharedMesh=mesh;shell.AddComponent<MeshRenderer>().sharedMaterial=material;
        }
        void StreetCorner(float x,float z)
        {
            Detail("Signal pole",new Vector3(x+11,3,z-11),new Vector3(.18f,6,.18f),metal);
            Detail("Signal arm",new Vector3(x+6,5.8f,z-11),new Vector3(10,.15f,.15f),metal);
            var housing=Box("Traffic signal",new Vector3(x+4,5.45f,z-11),new Vector3(.55f,1.3f,.45f),metal,transform,false);
            var red=Box("Red",new Vector3(0,.32f,-.24f),new Vector3(.3f,.3f,.04f),Mat("Signal red",new Color(1,.035f,.015f)),housing.transform,false);
            var green=Box("Green",new Vector3(0,-.32f,-.24f),new Vector3(.3f,.3f,.04f),Mat("Signal green",new Color(.04f,.85f,.25f)),housing.transform,false);
            var signal=housing.AddComponent<ManhattanSignal>();signal.Red=red;signal.Green=green;
            if(x==0)
            {
                Detail("Street sign",new Vector3(x+11,3.8f,z-11),new Vector3(2.4f,.48f,.08f),storeSign);
                Label((z/80+42).ToString("0")+" ST",new Vector3(x+11,3.8f,z-11.06f),Quaternion.Euler(0,180,0),.16f,districtRoot);
            }
        }
        void Streetscape(int side,float z)
        {
            float x=side*12;
            Detail("Lamp post",new Vector3(x,3.7f,z),new Vector3(.13f,7.4f,.13f),metal);
            Detail("Lamp arm",new Vector3(x-side*1.3f,7.3f,z),new Vector3(2.6f,.12f,.12f),metal);
            Detail("Lamp head",new Vector3(x-side*2.5f,7.2f,z),new Vector3(.9f,.16f,.4f),lamp);
            Detail("Tree planter",new Vector3(side*13,.35f,z+7),new Vector3(1.8f,.2f,2.2f),metal);
            Detail("Tree trunk",new Vector3(side*13,2,z+7),new Vector3(.24f,3.6f,.24f),wood);
            var crown=GameObject.CreatePrimitive(PrimitiveType.Sphere);crown.name="Tree canopy";crown.transform.SetParent(districtRoot,false);crown.transform.localPosition=new Vector3(side*13,4.5f,z+7);crown.transform.localScale=new Vector3(3.4f,4,3.4f);crown.GetComponent<Renderer>().sharedMaterial=leaf;RemoveCollider(crown.GetComponent<Collider>());
            Detail("Bench seat",new Vector3(side*15,.75f,z+3),new Vector3(.65f,.12f,2),wood);
            Detail("Bench back",new Vector3(side*15.3f,1.1f,z+3),new Vector3(.12f,.65f,2),wood);
            foreach(float offset in new[]{-.7f,.7f}) Detail("Bench leg",new Vector3(side*15,.45f,z+3+offset),new Vector3(.5f,.6f,.1f),metal);
            Detail("Drain",new Vector3(side*9.5f,.071f,z+5),new Vector3(.65f,.02f,1),metal);
            for(int n=0;n<7;n++) Detail("Drain bars",new Vector3(side*9.5f,.085f,z+4.6f+n*.13f),new Vector3(.6f,.02f,.035f),curb);
        }
        void CreateDistrictTraffic()
        {
            for(int i=0;i<10;i++)
            {
                var g=new GameObject("Traffic • sedan");g.transform.SetParent(transform,false);g.transform.position=new Vector3((i%5-2)*80+(i<5?4:-4),.8f,-130+i%5*43);
                var body=g.AddComponent<BoxCollider>();body.center=new Vector3(0,.15f,0);body.size=new Vector3(1.9f,1.5f,4.4f);
                var color=Mat("Vehicle paint",i%3==0?new Color(.85f,.52f,.055f):new Color(.18f+i*.025f,.23f,.28f),.65f);
                BuildSedan(g.transform,color,false,i%3);
                var rb=g.AddComponent<Rigidbody>();rb.isKinematic=true;
                g.AddComponent<ManhattanTraffic>().Direction=i<5?1:-1;
                if(i>=5) g.transform.rotation=Quaternion.Euler(0,180,0);
            }
        }
        void FinishPresentation()
        {
            var shader=Resources.Load<Shader>("ManhattanSky");
            if(shader!=null) {var sky=new Material(shader);materials.Add(sky);RenderSettings.skybox=sky;DriverCamera.clearFlags=CameraClearFlags.Skybox;}
            DriverCamera.allowHDR=false;DriverCamera.allowMSAA=true;
        }
        void UpgradeCockpit(Transform car) => BuildRefinedCockpit(car);
        void LateUpdate()
        {
            UpdateVehiclePresentation();
            UpdateRoute();
            UpdateGroundCampaign();
            if(readableTextMaterial&&districtFont)readableTextMaterial.mainTexture=districtFont.material.mainTexture;
        }
    }
}
