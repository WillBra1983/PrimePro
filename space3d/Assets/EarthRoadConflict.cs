using UnityEngine;
using System.Collections.Generic;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        RoadPursuit pursuit;
        RoadBonuses roadBonus;
        readonly List<Transform> roadAllies=new List<Transform>();
        readonly List<Transform> roadExplosions=new List<Transform>();
        readonly float[] explosionLife=new float[6];
        float coverUntil,coverReady,allyFireAt,mirrorAt;
        bool supportRequested;
        Camera mirrorCamera;
        RenderTexture mirrorTarget;
        Material mirrorPaint;
        static Rect GasPedal => new Rect(800,420,140,86);
        static Rect BrakePedal => new Rect(650,420,130,86);
        Vector2 ScreenOnCanvas(Vector2 screen)
        {
            Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float unit=Mathf.Min(safe.width/960,safe.height/540);
            float x=safe.xMin+(safe.width-960*unit)*.5f,y=Screen.height-safe.yMax+(safe.height-540*unit)*.5f;
            return new Vector2((screen.x-x)/unit,(Screen.height-screen.y-y)/unit);
        }
        void ReadPedals()
        {
            bool gas=Input.GetKey(KeyCode.W)||Input.GetKey(KeyCode.UpArrow)||Input.GetKey(KeyCode.LeftShift);
            bool brake=Input.GetKey(KeyCode.S)||Input.GetKey(KeyCode.DownArrow)||Input.GetKey(KeyCode.X)||Input.GetKey(KeyCode.Space);
            if(Input.GetMouseButton(0))
            {
                var pointer=ScreenOnCanvas(Input.mousePosition);gas|=GasPedal.Contains(pointer);brake|=BrakePedal.Contains(pointer);
            }
            for(int i=0;i<Input.touchCount;i++)
            {
                var touch=Input.GetTouch(i);if(touch.phase==TouchPhase.Ended||touch.phase==TouchPhase.Canceled) continue;
                var pointer=ScreenOnCanvas(touch.position);gas|=GasPedal.Contains(pointer);brake|=BrakePedal.Contains(pointer);
            }
            brakeInput=brake?1:0;throttle=gas&&!brake?1:0;
            if(Input.GetKeyDown(KeyCode.E)) supportRequested=true;
        }
        void BuildRoadActors()
        {
            pursuit=new RoadPursuit(stage);roadBonus=new RoadBonuses();roadAllies.Clear();roadExplosions.Clear();
            coverReady=coverUntil=allyFireAt=0;supportRequested=false;
            for(int i=0;i<explosionLife.Length;i++) explosionLife[i]=0;
            foreach(var part in carInterior.GetComponentsInChildren<Transform>(true)) part.gameObject.layer=12;
            if(Airborne) return;
            for(int i=0;i<2;i++)
            {
                var ally=Group(i==0?"Ícaro • escolta terrestre":"Noa • cobertura terrestre",world);
                BuildCar(ally,i==0?whitePaint:metalPaint,false);
                Part(PrimitiveType.Cube,ally,"Identificação aliada",new Vector3(0,1.8f,0),new Vector3(1.3f,.1f,.2f),bluePaint);
                CombineScenery(ally);roadAllies.Add(ally);
            }
            for(int i=0;i<6;i++)
            {
                var flash=Part(PrimitiveType.Sphere,world,"Impacto do perseguidor",Vector3.zero,Vector3.one,amberPaint);
                flash.gameObject.SetActive(false);roadExplosions.Add(flash);
            }
        }
        int ActiveRoadThreats()
        {
            int count=0;foreach(var c in contacts) if(c.Active&&c.Kind==3) count++;return count;
        }
        bool SpawnPursuer()
        {
            foreach(var c in contacts)
            {
                if(c.Active||c.Kind!=3) continue;
                c.Active=true;c.Impacted=false;c.Health=6;
                c.Position=new Vector3(pursuit.Deployed%2==0?-5:5,BaseAltitude,-85);
                c.Velocity=Vector3.forward*operation.Cruise*1.04f;c.Phase=pursuit.Deployed;c.FireAt=run.Time+3;
                c.Body.position=c.Position;c.Body.rotation=Quaternion.identity;c.Body.gameObject.SetActive(true);
                pursuit.Deployed++;
                radio.Publish("Ícaro","Contato hostil na retaguarda. Estou vendo o emissor no teto. Acelere para abrir distância; nossa escolta vai responder ao ataque.",run.Time);
                return true;
            }
            return false;
        }
        void TickRoadConflict(float dt)
        {
            roadBonus.Advance(dt);
            if(pursuit.Deployed<pursuit.Waves && run.Distance>operation.Distance*(.10f+pursuit.Deployed*.16f)) SpawnPursuer();
            if(supportRequested&&run.Time>=coverReady)
            {
                coverUntil=run.Time+7;coverReady=run.Time+20;supportRequested=false;
                radio.Publish("Ícaro","Cobertura reforçada. Vamos concentrar os disparos no perseguidor mais próximo. Procure uma faixa livre e siga para o acesso seguro.",run.Time);
            }
            supportRequested=false;
            Contact target=null;int active=0;
            foreach(var c in contacts)
            {
                if(!c.Active||c.Kind!=3) continue;
                if(c.Position.z < -220)
                {
                    pursuit.Escaped++;run.Score=SpaceCampaign.ScoreAfter(run.Score,127);Deactivate(c);continue;
                }
                active++;
                float lane=Mathf.Clamp(playerPosition.x+(c.Phase%2==0?-4:4),-7,7);
                c.Position.x=Mathf.MoveTowards(c.Position.x,lane,dt*2.2f);c.Body.position=c.Position;
                c.Velocity.z=c.Position.z> -22?Mathf.Min(operation.Cruise,run.Speed):operation.Cruise*1.04f;
                if(run.Time>=c.FireAt && Mathf.Abs(c.Position.z)<150)
                {
                    Vector3 origin=c.Position+Vector3.up*1.9f;
                    Shoot(origin,(player.position+Vector3.up-origin).normalized*120,false);c.FireAt=run.Time+2.8f;
                }
                if(target==null||Mathf.Abs(c.Position.z)<Mathf.Abs(target.Position.z)) target=c;
            }
            pursuit.Advance(dt,active);
            if(target!=null&&Mathf.Abs(target.Position.z)<145&&run.Time>=allyFireAt)
            {
                foreach(var ally in roadAllies)
                {
                    Vector3 origin=ally.position+Vector3.up*1.9f;
                    Shoot(origin,(target.Position+Vector3.up-origin).normalized*200,true);
                }
                allyFireAt=run.Time+(run.Time<coverUntil?.45f:1.5f);
            }
            for(int i=0;i<roadExplosions.Count;i++)
            {
                if(explosionLife[i]<=0) continue;explosionLife[i]-=dt;
                roadExplosions[i].localScale=Vector3.one*(1+(1-explosionLife[i]/.6f)*6);
                if(explosionLife[i]<=0) roadExplosions[i].gameObject.SetActive(false);
            }
        }
        void RoadEnemyDefeated(Contact target)
        {
            pursuit.Defeated++;
            for(int i=0;i<roadExplosions.Count;i++)
            {
                if(explosionLife[i]>0) continue;explosionLife[i]=.6f;
                roadExplosions[i].position=target.Position+Vector3.up;roadExplosions[i].gameObject.SetActive(true);break;
            }
        }
        void SetupRoadMirror(Transform surface)
        {
            if(mirrorTarget==null)
            {
                mirrorTarget=new RenderTexture(256,96,16){name="Retrovisor • retaguarda"};mirrorTarget.Create();
                var shader=Resources.Load<Shader>("VehicleScreen");
                if(shader!=null) {mirrorPaint=new Material(shader);ownedMaterials.Add(mirrorPaint);mirrorPaint.mainTexture=mirrorTarget;}
                var cameraObject=new GameObject("Câmera do retrovisor");cameraObject.transform.SetParent(transform,false);
                mirrorCamera=cameraObject.AddComponent<Camera>();mirrorCamera.enabled=false;mirrorCamera.fieldOfView=65;
                mirrorCamera.nearClipPlane=.15f;mirrorCamera.farClipPlane=600;mirrorCamera.cullingMask=~(1<<12);
                mirrorCamera.targetTexture=mirrorTarget;mirrorCamera.clearFlags=CameraClearFlags.SolidColor;
            }
            if(mirrorPaint!=null) surface.GetComponent<Renderer>().sharedMaterial=mirrorPaint;
        }
        void UpdateRoadPresentation(float dt)
        {
            if(Airborne) return;
            for(int i=0;i<roadAllies.Count;i++)
            {
                var frame=run.Road;var ahead=EarthReturn.Sample(run.Distance+(i==0?-16:18),operation.Distance);
                var relative=Quaternion.Euler(0,-frame.Yaw,0)*new Vector3(ahead.X-frame.X,0,ahead.Z-frame.Z);
                float lateral=Mathf.Clamp(playerPosition.x+(i==0?-4:4),-7.5f,EarthAccess.RightEdge(run.ArrivalRemaining));
                relative+=Quaternion.Euler(0,ahead.Yaw-frame.Yaw,0)*Vector3.right*lateral;
                var desired=relative+Vector3.up*BaseAltitude;
                roadAllies[i].rotation=Quaternion.Euler(0,ahead.Yaw-frame.Yaw,0);
                roadAllies[i].position=Vector3.Lerp(roadAllies[i].position,desired,dt<=0?1:1-Mathf.Exp(-dt*4));
            }
            if(integrityReadout!=null) integrityReadout.text=run.Hull.ToString("0")+"%";
            if(protectionLamp!=null) protectionLamp.GetComponent<Renderer>().sharedMaterial=roadBonus!=null&&roadBonus.Shield>0?amberPaint:metalPaint;
            if(gearReadout!=null) gearReadout.text="D"+EarthDriving.Gear(run.Speed);
            if(mirrorCamera!=null && storyMode!=StoryMode.Aftermath && (dt<=0||Time.realtimeSinceStartup>=mirrorAt))
            {
                mirrorCamera.transform.position=player.position+new Vector3(0,1.5f,-2.5f);
                mirrorCamera.transform.rotation=Quaternion.Euler(0,180,0);mirrorCamera.backgroundColor=view.backgroundColor;
                mirrorCamera.Render();mirrorAt=Time.realtimeSinceStartup+.1f;
            }

        }
        void ReleaseRoadMirror()
        {
            if(mirrorCamera!=null) mirrorCamera.targetTexture=null;
            if(mirrorTarget!=null) {mirrorTarget.Release();ReleaseOwned(mirrorTarget);}
        }
    }
}
