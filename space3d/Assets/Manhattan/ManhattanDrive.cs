using System.Collections.Generic;
using UnityEngine;
using UnityEngine.SceneManagement;
using UnityEngine.Rendering;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive : MonoBehaviour
    {
        public Rigidbody Car { get; private set; }
        public Camera DriverCamera { get; private set; }
        public bool IsPaused => paused||GroundDrivingLocked;
        readonly List<Material> materials = new List<Material>();
        readonly List<WheelCollider> wheels = new List<WheelCollider>();
        Transform steeringWheel;
        float steer, power, brake, tiltZero;
        bool tilt, paused;
        int profile = 1;
        Material asphalt, concrete, paint, dark, glass;
#if UNITY_EDITOR
        [System.NonSerialized] public bool VerificationThrottle,VerificationBrake;
#endif

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Boot()
        {
            if (SceneManager.GetActiveScene().name == "ManhattanDrive" && FindFirstObjectByType<ManhattanDrive>() == null)
                new GameObject("Manhattan • direção livre").AddComponent<ManhattanDrive>();
        }
        Material Mat(string name, Color color, float smoothness = .2f)
        {
            var shader = GraphicsSettings.currentRenderPipeline != null?Shader.Find("Universal Render Pipeline/Lit"):Resources.Load<Shader>("ManhattanLit");
            if(shader==null)shader=Shader.Find("Standard");
            var m = new Material(shader) { name = name, color = color, enableInstancing = true };
            m.SetFloat("_Smoothness", smoothness); m.SetFloat("_Glossiness", smoothness);
            materials.Add(m); return m;
        }
        GameObject Box(string name, Vector3 pos, Vector3 scale, Material mat, Transform parent = null, bool collision = true)
        {
            var g = GameObject.CreatePrimitive(PrimitiveType.Cube); g.name = name;
            g.transform.SetParent(parent != null ? parent : transform, false);
            g.transform.localPosition = pos; g.transform.localScale = scale;
            g.GetComponent<Renderer>().sharedMaterial = mat;
            if (!collision) RemoveCollider(g.GetComponent<Collider>());
            return g;
        }
        void Awake() => Initialize();
        public void Initialize()
        {
            if(Car != null) return;
            showDrivingControls=Application.isMobilePlatform;
            Input.compensateSensors=false;
            asphalt = Mat("Asfalto", new Color(.075f,.082f,.09f));
            concrete = Mat("Pedra", new Color(.48f,.46f,.42f));
            paint = Mat("Marcação", new Color(.9f,.83f,.6f));
            dark = Mat("Interior", new Color(.035f,.041f,.048f), .35f);
            glass = Mat("Vidro de fachada", new Color(.16f,.26f,.32f), .65f);
            SetupDistrictMaterials();
            if(SystemInfo.systemMemorySize<6000||SystemInfo.graphicsMemorySize<1536)profile=0;
            CreateCity(); CreateCar(); ApplyProfile();
            FinishPresentation();
            SetupVehicleReflections();
            SetupRoute();
            RenderSettings.ambientMode = AmbientMode.Trilight;
            RenderSettings.ambientSkyColor = new Color(.56f,.65f,.77f);
            RenderSettings.ambientEquatorColor = new Color(.39f,.4f,.43f);
            RenderSettings.ambientGroundColor = new Color(.17f,.16f,.15f);
            RenderSettings.fog = true; RenderSettings.fogMode = FogMode.Linear;
            RenderSettings.fogColor = new Color(.62f,.7f,.78f); RenderSettings.fogStartDistance = 150; RenderSettings.fogEndDistance = 430;
            var sun = new GameObject("Sol").AddComponent<Light>(); sun.transform.SetParent(transform);
            sun.type = LightType.Directional; sun.intensity = 1.35f; sun.color = new Color(1,.89f,.74f);
            sun.transform.rotation = Quaternion.Euler(48,-125,0); sun.shadows = LightShadows.Soft;
            sun.shadowNormalBias=.2f; sun.shadowBias=.025f;
            Screen.orientation = ScreenOrientation.LandscapeLeft;
            SetupGroundCampaign();
        }
        void CreateCar()
        {
            var g=new GameObject("Carro do jogador"); g.transform.SetParent(transform); g.transform.position=new Vector3(4,1,-115);
            Car=g.AddComponent<Rigidbody>(); Car.mass=1400; Car.interpolation=RigidbodyInterpolation.Interpolate;
            Car.collisionDetectionMode=CollisionDetectionMode.ContinuousDynamic; Car.centerOfMass=new Vector3(0,-.45f,0);
            var collider=g.AddComponent<BoxCollider>(); collider.center=new Vector3(0,.05f,0); collider.size=new Vector3(1.8f,.75f,4.2f);
            foreach(float z in new[]{1.35f,-1.35f}) foreach(float x in new[]{-.82f,.82f})
            {
                var w=new GameObject("Suspensão"); w.transform.SetParent(g.transform,false); w.transform.localPosition=new Vector3(x,-.25f,z);
                var wc=w.AddComponent<WheelCollider>(); wc.radius=.34f; wc.mass=22; wc.suspensionDistance=.22f;
                var spring=wc.suspensionSpring; spring.spring=35000; spring.damper=4500; spring.targetPosition=.5f; wc.suspensionSpring=spring;
                wheels.Add(wc);
            }
            Box("Capô",new Vector3(0,.25f,1.45f),new Vector3(1.8f,.25f,1.3f),dark,g.transform,false);
            Box("Painel",new Vector3(0,.55f,.5f),new Vector3(1.75f,.38f,.55f),dark,g.transform,false);
            Box("Teto",new Vector3(0,1.67f,-.65f),new Vector3(1.9f,.09f,2.1f),dark,g.transform,false);
            foreach(float x in new[]{-.87f,.87f})
            {
                var pillar=Box("Coluna A",new Vector3(x,1.12f,.65f),new Vector3(.065f,1.3f,.075f),dark,g.transform,false);
                pillar.transform.localRotation=Quaternion.Euler(-22,0,0);
                Box("Porta",new Vector3(x,.45f,-.5f),new Vector3(.12f,.55f,2),dark,g.transform,false);
            }
            steeringWheel=Box("Volante",new Vector3(-.42f,.72f,.12f),new Vector3(.4f,.055f,.055f),concrete,g.transform,false).transform;
            var cam=new GameObject("Visão do motorista"); cam.transform.SetParent(g.transform,false); cam.transform.localPosition=new Vector3(-.4f,1.12f,-.65f);
            DriverCamera=cam.AddComponent<Camera>(); DriverCamera.nearClipPlane=.06f; DriverCamera.farClipPlane=450; DriverCamera.fieldOfView=72;
            DriverCamera.backgroundColor=new Color(.62f,.7f,.78f); DriverCamera.clearFlags=CameraClearFlags.SolidColor;
            cam.AddComponent<AudioListener>();
            UpgradeCockpit(g.transform);
            SetupVehicleSystems(g.transform);
        }
        public void ResetCar()
        {
            CancelTrial();
            Car.position=new Vector3(4,1,-115); Car.rotation=Quaternion.identity;
            Car.linearVelocity=Vector3.zero; Car.angularVelocity=Vector3.zero;
            ResetVehicleSystems();
            foreach(var wheel in wheels) {wheel.motorTorque=0;wheel.brakeTorque=0;wheel.steerAngle=0;}
            Car.WakeUp();
        }
        void Update()
        {
            power=0; brake=0; steer=0;
            CapturePointerClicks();
            if(Input.GetKeyDown(KeyCode.Escape)&&!GroundDrivingLocked&&!(trial!=null&&trial.Active)){paused=!paused;ClearHeldControls();}
            if(GroundDrivingLocked)return;
            ReadVehicleKeys();
            if(paused) return;
            power=Mathf.Clamp01(Input.GetAxisRaw("Vertical")); brake=Input.GetAxisRaw("Vertical")<0?1:0;
            steer=Input.GetAxisRaw("Horizontal");
            if(tilt) steer=Mathf.Clamp((SteeringGravity-tiltZero)*3,-1,1);
            foreach(var t in Input.touches) if(t.phase!=TouchPhase.Ended&&t.phase!=TouchPhase.Canceled) ReadPointer(t.position);
            if(Input.GetMouseButton(0)&&Input.touchCount==0) ReadPointer(Input.mousePosition);
            ReadAuxiliaryPointers();
#if UNITY_EDITOR
            if(VerificationThrottle)power=1;
            if(VerificationBrake)brake=1;
#endif
            steeringWheel.localRotation=Quaternion.Euler(0,0,-steer*70);
            if(Car.position.y< -5) ResetCar();
        }
        float SteeringGravity => Screen.orientation==ScreenOrientation.LandscapeRight?-Input.acceleration.y:Screen.orientation==ScreenOrientation.Portrait?Input.acceleration.x:Input.acceleration.y;
        float Bottom => Screen.height-PrimePro.Space3D.GameScreen.SafeArea.yMin-82;
        Rect Left => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMin+16,Bottom,64,64);
        Rect Right => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMin+88,Bottom,64,64);
        Rect Gas => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMax-84,Bottom,68,64);
        Rect Brake => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMax-160,Bottom,68,64);
        void ReadPointer(Vector2 p)
        {
            if(!showDrivingControls)return;
            p.y=Screen.height-p.y;
            if(!tilt&&Left.Contains(p)) steer=-1;
            if(!tilt&&Right.Contains(p)) steer=1;
            if(Gas.Contains(p)) power=1;
            if(Brake.Contains(p)) brake=1;
        }
        void FixedUpdate()
        {
            if(Car==null) return;
            StepVehicle();
        }
        void ApplyProfile()
        {
            Application.targetFrameRate=profile==0?30:60; QualitySettings.vSyncCount=0;
            QualitySettings.shadows=profile==0?ShadowQuality.Disable:ShadowQuality.All;
            QualitySettings.shadowDistance=profile==2?100:45; QualitySettings.shadowResolution=profile==2?ShadowResolution.High:ShadowResolution.Low;
            QualitySettings.antiAliasing=profile==2?4:2;
            if(DriverCamera) DriverCamera.farClipPlane=profile==0?240:450;
            if(mirrorCamera&&profile==0) mirrorCamera.targetTexture=null;
        }
        void OnApplicationPause(bool value) { if(value) paused=true; ClearHeldControls(); }
        void OnApplicationFocus(bool focused) { if(!focused) {ClearHeldControls();if(Application.isMobilePlatform)paused=true;} }
        void OnGUI()
        {
            if(Car==null) return;
            var previousMatrix=GUI.matrix;bool previousEnabled=GUI.enabled;Color previousColor=GUI.color;
            GUI.matrix=Matrix4x4.identity;GUI.enabled=true;GUI.color=Color.white;
            try
            {
            PrimePro.Space3D.GameFont.ApplyGUI();
            CaptureGuiPointer();
            PrimePro.Space3D.MobileAppEntry.MarkReady("Manhattan");
            if(DrawGroundModal())return;
            if(GroundCinematic) {DrawGroundHud();return;}
            DrawCleanDrivingHud();
            DrawRouteHud();
            DrawGroundHud();
            }
            finally {GUI.matrix=previousMatrix;GUI.enabled=previousEnabled;GUI.color=previousColor;}
        }
        void OnDestroy()
        {
            ReleaseVehicleSystems();
            if(vehicleEnvironment)Release(vehicleEnvironment);
            foreach(var m in materials) if(m) Release(m);
            foreach(var mesh in districtMeshes) if(mesh) Release(mesh);
        }
    }
    public sealed class ManhattanSignal : MonoBehaviour
    {
        public GameObject Red,Green;
        void Update()
        {
            bool red=((int)(Time.time/8)%2)==0;
            if(Red) Red.SetActive(red);
            if(Green) Green.SetActive(!red);
        }
    }
    public sealed class ManhattanTraffic : MonoBehaviour
    {
        public int Direction=1;
        Rigidbody body;
        ManhattanDrive owner;
        ManhattanVehicleVisual visual;
        float speed;
        readonly RaycastHit[] hits=new RaycastHit[12];
        void Awake() {body=GetComponent<Rigidbody>();owner=GetComponentInParent<ManhattanDrive>();visual=GetComponent<ManhattanVehicleVisual>();}
        void FixedUpdate()
        {
            if(owner&&owner.IsPaused) {if(visual)visual.Braking=true;return;}
            Vector3 p=body.position;
            float next=Direction>0?Mathf.Ceil((p.z+16)/80)*80:Mathf.Floor((p.z-16)/80)*80;
            float toStop=(next-Direction*17-p.z)*Direction;
            bool red=((int)(Time.time/8)%2)==0;
            bool blocked=false;
            int count=Physics.BoxCastNonAlloc(p+Vector3.forward*Direction*2.4f,new Vector3(.65f,.4f,.15f),Vector3.forward*Direction,hits,Quaternion.identity,4+speed*.65f,~0,QueryTriggerInteraction.Ignore);
            for(int i=0;i<count;i++) if(!hits[i].collider.transform.IsChildOf(transform)) {blocked=true;break;}
            bool stopping=blocked||(red&&toStop>=-.5f&&toStop<Mathf.Max(2,speed*speed/7+1));
            speed=Mathf.MoveTowards(speed,stopping?0:7,Time.fixedDeltaTime*(stopping?5:2));
            if(visual)visual.Braking=stopping;
            p.z+=Direction*speed*Time.fixedDeltaTime;
            if(Mathf.Abs(p.z)>200)
            {
                var destination=new Vector3(p.x,p.y,-Direction*195);
                bool playerAtEntry=owner&&owner.Car&&(owner.Car.position-destination).sqrMagnitude<49;
                if(!playerAtEntry)p=destination;
                else {speed=0;return;}
            }
            body.MovePosition(p);
        }
    }
}
