using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        GameObject CylinderDetail(string name,Vector3 position,Vector3 size,Material material)
        {
            var go=GameObject.CreatePrimitive(PrimitiveType.Cylinder);go.name=name;go.transform.SetParent(districtRoot,false);go.transform.localPosition=position;go.transform.localScale=size;go.GetComponent<Renderer>().sharedMaterial=material;RemoveCollider(go.GetComponent<Collider>());return go;
        }
        void AddCityLife()
        {
            var hydrant=Mat("Fire hydrant • red enamel",new Color(.48f,.055f,.025f),.4f);
            var brick=Mat("Brownstone trim",new Color(.27f,.17f,.12f));
            for(int block=-2;block<1;block++)foreach(int side in new[]{-1,1})
            {
                float z=block*80+38,x=side*11.6f;
                CylinderDetail("Hydrant",new Vector3(x,.72f,z),new Vector3(.27f,.44f,.27f),hydrant);
                Detail("Hydrant caps",new Vector3(x,.83f,z),new Vector3(.55f,.16f,.18f),hydrant);
                CylinderDetail("Trash bin",new Vector3(side*13.2f,.68f,z-9),new Vector3(.65f,.4f,.65f),metal);
                CylinderDetail("Manhole cover",new Vector3(side*5,.065f,z+7),new Vector3(.9f,.009f,.9f),metal);
                for(int k=-2;k<=2;k++)Detail("Manhole ribs",new Vector3(side*5,.09f,z+7+k*.12f),new Vector3(.65f,.015f,.025f),curb);
                // Parked cars stay clear of the stop lines and the player's lane.
                for(int bay=0;bay<2;bay++)
                {
                    float carZ=z-9+bay*13;
                    Detail("Parking bay",new Vector3(side*8,.088f,carZ-3.2f),new Vector3(2.2f,.015f,.12f),white);
                    var parked=new GameObject("Parked vehicle");parked.transform.SetParent(transform,false);parked.transform.position=new Vector3(side*8,.65f,carZ);parked.transform.rotation=Quaternion.Euler(0,side>0?0:180,0);
                    var collider=parked.AddComponent<BoxCollider>();collider.center=new Vector3(0,.15f,0);collider.size=new Vector3(1.9f,1.5f,4.4f);
                    BuildSedan(parked.transform,Mat("Parked finish",bay==0?new Color(.22f,.28f,.31f):new Color(.43f,.12f,.07f),.6f),false,bay);
                }
                // A compact stoop and railing give storefront level a human scale.
                for(int step=0;step<4;step++)Detail("Brownstone stoop",new Vector3(side*(14.4f+step*.32f),.32f+step*.14f,z+17),new Vector3(.4f,.28f+step*.28f,2),brick);
                foreach(float dz in new[]{-1f,1f})
                {
                    Detail("Stoop railing",new Vector3(side*15,1.1f,z+17+dz),new Vector3(2,.045f,.045f),metal);
                    for(int bar=0;bar<5;bar++)Detail("Stoop baluster",new Vector3(side*(14.2f+bar*.4f),.75f,z+17+dz),new Vector3(.035f,.75f,.035f),metal);
                }
            }
            // Subway entrance is scenery, not a traversable interior.
            float subwayZ=-108;
            Detail("Subway stairwell",new Vector3(-14,.3f,subwayZ),new Vector3(3,.09f,5),dark);
            foreach(float sx in new[]{-15.5f,-12.5f})
            {
                Detail("Subway handrail",new Vector3(sx,1.15f,subwayZ),new Vector3(.07f,.07f,5),metal);
                for(int k=0;k<7;k++)Detail("Subway railing",new Vector3(sx,.78f,subwayZ-2.4f+k*.8f),new Vector3(.05f,1,.05f),metal);
                CylinderDetail("Subway globe post",new Vector3(sx,1.45f,subwayZ-2.4f),new Vector3(.12f,1.2f,.12f),metal);
                var globe=GameObject.CreatePrimitive(PrimitiveType.Sphere);globe.name="Subway globe";globe.transform.SetParent(districtRoot,false);globe.transform.localPosition=new Vector3(sx,2.7f,subwayZ-2.4f);globe.transform.localScale=Vector3.one*.4f;globe.GetComponent<Renderer>().sharedMaterial=leaf;RemoveCollider(globe.GetComponent<Collider>());
            }
            Detail("Subway sign",new Vector3(-14,1.75f,subwayZ-2.4f),new Vector3(3,.48f,.1f),metal);
            Label("42 ST • SUBWAY",new Vector3(-14,1.75f,subwayZ-2.46f),Quaternion.Euler(0,180,0),.075f,districtRoot);
            // Setback volumes break up the horizon without claiming to reproduce a landmark.
            for(int tier=0;tier<4;tier++)
                Building(new Vector3(-120,tier*24,120),30-tier*4,24,30-tier*4,tier%2,false,400+tier);
        }
    }
}
