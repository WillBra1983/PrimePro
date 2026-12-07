using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Material automotiveGlass,alloy,vehicleRubber,signatureRed;
        void VehicleMaterials()
        {
            if(automotiveGlass)return;
            automotiveGlass=PremiumMat("Automotive smoked glass",new Color(.055f,.105f,.14f),.92f,4);
            alloy=PremiumMat("Machined aluminium",new Color(.54f,.57f,.6f),.8f,2);
            vehicleRubber=Mat("Tyre sidewalls",new Color(.025f,.029f,.032f),.12f);
            signatureRed=VehicleLamp("LED red signature",new Color(.65f,.015f,.006f));signatureRed.SetColor("_EmissionColor",new Color(.7f,.015f,.005f));
            alloy.SetFloat("_Metallic",.82f);
        }
        void VehicleQuad(string name,Transform root,Material material,Vector3 a,Vector3 b,Vector3 c,Vector3 d)
        {
            CockpitMesh(name,root,new List<Vector3>{a,b,c,d},new List<int>{0,2,1,0,3,2},material);
        }
        void CurvedVehicleGlazing(string name,Transform root,Material material,Vector3 a,Vector3 b,Vector3 c,Vector3 d)
        {
            var v=new List<Vector3>();var t=new List<int>();const int cols=16,rows=6;
            var normal=Vector3.Cross(d-a,b-a).normalized;
            for(int row=0;row<=rows;row++)for(int col=0;col<=cols;col++)
            {
                float f=(float)row/rows,u=(float)col/cols;
                var p=Vector3.Lerp(Vector3.Lerp(a,d,u),Vector3.Lerp(b,c,u),f);
                p+=normal*(Mathf.Sin(u*Mathf.PI)*Mathf.Sin(f*Mathf.PI)*.055f);
                if(Mathf.Abs(normal.z)>.5f)p.y+=.075f*(1-(u*2-1)*(u*2-1))*f;
                v.Add(p);if(row==0||col==0)continue;
                int n=row*(cols+1)+col,k=n-cols-2;t.AddRange(new[]{k,k+1,n-1,k+1,n,n-1});
            }
            CockpitMesh(name,root,v,t,material);
        }
        void BuildCoachwork(Transform root,Material finish,int variant)
        {
            VehicleMaterials();
            float roof=variant==1?.86f:.74f;
            Vector3 fl=new Vector3(-.64f,roof,.4f),fr=new Vector3(.64f,roof,.4f),
                rl=new Vector3(-.66f,roof,-.83f),rr=new Vector3(.66f,roof,-.83f),
                bl=new Vector3(-.84f,.3f,1.13f),br=new Vector3(.84f,.3f,1.13f),
                tl=new Vector3(-.85f,.32f,-1.52f),tr=new Vector3(.85f,.32f,-1.52f);
            CurvedVehicleGlazing("Raked front glazing",root,automotiveGlass,bl,fl,fr,br);
            CurvedVehicleGlazing("Raked rear glazing",root,automotiveGlass,tr,rr,rl,tl);
            CurvedVehicleGlazing("Left side glazing",root,automotiveGlass,tl,rl,fl,bl);
            CurvedVehicleGlazing("Right side glazing",root,automotiveGlass,br,fr,rr,tr);
            var roofVertices=new List<Vector3>();var roofTriangles=new List<int>();
            for(int row=0;row<=8;row++)for(int col=0;col<=16;col++)
            {
                float f=row/8f,u=-1+col/8f;
                roofVertices.Add(new Vector3(u*Mathf.Lerp(.66f,.64f,f),roof+.075f*(1-u*u),Mathf.Lerp(-.85f,.42f,f)));
                if(row==0||col==0)continue;int n=row*17+col,k=n-18;roofTriangles.AddRange(new[]{k,n-1,k+1,k+1,n-1,n});
            }
            CockpitMesh("Crowned painted roof",root,roofVertices,roofTriangles,finish);
            foreach(int side in new[]{-1,1})
            {
                CockpitBeam("Windscreen surround",root,new Vector3(side*.84f,.3f,1.13f),new Vector3(side*.64f,roof,.4f),.055f,finish);
                CockpitBeam("Rear pillar",root,new Vector3(side*.85f,.32f,-1.52f),new Vector3(side*.66f,roof,-.83f),.09f,finish);
                CockpitBeam("Window roof moulding",root,new Vector3(side*.64f,roof,.4f),new Vector3(side*.66f,roof,-.83f),.045f,alloy);
                CockpitBeam("B pillar",root,new Vector3(side*.85f,.32f,-.23f),new Vector3(side*.65f,roof,-.23f),.065f,metal);
                Box("Lower sill",new Vector3(side*.9f,-.26f,-.1f),new Vector3(.07f,.09f,2.6f),metal,root,false);
                foreach(float z in new[]{-1.35f,1.35f})
                    for(int segment=0;segment<12;segment++)
                    {
                        float a=segment*Mathf.PI/12,b=(segment+1)*Mathf.PI/12;
                        CockpitBeam("Wheel arch lip",root,new Vector3(side*.945f,-.26f+Mathf.Sin(a)*.39f,z+Mathf.Cos(a)*.39f),new Vector3(side*.945f,-.26f+Mathf.Sin(b)*.39f,z+Mathf.Cos(b)*.39f),.025f,metal);
                    }
                foreach(float z in new[]{-.86f,.44f})CockpitBeam("Door shut line",root,new Vector3(side*.946f,-.23f,z),new Vector3(side*.946f,.16f,z),.008f,metal);
                Box("Headlamp housing",new Vector3(side*.65f,.105f,2.16f),new Vector3(.43f,.16f,.055f),metal,root,false);
                for(int led=0;led<3;led++)Box("Projector lens",new Vector3(side*(.51f+led*.12f),.12f,2.196f),new Vector3(.075f,.065f,.01f),lamp,root,false);
                Box("Rear light signature",new Vector3(side*.64f,.2f,-2.19f),new Vector3(.43f,.035f,.025f),signatureRed,root,false);
                Box("Exhaust outlet",new Vector3(side*.62f,-.31f,-2.17f),new Vector3(.18f,.08f,.11f),metal,root,false);
            }
            for(int slat=-3;slat<=3;slat++)Box("Grille blade",new Vector3(slat*.12f,-.03f,2.207f),new Vector3(.018f,.13f,.015f),alloy,root,false);
            Box("Front splitter",new Vector3(0,-.32f,2.11f),new Vector3(1.52f,.055f,.2f),metal,root,false);
            Box("Rear diffuser",new Vector3(0,-.31f,-2.13f),new Vector3(1.35f,.085f,.18f),metal,root,false);
        }
    }
}
