using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        static readonly Vector3 RearMirrorCenter=new Vector3(.18f,1.46f,.52f);
        Transform CockpitMesh(string name,Transform parent,List<Vector3> vertices,List<int> triangles,Material material,List<Vector2> uv=null)
        {
            var mesh=new Mesh {name=name};mesh.SetVertices(vertices);mesh.SetTriangles(triangles,0);if(uv!=null)mesh.SetUVs(0,uv);mesh.RecalculateNormals();mesh.RecalculateBounds();districtMeshes.Add(mesh);
            var go=new GameObject(name);go.transform.SetParent(parent,false);go.AddComponent<MeshFilter>().sharedMesh=mesh;go.AddComponent<MeshRenderer>().sharedMaterial=material;return go.transform;
        }
        void CockpitBeam(string name,Transform parent,Vector3 a,Vector3 b,float width,Material material)
        {
            var part=width>=.05f?BeveledPart(name,parent,(a+b)*.5f,new Vector3(width,width,(b-a).magnitude),width*.18f,material):Box(name,(a+b)*.5f,new Vector3(width,width,(b-a).magnitude),material,parent,false).transform;part.localRotation=Quaternion.LookRotation(b-a);
        }
    }
}
