using System.Collections.Generic;
using UnityEngine;
namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        bool authoredCockpit;
        Transform authoredBody;
        Vector3 authoredEye;
        static Bounds ModelBounds(Transform root,Transform relative)
        {
            bool first=true;Bounds result=default;
            foreach(var renderer in root.GetComponentsInChildren<Renderer>())
            {
                var b=renderer.localBounds;var matrix=relative.worldToLocalMatrix*renderer.localToWorldMatrix;
                for(int corner=0;corner<8;corner++)
                {
                    var p=matrix.MultiplyPoint3x4(b.center+Vector3.Scale(b.extents,new Vector3((corner&1)==0?-1:1,(corner&2)==0?-1:1,(corner&4)==0?-1:1)));
                    if(first){result=new Bounds(p,Vector3.zero);first=false;}else result.Encapsulate(p);
                }
            }
            return result;
        }
        static Transform FindModelPart(Transform root,string name)
        {
            foreach(var child in root.GetComponentsInChildren<Transform>(true))if(child.name==name)return child;return null;
        }
        Transform InstantiateAuthoredCar(Transform parent,Material finish,bool driver)
        {
            var prefab=Resources.Load<GameObject>("Vehicles/PrimeConcept");if(!prefab)return null;
            var root=Instantiate(prefab,parent,false).transform;root.name="Authored concept vehicle";
            root.localPosition=Vector3.zero; // Preserve the importer root rotation (the source is Z-up).
            var bounds=ModelBounds(root,parent);
            if(bounds.size.x>bounds.size.z)root.localRotation=Quaternion.Euler(0,90,0)*root.localRotation;
            bounds=ModelBounds(root,parent);var hood=FindModelPart(root,"BodyHood");
            if(hood&&parent.InverseTransformPoint(hood.GetComponent<Renderer>().bounds.center).z<bounds.center.z)root.localRotation=Quaternion.Euler(0,180,0)*root.localRotation;
            bounds=ModelBounds(root,parent);root.localScale*=4.4f/bounds.size.z;
            bounds=ModelBounds(root,parent);root.localPosition+=new Vector3(-bounds.center.x,-.59f-bounds.min.y,-bounds.center.z);
            bounds=ModelBounds(root,parent);
            if(bounds.size.y>2.2f)throw new System.InvalidOperationException("Imported vehicle axes are incorrect: "+bounds);
            var painted=new Dictionary<Material,Material>();
            var clear=new Material(Shader.Find("Standard")){name="Automotive optical glass",color=new Color(.08f,.13f,.17f,.22f),renderQueue=3000};
            clear.SetFloat("_Mode",3);clear.SetFloat("_SrcBlend",5);clear.SetFloat("_DstBlend",10);clear.SetFloat("_ZWrite",0);clear.EnableKeyword("_ALPHABLEND_ON");clear.SetFloat("_Glossiness",.92f);clear.SetFloat("_Metallic",.1f);materials.Add(clear);
            foreach(var renderer in root.GetComponentsInChildren<Renderer>())
            {
                string name=renderer.name;renderer.reflectionProbeUsage=UnityEngine.Rendering.ReflectionProbeUsage.BlendProbes;
                if(name=="InteriorSteeringEmblem"||name=="License Plate"){renderer.enabled=false;continue;}
                if((name.Contains("Window")||name=="BodyWindshield")&&!name.Contains("Gasket")&&!name.Contains("Wiper"))
                {renderer.sharedMaterial=clear;if(driver){renderer.shadowCastingMode=UnityEngine.Rendering.ShadowCastingMode.Off;if(name=="BodyWindshield")renderer.enabled=false;}continue;}
                var list=renderer.sharedMaterials;
                for(int i=0;i<list.Length;i++)
                {
                    var original=list[i];if(!original||(!original.name.StartsWith("Paint 1")&&!(driver&&original.name.StartsWith("Interior 3"))))continue;
                    if(!painted.TryGetValue(original,out var tint))
                    {
                        tint=new Material(original);materials.Add(tint);painted.Add(original,tint);
                        foreach(string property in new[]{"baseColorFactor","_BaseColorFactor","_BaseColor","_Color"})if(tint.HasProperty(property))tint.SetColor(property,original.name.StartsWith("Interior")?new Color(.16f,.18f,.2f):finish.color);
                        if(tint.HasProperty("metallicFactor"))tint.SetFloat("metallicFactor",original.name.StartsWith("Interior")?.05f:.35f);
                        if(tint.HasProperty("roughnessFactor"))tint.SetFloat("roughnessFactor",original.name.StartsWith("Interior")?.6f:.25f);
                    }
                    list[i]=tint;
                }
                renderer.sharedMaterials=list;
            }
            foreach(var collider in root.GetComponentsInChildren<Collider>())RemoveCollider(collider);
            return root;
        }
        void BuildSedan(Transform root,Material finish,bool player,int variant=0)
        {
            if(!player)
            {
                var model=InstantiateAuthoredCar(root,finish,false);
                if(model)
                {
                    var visual=root.gameObject.AddComponent<ManhattanVehicleVisual>();
                    foreach(string name in new[]{"WheelFrontL","WheelFrontR","WheelRearL","WheelRearR"}){var wheel=FindModelPart(model,name);if(wheel)visual.Wheels.Add(wheel);}
                    visual.TailMaterial=VehicleLamp("Authored brake lamps",new Color(.6f,.015f,.008f));
                    var tails=FindModelPart(model,"BodyTaillights");if(tails)tails.GetComponent<Renderer>().sharedMaterial=visual.TailMaterial;
                    var high=model.GetComponentsInChildren<Renderer>();
                    var fallback=new GameObject("Distant vehicle silhouette").transform;fallback.SetParent(root,false);BuildProceduralSedan(fallback,finish,false,variant);
                    foreach(var previous in fallback.GetComponentsInChildren<LODGroup>()){previous.SetLODs(System.Array.Empty<LOD>());previous.enabled=false;Release(previous);}
                    var low=fallback.GetComponentsInChildren<Renderer>();var lod=root.gameObject.AddComponent<LODGroup>();lod.SetLODs(new[]{new LOD(.09f,high),new LOD(.008f,low)});lod.RecalculateBounds();
                    BatchAuthoredBody(model,false);return;
                }
            }
            BuildProceduralSedan(root,finish,player,variant);
        }
        void BatchAuthoredBody(Transform root,bool driver)
        {
            var fixedParts=new List<GameObject>();
            foreach(var mesh in root.GetComponentsInChildren<MeshFilter>())
            {
                bool moving=false;
                for(var part=mesh.transform;part&&part!=root;part=part.parent)
                    if(part.name.StartsWith("Wheel")||(driver&&part.name.Contains("Steering"))||part.name.Contains("Pedal")){moving=true;break;}
                if(!moving&&mesh.sharedMesh&&mesh.sharedMesh.isReadable)fixedParts.Add(mesh.gameObject);
            }
            if(fixedParts.Count>0)StaticBatchingUtility.Combine(fixedParts.ToArray(),root.gameObject);
        }
        bool BuildAuthoredCockpit(Transform car)
        {
            var finish=PremiumMat("Player • armored graphite",new Color(.08f,.14f,.2f),.72f,4);
            authoredBody=InstantiateAuthoredCar(car,finish,true);if(!authoredBody)return false;
            authoredCockpit=true;
            // Keep the already validated WheelCollider geometry. The imported
            // wheel meshes follow those suspension pivots, never drive physics.
            var pieces=new List<Transform>();Bounds wheelBounds=default;bool first=true;
            foreach(var part in authoredBody.GetComponentsInChildren<Transform>())
            {
                if(!part.name.StartsWith("InteriorSteeringWheel"))continue;
                var renderer=part.GetComponent<Renderer>();if(!renderer)continue;
                if(first){wheelBounds=renderer.bounds;first=false;}else wheelBounds.Encapsulate(renderer.bounds);pieces.Add(part);
            }
            if(first)throw new System.InvalidOperationException("Authored steering wheel missing");
            steeringWheel.localPosition=car.InverseTransformPoint(wheelBounds.center);
            foreach(var part in pieces)part.SetParent(steeringWheel,true);
            authoredEye=steeringWheel.localPosition+new Vector3(0,.28f,-.42f);
            DriverCamera.transform.localPosition=authoredEye;DriverCamera.transform.localRotation=Quaternion.Euler(4,0,0);DriverCamera.fieldOfView=72;DriverCamera.nearClipPlane=.035f;
            var dashboard=FindModelPart(authoredBody,"InteriorSteeringDash");
            if(dashboard)
            {
                var face=dashboard.GetComponent<Renderer>();
                if(face){var screen=new Material(face.sharedMaterial);materials.Add(screen);if(screen.HasProperty("emissiveFactor"))screen.SetColor("emissiveFactor",Color.black);face.sharedMaterial=screen;}

                var b=ModelBounds(dashboard,car);var p=new Vector3(b.center.x,b.center.y,b.min.z-.005f);
                digitalSpeed=CabinText("0",car,p+Vector3.left*.045f,.0065f,new Color(.2f,.88f,.94f));
                digitalGear=CabinText("D1",car,p+new Vector3(.09f,.015f,0),.003f,Color.white);
                digitalRpm=CabinText("800 RPM",car,p+new Vector3(.02f,-.045f,0),.0016f,new Color(.45f,.8f,.88f));
            }
            BatchAuthoredBody(authoredBody,true);return true;
        }
        Transform AuthoredWheel(Transform car,WheelCollider collider)
        {
            string name=(collider.transform.localPosition.z>0?"WheelFront":"WheelRear")+(collider.transform.localPosition.x<0?"L":"R");
            var source=FindModelPart(authoredBody,name);if(!source)return CreateWheel(car,collider.transform.localPosition-Vector3.up*.1f);
            var pivot=new GameObject(name+" suspension visual").transform;pivot.SetParent(car,false);pivot.localPosition=collider.transform.localPosition-Vector3.up*.1f;
            var bounds=ModelBounds(source,car);source.SetParent(pivot,true);source.localScale*=collider.radius/Mathf.Max(.1f,bounds.extents.y);source.position+=pivot.position-car.TransformPoint(ModelBounds(source,car).center);return pivot;
        }
    }
}
