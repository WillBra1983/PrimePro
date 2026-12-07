using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        public DriveSelector Selector {get;private set;}=DriveSelector.Drive;
        public float SignedSpeed => Car?Vector3.Dot(Car.linearVelocity,Car.transform.forward):0;
        public float EngineRpm => DriveTrain.Rpm(Selector,engineRunning,power,SignedSpeed);
        bool engineRunning=true,parkingBrake,headlights,hazards,lookBack,hornHeld;
        bool touchHandbrake,touchRear,touchHorn,wipersOn;
        Transform gearLever,brakePedal,gasPedal;
        readonly List<Transform> wiperBlades=new List<Transform>();
        int indicator;
        float steeringAngle,nextMirrorFrame,distanceTravelled;
        string vehicleNotice="R: D/R • S: freio • espaço: freio de mão";
        float noticeUntil=10;
        Camera mirrorCamera;
        Renderer mirrorScreen;
        RenderTexture mirrorTexture;
        readonly List<Transform> playerWheelVisuals=new List<Transform>();
        readonly List<AudioClip> vehicleClips=new List<AudioClip>();
        AudioSource motorAudio,hornAudio;
        Material stopLamp,reverseLamp,indicatorLamp,headLamp;
        readonly List<Renderer> leftIndicators=new List<Renderer>(),rightIndicators=new List<Renderer>();
        Light[] headlightBeams;
#if UNITY_EDITOR
        float stalledFor,nextStallReport;
