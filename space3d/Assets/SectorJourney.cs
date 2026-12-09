using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight
    {
        Transform journeyRoot, journeyTransport;
        int transportLeg;
        bool JourneyObjectiveReady => PrimeGoalReady&&(!mission.RequiresSurvey||scans>=SectorMission.ScansPerSector)&&(!mission.EscortFlight||transportLeg>=journeyPoints.Length);
        Material journeySky, groundPaint, cloudPaint, oceanPaint;
        Vector3[] journeyPoints;
        int journeyLeg;
        bool routePilot, commanderDefeated;
        bool AtmosphericFlight => mission.Landscape<2;
        Vector3 JourneyWorld(int index) => journeyRoot.TransformPoint(journeyPoints[Mathf.Clamp(index,0,journeyPoints.Length-1)]);
        Vector3 JourneyLocal(float z)
        {
            float phase=stage*.47f;
            return new Vector3((Mathf.Sin(z/1100+phase)-Mathf.Sin(phase))*240,
                Mathf.Sin(z/1500)* (AtmosphericFlight?55:180), z);
        }
        void BuildJourneyWorld()
        {
            journeyRoot=Anchor("Percurso / "+mission.LandscapeName,sector,Vector3.zero);
            journeyLeg=transportLeg=0;journeyTransport=null;routePilot=commanderDefeated=false;
            planetBody=moonBody=null;
            journeyPoints=new Vector3[7];
            for(int i=0;i<journeyPoints.Length;i++)journeyPoints[i]=JourneyLocal((i+1)*mission.RouteLength/journeyPoints.Length);
            if(!journeySky)journeySky=new Material(Resources.Load<Shader>("JourneySky"));
            journeySky.SetFloat("_Atmosphere",AtmosphericFlight?1:0);
            journeySky.SetColor("_Tint",mission.Landscape==4?new Color(.12f,.06f,.23f):new Color(.04f,.12f,.2f));
            RenderSettings.skybox=journeySky;
            cockpit.clearFlags=CameraClearFlags.Skybox;
            cockpit.farClipPlane=14000;
            ResetAdventure();
            var random=new System.Random(mission.StarSeed);
            if(!AtmosphericFlight) {starField=Anchor("Estrelas",sector,Vector3.zero);BuildStellarPoints(starField,random);}
            else starField=null;
            if(AtmosphericFlight)BuildEarthSurface();
            else
            {
                Vector3 center=mission.Landscape==2?new Vector3(-850,-80,950):new Vector3(-750,-110,1100);
                float diameter=mission.Landscape==2?700:600;
                var planet=Shape(PrimitiveType.Sphere,sector,center,Vector3.one*diameter,planetPaint,8);
                planet.name=mission.Landscape==2?"Terra":"Planeta estilizado";
                planet.GetComponent<MeshFilter>().sharedMesh=PlanetGeometry();planetBody=planet.transform;planetRadius=diameter*.5f;
                AddCelestial(planet.name,planet.transform,planetRadius);
                if(planetMap)Destroy(planetMap);
                planetMap=mission.Landscape==2?null:JourneyPlanetTexture(false);
                planetPaint.mainTexture=mission.Landscape==2?Resources.Load<Texture2D>("Astro/EarthDay"):planetMap;
                planetPaint.SetFloat("_Stylized",mission.Landscape==2?.72f:0);
                planetPaint.SetFloat("_CloudAmount",0);planetPaint.SetFloat("_NightStrength",0);
                planet.transform.rotation=Quaternion.Euler(0,32,-18);
                planetPaint.SetFloat("_Rim",.3f);
                planetPaint.SetVector("_SunDir",new Vector4(.2f,.5f,-.85f,0));
                if(mission.Landscape==2)
                {
                    if(!cloudMap)cloudMap=CloudTexture();
                    planetPaint.SetTexture("_CloudTex",cloudMap);planetPaint.SetFloat("_CloudAmount",.25f);
                    if(planetLimb)
                    {
                        planetLimb.SetColor("_Color",new Color(.10f,.36f,.8f));
                        planetLimb.SetVector("_SunDir",new Vector4(.2f,.5f,-.85f,0));
                        var air=Shape(PrimitiveType.Sphere,sector,center,Vector3.one*(diameter/ .986f),planetLimb);
                        air.name="Halo atmosférico da Terra";air.GetComponent<MeshFilter>().sharedMesh=planet.GetComponent<MeshFilter>().sharedMesh;
                        planetLimb.SetFloat("_InnerRadius",.986f);
                    }
                    var moon=Shape(PrimitiveType.Sphere,sector,new Vector3(430,100,1300),Vector3.one*200,moonPaint,8);
                    moon.name="Lua / referência de navegação";moon.GetComponent<MeshFilter>().sharedMesh=planet.GetComponent<MeshFilter>().sharedMesh;moonBody=moon.transform;AddCelestial("Lua",moonBody,100);
                    BuildSecondWorld();
                }
                if(mission.Landscape==5)
                    MakeRing(center,Quaternion.Euler(14,0,18),370,510,ringsPaint);
                for(int i=0;i<(mission.Landscape==2?10:mission.Landscape==3?90:38);i++)
                {
                    float z=180+(float)random.NextDouble()*mission.RouteLength;
                    Vector3 route=JourneyLocal(z);
                    var point=route+new Vector3((i%2==0?-1:1)*(100+(float)random.NextDouble()*500),-100+(float)random.NextDouble()*320,0);
                    float size=mission.Landscape==2?3+(float)random.NextDouble()*9:8+(float)random.NextDouble()*45;
                    var rock=Shape(mission.Landscape==3&&i%3==0?PrimitiveType.Cube:PrimitiveType.Sphere,journeyRoot,point,new Vector3(size,size*.7f,size*1.1f),dust,8);
                    if(i%3!=0)SculptRock(rock,i%stones.Length);
                    RegisterObstacle(rock,size,false,Vector3.zero);
                }
                if(mission.Landscape==2||mission.Landscape==3)BuildStation(JourneyLocal(mission.RouteLength*.28f)+new Vector3(220,-35,0));
                BuildFlightHazards(random);
            }
            if(mission.EscortFlight)
            {
                journeyTransport=Anchor("Transporte civil / escolta",journeyRoot,new Vector3(0,5,100));
                Loft("Casco do transporte",journeyTransport,forgedSkin,new[]{new Vector3(1.1f,0,-8),new Vector3(4,0,-4),new Vector3(3.7f,0,5),new Vector3(1.4f,0,9)},2.2f);
                Shape(PrimitiveType.Cube,journeyTransport,new Vector3(0,0,0),new Vector3(21,.5f,3),alloy);
                Shape(PrimitiveType.Sphere,journeyTransport,new Vector3(-2,0,-7),Vector3.one*1.7f,cyan);
                Shape(PrimitiveType.Sphere,journeyTransport,new Vector3(2,0,-7),Vector3.one*1.7f,cyan);
            }
            // The route is indicated by one active objective, not a tunnel of cyan posts.
        }
        Texture2D JourneyPlanetTexture(bool earth)
        {
            const int w=256,h=128;var map=new Texture2D(w,h,TextureFormat.RGB24,false);
            var pixels=new Color[w*h];
            for(int y=0;y<h;y++)for(int x=0;x<w;x++)
            {
                float u=x/(float)w,v=y/(float)h;
                float n=Mathf.PerlinNoise(u*7+stage*.1f,v*5)+.35f*Mathf.PerlinNoise(u*19,v*15);
                Color color=earth?(n>.72f?new Color(.24f,.49f,.32f):new Color(.025f,.22f,.48f)):
                    Color.Lerp(new Color(.3f,.15f,.12f),new Color(.7f,.47f,.26f),Mathf.Floor(n*5)/5);
                if(earth&&(v<.07f||v>.93f))color=new Color(.8f,.91f,.94f);
                pixels[y*w+x]=color;
            }
            map.SetPixels(pixels);map.Apply(false,true);return map;
        }
        void BuildEarthSurface()
        {
            planetBody=null;moonBody=null;
            if(!groundPaint)groundPaint=Paint(.18f,.4f,.36f);
            if(!oceanPaint)oceanPaint=Paint(.04f,.29f,.48f);
            if(!cloudPaint)cloudPaint=Paint(.84f,.9f,.96f,.75f);
            const int columns=31,rows=65;float width=8000,length=mission.RouteLength+6000;
            var vertices=new Vector3[columns*rows];var triangles=new int[(columns-1)*(rows-1)*6];
            for(int z=0;z<rows;z++)for(int x=0;x<columns;x++)
            {
                float px=(x/(float)(columns-1)-.5f)*width,pz=z/(float)(rows-1)*length-2600;
                float n=Mathf.PerlinNoise(px/1300+12+stage,pz/1500+18);
                float height=mission.Landscape==0?-340+Mathf.Max(0,n-.5f)*650:-500+n*490;
                // Keep the navigable valley clear. Terrain never follows the camera.
                float routeX=JourneyLocal(Mathf.Max(0,pz)).x;
                if(Mathf.Abs(px-routeX)<400)height=Mathf.Min(height,-200);
                vertices[z*columns+x]=new Vector3(px,height,pz);
                if(z==rows-1||x==columns-1)continue;int t=(z*(columns-1)+x)*6,a=z*columns+x;
                triangles[t]=a;triangles[t+1]=a+columns;triangles[t+2]=a+1;
                triangles[t+3]=a+1;triangles[t+4]=a+columns;triangles[t+5]=a+columns+1;
            }
            var mesh=new Mesh{name="Superfície terrestre leve",vertices=vertices,triangles=triangles};mesh.RecalculateNormals();mesh.RecalculateBounds();generatedMeshes.Add(mesh);
            var land=MeshObject("Terra / vale e costa",mesh,groundPaint);land.SetParent(journeyRoot,false);land.gameObject.layer=8;land.gameObject.AddComponent<MeshCollider>().sharedMesh=mesh;
            if(mission.Landscape==0)Shape(PrimitiveType.Cube,journeyRoot,new Vector3(0,-340,length*.5f-2600),new Vector3(width,3,length),oceanPaint,8);
            // Clouds share one mesh/material rather than a photographed sky panorama.
            var combines=new CombineInstance[72];Mesh sphere=null;
            var temp=GameObject.CreatePrimitive(PrimitiveType.Sphere);sphere=temp.GetComponent<MeshFilter>().sharedMesh;
            var random=new System.Random(mission.StarSeed);
            for(int i=0;i<combines.Length;i++)
            {
                float z=(float)random.NextDouble()*mission.RouteLength;
                var p=JourneyLocal(z)+new Vector3((i%2==0?-1:1)*(300+(float)random.NextDouble()*1700),230+(float)random.NextDouble()*260,0);
                combines[i]=new CombineInstance{mesh=sphere,transform=Matrix4x4.TRS(p,Quaternion.identity,new Vector3(190,35,90))};
            }
            temp.SetActive(false);Destroy(temp);
            var clouds=new Mesh{name="Nuvens agrupadas"};clouds.indexFormat=UnityEngine.Rendering.IndexFormat.UInt32;clouds.CombineMeshes(combines);generatedMeshes.Add(clouds);
            MeshObject("Nuvens do percurso",clouds,cloudPaint).SetParent(journeyRoot,false);
            // Distant settlements mark travel without costly building interiors or textures.
            for(int i=0;i<36;i++)
            {
                float z=200+i*mission.RouteLength/36;
                Shape(PrimitiveType.Cube,journeyRoot,JourneyLocal(z)+new Vector3(i%2==0?550:-600,-160,0),new Vector3(35,50+i%5*12,45),edge);
            }
        }
        void ToggleRoutePilot()
        {
            if(!InFlight)return;approachBody=false;routePilot=!routePilot;
            if(routePilot){ReleaseOrbit();ReleasePursuit();steer=Vector2.zero;}
            Notify(routePilot?"Navegação de percurso ativa":"Pilotagem manual");
        }
        Vector3 GuideJourney(float dt)
        {
            Vector3 target=JourneyWorld(journeyLeg);
            float speed=95;
            if(mission.EscortFlight&&journeyTransport&&transportLeg<journeyPoints.Length)
            {target=journeyTransport.position-journeyTransport.forward*70;speed=Mathf.Clamp(Vector3.Distance(pilot.position,target)*1.5f,0,95);}
            else if(mission.RequiresSurvey&&waypoint!=null&&journeyLeg>=(waypoint.Number-1)*2)
            {target=waypoint.Body.position;speed=Mathf.Clamp(Vector3.Distance(pilot.position,target)*1.1f,0,95);}
            Vector3 offset=target-pilot.position;
            if(offset.sqrMagnitude>.1f)pilot.rotation=Quaternion.RotateTowards(pilot.rotation,Quaternion.LookRotation(offset.normalized,Vector3.up),65*dt);
            return AvoidFlightObstacle(offset.normalized*speed);
        }
        void StepJourney()
        {
            Vector3 local=journeyRoot.InverseTransformPoint(pilot.position);
            bool passed=journeyLeg<journeyPoints.Length&&local.z>=journeyPoints[journeyLeg].z&&Mathf.Abs(local.x-journeyPoints[journeyLeg].x)<1200&&Mathf.Abs(local.y-journeyPoints[journeyLeg].y)<1000;
            if(journeyLeg<journeyPoints.Length&&(passed||Vector3.Distance(pilot.position,JourneyWorld(journeyLeg))<100))
            {
                journeyLeg++;Notify(journeyLeg==journeyPoints.Length?"Destino alcançado":"Trecho "+journeyLeg+" / "+journeyPoints.Length);
            }
            if(journeyTransport&&transportLeg<journeyPoints.Length)
            {
                Vector3 to=JourneyWorld(transportLeg)-journeyTransport.position;
                float gap=Vector3.Distance(pilot.position,journeyTransport.position);
                float speed=gap<500?72:18;
                journeyTransport.position+=to.normalized*Mathf.Min(to.magnitude,speed*Time.fixedDeltaTime);
                if(to.sqrMagnitude>1)journeyTransport.rotation=Quaternion.RotateTowards(journeyTransport.rotation,Quaternion.LookRotation(to,Vector3.up),40*Time.fixedDeltaTime);
                if(to.magnitude<100)transportLeg++;
            }
            if(commanderDefeated&&journeyLeg==journeyPoints.Length&&JourneyObjectiveReady)WinMission();
            if(journeyLeg==journeyPoints.Length&&JourneyObjectiveReady)routePilot=false;
        }
        void CompleteJourneyCombat()
        {
            commanderDefeated=true;
            if(journeyLeg==journeyPoints.Length&&JourneyObjectiveReady)WinMission();else Notify("Área segura. Siga o percurso até a extração.");
        }
        Vector3 JourneyEnemyDirection(Opponent enemy)
        {
            float localZ=journeyRoot.InverseTransformPoint(enemy.body.position).z;
            float z=localZ+450;
            Vector3 goal=journeyRoot.TransformPoint(JourneyLocal(z)+new Vector3(Mathf.Sin(localZ/600+enemy.slot)*80,enemy.slot%3*24,0));
            return (goal-enemy.body.position).normalized;
        }
    }
}
