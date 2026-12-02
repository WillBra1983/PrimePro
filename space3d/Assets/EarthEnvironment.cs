using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        Material PaintTerra(Color color, bool luminous = false)
        {
            var shader = Resources.Load<Shader>(luminous ? "TerraGlow" : "TerraSurface");
            if(shader == null) shader = Shader.Find("Unlit/Color");
            var mat = new Material(shader) { color = color }; ownedMaterials.Add(mat); return mat;
        }
        void BuildMaterials()
        {
            cloudPaint = PaintTerra(new Color(.78f,.83f,.86f),true);
            var skyShader=Resources.Load<Shader>("TerraSky");
            if(skyShader!=null) { skyPaint=new Material(skyShader);ownedMaterials.Add(skyPaint); }
            seaPaint = PaintTerra(new Color(.08f,.29f,.36f));
            groundPaint = PaintTerra(new Color(.19f,.27f,.22f)); roadPaint = PaintTerra(new Color(.10f,.13f,.16f));
            metalPaint = PaintTerra(new Color(.24f,.31f,.36f)); glassPaint = PaintTerra(new Color(.045f,.18f,.24f));
            bluePaint = PaintTerra(new Color(.15f,.86f,1),true); redPaint = PaintTerra(new Color(1,.24f,.09f),true);
            whitePaint = PaintTerra(new Color(.76f,.81f,.8f)); tirePaint = PaintTerra(new Color(.035f,.043f,.049f));
            greenPaint = PaintTerra(new Color(.13f,.25f,.19f)); amberPaint = PaintTerra(new Color(1,.76f,.28f),true);
        }
        Transform Part(PrimitiveType type, Transform parent, string name, Vector3 position, Vector3 scale, Material material)
        {
            var obj = GameObject.CreatePrimitive(type); obj.name=name; obj.transform.SetParent(parent,false);
            obj.transform.localPosition=position; obj.transform.localScale=scale;
            obj.GetComponent<Renderer>().sharedMaterial=material;
            obj.GetComponent<Collider>().enabled=false;
            return obj.transform;
        }
        Transform Group(string name, Transform parent)
        {
            var obj=new GameObject(name).transform; obj.SetParent(parent,false); return obj;
        }
        void BuildEnvironment()
        {
            streetFrame=Group("Referencial da rua",world);
            SetupCityMaterials();
            SetupUrbanLight();
            skyDome = skyPaint == null ? null : Part(PrimitiveType.Sphere,world,"Céu atmosférico",Vector3.zero,Vector3.one*16000,skyPaint);
            // Fixed-size chunks recycle behind the camera; route length does not grow the scene.
            var random=new System.Random(8191+stage*127);
            for(int i=0;i<(Airborne?10:Mathf.CeilToInt(operation.Distance/140)+5);i++)
            {
                buildingDistrict=(i/4)%3;
                var piece=Group("Trecho de terreno "+i,streetFrame);
                road.Add(new RoadPiece { Body=piece, Distance=i*140 });
                Part(PrimitiveType.Cube,piece,"Solo",new Vector3(0,-1,0),new Vector3(1200,1,140),groundPaint);
                if(stage!=0) Part(PrimitiveType.Cube,piece,"Mar costeiro",new Vector3(-500,-.32f,0),new Vector3(420,.1f,140),seaPaint);
                Part(PrimitiveType.Cube,piece,"Asfalto",new Vector3(0,-.4f,0),new Vector3(21,.3f,140),roadPaint);
                for(int side=-1;side<=1;side+=2)
                {
                    Part(PrimitiveType.Cube,piece,"Faixa de acostamento",new Vector3(side*9.5f,-.22f,0),new Vector3(.18f,.05f,140),whitePaint);
                    if(Airborne||i*140<operation.Distance-(side<0?600:250)) Part(PrimitiveType.Cube,piece,"Barreira",new Vector3(side*12,.5f,0),new Vector3(.4f,1.2f,140),metalPaint);
                    for(int b=0;b<4;b++)
                    {
                        if((Airborne||i*140<operation.Distance-(side>0?320:600))&&!(i%4==2&&b==2)) BuildCityBlock(piece,side,b,random);
                        else if(!Airborne&&side<0&&i*140<operation.Distance+100)
                        {
                            var setback=Group("Bairro além da via de retorno",piece);setback.localPosition=Vector3.left*55;
                            BuildCityBlock(setback,side,b,random);
                        }
                    }
                    if(Airborne) Part(PrimitiveType.Sphere,piece,"Encosta",new Vector3(side*260,-40,25),new Vector3(380,Airborne?270:180,220),greenPaint);
                    for(int t=0;t<(Airborne||i*140<operation.Distance-(side<0?600:250)?4:0);t++)
                    {
                        if(stage==0&&i==1) {SamplePalm(piece,side*15.5f,-54+t*31);continue;}
                        var tree=Part(PrimitiveType.Cylinder,piece,"Árvore",new Vector3(side*(19+t*7),3,-54+t*31),new Vector3(1,3,1),tirePaint);
                        Part(PrimitiveType.Sphere,tree,"Copa",new Vector3(0,1.1f,0),new Vector3(6,1.8f,6),greenPaint);
                    }
                }
                for(int mark=0;mark<7;mark++) for(int divider=-1;divider<=1;divider+=2)
                    Part(PrimitiveType.Cube,piece,"Separação entre faixas",new Vector3(divider*2.5f,-.21f,-62+mark*20),new Vector3(.14f,.025f,7),whitePaint);
                if(!Airborne&&i*140<operation.Distance-600) BuildUrbanJunction(piece,i);
                if(stage==0&&i==1) SampleStreetDetails(piece);
                CombineScenery(piece);
            }
            BuildDestination();
            if(Airborne)
            {
                for(int i=0;i<15;i++)
                {
                    var cloud=Group("Banco de nuvens",world);
                    float x=(i%2==0?-1:1)*(170+i*22);
                    for(int puff=0;puff<3;puff++) Part(PrimitiveType.Sphere,cloud,"Nuvem",new Vector3(x+puff*50,245+i%3*65+puff*5,150+i*80),new Vector3(160,60+puff*14,105),cloudPaint);
                }
            }
            if(stage>=4)
            {
                var baseSite=Group("Centro de lançamento",world); baseSite.position=new Vector3(140,0,760);
                Part(PrimitiveType.Cylinder,baseSite,"Torre",new Vector3(0,40,0),new Vector3(7,40,7),whitePaint);
                Part(PrimitiveType.Cube,baseSite,"Pórtico",new Vector3(-15,50,0),new Vector3(8,100,9),metalPaint);
                Part(PrimitiveType.Cube,baseSite,"Plataforma",new Vector3(0,1,0),new Vector3(80,2,80),roadPaint);
            }
            earthGlobe=null;
            if(stage==5)
            {
                var orbitalShader=Resources.Load<Shader>("OrbitalSurface");
                if(orbitalShader!=null)
                {
                    var earthMat=new Material(orbitalShader); ownedMaterials.Add(earthMat);
                    earthMat.mainTexture=Resources.Load<Texture2D>("Astro/EarthDay"); earthMat.SetFloat("_Planet",1); earthMat.SetFloat("_Rim",.7f);
                    earthGlobe=Part(PrimitiveType.Sphere,world,"Terra abaixo da ascensão",new Vector3(0,-6100,5000),Vector3.one*12000,earthMat);
                    earthGlobe.localRotation=Quaternion.Euler(0,70,20);
                }
            }
        }
        void CombineScenery(Transform piece)
        {
            // Combine by shared material once per chunk to limit mobile draw calls.
            var originals=new System.Collections.Generic.List<Transform>();
            foreach(Transform child in piece) originals.Add(child);
            var filters=piece.GetComponentsInChildren<MeshFilter>();
            var temporaryMeshes=new System.Collections.Generic.List<Mesh>();
            var paints=ownedMaterials;
            foreach(var mat in paints)
            {
                var parts=new System.Collections.Generic.List<CombineInstance>();
                foreach(var filter in filters)
                {
                    if(filter.GetComponent<Renderer>().sharedMaterial!=mat) continue;
                    var matrix=piece.worldToLocalMatrix*filter.transform.localToWorldMatrix;
                    Mesh geometry=filter.sharedMesh;
                    if(mat.HasProperty("_AtlasRect")||mat==roadPaint)
                    {geometry=SceneUV(filter,matrix,mat.HasProperty("_AtlasRect"));temporaryMeshes.Add(geometry);}
                    parts.Add(new CombineInstance { mesh=geometry,transform=matrix });
                }
                if(parts.Count==0) continue;
                // Each material group in a chunk stays below 65,535 vertices.
                var mesh=new Mesh { name="Cenário combinado",indexFormat=UnityEngine.Rendering.IndexFormat.UInt16 };
                mesh.CombineMeshes(parts.ToArray()); ownedMeshes.Add(mesh);
                var merged=Group("Cenário estático",piece);
                merged.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;
                merged.gameObject.AddComponent<MeshRenderer>().sharedMaterial=mat;
            }
            foreach(var temporary in temporaryMeshes) ReleaseOwned(temporary);
            foreach(var original in originals) {original.gameObject.SetActive(false);ReleaseOwned(original.gameObject);}
        }
        void BuildVehicles()
        {
            player=Group("Veículo do jogador",world);
            if(!Airborne)
            {
                BuildCar(player,whitePaint,true);
                foreach(var exterior in player.GetComponentsInChildren<Renderer>()) exterior.enabled=false;
            }
            else BuildAircraft(player,operation.Vehicle,whitePaint);
            wingman=null;
            if(Airborne)
            {
                wingman=Group("Ícaro • ala aliado",world); BuildAircraft(wingman,EarthVehicle.Fighter,metalPaint);
            }
        }
        Mesh carBodyMesh;
        Transform CarBody(Transform parent,Material paint)
        {
            if(carBodyMesh==null)
            {
                var vertices=new Vector3[32];var triangles=new int[180];
                float[] z={-2.25f,-1.45f,.9f,2.2f};float[] width={.86f,1.02f,.98f,.83f};float[] top={.79f,.95f,.91f,.73f};
                for(int ring=0;ring<4;ring++)
                {
                    float w=width[ring],h=top[ring];
                    Vector2[] profile={new Vector2(-w*.8f,.42f),new Vector2(w*.8f,.42f),new Vector2(w,.54f),new Vector2(w,h-.12f),
                        new Vector2(w*.78f,h),new Vector2(-w*.78f,h),new Vector2(-w,h-.12f),new Vector2(-w,.54f)};
                    for(int k=0;k<8;k++) vertices[ring*8+k]=new Vector3(profile[k].x,profile[k].y,z[ring]);
                }
                int t=0;
                for(int ring=0;ring<3;ring++) for(int k=0;k<8;k++)
                {
                    int a=ring*8+k,b=ring*8+(k+1)%8,c=a+8,d=b+8;
                    triangles[t++]=a;triangles[t++]=c;triangles[t++]=b;
                    triangles[t++]=b;triangles[t++]=c;triangles[t++]=d;
                }
                for(int k=1;k<7;k++)
                {
                    triangles[t++]=0;triangles[t++]=k;triangles[t++]=k+1;
                    triangles[t++]=24;triangles[t++]=24+k+1;triangles[t++]=24+k;
                }
                for(int i=0;i<triangles.Length;i+=3) { int swap=triangles[i+1];triangles[i+1]=triangles[i+2];triangles[i+2]=swap; }
                carBodyMesh=new Mesh { name="Carroceria chanfrada",vertices=vertices,triangles=triangles };
                carBodyMesh.RecalculateNormals();ownedMeshes.Add(carBodyMesh);
            }
            var body=Group("Carroceria",parent);body.gameObject.AddComponent<MeshFilter>().sharedMesh=carBodyMesh;
            body.gameObject.AddComponent<MeshRenderer>().sharedMaterial=paint;return body;
        }
        void SweptWing(Transform parent,int side,float span,float sweep,Material paint)
        {
            var vertices=new[]{new Vector3(side*.6f,-.2f,1),new Vector3(side*span*.5f,-.2f,sweep),new Vector3(side*.6f,-.2f,-2.5f),
                new Vector3(side*.6f,-.42f,1),new Vector3(side*span*.5f,-.42f,sweep),new Vector3(side*.6f,-.42f,-2.5f)};
            int[] triangles={0,1,2,3,5,4,0,3,1,1,3,4,1,4,2,2,4,5,2,5,0,0,5,3};
            if(side<0) for(int i=0;i<triangles.Length;i+=3) { int saved=triangles[i+1];triangles[i+1]=triangles[i+2];triangles[i+2]=saved; }
            var mesh=new Mesh { name="Asa enflechada",vertices=vertices,triangles=triangles };mesh.RecalculateNormals();ownedMeshes.Add(mesh);
            var wing=Group("Asa",parent);wing.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;wing.gameObject.AddComponent<MeshRenderer>().sharedMaterial=paint;
        }
        void BuildCar(Transform parent,Material paint,bool animate)
        {
            CarBody(parent,paint);
            Part(PrimitiveType.Cube,parent,"Cabine",new Vector3(0,1.23f,-.3f),new Vector3(1.67f,.72f,2.25f),paint);
            var windshield=Part(PrimitiveType.Cube,parent,"Para-brisa",new Vector3(0,1.4f,.86f),new Vector3(1.48f,.46f,.07f),glassPaint);
            windshield.localRotation=Quaternion.Euler(20,0,0);
            Part(PrimitiveType.Cube,parent,"Vidro traseiro",new Vector3(0,1.4f,-1.44f),new Vector3(1.45f,.42f,.06f),glassPaint);
            for(int side=-1;side<=1;side+=2)
            {
                Part(PrimitiveType.Cube,parent,"Vidro lateral",new Vector3(side*.845f,1.4f,-.3f),new Vector3(.025f,.4f,1.75f),glassPaint);
                Part(PrimitiveType.Cube,parent,"Farol",new Vector3(side*.66f,.82f,2.22f),new Vector3(.44f,.22f,.05f),amberPaint);
                Part(PrimitiveType.Cube,parent,"Lanterna",new Vector3(side*.7f,.79f,-2.22f),new Vector3(.4f,.15f,.05f),redPaint);
                for(int end=-1;end<=1;end+=2)
                {
                    var wheel=Part(PrimitiveType.Cylinder,parent,"Roda",new Vector3(side*1.02f,.49f,end*1.36f),new Vector3(.87f,.2f,.87f),tirePaint);
                    wheel.localRotation=Quaternion.Euler(0,0,90);
                    Part(PrimitiveType.Cube,wheel,"Raio da roda",new Vector3(0,side*.99f,0),new Vector3(.7f,.04f,.09f),metalPaint);
                    if(animate) wheels.Add(wheel);
                }
            }
            if(animate) Part(PrimitiveType.Cube,parent,"Módulo protegido M1",new Vector3(0,1.65f,-.45f),new Vector3(.8f,.14f,.65f),bluePaint);
        }
        void BuildAircraft(Transform parent,EarthVehicle vehicle,Material paint)
        {
            float span=vehicle==EarthVehicle.Aircraft?13:vehicle==EarthVehicle.Shuttle?8:10;
            var fuselage=Part(PrimitiveType.Sphere,parent,"Fuselagem",Vector3.zero,new Vector3(2,1.6f,10),paint);
            Part(PrimitiveType.Sphere,parent,"Cockpit",new Vector3(0,.6f,1.9f),new Vector3(1.3f,1.1f,2.6f),glassPaint);
            SweptWing(parent,-1,span,vehicle==EarthVehicle.Aircraft?-.2f:-3,paint);
            SweptWing(parent,1,span,vehicle==EarthVehicle.Aircraft?-.2f:-3,paint);
            Part(PrimitiveType.Cube,parent,"Estabilizador",new Vector3(0,.1f,-3.8f),new Vector3(4.5f,.16f,1.2f),paint);
            Part(PrimitiveType.Cube,parent,"Leme",new Vector3(0,1,-3.8f),new Vector3(.18f,2.3f,1.5f),paint);
            for(int side=-1;side<=1;side+=2)
            {
                Part(PrimitiveType.Sphere,parent,"Motor",new Vector3(side*1.2f,-.2f,-3),new Vector3(.8f,.8f,3.2f),metalPaint);
                Part(PrimitiveType.Sphere,parent,"Exaustão",new Vector3(side*1.2f,-.2f,-4.6f),new Vector3(.55f,.55f,.12f),amberPaint);
                Part(PrimitiveType.Sphere,parent,"Luz de navegação",new Vector3(side*span*.49f,-.22f,-.7f),Vector3.one*.2f,side<0?redPaint:bluePaint);
            }
        }
        void BuildContactPool()
        {
            for(int kind=0;kind<4;kind++)
            {
                if((kind==1&&!Airborne)||(kind==0&&Airborne)||(kind==2&&!Airborne)||(kind==3&&Airborne)) continue;
                for(int i=0;i<10;i++)
                {
                    var body=Group(kind==0?"Tráfego":kind==1?"Módulo de dados":"Drone hostil",world);
                    if(kind==0) BuildCar(body,metalPaint,false);
                    else if(kind==3)
                    {
                        BuildCar(body,metalPaint,false);
                        Part(PrimitiveType.Cube,body,"Identificador hostil",new Vector3(0,1.8f,0),new Vector3(1.3f,.1f,.2f),redPaint);
                        Part(PrimitiveType.Sphere,body,"Emissor",new Vector3(0,1.9f,.5f),Vector3.one*.35f,redPaint);
                    }
                    else if(kind==1)
                    {
                        Part(PrimitiveType.Capsule,body,"Módulo de telemetria",Vector3.zero,new Vector3(1.4f,1.8f,1.4f),metalPaint);
                        Ring(body,Vector3.zero,3,.065f,amberPaint);
                    }
                    else BuildAircraft(body,EarthVehicle.Fighter,metalPaint);
                    if(kind==0||kind==3) CombineScenery(body);
                    body.gameObject.SetActive(false); contacts.Add(new Contact { Body=body,Kind=kind });
                }
            }
            for(int i=0;i<72;i++)
            {
                var body=Part(PrimitiveType.Cube,world,"Pulso",Vector3.zero,new Vector3(.25f,.25f,3),bluePaint);
                body.gameObject.SetActive(false); rounds.Add(new Round { Body=body });
            }
        }
        void UpdatePresentation(float dt)
        {
            if(player==null||(hubInterior!=null&&hubInterior.gameObject.activeSelf&&run.Ended)) return;
            player.position=new Vector3(playerPosition.x,BaseAltitude+playerPosition.y,0);
            player.rotation=Quaternion.Euler(Airborne?-filtered.y*5:0,filtered.x*(Airborne?7:10),Airborne?-filtered.x*22:0);
            if(Flying) foreach(var wheel in wheels) wheel.Rotate(Vector3.up,run.Speed*dt*110,Space.Self);
            float travelled=run.Distance;
            if(!Airborne)
            {
                var frame=run.Road;var rotation=Quaternion.Euler(0,-frame.Yaw,0);
                streetFrame.rotation=rotation;streetFrame.position=rotation*new Vector3(-frame.X,0,-frame.Z);
                if(skyPaint!=null) skyPaint.SetVector("_SunDirection",rotation*new Vector3(-.55f,.32f,.77f));
            }
            else if(skyPaint!=null) skyPaint.SetVector("_SunDirection",new Vector3(-.55f,.32f,.77f));
            foreach(var piece in road)
            {
                float z=Airborne?piece.Distance-travelled:piece.Distance;
                if(Airborne) while(z < -180) z+=1400;
                piece.Body.localPosition=new Vector3(0,0,z);
                piece.Body.gameObject.SetActive((Airborne||Mathf.Abs(piece.Distance-run.Road.Z)<1400)&&(stage!=5||travelled<operation.Distance*.55f));
            }
            UpdateRoadPresentation(dt);
            if(wingman!=null)
            {
                var desired=player.position+new Vector3(-22,4,16);
                wingman.position=Vector3.Lerp(wingman.position,desired,dt<=0?1:1-Mathf.Exp(-dt*2.5f));
                wingman.rotation=Quaternion.Euler(0,0,-filtered.x*13);
            }
            if(view!=null)
            {
                var offset=Airborne?new Vector3(0,1.08f,1.9f):new Vector3(-.35f,1.24f,.25f);
                view.transform.position=player.position+offset;
                collisionKick=Mathf.MoveTowards(collisionKick,0,dt);
                view.transform.rotation=Quaternion.Euler(0,Airborne?0:filtered.x*2.5f*run.Speed/(run.Speed+10),Airborne&&!reducedMotion?-filtered.x*2:!reducedMotion?Mathf.Sin(collisionKick*80)*collisionKick*3:0);
                if(steeringWheel!=null) steeringWheel.localRotation=Quaternion.Euler(0,0,-filtered.x*65-(Airborne?0:Mathf.DeltaAngle(run.Road.Yaw,EarthReturn.Sample(run.Distance+.5f,operation.Distance).Yaw)*run.Speed*4));
                if(speedReadout!=null) speedReadout.text=(run.Speed*3.6f).ToString("000");
                float ascent=stage==5?Mathf.Clamp01(run.Distance/operation.Distance):0;
                view.backgroundColor=Color.Lerp(new Color(.26f,.43f,.61f),new Color(.008f,.016f,.035f),ascent);
                if(skyDome!=null) { skyDome.position=view.transform.position;skyPaint.SetFloat("_SpaceBlend",ascent); }
                RenderSettings.fogDensity=Mathf.Lerp(Airborne?.00065f:.0018f,0,ascent);
                RenderSettings.fogColor=Color.Lerp(new Color(.4f,.51f,.59f),new Color(.06f,.13f,.22f),ascent);
            }
            if(engine!=null)
            {
                engine.volume=Flying?.06f:0; engine.pitch=.6f+run.Speed/operation.Cruise*.55f;
                if(Flying&&!engine.isPlaying) engine.Play();
            }
        }
        void EnsureSound()
        {
            if(engine!=null) return;
            engine=gameObject.AddComponent<AudioSource>();engine.loop=true;engine.playOnAwake=false;
            effects=gameObject.AddComponent<AudioSource>();effects.playOnAwake=false;
            engineClip=Tone("Motor",1,63,0); fireClip=Tone("Pulso",.12f,620,.2f);impactClip=Tone("Impacto",.22f,92,.7f);
            engine.clip=engineClip;
        }
        static AudioClip Tone(string name,float duration,float frequency,float noise)
        {
            const int rate=22050;var samples=new float[Mathf.RoundToInt(rate*duration)];var random=new System.Random(127);
            for(int i=0;i<samples.Length;i++)
            {
                float t=i/(float)rate;float envelope=duration>.9f?1:Mathf.Sin(Mathf.PI*i/samples.Length);
                samples[i]=(Mathf.Sin(t*frequency*Mathf.PI*2)*(1-noise)+(float)(random.NextDouble()*2-1)*noise)*envelope*.4f;
            }
            var clip=AudioClip.Create(name,samples.Length,1,rate,false);clip.SetData(samples,0);return clip;
        }
    }
}