#endif
        bool Handbrake => parkingBrake||touchHandbrake||handButton.Held||Input.GetKey(KeyCode.Space);
        public bool SelectGear(DriveSelector requested)
        {
            if(!DriveTrain.CanSelect(Selector,requested,Car.linearVelocity.magnitude))
            {Notice("Pare o carro antes de selecionar "+requested);return false;}
            Selector=requested;Notice("Câmbio: "+GearLabel());return true;
        }
        string GearLabel() => Selector==DriveSelector.Drive?"D"+DriveTrain.AutomaticGear(Mathf.Abs(SignedSpeed)):Selector==DriveSelector.Reverse?"R":Selector==DriveSelector.Neutral?"N":"P";
        void Notice(string message) {vehicleNotice=message;noticeUntil=Time.unscaledTime+4;}
        void ResetVehicleSystems()
        {
            Selector=DriveSelector.Drive;parkingBrake=false;touchHandbrake=false;power=brake=steer=0;
            steeringAngle=0;lookBack=false;
            ClearHeldControls();
        }
        void ReadVehicleKeys()
        {
            if(Input.GetKeyDown(KeyCode.R)) SelectGear(Selector==DriveSelector.Reverse?DriveSelector.Drive:DriveSelector.Reverse);
            if(Input.GetKeyDown(KeyCode.N)) SelectGear(DriveSelector.Neutral);
            if(Input.GetKeyDown(KeyCode.P)) SelectGear(DriveSelector.Park);
            if(Input.GetKeyDown(KeyCode.I)) {engineRunning=!engineRunning;Notice(engineRunning?"Motor ligado":"Motor desligado");}
            if(Input.GetKeyDown(KeyCode.L)) headlights=!headlights;
            if(Input.GetKeyDown(KeyCode.Q)) {indicator=indicator==-1?0:-1;hazards=false;}
            if(Input.GetKeyDown(KeyCode.E)) {indicator=indicator==1?0:1;hazards=false;}
            if(Input.GetKeyDown(KeyCode.F)) hazards=!hazards;
            if(Input.GetKeyDown(KeyCode.V))wipersOn=!wipersOn;
            touchHandbrake=touchRear=touchHorn=false;
        }
        float AuxiliaryY => Bottom-52;
        Rect HandbrakeRect => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMax-232,Bottom,64,64);
        Rect RearRect => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMin+88,AuxiliaryY,64,36);
        Rect HornRect => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMin+16,AuxiliaryY,64,36);
        void ReadAuxiliaryPointers()
        {
            if(!showDrivingControls)return;
            foreach(var t in Input.touches) if(t.phase!=TouchPhase.Canceled&&t.phase!=TouchPhase.Ended) ReadAuxiliary(t.position);
            if(Input.touchCount==0&&Input.GetMouseButton(0)) ReadAuxiliary(Input.mousePosition);
        }
        void ReadAuxiliary(Vector2 point)
        {
            point.y=Screen.height-point.y;
            touchHandbrake|=HandbrakeRect.Contains(point);touchRear|=auxiliaryControls&&RearRect.Contains(point);touchHorn|=auxiliaryControls&&HornRect.Contains(point);
        }
        void StepVehicle()
        {
            SampleDrivingButtons();
            touchHandbrake|=handButton.Sample();
            float speed=SignedSpeed;
            steeringAngle=Mathf.MoveTowards(steeringAngle,steer*Mathf.Lerp(32,9,Mathf.Clamp01(Mathf.Abs(speed)/30)),Time.fixedDeltaTime*95);
            float torque=DriveTrain.Torque(Selector,engineRunning&&!paused&&!GroundDrivingLocked,power,speed,brake,Handbrake);
            bool hold=paused||GroundDrivingLocked||Selector==DriveSelector.Park;
            // WheelCollider settings alone must not leave a settled body asleep when pulling away.
            if(Mathf.Abs(torque)>.01f||brake>.01f||Mathf.Abs(steer)>.01f||Handbrake)Car.WakeUp();
            for(int i=0;i<wheels.Count;i++)
            {
                var wheel=wheels[i];wheel.steerAngle=i<2?steeringAngle:0;
                // Restore the original direct wheel drive before tuning extra slip/roll assistance.
                wheel.motorTorque=torque;
                float service=(hold?1:brake)*3200;
                bool inGear=Selector==DriveSelector.Drive||Selector==DriveSelector.Reverse;
                wheel.brakeTorque=service+(i>=2&&Handbrake?5000:0)+(power<.01f&&engineRunning&&inGear?40:0);
            }
            Car.AddForce(-Car.linearVelocity*Car.linearVelocity.magnitude*.38f);
            distanceTravelled+=Car.linearVelocity.magnitude*Time.fixedDeltaTime;
#if UNITY_EDITOR
            stalledFor=Mathf.Abs(torque)>1&&Mathf.Abs(speed)<.15f?stalledFor+Time.fixedDeltaTime:0;
            if(stalledFor>2&&Time.realtimeSinceStartup>nextStallReport)
            {
                int grounded=0;string wheelState="";
                foreach(var wheel in wheels)
                {
                    if(wheel.GetGroundHit(out WheelHit hit))grounded++;
                    wheelState+=" [rpm="+wheel.rpm.ToString("0.0")+", torque="+wheel.motorTorque.ToString("0")+", brake="+wheel.brakeTorque.ToString("0")+"]";
                }
                Debug.LogWarning("MANHATTAN STALLED: grounded="+grounded+"/4, sleeping="+Car.IsSleeping()+", kinematic="+Car.isKinematic+", constraints="+Car.constraints+", simulation="+Physics.simulationMode+", position="+Car.position+wheelState,this);
                nextStallReport=Time.realtimeSinceStartup+8;
            }
#endif
        }
        Material VehicleLamp(string name,Color color)
        {
            var m=Mat(name,color,.4f);m.EnableKeyword("_EMISSION");return m;
        }
        void SetupVehicleSystems(Transform car)
        {
            if(!authoredCockpit)
            {
            var bodyPaint=Mat("Player • midnight blue",new Color(.055f,.15f,.24f),.72f);
            bodyPaint.SetFloat("_Metallic",.65f);
            BuildSedan(car,bodyPaint,true);
            var hood=car.Find("Capô");if(hood)hood.GetComponent<Renderer>().enabled=false;
            foreach(float x in new[]{-.43f,.43f})
            {
                Box("Seat cushion",new Vector3(x,.12f,-1),new Vector3(.63f,.2f,.7f),dark,car,false);
                Box("Seat backrest",new Vector3(x,.59f,-1.42f),new Vector3(.63f,.85f,.17f),dark,car,false);
                Box("Headrest",new Vector3(x,1.15f,-1.42f),new Vector3(.32f,.28f,.15f),dark,car,false);
            }
            Box("Center tunnel",new Vector3(.05f,.1f,-.38f),new Vector3(.26f,.3f,1.15f),metal,car,false);
            gearLever=Box("Gear selector",new Vector3(.05f,.36f,-.25f),new Vector3(.065f,.22f,.065f),concrete,car,false).transform;
            gasPedal=Box("Accelerator pedal",new Vector3(-.26f,-.13f,.53f),new Vector3(.1f,.18f,.025f),metal,car,false).transform;
            brakePedal=Box("Brake pedal",new Vector3(-.48f,-.13f,.53f),new Vector3(.15f,.14f,.025f),metal,car,false).transform;
            }
            else
            {
                gearLever=new GameObject("Gear selector state").transform;gearLever.SetParent(car,false);
                gasPedal=FindModelPart(authoredBody,"InteriorPedalAccel");brakePedal=FindModelPart(authoredBody,"InteriorPedalBrake");
            }
            foreach(var part in car.GetComponentsInChildren<Transform>())if(part.name=="Windshield wiper")wiperBlades.Add(part);
            stopLamp=VehicleLamp("Player brake lamps",new Color(.35f,.015f,.008f));
            reverseLamp=VehicleLamp("Player reverse lamps",new Color(.3f,.3f,.27f));
            indicatorLamp=VehicleLamp("Player turn signals",new Color(1,.42f,.015f));
            headLamp=VehicleLamp("Player headlamps",new Color(.65f,.7f,.72f));
            headlightBeams=new Light[2];int index=0;
            foreach(float side in new[]{-1f,1f})
            {
                Box("Brake lamp",new Vector3(side*.64f,.12f,-2.18f),new Vector3(.38f,.13f,.035f),stopLamp,car,false);
                Box("Reverse lamp",new Vector3(side*.4f,.12f,-2.19f),new Vector3(.12f,.1f,.035f),reverseLamp,car,false);
                Box("Headlamp",new Vector3(side*.64f,.065f,2.15f),new Vector3(.4f,.14f,.035f),headLamp,car,false);
                foreach(float z in new[]{-2.2f,2.17f})
                {
                    var signal=Box("Turn signal",new Vector3(side*.72f,z>0?.065f:.13f,z),new Vector3(.1f,.11f,.04f),indicatorLamp,car,false).GetComponent<Renderer>();
                    (side<0?leftIndicators:rightIndicators).Add(signal);
                }
                var light=new GameObject("Low beam").AddComponent<Light>();light.transform.SetParent(car,false);light.transform.localPosition=new Vector3(side*.64f,.14f,2.2f);
                light.transform.localRotation=Quaternion.Euler(4,side*5,0);light.type=LightType.Spot;light.range=35;light.spotAngle=65;light.intensity=2.3f;light.shadows=LightShadows.None;light.enabled=false;headlightBeams[index++]=light;
            }
            foreach(var wheel in wheels) playerWheelVisuals.Add(authoredCockpit?AuthoredWheel(car,wheel):CreateWheel(car,wheel.transform.localPosition-Vector3.up*.1f));
            CreateMirror(car);
            motorAudio=car.gameObject.AddComponent<AudioSource>();motorAudio.loop=true;motorAudio.spatialBlend=0;motorAudio.volume=.08f;motorAudio.clip=MakeTone("Engine synthesized",90,true);motorAudio.Play();
            hornAudio=car.gameObject.AddComponent<AudioSource>();hornAudio.loop=true;hornAudio.spatialBlend=0;hornAudio.volume=.15f;hornAudio.clip=MakeTone("Horn synthesized",330,false);
            // The mirror mask belongs to graphics only; preserve the original physics layers.
            foreach(var renderer in car.GetComponentsInChildren<Renderer>())renderer.gameObject.layer=12;
        }
        AudioClip MakeTone(string name,int frequency,bool motor)
        {
            const int rate=22050;var data=new float[rate];
            for(int i=0;i<rate;i++) {float t=(float)i/rate;data[i]=Mathf.Sin(2*Mathf.PI*frequency*t)*.3f+Mathf.Sin(2*Mathf.PI*(motor?frequency*2:440)*t)*.12f;}
            var clip=AudioClip.Create(name,rate,1,rate,false);clip.SetData(data,0);vehicleClips.Add(clip);return clip;
        }
        void CreateMirror(Transform car)
        {
            var shader=Resources.Load<Shader>("ManhattanMirror");if(shader==null)return;
            mirrorTexture=new RenderTexture(320,80,16) {name="Shared rearview 320x80",antiAliasing=1};mirrorTexture.Create();
            var material=new Material(shader);materials.Add(material);material.mainTexture=mirrorTexture;
            var mirrorPosition=authoredCockpit?authoredEye+new Vector3(.3f,.19f,.48f):RearMirrorCenter;
            if(authoredCockpit)BeveledPart("Rearview mirror frame",car,mirrorPosition,new Vector3(.3f,.095f,.035f),.015f,dark);
            mirrorScreen=Box("Live rearview display",mirrorPosition+Vector3.back*.023f,new Vector3(.275f,.075f,.002f),material,car,false).GetComponent<Renderer>();
            var go=new GameObject("Rearview camera");go.transform.SetParent(car,false);go.transform.localPosition=new Vector3(0,1,-2.25f);go.transform.localRotation=Quaternion.Euler(0,180,0);
            mirrorCamera=go.AddComponent<Camera>();mirrorCamera.enabled=false;mirrorCamera.cullingMask=~(1<<12);mirrorCamera.fieldOfView=65;mirrorCamera.farClipPlane=90;mirrorCamera.nearClipPlane=.15f;
            mirrorCamera.clearFlags=CameraClearFlags.Skybox;mirrorCamera.allowHDR=false;mirrorCamera.allowMSAA=false;mirrorCamera.targetTexture=mirrorTexture;
        }
        void UpdateHeadlightState()
        {
            bool enabled=headlights||cityHour>=18||cityHour<6;
            if(headLamp)headLamp.SetColor("_EmissionColor",enabled?Color.white*1.5f:Color.black);
            if(headlightBeams==null)return;
            for(int i=0;i<headlightBeams.Length;i++)
            {
                headlightBeams[i].enabled=enabled&&(profile>0||i==0);
                headlightBeams[i].range=profile==0?24:35;
            }
        }
        void UpdateVehiclePresentation()
        {
            if(!Car)return;
            for(int i=0;i<playerWheelVisuals.Count;i++)
            {
                wheels[i].GetWorldPose(out Vector3 p,out Quaternion q);playerWheelVisuals[i].SetPositionAndRotation(p,q);
            }
            bool blink=(Time.time%1)<.5f;
            foreach(var r in leftIndicators) r.enabled=blink&&(hazards||indicator<0);
            foreach(var r in rightIndicators) r.enabled=blink&&(hazards||indicator>0);
            if(stopLamp)stopLamp.SetColor("_EmissionColor",Color.red*(brake>.05f||Handbrake||Selector==DriveSelector.Park?1.8f:.1f));
            if(reverseLamp)reverseLamp.SetColor("_EmissionColor",Selector==DriveSelector.Reverse?Color.white*1.4f:Color.black);
            UpdateHeadlightState();
            if(indicatorLamp)indicatorLamp.SetColor("_EmissionColor",new Color(1,.35f,.01f)*1.3f);
            if(mirrorScreen)mirrorScreen.enabled=profile>0;
            UpdateDigitalCockpit();
            lookBack=touchRear||rearButton.Sample()||Input.GetKey(KeyCode.B);
            float look=lookBack?180:Input.GetKey(KeyCode.Z)?-65:Input.GetKey(KeyCode.X)?65:0;
            if(!GroundCinematic)
            {
                DriverCamera.transform.localRotation=Quaternion.Slerp(DriverCamera.transform.localRotation,Quaternion.Euler(detailedCockpit?0:authoredCockpit?4:0,look,0),Time.deltaTime*9);
                DriverCamera.transform.localPosition=Vector3.Lerp(DriverCamera.transform.localPosition,lookBack?new Vector3(0,1.25f,-.75f):new Vector3(-.4f,1.12f,-.65f),Time.deltaTime*9);
            }
            if(gearLever)gearLever.localRotation=Quaternion.Euler(Selector==DriveSelector.Reverse?-18:Selector==DriveSelector.Drive?18:0,0,0);
            if(gasPedal)gasPedal.localRotation=Quaternion.Euler(power*22,0,0);
            if(brakePedal)brakePedal.localRotation=Quaternion.Euler(brake*22,0,0);
            foreach(var blade in wiperBlades)blade.localRotation=Quaternion.Euler(0,0,wipersOn&&!paused?Mathf.Sin(Time.time*4)*40:0);
            if(mirrorCamera&&profile>0&&!paused&&!GroundCinematic&&Time.unscaledTime>=nextMirrorFrame)
            {mirrorCamera.targetTexture=mirrorTexture;mirrorCamera.Render();nextMirrorFrame=Time.unscaledTime+(profile==2?.1f:.2f);}
            if(motorAudio) {motorAudio.volume=engineRunning&&!paused&&!GroundDrivingLocked?.055f+power*.04f:0;motorAudio.pitch=.65f+EngineRpm/3500;}
            hornHeld=!paused&&(touchHorn||hornButton.Sample()||Input.GetKey(KeyCode.H));
            if(hornAudio) {if(hornHeld&&!hornAudio.isPlaying)hornAudio.Play();else if(!hornHeld&&hornAudio.isPlaying)hornAudio.Stop();}
        }
        void ReleaseVehicleSystems()
        {
            if(mirrorCamera)mirrorCamera.targetTexture=null;
            if(mirrorTexture) {mirrorTexture.Release();Release(mirrorTexture);}
            foreach(var clip in vehicleClips)if(clip)Release(clip);
        }
    }
}
