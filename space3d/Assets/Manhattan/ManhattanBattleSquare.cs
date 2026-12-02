using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        // Flush paving keeps every side accessible; props leave two wide crossing corridors.
        void BuildBattleSquare(float x,float z,bool freight)
        {
            Detail(freight?"Hudson freight court":"Evacuation square",new Vector3(x,.025f,z),new Vector3(60,.05f,60),freight?asphalt:concrete,true);
            for(int i=-2;i<=2;i++)
                Detail("Paving expansion joint",new Vector3(x+i*10,.058f,z),new Vector3(.05f,.008f,58),curb);
            foreach(int side in new[]{-1,1})foreach(int end in new[]{-1,1})
            {
                var p=new Vector3(x+side*22,0,z+end*22);
                if(freight)
                {
                    Detail("Freight shelter",p+Vector3.up*2,new Vector3(9,4,7),districtFacades[2],true);
                    Detail("Shelter coping",p+Vector3.up*4.1f,new Vector3(9.4f,.2f,7.4f),metal);
                    for(int rib=-3;rib<=3;rib++)Detail("Freight ribs",p+new Vector3(rib,2,-3.53f),new Vector3(.06f,3.8f,.08f),curb);
                }
                else
                {
                    Detail("Stone planter",p+Vector3.up*.55f,new Vector3(7,1.1f,7),curb,true);
                    Detail("Planted bed",p+Vector3.up*1.12f,new Vector3(6.6f,.1f,6.6f),leaf);
                    CylinderDetail("Square tree trunk",p+Vector3.up*2.9f,new Vector3(.4f,1.8f,.4f),wood);
                    var tree=GameObject.CreatePrimitive(PrimitiveType.Sphere);tree.name="Square tree canopy";tree.transform.SetParent(districtRoot,false);tree.transform.localPosition=p+Vector3.up*5;tree.transform.localScale=new Vector3(6,5,6);tree.GetComponent<Renderer>().sharedMaterial=leaf;RemoveCollider(tree.GetComponent<Collider>());
                }
                Detail("Square lamp",p+new Vector3(-side*5,3.5f,0),new Vector3(.14f,7,.14f),metal);
                Detail("Square light head",p+new Vector3(-side*5,7,0),new Vector3(1.1f,.12f,.6f),lamp);
            }
            // These are navigation landmarks, not extra objects placed in the driving line.
            Label(freight?"HUDSON FREIGHT":"EVACUATION SQUARE",new Vector3(x,3,z+29),Quaternion.identity,.09f,districtRoot);
        }
    }
}
