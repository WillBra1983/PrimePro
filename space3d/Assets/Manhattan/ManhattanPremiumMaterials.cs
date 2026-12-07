using UnityEngine;
using PrimePro.Space3D;
namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Material PremiumMat(string name,Color tint,float gloss,int style)
        {var m=PremiumVehicleSurface.Make(name,tint,gloss,style);materials.Add(m);return m;}
        Transform BeveledPart(string name,Transform parent,Vector3 position,Vector3 size,float bevel,Material material)
        {
            var mesh=VehicleCraft.RoundedBox(size,bevel);districtMeshes.Add(mesh);
            var part=new GameObject(name).transform;part.SetParent(parent,false);part.localPosition=position;
            part.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;part.gameObject.AddComponent<MeshRenderer>().sharedMaterial=material;return part;
        }
    }
}
