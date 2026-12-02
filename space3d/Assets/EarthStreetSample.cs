using UnityEngine;
namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        Material palmBark,palmLeaf;
        void SamplePalm(Transform parent,float x,float z)
        {
            if(palmBark==null)
            {
                palmBark=PaintTerra(new Color(.27f,.20f,.12f));
                palmLeaf=PaintTerra(new Color(.16f,.27f,.08f));palmLeaf.SetFloat("_Cull",0);
            }
            var palm=Group("Palmeira • trecho piloto",parent);palm.localPosition=new Vector3(x,0,z);
            var trunk=Part(PrimitiveType.Cylinder,palm,"Tronco",new Vector3(.2f,3.8f,0),new Vector3(.25f,3.8f,.25f),palmBark);
            trunk.localRotation=Quaternion.Euler(0,0,-3);
            for(int ring=0;ring<18;ring++)
                Part(PrimitiveType.Cylinder,palm,"Cicatriz do tronco",new Vector3(ring*.021f,.3f+ring*.4f,0),new Vector3(.29f,.045f,.29f),palmBark);
            var vertices=new System.Collections.Generic.List<Vector3>();var triangles=new System.Collections.Generic.List<int>();
            for(int frond=0;frond<14;frond++)
            {
                var yaw=Quaternion.Euler(0,frond*137.5f,0);float length=3.7f+frond%3*.35f;
                for(int leaf=1;leaf<13;leaf++) for(int side=-1;side<=1;side+=2)
                {
                    float t=leaf/13f;float reach=Mathf.Sin(t*Mathf.PI)*.8f+.12f;
                    Vector3 basePoint=new Vector3(0,Mathf.Sin(t*Mathf.PI)*1.0f-t*1.5f,t*length);
                    Vector3 tip=basePoint+new Vector3(side*reach,-.15f,-.45f);
                    int first=vertices.Count;Vector3 origin=new Vector3(.4f,7.6f,0);
                    vertices.Add(origin+yaw*(basePoint-new Vector3(0,0,.055f)));
                    vertices.Add(origin+yaw*(tip-new Vector3(0,0,.025f)));
                    vertices.Add(origin+yaw*(tip+new Vector3(0,0,.025f)));
                    vertices.Add(origin+yaw*(basePoint+new Vector3(0,0,.055f)));
                    triangles.AddRange(new[]{first,first+1,first+2,first,first+2,first+3});
                }
            }
            var mesh=new Mesh{name="Folhas pinadas",vertices=vertices.ToArray(),triangles=triangles.ToArray()};mesh.RecalculateNormals();ownedMeshes.Add(mesh);
            var crown=Group("Copa com folíolos",palm);crown.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;crown.gameObject.AddComponent<MeshRenderer>().sharedMaterial=palmLeaf;
            Part(PrimitiveType.Cube,parent,"Canteiro",new Vector3(x,.15f,z),new Vector3(2.4f,.55f,2.4f),pavement);
            Part(PrimitiveType.Cube,parent,"Terra do canteiro",new Vector3(x,.44f,z),new Vector3(2.1f,.04f,2.1f),palmBark);
        }
        void SampleStreetDetails(Transform piece)
        {
            // Only this 140 m block is a visual approval sample; no propagation to the campaign.
            for(int side=-1;side<=1;side+=2) for(int shop=0;shop<3;shop++)
            {
                float z=-45+shop*40;
                for(int bay=0;bay<4;bay++)
                {
                    float depth=z-8+bay*4;
                    Part(PrimitiveType.Cube,piece,"Vitrine recuada",new Vector3(side*22.5f,1.7f,depth),new Vector3(.18f,3,3.8f),glassPaint);
                    Part(PrimitiveType.Cube,piece,"Pilar do comércio",new Vector3(side*21.7f,2,depth+2),new Vector3(.5f,4,.25f),pavement);
                }
                Part(PrimitiveType.Cube,piece,"Cobertura da galeria",new Vector3(side*22,4.2f,z),new Vector3(4,.22f,18),metalPaint);
                var bench=Group("Banco urbano",piece);bench.localPosition=new Vector3(side*17,.5f,z+8);
                for(int slat=0;slat<5;slat++) Part(PrimitiveType.Cube,bench,"Ripa",new Vector3((slat-2)*.13f,0,0),new Vector3(.1f,.08f,2.5f),metalPaint);
                Part(PrimitiveType.Cube,bench,"Base",new Vector3(0,-.25f,0),new Vector3(.5f,.5f,2.1f),tirePaint);
            }
        }
    }
}
