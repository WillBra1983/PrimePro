using System.Collections.Generic;
using UnityEngine;
using PrimePro.Space3D;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        const string GroundClearKey="ppf.manhattan.campaign.cleared.v1",GroundScoreKey="ppf.manhattan.campaign.score.v1";
        GroundMission ground;
        GroundPhase shownGroundPhase;
        readonly FlightWeapons groundWeapons=new FlightWeapons();
        readonly HeldButton fireButton=new HeldButton();
        bool autoGroundFire,groundAim=true,pulseRequested,transitionPending;
        string radioMessage;float radioUntil,damageFlashUntil,nextGroundImpact;
        Transform combatRoot;
        Material hostilePaint,hostileCore,bossPaint,shotPaint,enemyShotPaint,impactPaint,repairPaint;
        AudioSource combatAudio;AudioClip shotCue,impactCue;
        int nextEnemyId;
        readonly List<GroundEnemy> groundEnemies=new List<GroundEnemy>(10);
        readonly List<GroundBolt> groundBolts=new List<GroundBolt>(96);
        readonly Stack<Transform> groundBoltPool=new Stack<Transform>(96);
        readonly List<GroundEffect> groundEffects=new List<GroundEffect>(20);
        readonly Stack<Transform> groundEffectPool=new Stack<Transform>(20);
        readonly List<Transform> repairs=new List<Transform>(6);
        readonly RaycastHit[] shotHits=new RaycastHit[32];
        GroundEnemy groundTarget;
        sealed class GroundEnemy
        {
            public int Id,Health,Maximum,PathIndex;
            public bool Boss,Escort,Runner;
            public int RouteNode,PreviousNode=-1;
            public Transform Body;
            public SphereCollider Hitbox;
            public float FireAt,PathAt,Phase,Radius;
            public int[] Path;
        }
        sealed class GroundBolt {public Transform Body;public Vector3 Velocity;public float Life;public bool Player;public int Damage;}
        sealed class GroundEffect {public Transform Body;public float Life,Size;}
        bool GroundDrivingLocked => ground!=null&&ground.LocksDriving;
        bool GroundCinematic => ground!=null&&(ground.Phase==GroundPhase.Boarding||ground.Phase==GroundPhase.Ascent||ground.Phase==GroundPhase.SpaceReady);
        bool GroundActivities => ground==null||ground.Phase==GroundPhase.FreeDrive;
        bool GroundBusy => ground!=null&&(ground.Fighting||ground.Phase==GroundPhase.Extraction||GroundCinematic);
        Transform CombatPart(PrimitiveType type,string name,Transform parent,Vector3 p,Vector3 scale,Material material)
        {
            var go=GameObject.CreatePrimitive(type);go.name=name;go.transform.SetParent(parent,false);go.transform.localPosition=p;go.transform.localScale=scale;
            go.GetComponent<Renderer>().sharedMaterial=material;RemoveCollider(go.GetComponent<Collider>());return go.transform;
        }
        void SetupGroundCampaign()
        {
            ground=new GroundMission();shownGroundPhase=GroundPhase.Briefing;
            combatRoot=new GameObject("Operation Manhattan • combat and rescue").transform;combatRoot.SetParent(transform,false);
            hostilePaint=PremiumMat("Drone armour",new Color(.15f,.19f,.22f),.6f,1);bossPaint=PremiumMat("Commander armour",new Color(.38f,.095f,.06f),.65f,1);
            hostileCore=VehicleLamp("Hostile core",new Color(1,.16f,.035f));hostileCore.SetColor("_EmissionColor",new Color(1,.1f,.01f)*1.5f);
            shotPaint=VehicleLamp("Cyan bolt",new Color(.08f,.8f,1));shotPaint.SetColor("_EmissionColor",new Color(.05f,.7f,1)*2);
            enemyShotPaint=VehicleLamp("Hostile bolt",new Color(1,.2f,.03f));enemyShotPaint.SetColor("_EmissionColor",new Color(1,.1f,.02f)*2);
            impactPaint=VehicleLamp("Impact flash",new Color(1,.6f,.1f));impactPaint.SetColor("_EmissionColor",new Color(1,.35f,.04f));
            repairPaint=VehicleLamp("Repair crate",new Color(.1f,.85f,.45f));repairPaint.SetColor("_EmissionColor",new Color(.04f,.6f,.15f));
            BuildDefenceMounts();
            combatAudio=Car.gameObject.AddComponent<AudioSource>();combatAudio.spatialBlend=0;combatAudio.volume=.13f;
            shotCue=CombatCue("Defence shot",660,.075f);impactCue=CombatCue("Impact",110,.18f);
            Radio("Lia: a rede da cidade foi tomada. Prepare o veículo para abrir um corredor de evacuação.",12);
        }
        AudioClip CombatCue(string name,float frequency,float duration)
        {
            const int rate=22050;var samples=new float[(int)(rate*duration)];
            for(int i=0;i<samples.Length;i++){float t=(float)i/samples.Length;samples[i]=Mathf.Sin(2*Mathf.PI*frequency*i/rate)*(1-t)*(1-t)*.4f;}
            var clip=AudioClip.Create(name,samples.Length,1,rate,false);clip.SetData(samples,0);vehicleClips.Add(clip);return clip;
        }
        void Radio(string message,float seconds=6) {radioMessage=message;radioUntil=Time.unscaledTime+seconds;}
        public void RegisterGroundCollision(Collision collision)
        {
            if(ground==null||!ground.Fighting||paused||ground.Time<nextGroundImpact||collision.relativeVelocity.magnitude<6)return;
            foreach(var contact in collision.contacts)
                if(Mathf.Abs(contact.normal.y)<.6f)
                {ground.Damage(Mathf.Min(18,collision.relativeVelocity.magnitude));nextGroundImpact=ground.Time+1;damageFlashUntil=Time.unscaledTime+.25f;break;}
        }
        void SetCityTraffic(bool enabled)
        {
            foreach(var traffic in GetComponentsInChildren<ManhattanTraffic>(true))traffic.gameObject.SetActive(enabled);
        }
        void ClearGroundWorld()
        {
            foreach(var enemy in groundEnemies)if(enemy.Body){enemy.Body.gameObject.SetActive(false);Release(enemy.Body.gameObject);}groundEnemies.Clear();
            foreach(var bolt in groundBolts)ReturnGroundBolt(bolt.Body);groundBolts.Clear();
            foreach(var effect in groundEffects){effect.Body.gameObject.SetActive(false);groundEffectPool.Push(effect.Body);}groundEffects.Clear();
            foreach(var item in repairs)if(item)Release(item.gameObject);repairs.Clear();
            if(rescueShip){rescueShip.gameObject.SetActive(false);Release(rescueShip.gameObject);rescueShip=null;}
            fireButton.Clear();pulseRequested=false;groundTarget=null;transitionPending=false;cameraBoarded=false;
        }
        void StartGroundMission(bool resume=false)
        {
            RestoreDriverSeat();ClearGroundWorld();CancelTrial();ResetCar();paused=false;engineRunning=true;groundWeapons.Reset();nextEnemyId=0;nextGroundImpact=0;
            if(resume)ground.ResumeExtraction(PlayerPrefs.GetInt(GroundScoreKey,0));else ground.Start();
            shownGroundPhase=GroundPhase.Briefing;SetCityTraffic(false);SyncGroundPhase();
        }
        void EnterFreeDrive()
        {
            RestoreDriverSeat();ClearGroundWorld();ground.FreeDrive();paused=false;ResetCar();SetCityTraffic(true);Radio("Lia: modo livre. A operação pode ser iniciada quando estiver pronto.");
        }
        void SyncGroundPhase()
        {
            if(ground.Phase==shownGroundPhase)return;
            shownGroundPhase=ground.Phase;
            foreach(var bolt in groundBolts)ReturnGroundBolt(bolt.Body);groundBolts.Clear();
            if(ground.Fighting)
            {
                int count=ground.Remaining;
                for(int i=0;i<count;i++)SpawnGroundEnemy(i,ground.Phase==GroundPhase.Commander&&i==0,ground.Phase==GroundPhase.Commander&&i>0);
                Radio(ground.Phase==GroundPhase.WaveOne?"Lia: intercepte o batedor em fuga. Ele muda de avenida nos cruzamentos; acompanhe a indicação de perseguição.":ground.Phase==GroundPhase.WaveTwo?"Lia: reforços em fuga pela cidade. Persiga os alvos e recolha reparos no caminho.":"Ícaro: o comandante está fugindo. Destrua as escoltas, rompa o escudo e intercepte-o.",8);
            }
            else if(ground.Phase==GroundPhase.Extraction)
            {
                PlayerPrefs.SetInt(GroundClearKey,1);PlayerPrefs.SetInt(GroundScoreKey,Mathf.Max(PlayerPrefs.GetInt(GroundScoreKey),ground.Score));PlayerPrefs.Save();
                SpawnRescueShip();Radio("Ícaro: cidade liberada. Estou chegando ao Riverside Park. Siga a indicação de extração e pare na área H.",12);
            }
            else if(ground.Phase==GroundPhase.Boarding) {ClearHeldControls();Radio("Lia: área segura. Embarque autorizado. Ícaro vai levá-lo ao núcleo M1.",8);}
            else if(ground.Phase==GroundPhase.Defeat) {ClearHeldControls();Radio("Lia: perdemos o veículo. Podemos reiniciar a operação.",8);}
        }
        void SpawnGroundEnemy(int slot,bool boss,bool escort)
        {
            int center=CityRoads.Node(Car.position.x,Car.position.z);var p=CityRoads.Position(center);
            Vector3 position=new Vector3(p.X,4,p.Z)+Car.transform.forward*(escort?18+slot*6:40+slot*14);
            if(Mathf.Abs(Car.transform.forward.x)>.5f)position.z=p.Z;else position.x=p.X;
            if(escort) {if(Mathf.Abs(Car.transform.forward.x)>.5f)position.z+=slot%2==0?-4:4;else position.x+=slot%2==0?-4:4;}
            position.x=Mathf.Clamp(position.x,-265,265);position.z=Mathf.Clamp(position.z,-265,265);
            var root=new GameObject(boss?"Ground commander":escort?"Shield escort":"Sentinel").transform;root.SetParent(combatRoot,false);root.position=position;
            float size=boss?2.2f:1;root.gameObject.layer=13;
            var hull=PrimePro.Space3D.VehicleCraft.Loft("Tactical drone airframe",new[]{new Vector3(.45f,0,-1.45f)*size,new Vector3(.95f,.05f,-.6f)*size,new Vector3(.7f,0,.75f)*size,new Vector3(.1f,-.06f,1.6f)*size},.4f*size);
            districtMeshes.Add(hull);var armour=new GameObject("Continuous drone hull");armour.transform.SetParent(root,false);armour.AddComponent<MeshFilter>().sharedMesh=hull;armour.AddComponent<MeshRenderer>().sharedMaterial=boss?bossPaint:hostilePaint;
            CombatPart(PrimitiveType.Sphere,"Core",root,new Vector3(0,0,1.15f)*size,Vector3.one*.52f*size,hostileCore);
            foreach(float side in new[]{-1f,1f})
            {
                var wing=CombatPart(PrimitiveType.Cube,"Stabilizer",root,new Vector3(side*1.3f,0,0)*size,new Vector3(1.4f,.15f,1.3f)*size,boss?bossPaint:hostilePaint);wing.localRotation=Quaternion.Euler(0,side*18,side*8);
                CombatPart(PrimitiveType.Cylinder,"Lift engine",root,new Vector3(side*1.4f,-.17f,0)*size,new Vector3(.6f,.12f,.6f)*size,shotPaint);
            }
            RefineGroundEnemy(root,boss,size);
            var hit=root.gameObject.AddComponent<SphereCollider>();hit.radius=boss?3:1.7f;hit.isTrigger=true;
            groundEnemies.Add(new GroundEnemy {Id=++nextEnemyId,Body=root,Hitbox=hit,Health=boss?500:escort?110:ground.Phase==GroundPhase.WaveTwo?90:65,Maximum=boss?500:escort?110:ground.Phase==GroundPhase.WaveTwo?90:65,Boss=boss,Escort=escort,Runner=!escort&&(slot==0||ground.Phase==GroundPhase.WaveTwo),RouteNode=CityRoads.Node(position.x,position.z),Radius=hit.radius,FireAt=ground.Time+3+slot*.8f,Phase=slot*1.7f});
        }
        Vector3 GroundMuzzle => Car.position+Car.transform.up*.58f+Car.transform.forward*2.23f;
        bool GroundPointer(Rect rect)
        {
            if(!showDrivingControls)return false;
            foreach(var t in Input.touches)if(t.phase!=TouchPhase.Ended&&t.phase!=TouchPhase.Canceled&&rect.Contains(new Vector2(t.position.x,Screen.height-t.position.y)))return true;
            return Input.touchCount==0&&Input.GetMouseButton(0)&&rect.Contains(new Vector2(Input.mousePosition.x,Screen.height-Input.mousePosition.y));
        }
        void UpdateGroundCampaign()
        {
            if(ground==null)return;
            if(GroundCinematic&&Input.GetKeyDown(KeyCode.Escape)){paused=!paused;ClearHeldControls();}
            if(paused)return;
            if(ground.Fighting)
            {
                if(Input.GetKeyDown(KeyCode.T))groundAim=!groundAim;
                pulseRequested|=Input.GetKeyDown(KeyCode.J);
                if(Input.GetKeyDown(KeyCode.Alpha1))SelectGroundWeapon(0);
                if(Input.GetKeyDown(KeyCode.Alpha2))SelectGroundWeapon(1);
                if(Input.GetKeyDown(KeyCode.Alpha3))SelectGroundWeapon(2);
            }
            float dt=Mathf.Min(Time.deltaTime,.1f);
            StepGroundCampaign(dt);
        }
        void StepGroundCampaign(float dt)
        {
            bool inZone=(new Vector2(Car.position.x-ExtractionPoint.x,Car.position.z-ExtractionPoint.z)).sqrMagnitude<49;
            ground.Tick(dt,false,inZone,Car.linearVelocity.magnitude<1.8f);SyncGroundPhase();
            if(ground.Fighting)
            {
                TickGroundEnemies(dt);Physics.SyncTransforms();FindGroundTarget();
                bool firing=fireButton.Sample()||GroundPointer(GroundFireRect)||Input.GetKey(KeyCode.LeftControl)||Input.GetKey(KeyCode.RightControl)||autoGroundFire;
                if(groundWeapons.Advance(dt,firing,0)&&ground.Fire(false))ShootGround(false);
                if(pulseRequested&&ground.Fire(true))ShootGround(true);
                pulseRequested=false;TickGroundBolts(dt);
                for(int i=repairs.Count-1;i>=0;i--)
                {
                    var item=repairs[i];item.Rotate(0,55*dt,0);
                    if((Car.position-item.position).sqrMagnitude<25) {ground.Repair();Release(item.gameObject);repairs.RemoveAt(i);Radio("Lia: blindagem e escudo reparados.",3);}
                }
                SyncGroundPhase();
            }
            TickGroundEffects(dt);UpdateRescue(dt);UpdateDefencePresentation();
        }
        void TickGroundEnemies(float dt)
        {
            foreach(var enemy in groundEnemies)
            {
                if(enemy.Health<=0)continue;
                Vector3 before=enemy.Body.position;Vector3 p=before;Vector3 toPlayer=Car.position-p;float planar=new Vector2(toPlayer.x,toPlayer.z).magnitude;
                if(!enemy.Runner&&ground.Time>=enemy.PathAt)
                {enemy.Path=CityRoads.Path(CityRoads.Node(p.x,p.z),CityRoads.Node(Car.position.x,Car.position.z));enemy.PathIndex=0;enemy.PathAt=ground.Time+1.7f;}
                Vector3 target=p;
                if(enemy.Runner)p=AdvanceRunner(enemy,p,planar,dt);
                else if(planar>22)
                {
                    if(enemy.Path!=null&&enemy.PathIndex<enemy.Path.Length)
                    {
                        var node=CityRoads.Position(enemy.Path[enemy.PathIndex]);target=new Vector3(node.X,p.y,node.Z);
                        if(new Vector2(target.x-p.x,target.z-p.z).sqrMagnitude<9)enemy.PathIndex++;
                    }
                    else
                    {
                        float x=Mathf.Round(Car.position.x/80)*80,z=Mathf.Round(Car.position.z/80)*80;
                        target=Mathf.Abs(Car.position.x-x)<Mathf.Abs(Car.position.z-z)?new Vector3(x,p.y,Car.position.z):new Vector3(Car.position.x,p.y,z);
                    }
                    p=Vector3.MoveTowards(p,target,(enemy.Boss?9:13)*dt);
                }
                p.y=(enemy.Boss?5:3.8f)+Mathf.Sin(ground.Time*1.6f+enemy.Phase)*.4f;enemy.Body.position=p;
                Vector3 aim=(Car.position+Vector3.up*.35f-p).normalized;
                Vector3 flatAim=enemy.Runner?new Vector3(p.x-before.x,0,p.z-before.z):new Vector3(aim.x,0,aim.z);
                if(flatAim.sqrMagnitude>.001f)enemy.Body.rotation=Quaternion.Slerp(enemy.Body.rotation,Quaternion.LookRotation(flatAim),dt*4);
                if(ground.Time>=enemy.FireAt&&planar<110)
                {
                    enemy.FireAt=ground.Time+(enemy.Boss?1.9f:3.1f);
                    Vector3 origin=p+aim*(enemy.Radius+.15f);
                    if(GroundRay(origin,aim,planar+3,false,out RaycastHit hit)&&hit.collider.transform.IsChildOf(Car.transform))
                    {
                        LaunchGroundBolt(origin,aim*(enemy.Boss?31:26),false,enemy.Boss?12:8);
                        if(enemy.Boss) {LaunchGroundBolt(origin,Quaternion.Euler(0,5,0)*aim*31,false,9);LaunchGroundBolt(origin,Quaternion.Euler(0,-5,0)*aim*31,false,9);}
                    }
                }
            }
        }
        bool GroundRay(Vector3 origin,Vector3 direction,float distance,bool player,out RaycastHit nearest)
        {
            nearest=default;float best=float.MaxValue;
            int mask=player?~(1<<12):~((1<<12)|(1<<13));
            int count=Physics.RaycastNonAlloc(origin,direction,shotHits,distance,mask,QueryTriggerInteraction.Collide);
            for(int i=0;i<count;i++)
            {
                var hit=shotHits[i];if(player&&hit.collider.transform.IsChildOf(Car.transform))continue;
                if(hit.distance<best) {best=hit.distance;nearest=hit;}
            }
            return best<float.MaxValue;
        }
        void FindGroundTarget()
        {
            groundTarget=null;float best=float.MaxValue;
            foreach(var enemy in groundEnemies)
            {
                if(enemy.Health<=0)continue;Vector3 delta=enemy.Body.position-DriverCamera.transform.position;
                float angle=Vector3.Angle(DriverCamera.transform.forward,delta);
                if(delta.sqrMagnitude>140*140||angle>48)continue;
                Vector3 shot=enemy.Body.position-GroundMuzzle;
                if(!GroundRay(GroundMuzzle,shot.normalized,shot.magnitude+enemy.Radius,true,out RaycastHit hit)||hit.collider!=enemy.Hitbox)continue;
                float weight=angle*4+delta.magnitude*.05f+(CommanderShielded(enemy)?500:0);
                if(weight<best) {best=weight;groundTarget=enemy;}
            }
        }
        bool CommanderShielded(GroundEnemy enemy)
        {
            if(!enemy.Boss)return false;
            foreach(var escort in groundEnemies)if(escort.Escort&&escort.Health>0)return true;return false;
        }
        void ShootGround(bool pulse)
        {
            Vector3 direction=groundAim&&groundTarget!=null?(groundTarget.Body.position-GroundMuzzle).normalized:DriverCamera.transform.forward;
            muzzleUntil=ground.Time+.08f;
            if(pulse)LaunchGroundBolt(GroundMuzzle,direction*95,true,110);
            else if(groundWeapon==1)
            {
                foreach(int side in new[]{-1,1})
                {
                    Vector3 origin=GroundMuzzle+Car.transform.right*(side*.63f);
                    Vector3 aim=groundAim&&groundTarget!=null?(groundTarget.Body.position-origin).normalized:direction;
                    LaunchGroundBolt(origin,aim*78,true,13);
                }
            }
            else if(groundWeapon==2)
                for(int i=-2;i<=2;i++)LaunchGroundBolt(GroundMuzzle,Quaternion.AngleAxis(i*4,Car.transform.up)*direction*72,true,6);
            else LaunchGroundBolt(GroundMuzzle,direction*78,true,25);
            combatAudio.PlayOneShot(shotCue,pulse?1:.5f);
        }
        void LaunchGroundBolt(Vector3 p,Vector3 velocity,bool player,int damage)
        {
            if(groundBolts.Count>=96)return;
            var body=groundBoltPool.Count>0?groundBoltPool.Pop():CombatPart(PrimitiveType.Capsule,"Energy bolt",combatRoot,Vector3.zero,Vector3.one,shotPaint);
            body.gameObject.SetActive(true);body.position=p;body.rotation=Quaternion.FromToRotation(Vector3.up,velocity.normalized);body.localScale=new Vector3(damage>=100?.2f:.065f,damage>=100?.8f:.55f,damage>=100?.2f:.065f);body.GetComponent<Renderer>().sharedMaterial=player?shotPaint:enemyShotPaint;
            groundBolts.Add(new GroundBolt {Body=body,Velocity=velocity,Player=player,Damage=damage,Life=2.5f});
        }
        void ReturnGroundBolt(Transform body) {body.gameObject.SetActive(false);groundBoltPool.Push(body);}
        void TickGroundBolts(float dt)
        {
            for(int i=groundBolts.Count-1;i>=0;i--)
            {
                var bolt=groundBolts[i];Vector3 delta=bolt.Velocity*dt;bool impact=GroundRay(bolt.Body.position,delta.normalized,delta.magnitude,bolt.Player,out RaycastHit hit);
                bolt.Life-=dt;
                if(impact)
                {
                    GroundEffectAt(hit.point,.8f);
                    if(bolt.Player)
                    {
                        foreach(var enemy in groundEnemies)if(enemy.Health>0&&enemy.Hitbox==hit.collider)
                        {
                            if(CommanderShielded(enemy)) {Radio("Lia: escudo do comandante ativo. Ataque as escoltas.",2);break;}
                            enemy.Health=Mathf.Max(0,enemy.Health-bolt.Damage);
                            if(enemy.Health==0)
                            {
                                enemy.Body.gameObject.SetActive(false);GroundEffectAt(enemy.Body.position,enemy.Boss?5:2);
                                ground.DefeatEnemy(enemy.Id,enemy.Boss);combatAudio.PlayOneShot(impactCue);
                                if(ground.Kills%2==0&&ground.Fighting)
                                {
                                    var item=CombatPart(PrimitiveType.Cube,"Repair pickup",combatRoot,Vector3.zero,Vector3.one*.8f,repairPaint);item.position=new Vector3(enemy.Body.position.x,.8f,enemy.Body.position.z);repairs.Add(item);
                                }
                            }
                            break;
                        }
                    }
                    else if(hit.collider.transform.IsChildOf(Car.transform)) {float before=ground.Hull+ground.Shield;ground.Damage(bolt.Damage);if(ground.Hull+ground.Shield<before)damageFlashUntil=Time.unscaledTime+.25f;}
                }
                if(impact||bolt.Life<=0) {ReturnGroundBolt(bolt.Body);groundBolts.RemoveAt(i);}else bolt.Body.position+=delta;
            }
        }
        void GroundEffectAt(Vector3 p,float size)
        {
            if(groundEffects.Count>=20)return;
            var body=groundEffectPool.Count>0?groundEffectPool.Pop():CombatPart(PrimitiveType.Sphere,"Impact",combatRoot,Vector3.zero,Vector3.one,impactPaint);
            body.position=p;body.localScale=Vector3.one*size;body.gameObject.SetActive(true);groundEffects.Add(new GroundEffect {Body=body,Life=.5f,Size=size});
        }
        void TickGroundEffects(float dt)
        {
            for(int i=groundEffects.Count-1;i>=0;i--)
            {
                var e=groundEffects[i];e.Life-=dt;e.Body.localScale=Vector3.one*e.Size*Mathf.Max(0,e.Life*2);
                if(e.Life<=0){e.Body.gameObject.SetActive(false);groundEffectPool.Push(e.Body);groundEffects.RemoveAt(i);}
            }
        }
    }
}
