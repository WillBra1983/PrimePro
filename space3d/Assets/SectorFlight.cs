using System;
using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class SectorFlight : MonoBehaviour
    {
        const float ManualCruise = 160f;
        const string SaveKey = "ppf.space3d.campaign.v1";
        const int ObstacleMask = 1 << 8, EnemyMask = 1 << 9, PilotMask = 1 << 10;
        const float BoltSpeed = 420f, EnemyBoltSpeed = 225f, OriginLimit = 2500f;
        Transform sector, pilot, muzzle, starField;
        Camera cockpit;
        Vector3 velocity;
        Vector2 steer;
        double originX, originY, originZ;
        float throttle = 0.55f, bank, roll, elapsed, energy = 100f, impactGrace;
        bool autoAim, manualShot, gyroAvailable, calibrated, inverted, inertia, paused, missionPicker, boostHeld, brakes;
        readonly FlightWeapons cannon = new FlightWeapons();
        [NonSerialized] bool started;
        bool won, manualHeld;
        int stage, hull = 100, shield, score, weapons, hullParts, reserves, rescues;
        int MaxHull => 100 + hullParts * 5;
        float neutralRoll, neutralPitch, resultAt;
        ScreenOrientation lastOrientation;
        CampaignProgress progress;
        SectorMission mission;

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Launch()
        {
            // This standalone driving scene owns its camera, input and HUD.
            // Use the scene name rather than component lookup: startup callback order is unspecified.
            if (UnityEngine.SceneManagement.SceneManager.GetActiveScene().name == "ManhattanDrive") return;
            if(PrimePro.Manhattan.CityCampaignTravel.ConsumeFirstSpace())
            {
                var entry=FindFirstObjectByType<CampaignEntry>();
                if(entry==null)entry=new GameObject(CampaignStory.Title).AddComponent<CampaignEntry>();
                entry.RequestSpace(true);return;
            }
            if (FindObjectOfType<SectorFlight>() == null && FindObjectOfType<CampaignEntry>() == null)
                new GameObject(CampaignStory.Title).AddComponent<CampaignEntry>();
        }

        public void BeginOpeningMission() { OpenMission(0); paused = true; }
        public void ActivateView()
        {
            if (cockpit != null)
            {
                cockpit.enabled = true;
                var listener = cockpit.GetComponent<AudioListener>();
                if (listener != null) listener.enabled = true;
            }
            paused = true;
            ClearTransientInput();
        }

        void Awake()
        {
            Application.targetFrameRate = 60;
            Input.compensateSensors = false;
            gyroAvailable = SystemInfo.supportsGyroscope;
            if (gyroAvailable) Input.gyro.enabled = true;
            if (Application.isMobilePlatform)
            {
                Screen.autorotateToPortrait = Screen.autorotateToPortraitUpsideDown = false;
                Screen.autorotateToLandscapeLeft = Screen.autorotateToLandscapeRight = true;
                Screen.orientation = ScreenOrientation.AutoRotation;
            }
            progress = LoadProgress();
            inverted = progress.invertControl;
            inertia = progress.inertialFlight;
            minimalHud = progress.simpleHud;
            stage = progress.selected;
            SetupPresentation();
            OpenMission(stage);
            paused = true;
        }

        static CampaignProgress LoadProgress()
        {
            try
            {
                if (!PlayerPrefs.HasKey(SaveKey)) return new CampaignProgress();
                var state = JsonUtility.FromJson<CampaignProgress>(PlayerPrefs.GetString(SaveKey));
                if (state == null) return new CampaignProgress();
                state.Validate();
                return state;
            }
            catch (ArgumentException) { return new CampaignProgress(); }
        }

        void SaveProgress()
        {
            PlayerPrefs.SetString(SaveKey, JsonUtility.ToJson(progress));
            PlayerPrefs.Save();
        }

        void OpenMission(int next, bool persist = true)
        {
            stage = Mathf.Clamp(next, 0, progress.unlocked);
            mission = SectorMission.For(stage);
            settingsOpen = storyOpen = false;
            progress.selected = stage;
            if (persist) SaveProgress();
            if (sector != null)
            {
                sector.gameObject.SetActive(false);
                Destroy(sector.gameObject);
                ReleaseGeometry();
            }
            sector = new GameObject(SpaceCampaign.Label(stage)).transform;
            sector.SetParent(transform, false);
            ResetCombat();
            ResetNavigation();
            BuildWorld();
            velocity = Vector3.zero;
            originX = originY = originZ = 0;
            calibrated = autoAim = won = paused = missionPicker = manualShot = manualHeld = boostHeld = brakes = false;
            shield=60;score=rescues=0;lastDamageTime=-10;
            weapons = progress.loadout[stage];
            hullParts = progress.parts[stage];
            reserves = progress.reserves[stage];
            hull = MaxHull;
            energy = 100;
            impactGrace = elapsed = bank = roll = 0;
            resultAt = 0;
            steer = Vector2.zero;
            throttle = 0.65f;
            autoAim=true;
            started = true;
        }

        bool ReadAttitude(out Vector2 angles)
        {
            if (gyroAvailable && ExtractAttitude(Input.gyro.gravity, out angles)) return true;
            return ExtractAttitude(Input.acceleration, out angles);
        }

        bool ExtractAttitude(Vector3 gravity, out Vector2 angles)
        {
            if (!FlightDynamics.ValidGravity(gravity.sqrMagnitude))
            {
                angles = Vector2.zero;
                return false;
            }
            var orientation = Screen.orientation;
            if (orientation != lastOrientation)
            {
                lastOrientation = orientation;
                calibrated = false;
            }
            if (orientation == ScreenOrientation.LandscapeRight)
                gravity = new Vector3(-gravity.y, gravity.x, gravity.z);
            else
                gravity = new Vector3(gravity.y, -gravity.x, gravity.z);
            angles = new Vector2(Mathf.Asin(Mathf.Clamp(gravity.normalized.x, -1f, 1f)),
                                 Mathf.Atan2(gravity.z, -gravity.y)) * Mathf.Rad2Deg;
            return true;
        }

        void Update()
        {
            if (!started) return;
            if (Input.GetKeyDown(KeyCode.Escape)) TogglePause();
            if (won && Time.unscaledTime >= resultAt && Input.GetKeyDown(KeyCode.Return) &&
                stage < SpaceCampaign.Last) OpenMission(stage + 1);
            if ((hull <= 0 || won) && Input.GetKeyDown(KeyCode.R)) OpenMission(stage);
            if (!InFlight) return;
            ReadConsole();
            if (!InFlight) return;
            if (!Application.isMobilePlatform && !autoAim && Input.GetMouseButton(1)) AimManualAt(Input.mousePosition);
            Vector2 command = new Vector2(
                Key(KeyCode.D, KeyCode.RightArrow) - Key(KeyCode.A, KeyCode.LeftArrow),
                Key(KeyCode.W, KeyCode.UpArrow) - Key(KeyCode.S, KeyCode.DownArrow));
            if (Application.isMobilePlatform && ReadAttitude(out var angles))
            {
                if (!calibrated)
                {
                    neutralRoll = angles.x;
                    neutralPitch = angles.y;
                    calibrated = true;
                }
                float sensitivity = progress.sensitivity / 70f;
                command = new Vector2(FlightMath.Axis(Mathf.DeltaAngle(neutralRoll, angles.x) * sensitivity),
                                      FlightMath.Axis(Mathf.DeltaAngle(neutralPitch, angles.y) * sensitivity));
            }
            for (int i = 0; i < Input.touchCount; i++)
            {
                var touch = Input.GetTouch(i);
                if (touch.phase == TouchPhase.Ended || touch.phase == TouchPhase.Canceled ||
                    touch.position.x > Screen.width * 0.34f || touch.position.y > Screen.height * 0.43f) continue;
                if (KeyAt(touch.position) != null) continue;
                var center = new Vector2(Screen.width * 0.16f, Screen.height * 0.24f);
                command = Vector2.ClampMagnitude((touch.position - center) / (Screen.height * 0.18f), 1f);
                break;
            }
#if UNITY_EDITOR
            if(VerificationControl)command=VerificationCommand;
#endif
            if (inverted) command.y = -command.y;
            steer = Vector2.Lerp(steer, command, 1f - Mathf.Exp(-10f * Time.deltaTime));
            roll = Key(KeyCode.Q, KeyCode.Q) - Key(KeyCode.E, KeyCode.E);
            if (Input.GetKey(KeyCode.LeftShift)) throttle = Mathf.MoveTowards(throttle, 1f, Time.deltaTime);
            if (Input.GetKey(KeyCode.LeftControl)) throttle = Mathf.MoveTowards(throttle, 0f, Time.deltaTime);
            if (Input.GetKeyDown(KeyCode.C)) calibrated = false;
            if (Input.GetKeyDown(KeyCode.M)) autoAim = !autoAim;
            if (Input.GetKeyDown(KeyCode.F)) cannon.ToggleAuto();
            if (Input.GetKeyDown(KeyCode.G)) pulseShot = true;
            if (Input.GetKeyDown(KeyCode.O)) ToggleOrbit();
            if (Input.GetKeyDown(KeyCode.T)) TogglePursuit();
#if UNITY_EDITOR
            if(VerificationControl){throttle=Mathf.Clamp01(VerificationPower);manualHeld=VerificationFire;}
#endif
        }

#if UNITY_EDITOR
        [NonSerialized] public bool VerificationControl,VerificationFire;
        [NonSerialized] public Vector2 VerificationCommand;
        [NonSerialized] public float VerificationPower;
#endif
        bool InFlight => started && !paused && !missionPicker && !won && hull > 0;
        static float Key(KeyCode a, KeyCode b) => Input.GetKey(a) || Input.GetKey(b) ? 1f : 0f;

        void TogglePause()
        {
            if (storyOpen) { storyOpen = false; return; }
            if (settingsOpen) { CloseSettings(); return; }
            if (missionPicker) { missionPicker = false; return; }
            if (hull <= 0 || won) return;
            paused = !paused;
            ClearTransientInput();
            if (!paused) calibrated = false;
        }

        void FixedUpdate()
        {
            if (!InFlight) return;
            float dt = Time.fixedDeltaTime;
            elapsed += dt;
            impactGrace = Mathf.Max(0, impactGrace - dt);
            bool braking = brakes || Input.GetKey(KeyCode.X);
            if (steer.sqrMagnitude > 0.13f || Mathf.Abs(roll) > 0.1f || braking)
            {
                routePilot=false;approachBody=false;
                if (orbitActive) ReleaseOrbit();
                if (pursuitTarget != null) ReleasePursuit();
            }
            if (!orbitActive && pursuitTarget == null)
                pilot.rotation = FlightMath.Turn(pilot.rotation, steer, dt) * Quaternion.Euler(0, 0, roll * 85f * dt);
            bank = Mathf.Lerp(bank, -steer.x * (progress.reduceMotion ? 3f : 12f), Mathf.Clamp01(dt * 6f));
            bool boost = !orbitActive && pursuitTarget == null && !braking && (boostHeld || Input.GetKey(KeyCode.B)) && energy > 3f;
            energy = Mathf.Clamp(energy + (boost ? -34f : 18f) * dt, 0f, 100f);
            if (approachBody)
                velocity=Vector3.MoveTowards(velocity,GuideCelestial(dt),80f*dt);
            else if (routePilot)
                velocity = Vector3.MoveTowards(velocity, GuideJourney(dt), 42f * dt);
            else if (orbitActive)
                velocity = Vector3.MoveTowards(velocity, GuideOrbit(dt), 42f * dt);
            else if (pursuitTarget != null)
                velocity = Vector3.MoveTowards(velocity, GuidePursuit(dt), 57f * dt);
            else if (braking)
                velocity = Vector3.MoveTowards(velocity, Vector3.zero, 105f * dt);
            else if (inertia)
                velocity = Vector3.ClampMagnitude(velocity + pilot.forward * (throttle * (boost ? 56 : 26) * dt),
                    boost ? 250 : ManualCruise);
            else velocity = Vector3.MoveTowards(velocity, pilot.forward * (throttle * (boost ? 250f : ManualCruise)), dt * 36f);

            Vector3 beforeMove = pilot.position;
            if (MoveBody(pilot, velocity * dt, 1.4f, ObstacleMask | EnemyMask, out var hit))
            {
                float speed=velocity.magnitude;
                velocity = Vector3.Reflect(velocity, hit.normal) * .22f;
                bool planetImpact=IsCelestial(hit.collider);
                if(planetImpact){celestialImpacts++;Notify("Impacto na superfície • freie e afaste a nave");}
                DamagePilot(planetImpact?Mathf.Clamp(Mathf.RoundToInt(speed*.4f),15,65):12);
            }
            AdvanceMotionField(pilot.position - beforeMove);
            RebaseWorld();
            Physics.SyncTransforms();
            MoveDrifters(dt);
            if (drifters.Count != 0) Physics.SyncTransforms();
            TickCombat(dt);
            StepJourney();
            StepAdventure(dt);
            if (starField != null) starField.position = pilot.position;
        }

        static bool MoveBody(Transform body, Vector3 delta, float radius, int mask, out RaycastHit hit)
        {
            hit = default;
            if (delta.sqrMagnitude < 0.000001f) return false;
            float distance = delta.magnitude;
            var direction = delta / distance;
            if (Physics.SphereCast(body.position, radius, direction, out hit, distance, mask, QueryTriggerInteraction.Ignore))
            {
                body.position += direction * Mathf.Max(0, hit.distance - 0.05f);
                return true;
            }
            body.position += delta;
            return false;
        }

        void RebaseWorld()
        {
            if (pilot.position.sqrMagnitude < OriginLimit * OriginLimit) return;
            Vector3 shift = pilot.position;
            originX += shift.x;
            originY += shift.y;
            originZ += shift.z;
            // Move each sector root once; cockpit and enemy parts inherit their parent's shift.
            foreach (Transform root in sector) root.position -= shift;
        }

        void DamagePilot(int damage)
        {
            if (impactGrace > 0f || !InFlight) return;
            lastDamageTime=elapsed;
            int absorbed = Mathf.Min(shield, damage);
            shield -= absorbed;
            hull = Mathf.Max(0, hull - damage + absorbed);
            impactGrace = 0.16f;
            impactKinetic = absorbed == damage ? 0.32f : 0.8f;
            if (absorbed > 0) shieldFlashUntil = Time.unscaledTime + 0.24f;
            if (hull == 0 && reserves > 0)
            {
                reserves--;
                hull = MaxHull / 2;
                impactGrace = 1.5f;
                Notify("Vida reserva utilizada");
            }
            if (hull == 0){resultAt = Time.unscaledTime;FinalizePrimeRun(false);SaveProgress();}
            PlayCue(absorbed == damage ? shieldCue : hitCue);
        }

        void WinMission()
        {
            if (!InFlight || !commanderDefeated || journeyLeg<journeyPoints.Length || !JourneyObjectiveReady || !progress.Complete(stage, score, weapons, hullParts, reserves)) return;
            won = true;
            FinalizePrimeRun(true);
            resultAt = Time.unscaledTime + (progress.reduceMotion ? 0.1f : 0.85f);
            SaveProgress();
            PlayCue(victoryCue);
        }

        void ClearTransientInput()
        {
            manualShot = manualHeld = boostHeld = brakes = pulseShot = false;
            steer = Vector2.zero;
            roll = 0;
        }

        void OnApplicationFocus(bool focused)
        {
            if (!focused) OnApplicationPause(true);
        }

        void OnApplicationPause(bool inactive)
        {
            if (!inactive) return;
            if (InFlight) paused = true;
            ClearTransientInput();
            calibrated = false;
            if (progress != null) SaveProgress();
        }
    }
}
