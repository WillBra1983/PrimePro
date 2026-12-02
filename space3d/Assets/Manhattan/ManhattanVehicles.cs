using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Mesh sedanBodyMesh;
        Transform CreateWheel(Transform parent,Vector3 position)
        {
            VehicleMaterials();
            var pivot=new GameObject("Wheel assembly").transform;pivot.SetParent(parent,false);pivot.localPosition=position;
            var tire=GameObject.CreatePrimitive(PrimitiveType.Cylinder);tire.name="Tire";tire.transform.SetParent(pivot,false);tire.transform.localRotation=Quaternion.Euler(0,0,90);tire.transform.localScale=new Vector3(.68f,.115f,.68f);tire.GetComponent<Renderer>().sharedMaterial=vehicleRubber;RemoveCollider(tire.GetComponent<Collider>());
            foreach(float side in new[]{-1f,1f})
            {
                var rim=GameObject.CreatePrimitive(PrimitiveType.Cylinder);rim.name="Alloy rim";rim.transform.SetParent(pivot,false);rim.transform.localPosition=new Vector3(side*.12f,0,0);rim.transform.localRotation=Quaternion.Euler(0,0,90);rim.transform.localScale=new Vector3(.43f,.01f,.43f);rim.GetComponent<Renderer>().sharedMaterial=alloy;RemoveCollider(rim.GetComponent<Collider>());
                for(int i=0;i<5;i++)
                {
                    var spoke=Box("Rim spoke",new Vector3(side*.135f,0,0),new Vector3(.012f,.37f,.025f),metal,pivot,false);
                    spoke.transform.localRotation=Quaternion.Euler(i*36,0,0);
                }
            }
            return pivot;
        }
        Mesh SedanHull()
        {
            if(sedanBodyMesh)return sedanBodyMesh;
            float[] z={-2.2f,-2.05f,-1.8f,-1.55f,-1.35f,-1.15f,-.9f,-.3f,.55f,.9f,1.15f,1.35f,1.55f,1.8f,2.05f,2.2f},width={.67f,.81f,.89f,.93f,.95f,.95f,.94f,.94f,.94f,.94f,.94f,.95f,.94f,.87f,.76f,.62f},height={.06f,.2f,.29f,.33f,.34f,.34f,.34f,.32f,.3f,.28f,.27f,.26f,.25f,.22f,.17f,.08f};
            var vertices=new List<Vector3>();var triangles=new List<int>();
            for(int ring=0;ring<z.Length;ring++)
            {
                float w=width[ring],h=height[ring];
                float wheelDistance=Mathf.Abs(Mathf.Abs(z[ring])-1.35f);
                float sill=wheelDistance<.43f?-.3f+.44f*Mathf.Sqrt(1-wheelDistance*wheelDistance/(.43f*.43f)):-.3f;
                Vector2[] section={new Vector2(-w*.65f,-.38f),new Vector2(-w*.93f,sill),new Vector2(-w,sill+.025f),new Vector2(-w,.16f),new Vector2(-w*.92f,h-.035f),new Vector2(-w*.65f,h),new Vector2(0,h+.025f),new Vector2(w*.65f,h),new Vector2(w*.92f,h-.035f),new Vector2(w,.16f),new Vector2(w,sill+.025f),new Vector2(w*.93f,sill),new Vector2(w*.65f,-.38f)};
                foreach(var p in section)vertices.Add(new Vector3(p.x,p.y,z[ring]));
                if(ring==0)continue;
                for(int j=0;j<13;j++)
                {
                    int a=(ring-1)*13+j,b=ring*13+j,c=(ring-1)*13+(j+1)%13,d=ring*13+(j+1)%13;
                    triangles.AddRange(new[]{a,b,c,c,b,d});
                }
            }
            for(int j=1;j<12;j++) {triangles.AddRange(new[]{0,j,j+1});int last=(z.Length-1)*13;triangles.AddRange(new[]{last,last+j+1,last+j});}
            sedanBodyMesh=new Mesh {name="Sedan • shaped body"};sedanBodyMesh.SetVertices(vertices);sedanBodyMesh.SetTriangles(triangles,0);sedanBodyMesh.RecalculateNormals();sedanBodyMesh.RecalculateBounds();districtMeshes.Add(sedanBodyMesh);return sedanBodyMesh;
        }
        void BuildSedan(Transform root,Material finish,bool player,int variant=0)
        {
            finish.SetFloat("_Metallic",.58f);
            var shape=new GameObject("Sculpted body");shape.transform.SetParent(root,false);shape.AddComponent<MeshFilter>().sharedMesh=SedanHull();shape.AddComponent<MeshRenderer>().sharedMaterial=finish;
            Box("Front grille",new Vector3(0,-.03f,2.18f),new Vector3(.95f,.17f,.04f),metal,root,false);
            Box("Front plate",new Vector3(0,-.22f,2.2f),new Vector3(.42f,.11f,.025f),white,root,false);
            Box("Rear plate",new Vector3(0,-.17f,-2.21f),new Vector3(.42f,.11f,.025f),white,root,false);
            foreach(float side in new[]{-1f,1f})
            {
                Box("Beltline",new Vector3(side*.93f,.19f,-.1f),new Vector3(.035f,.035f,2.9f),metal,root,false);
                foreach(float z in new[]{-.65f,.65f}) Box("Door handle",new Vector3(side*.951f,.21f,z),new Vector3(.025f,.035f,.17f),white,root,false);
                Box("Side mirror housing",new Vector3(side*1.02f,.53f,.82f),new Vector3(.22f,.15f,.3f),finish,root,false);
                Box("Side mirror glass",new Vector3(side*1.02f,.53f,.655f),new Vector3(.17f,.11f,.015f),glass,root,false);
            }
            if(player)return;
            BuildCoachwork(root,finish,variant);
            if(variant==2)Box("Taxi roof light",new Vector3(0,1.08f,-.2f),new Vector3(.65f,.18f,.25f),lamp,root,false);
            var visual=root.gameObject.AddComponent<ManhattanVehicleVisual>();
            foreach(float z in new[]{1.35f,-1.35f})foreach(float x in new[]{-.9f,.9f})visual.Wheels.Add(CreateWheel(root,new Vector3(x,-.26f,z)));
            visual.TailMaterial=VehicleLamp("Tail lamps",new Color(.5f,.015f,.008f));
            foreach(float side in new[]{-1f,1f})
            {
                Box("Rear lamp cluster",new Vector3(side*.66f,.13f,-2.19f),new Vector3(.4f,.15f,.035f),visual.TailMaterial,root,false);
                Box("LED headlight",new Vector3(side*.64f,.12f,2.16f),new Vector3(.39f,.12f,.04f),lamp,root,false);
            }
            var full=root.GetComponentsInChildren<Renderer>();var medium=new List<Renderer>();var distant=new List<Renderer>();
            foreach(var renderer in full)
            {
                string n=renderer.gameObject.name;
                if(n!="Wheel arch lip"&&n!="Grille blade"&&n!="Projector lens"&&n!="Door shut line"&&n!="Exhaust outlet"&&n!="Rim spoke"&&n!="Alloy rim"&&n!="Door handle"&&n!="Beltline"&&n!="Side mirror glass")medium.Add(renderer);
                if(n=="Sculpted body"||n=="Painted roof"||n=="Crowned painted roof"||n=="Raked front glazing"||n=="Raked rear glazing"||n=="Left side glazing"||n=="Right side glazing")distant.Add(renderer);
            }
            var lod=root.gameObject.AddComponent<LODGroup>();
            lod.SetLODs(new[]{new LOD(.12f,full),new LOD(.025f,medium.ToArray()),new LOD(.008f,distant.ToArray())});lod.RecalculateBounds();
        }
    }
    public sealed class ManhattanVehicleVisual : MonoBehaviour
    {
        public readonly List<Transform> Wheels=new List<Transform>();
        public Material TailMaterial;
        public bool Braking;
        Vector3 previous;
        void Start() {previous=transform.position;}
        void LateUpdate()
        {
            float travelled=Vector3.Dot(transform.position-previous,transform.forward);
            previous=transform.position;
            if(Mathf.Abs(travelled)<5)foreach(var wheel in Wheels)wheel.Rotate(Vector3.right,travelled/.34f*Mathf.Rad2Deg,Space.Self);
            if(TailMaterial)TailMaterial.SetColor("_EmissionColor",Color.red*(Braking?1.5f:.12f));
        }
    }
}
