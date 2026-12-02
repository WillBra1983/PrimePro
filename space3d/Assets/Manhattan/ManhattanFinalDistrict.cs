using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        static readonly Vector3 ExtractionPoint=new Vector3(120,.35f,40);
        void BuildRescuePark(float x,float z)
        {
            Detail("Riverside park • lawn",new Vector3(x,.285f,z),new Vector3(56,.025f,56),leaf);
            Detail("Rescue plaza",new Vector3(x,.31f,z),new Vector3(23,.03f,23),concrete,true);
            Detail("Park access",new Vector3(x-18,.315f,z),new Vector3(26,.04f,8),concrete,true);
            Detail("Landing H",new Vector3(x-3,.345f,z),new Vector3(.35f,.015f,8),white);
            Detail("Landing H",new Vector3(x+3,.345f,z),new Vector3(.35f,.015f,8),white);
            Detail("Landing H",new Vector3(x,.345f,z),new Vector3(6,.015f,.35f),white);
            foreach(int a in new[]{-1,1})foreach(int b in new[]{-1,1})
            {
                Detail("Landing corner",new Vector3(x+a*10,.36f,z+b*10),new Vector3(2,.06f,.25f),lamp);
                Detail("Park seating",new Vector3(x+a*20,.8f,z+b*18),new Vector3(4,.35f,1),wood);
                CylinderDetail("Park tree",new Vector3(x+a*21,2,z+b*21),new Vector3(.35f,1.8f,.35f),wood);
                var canopy=GameObject.CreatePrimitive(PrimitiveType.Sphere);canopy.name="Park tree crown";canopy.transform.SetParent(districtRoot,false);canopy.transform.localPosition=new Vector3(x+a*21,5,z+b*21);canopy.transform.localScale=new Vector3(6,6,6);canopy.GetComponent<Renderer>().sharedMaterial=leaf;RemoveCollider(canopy.GetComponent<Collider>());
            }
            // The wedge reaches sidewalk height before its edge; the gap is eight metres wide.
            var mesh=new Mesh {name="Driveway ramp"};
            mesh.vertices=new[]{new Vector3(86,.06f,z-4),new Vector3(86,.06f,z+4),new Vector3(90.5f,.34f,z-4),new Vector3(90.5f,.34f,z+4),new Vector3(86,-.05f,z-4),new Vector3(86,-.05f,z+4),new Vector3(90.5f,-.05f,z-4),new Vector3(90.5f,-.05f,z+4)};
            mesh.triangles=new[]{0,1,2,2,1,3,0,2,4,4,2,6,1,5,3,3,5,7,2,3,6,6,3,7,4,5,0,0,5,1,4,6,5,5,6,7};mesh.RecalculateNormals();mesh.RecalculateBounds();districtMeshes.Add(mesh);
            var ramp=new GameObject("Accessible park driveway");ramp.transform.SetParent(districtRoot,false);ramp.AddComponent<MeshFilter>().sharedMesh=mesh;ramp.AddComponent<MeshRenderer>().sharedMaterial=concrete;ramp.AddComponent<MeshCollider>().sharedMesh=mesh;
            Detail("Park entrance sign",new Vector3(94,2.3f,z-7),new Vector3(.1f,1.2f,5),storeSign);
            Label("RIVERSIDE PARK\nRESCUE PLAZA",new Vector3(93.93f,2.3f,z-7),Quaternion.Euler(0,-90,0),.06f,districtRoot);
            for(int i=0;i<5;i++)
            {
                float p=-160+i*80;
                Label("AVENUE "+(i+1),new Vector3(p+11,4,-91),Quaternion.Euler(0,180,0),.07f,districtRoot);
            }
        }
    }
}
