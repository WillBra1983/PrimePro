using UnityEngine;
using UnityEngine.Rendering;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        void FinishCityBoundary()
        {
            var water=Mat("River water",new Color(.075f,.24f,.32f),.75f);
            var river=Detail("Riverside • river",new Vector3(365,-.5f,0),new Vector3(150,.15f,800),water);
            river.GetComponent<Renderer>().shadowCastingMode=ShadowCastingMode.Off;
            Detail("Far riverbank",new Vector3(500,-.4f,0),new Vector3(120,.2f,800),concrete);
            for(int i=0;i<13;i++)
            {
                float h=26+(i*29)%71;
                var tower=new GameObject("Distant riverbank skyline").transform;tower.SetParent(districtRoot,false);tower.localPosition=new Vector3(462+i%2*22,0,-288+i*48);
                FacadeShell(tower,25,h,25,districtFacades[i%2],0);
                Box("Skyline roof",new Vector3(0,h,0),new Vector3(25,.25f,25),curb,tower,false);
            }
            const float bridgeZ=150;
            Detail("River bridge deck",new Vector3(365,7,bridgeZ),new Vector3(150,.8f,12),concrete);
            foreach(float x in new[]{322f,406f})foreach(float side in new[]{-1f,1f})
            {
                Detail("Bridge tower",new Vector3(x,20,bridgeZ+side*5),new Vector3(1.1f,30,1.1f),metal);
                Detail("Bridge tower crown",new Vector3(x,34,bridgeZ),new Vector3(1.1f,1.1f,12),metal);
            }
            foreach(float side in new[]{-1f,1f})for(int i=0;i<14;i++)
            {
                float x=322+i*6.46f,nextX=Mathf.Min(406,x+6.46f);
                float y=11+(x-364)*(x-364)*.013f,nextY=11+(nextX-364)*(nextX-364)*.013f;
                Vector3 a=new Vector3(x,y,bridgeZ+side*5),b=new Vector3(nextX,nextY,bridgeZ+side*5),delta=b-a;
                var cable=Detail("Bridge suspension",(a+b)*.5f,new Vector3(.12f,.12f,delta.magnitude),metal);cable.transform.rotation=Quaternion.LookRotation(delta);
                Detail("Bridge hanger",new Vector3(x,(y+7)*.5f,bridgeZ+side*5),new Vector3(.06f,y-7,.06f),metal);
            }
            var warning=Mat("Evacuation barrier",new Color(.8f,.33f,.055f));
            for(int road=-CityRoads.Radius;road<=CityRoads.Radius;road++)foreach(int side in new[]{-1,1})
            {
                Detail("Evacuation boundary",new Vector3(road*80,1,side*289.65f),new Vector3(17,1.5f,.35f),warning);
                Detail("Evacuation boundary",new Vector3(side*289.65f,1,road*80),new Vector3(.35f,1.5f,17),warning);
                for(int stripe=-3;stripe<=3;stripe++)
                {
                    Detail("Barrier stripe",new Vector3(road*80+stripe*2,.95f,side*289.45f),new Vector3(.7f,1.3f,.04f),metal);
                    Detail("Barrier stripe",new Vector3(side*289.45f,.95f,road*80+stripe*2),new Vector3(.04f,1.3f,.7f),metal);
                }
            }
        }
    }
}
