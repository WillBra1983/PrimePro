using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations : MonoBehaviour
    {
        EarthRun run;
        EarthOperation operation;
        CampaignEntry owner;
        int stage;
        Transform world, player, wingman;
        Camera view;
        AudioSource engine, effects;
        AudioClip engineClip, fireClip, impactClip;
        float previousAltitude, roadSpeedLimit, collisionKick, brakeInput;
        Transform carInterior, steeringWheel;
        TextMesh speedReadout, gearReadout;
        EarthRadio radio;
        float throttle = .7f, cooldown, nextTraffic, nextData, nextEnemy, allyCooldown, invulnerable;
        Vector2 command, filtered, neutral;
        Vector3 playerPosition;
        bool paused = true, calibrated, autoAim = true, autoFire, recorded, reducedMotion;
        ScreenOrientation orientation;
        int pendingAction = -1;
        readonly List<Transform> wheels = new List<Transform>();
        readonly List<Material> ownedMaterials = new List<Material>();
        readonly List<Mesh> ownedMeshes = new List<Mesh>();
        readonly List<RoadPiece> road = new List<RoadPiece>();
        readonly List<Contact> contacts = new List<Contact>();
        readonly List<Round> rounds = new List<Round>();
        Material seaPaint, groundPaint, roadPaint, metalPaint, glassPaint, bluePaint, redPaint, whitePaint, tirePaint, greenPaint, amberPaint;
        Transform earthGlobe, skyDome, flightPanel;
        Material skyPaint, cloudPaint;
        sealed class RoadPiece { public Transform Body; public float Distance; }
        sealed class Contact { public Transform Body; public int Kind, Health; public bool Active, Impacted, Rewarded; public Vector3 Position, Velocity; public float FireAt, Phase; }
        sealed class Round { public Transform Body; public Vector3 Position, Velocity; public float Life; public bool Friendly, Active; }
        bool Airborne => operation.Vehicle != EarthVehicle.Car;
        bool Flying => run != null && !run.Ended && !paused && storyMode==StoryMode.None;
        float BaseAltitude => !Airborne ? -.3f : stage == 5 ? 75 + Mathf.SmoothStep(0, 1500, Mathf.Clamp01(run.Distance / operation.Distance)) : 85;

        public void Open(int index, CampaignEntry entry)
        {
            if(hubInterior!=null) {hubInterior.gameObject.SetActive(false);ReleaseOwned(hubInterior.gameObject);hubInterior=null;}
            owner = entry; stage = index; operation = EarthCampaign.For(stage);
            run = new EarthRun(operation); radio = new EarthRadio(stage); collisionKick = 0; paused = true; recorded = false;
            autoAim = true; autoFire = false; calibrated = false; throttle = Airborne?.7f:0; brakeInput=0;
            command = filtered = Vector2.zero; playerPosition = Vector3.zero;
            cooldown = nextTraffic = nextData = nextEnemy = allyCooldown = invulnerable = 0;
            pendingAction = -1; journalOpen = false;
            if (world != null) { world.gameObject.SetActive(false); ReleaseOwned(world.gameObject); }
            foreach (var mesh in ownedMeshes) ReleaseOwned(mesh); ownedMeshes.Clear();
            carBodyMesh = null;
            contacts.Clear(); rounds.Clear(); road.Clear(); wheels.Clear();
            if (groundPaint == null) BuildMaterials();
            world = new GameObject("Terra • " + operation.Title).transform; world.SetParent(transform, false);
            BuildEnvironment(); BuildVehicles(); BuildContactPool();
            if (view == null)
            {
                var cameraObject = new GameObject("Câmera de operações"); cameraObject.transform.SetParent(transform, false);
                view = cameraObject.AddComponent<Camera>(); cameraObject.AddComponent<AudioListener>();
                view.nearClipPlane = .12f; view.farClipPlane = 12000; view.fieldOfView = 62;
            }
            if (flightPanel == null)
            {
                flightPanel = Group("Posto de pilotagem", view.transform);
                Part(PrimitiveType.Cube,flightPanel,"Painel de instrumentos",new Vector3(0,-.36f,.72f),new Vector3(1.5f,.14f,.12f),metalPaint);
                for(int instrument=0;instrument<3;instrument++)
                    Part(PrimitiveType.Cube,flightPanel,"Instrumento",new Vector3((instrument-1)*.32f,-.275f,.65f),new Vector3(.23f,.055f,.025f),instrument==1?amberPaint:bluePaint);
                for(int side=-1;side<=1;side+=2)
                {
                    var post=Part(PrimitiveType.Cube,flightPanel,"Moldura",new Vector3(side*.9f,.05f,1.2f),new Vector3(.045f,1.4f,.06f),metalPaint);
                    post.localRotation=Quaternion.Euler(0,0,side*-12);
                }
            }
            flightPanel.gameObject.SetActive(Airborne);
            BuildCarInterior();
            carInterior.gameObject.SetActive(!Airborne);
            view.enabled = true; view.GetComponent<AudioListener>().enabled = true;
            view.clearFlags = CameraClearFlags.SolidColor;
            view.backgroundColor = new Color(.26f,.43f,.61f);
            RenderSettings.fog = true; RenderSettings.fogMode = FogMode.ExponentialSquared;
            RenderSettings.fogColor = new Color(.4f,.51f,.59f); RenderSettings.fogDensity = Airborne ? .00065f : .0018f;
            previousAltitude = BaseAltitude;
            if (SystemInfo.supportsGyroscope) Input.gyro.enabled = true;
            EnsureSound();
            BuildRoadActors();
            BeginStory(false);
            UpdatePresentation(0);
        }

        void Update()
        {
            if (run == null) return;
            if (pendingAction >= 0)
            {
                int action = pendingAction; pendingAction = -1;
                if (action == 0) { paused = false; calibrated = false; }
                else if (action == 1) Open(stage, owner);
                else if (action == 2) { if (stage < EarthCampaign.Count - 1) owner.StartEarth(stage + 1); else owner.RequestSpace(true); }
                else if(action==4) AdvanceStory();
                else CampaignEntry.RequestMenu();
            }
            if(storyMode!=StoryMode.None)
            {
                UpdateStoryScene(Time.deltaTime);
                if(Input.GetKeyDown(KeyCode.Return)||Input.GetKeyDown(KeyCode.Space)) AdvanceStory();
                return;
            }
            if (Input.GetKeyDown(KeyCode.Escape)) { paused = !paused; ClearInput(); }
            if (Flying)
            {
                ReadInput();
                if (Input.GetKeyDown(KeyCode.F)) autoFire = !autoFire;
                if (Input.GetKeyDown(KeyCode.M)) autoAim = !autoAim;
                if (Input.GetKeyDown(KeyCode.C)) calibrated = false;
                if(!Airborne) ReadPedals();
                else throttle = Mathf.Clamp01(throttle + ((Input.GetKey(KeyCode.LeftShift) ? 1 : 0) - (Input.GetKey(KeyCode.X) ? 1 : 0)) * Time.deltaTime);
            }
            UpdatePresentation(Time.deltaTime);
        }

        void ReadInput()
        {
            command = new Vector2(Input.GetAxisRaw("Horizontal"), Input.GetAxisRaw("Vertical"));
            if (Application.isMobilePlatform)
            {
                Vector3 gravity = SystemInfo.supportsGyroscope ? Input.gyro.gravity : Input.acceleration;
                if (!FlightDynamics.ValidGravity(gravity.sqrMagnitude)) gravity = Input.acceleration;
                if (FlightDynamics.ValidGravity(gravity.sqrMagnitude))
                {
                    if (Screen.orientation != orientation) { calibrated = false; orientation = Screen.orientation; }
                    gravity = orientation == ScreenOrientation.LandscapeRight ? new Vector3(-gravity.y,gravity.x,gravity.z) : new Vector3(gravity.y,-gravity.x,gravity.z);
                    var attitude = new Vector2(Mathf.Asin(Mathf.Clamp(gravity.normalized.x,-1,1)),Mathf.Atan2(gravity.z,-gravity.y)) * Mathf.Rad2Deg;
                    if (!calibrated) { neutral = attitude; calibrated = true; }
                    command = new Vector2(FlightMath.Axis(Mathf.DeltaAngle(neutral.x,attitude.x)), FlightMath.Axis(Mathf.DeltaAngle(neutral.y,attitude.y)));
                }
                Rect safe=PrimePro.Space3D.GameScreen.SafeArea;
                float unit=Mathf.Min(safe.width/960f,safe.height/540f);
                float left=safe.xMin+(safe.width-960*unit)*.5f;
                float top=Screen.height-safe.yMax+(safe.height-540*unit)*.5f;
                var pad=new Rect(left+20*unit,Screen.height-(top+515*unit),200*unit,90*unit);
                for (int i = 0; i < Input.touchCount; i++)
                {
                    var touch = Input.GetTouch(i);
                    if (touch.phase == TouchPhase.Ended || touch.phase == TouchPhase.Canceled || !pad.Contains(touch.position)) continue;
                    var offset=touch.position-pad.center;
                    command=Vector2.ClampMagnitude(new Vector2(offset.x/(85*unit),offset.y/(40*unit)),1);
                    break;
                }
            }
            filtered = Vector2.Lerp(filtered, Vector2.ClampMagnitude(command,1), 1 - Mathf.Exp(-10 * Time.deltaTime));
        }

        void FixedUpdate()
        {
            if (!Flying) return;
            float dt = Time.fixedDeltaTime;
            roadSpeedLimit = float.PositiveInfinity;
            // Collisions and pickups finish before the route deadline is evaluated.
            float intendedX = Mathf.Clamp(playerPosition.x + filtered.x * (Airborne ? 36 : 13*run.Speed/(run.Speed+12)) * dt, Airborne ? -65 : -8, Airborne ? 65 : EarthAccess.RightEdge(run.ArrivalRemaining));
            if (!Airborne)
            foreach (var obstacle in contacts)
            {
                if (!obstacle.Active || obstacle.Kind != 0 || Mathf.Abs(obstacle.Position.z) >= 4.6f) continue;
                if (EarthRoad.SweepsSide(playerPosition.x, intendedX, obstacle.Position.x, 1.98f))
                {
                    float side = playerPosition.x <= obstacle.Position.x ? -1 : 1;
                    intendedX = obstacle.Position.x + side * 1.99f;
                    if (!obstacle.Impacted) { Hurt(18); obstacle.Impacted = true; collisionKick = .35f; }
                }
            }
            playerPosition.x = intendedX;
            playerPosition.y = Mathf.Clamp(playerPosition.y + filtered.y * 26 * dt, -27, 35);
            if (!Airborne) playerPosition.y = 0;
            player.position = new Vector3(playerPosition.x, BaseAltitude + playerPosition.y, 0);
            invulnerable = Mathf.Max(0, invulnerable - dt);
            float altitudeChange = BaseAltitude - previousAltitude; previousAltitude = BaseAltitude;
            foreach (var c in contacts) if (c.Active) c.Position.y += altitudeChange;
            foreach (var shot in rounds) if (shot.Active) shot.Position.y += altitudeChange;
            MoveContacts(dt);
            cooldown -= dt; allyCooldown -= dt;
            bool firing = Airborne && (autoFire || Input.GetKey(KeyCode.Space));
            if (firing && cooldown <= 0)
            {
                var target = AcquireTarget();
                Vector3 origin = player.position + Vector3.forward * 5;
                Vector3 direction = target != null && autoAim ? FlightMath.Aim(origin, target.Position, target.Velocity, 390) : Vector3.forward;
                Shoot(origin, direction * 390, true); cooldown = .16f;
                if (effects != null) effects.PlayOneShot(fireClip, .09f);
                if (wingman != null && target != null && allyCooldown <= 0)
                {
                    Shoot(wingman.position + Vector3.forward * 5, FlightMath.Aim(wingman.position,target.Position,target.Velocity,390) * 390,true);
                    allyCooldown = .65f;
                }
            }
            if(!Airborne) TickRoadConflict(dt);
            MoveRounds(dt);
            run.Advance(dt, throttle, roadSpeedLimit, brakeInput, filtered.x);
            if(!Airborne) run.TryDock(playerPosition.x,brakeInput>.5f,pursuit.Clear,dt);
            radio.Advance(run.Time);
            if (run.Ended && !recorded)
            {
                recorded = true; ClearInput();
                if (run.Won)
                {
                    if(owner!=null) owner.CompleteEarth(stage,run.Score);
                    BeginStory(true);
                }
            }
        }

        void MoveContacts(float dt)
        {
            if (!Airborne && run.ArrivalRemaining>250 && !float.IsInfinity(run.ArrivalRemaining) && run.Time >= nextTraffic) { SpawnContact(0); nextTraffic = run.Time + (stage == 0 ? 2.5f : 1.8f); }
            if (Airborne && run.Time >= nextData) { SpawnContact(1); nextData = run.Time + 9f; }
            if (Airborne && run.Time >= nextEnemy) { SpawnContact(2); nextEnemy = run.Time + (stage >= 4 ? 2.7f : 4.2f); }
            foreach (var contact in contacts)
            {
                if (!contact.Active) continue;
                if(!Airborne&&!run.Road.Approach&&contact.Kind==0&&contact.Position.z>30) {Deactivate(contact);continue;}
                Vector3 previous = contact.Position;
                contact.Position += contact.Velocity * dt;
                if (contact.Kind == 0 || contact.Kind == 3) contact.Position.z -= run.Speed * dt;
                if (contact.Kind == 1) contact.Position.z -= run.Speed * dt;
                if (contact.Kind == 2)
                {
                    contact.Position.x = Mathf.Sin(run.Time * .37f + contact.Phase) * 35;
                    contact.Velocity.x = Mathf.Cos(run.Time * .37f + contact.Phase) * 35 * .37f;
                    contact.Body.rotation = Quaternion.LookRotation(player.position - contact.Position);
                    if (run.Time >= contact.FireAt && contact.Position.z > 18)
                    {
                        Shoot(contact.Position, (player.position - contact.Position).normalized * 135, false);
                        contact.FireAt = run.Time + (stage >= 4 ? 2.5f : 4f);
                    }
                }
                contact.Body.position = contact.Position;
                if (contact.Kind == 1) contact.Body.Rotate(0,75*dt,15*dt,Space.Self);
                if ((contact.Kind == 0 || contact.Kind == 3) && !Airborne)
                {
                    if (EarthRoad.FrontContact(contact.Position.x-player.position.x, previous.z, contact.Position.z))
                    {
                        contact.Position.z = 4.65f;
                        contact.Body.position = contact.Position;
                        roadSpeedLimit = Mathf.Min(roadSpeedLimit, Mathf.Max(0, contact.Velocity.z));
                        if (!contact.Impacted)
                        {
                            Hurt(18 + Mathf.Min(40, Mathf.Max(0,run.Speed-contact.Velocity.z)) * .25f);
                            contact.Impacted = true; collisionKick = .35f;
                        }
                    }
                    else if (EarthRoad.RearContact(contact.Position.x-player.position.x, previous.z, contact.Position.z))
                    {
                        contact.Position.z=-4.65f; contact.Body.position=contact.Position;
                        if (!contact.Impacted) { Hurt(12); contact.Impacted=true; collisionKick=.25f; }
                    }
                    if(contact.Kind==0&&!contact.Rewarded&&previous.z>=-5&&contact.Position.z< -5)
                    {
                        contact.Rewarded=true;
                        if(RoadBonuses.Eligible(Mathf.Abs(contact.Position.x-player.position.x),run.Speed-contact.Velocity.z,contact.Impacted)) run.Score=SpaceCampaign.ScoreAfter(run.Score,31);
                        if(roadBonus.Pass(Mathf.Abs(contact.Position.x-player.position.x),run.Speed-contact.Velocity.z,contact.Impacted))
                        {
                            coverReady=Mathf.Min(coverReady,run.Time);
                            if(effects!=null) effects.PlayOneShot(fireClip,.12f);
                        }
                    }
                    if (contact.Kind==0 && contact.Position.z < -35) Deactivate(contact);
                    continue;
                }
                // Test a crossing rather than a single frame, including at high speed.
                if (previous.z >= -3 && contact.Position.z <= 3)
                {
                    float dx = Mathf.Abs(contact.Position.x - player.position.x), dy = Mathf.Abs(contact.Position.y - player.position.y);
                    if (contact.Kind == 1 && dx < (Airborne ? 10 : 3.6f) && dy < (Airborne ? 9 : 4))
                    { run.Recover(); radio.Recovered(run.Time); Deactivate(contact); if (effects != null) effects.PlayOneShot(fireClip,.16f); }
                    else if (contact.Kind != 1 && dx < (Airborne ? 5 : 2.5f) && dy < 4)
                    { Hurt(contact.Kind == 0 ? 22 : 28); Deactivate(contact); }
                }
                if (contact.Position.z < -35) Deactivate(contact);
            }
        }
        void Deactivate(Contact contact) { contact.Active = false; contact.Body.gameObject.SetActive(false); }
        void SpawnContact(int kind)
        {
            foreach (var c in contacts)
            {
                if (c.Active || c.Kind != kind) continue;
                c.Active = true; c.Impacted = c.Rewarded = false; c.Health = stage >= 4 ? 3 : 2;
                float lane = Mathf.Sin(run.Time * 1.27f + stage * 2.1f + (kind == 1 ? 1.5f : 0));
                c.Position = new Vector3(Airborne ? lane * 35 : Mathf.Round(lane) * 5, BaseAltitude + (Airborne ? Mathf.Sin(run.Time * .63f) * 16 : kind == 1 ? 1.6f : 0), kind == 2 ? 380 : Airborne ? 540 : 270);
                c.Velocity = new Vector3(0, 0, kind == 2 ? -Mathf.Max(48,run.Speed * .75f) : kind == 0 ? 8 : 0);
                c.Phase = run.Time; c.FireAt = run.Time + 2;
                c.Body.position = c.Position; c.Body.gameObject.SetActive(true); return;
            }
        }
        Contact AcquireTarget()
        {
            Contact best = null; float nearest = 650;
            foreach (var c in contacts)
            {
                if (!c.Active || c.Kind != 2 || c.Position.z < 8) continue;
                Vector3 offset = c.Position - player.position;
                if (Vector3.Dot(offset.normalized,Vector3.forward) < .91f || offset.magnitude >= nearest) continue;
                best = c; nearest = offset.magnitude;
            }
            return best;
        }
        void Shoot(Vector3 origin, Vector3 velocity, bool friendly)
        {
            foreach (var shot in rounds)
            {
                if (shot.Active) continue;
                shot.Active = true; shot.Friendly = friendly; shot.Position = origin; shot.Velocity = velocity; shot.Life = 4.5f;
                shot.Body.position = origin; shot.Body.rotation = Quaternion.LookRotation(velocity);
                shot.Body.GetComponent<Renderer>().sharedMaterial = friendly ? bluePaint : redPaint;
                shot.Body.gameObject.SetActive(true); return;
            }
        }
        static bool SegmentHit(Vector3 a, Vector3 b, Vector3 center, float radius, out float along)
        {
            Vector3 delta = b - a;
            along = Mathf.Clamp01(Vector3.Dot(center-a,delta) / Mathf.Max(.0001f,delta.sqrMagnitude));
            return (a + delta * along - center).sqrMagnitude <= radius * radius;
        }
        void MoveRounds(float dt)
        {
            foreach (var shot in rounds)
            {
                if (!shot.Active) continue;
                Vector3 before = shot.Position; shot.Position += shot.Velocity * dt; shot.Life -= dt;
                if (shot.Friendly)
                {
                    Contact hit = null; float nearest = 2;
                    foreach (var c in contacts)
                        if (c.Active && (c.Kind == 2 || c.Kind == 3) && SegmentHit(before,shot.Position,c.Position+Vector3.up*(c.Kind==3?1:0),c.Kind==3?2.4f:5,out float along) && along < nearest) { hit=c; nearest=along; }
                    if (hit != null)
                    {
                        shot.Life = 0; hit.Health--;
                        if (hit.Health <= 0) { run.Defeat(); if(hit.Kind==3) RoadEnemyDefeated(hit); Deactivate(hit); if(effects != null) effects.PlayOneShot(impactClip,.2f); }
                    }
                }
                else if (SegmentHit(before,shot.Position,player.position,Airborne ? 3.2f : 2,out _)) { Hurt(9,true); shot.Life=0; }
                shot.Body.position = shot.Position;
                if (shot.Life <= 0) { shot.Active=false; shot.Body.gameObject.SetActive(false); }
            }
        }
        void Hurt(float amount,bool projectile=false)
        {
            if(projectile&&!Airborne&&roadBonus!=null&&roadBonus.Shield>0)
            {roadBonus.Absorbed++;return;}
            if (invulnerable > 0) return;
            run.Damage(amount); radio.Collision(run.Time); invulnerable = .7f;
            if(effects != null) effects.PlayOneShot(impactClip,.28f);
        }
        void ClearInput() { filtered = command = Vector2.zero; calibrated = false; if(!Airborne) {throttle=0;brakeInput=0;} }
        void OnApplicationPause(bool inactive) { if(inactive) { paused=true; ClearInput(); } }
        void OnApplicationFocus(bool focus) { if(!focus) OnApplicationPause(true); }
        void OnDisable() { RestoreLighting(); if(engine != null) engine.Stop(); ClearInput(); }
        static void ReleaseOwned(Object resource)
        {
            if (resource == null) return;
            if (Application.isPlaying) Destroy(resource); else DestroyImmediate(resource);
        }
        void OnDestroy()
        {
            RestoreLighting();ReleaseRoadText();
            foreach(var mesh in ownedMeshes) if(mesh != null) ReleaseOwned(mesh);
            foreach(var mat in ownedMaterials) if(mat != null) ReleaseOwned(mat);
            ReleaseRoadMirror();if(urbanReflection!=null) ReleaseOwned(urbanReflection);
            if(engineClip != null) ReleaseOwned(engineClip); if(fireClip != null) ReleaseOwned(fireClip); if(impactClip != null) ReleaseOwned(impactClip);
        }
    }
}
