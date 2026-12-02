using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        int buildingDistrict;
        Material[] facades;
        Material pavement;
        void SetupCityMaterials()
        {
            if(facades!=null) return;
            var shader=Resources.Load<Shader>("CityFacade");
            facades=new Material[4];
            var atlas=Resources.Load<Texture2D>("Urban/Facades-v1");
            Vector4[] tiles={new Vector4(0,.5f,.5f,.5f),new Vector4(.5f,.5f,.5f,.5f),new Vector4(0,0,.5f,.5f),new Vector4(.5f,0,.5f,.5f)};
            for(int i=0;i<4;i++)
            {
                facades[i]=new Material(shader!=null?shader:Resources.Load<Shader>("TerraSurface"));
                facades[i].color=Color.white;facades[i].mainTexture=atlas;facades[i].SetVector("_AtlasRect",tiles[i]);
                facades[i].SetFloat("_Smoothness",i==0?.82f:.45f);ownedMaterials.Add(facades[i]);
            }
            pavement=PaintTerra(new Color(.43f,.44f,.42f));
        }
        void BuildCityBlock(Transform chunk,int side,int index,System.Random random)
        {
            float z=-53+index*35;
            float height=(12+(float)random.NextDouble()*27)*(buildingDistrict==1?2.2f:buildingDistrict==2?.8f:1);
            float width=12+(float)random.NextDouble()*8;
            float depth=16+(float)random.NextDouble()*10;
            float x=side*(29+index%2*4);
            var finish=facades[new[]{0,1,3}[(index+buildingDistrict+stage+(side>0?1:0))%3]];
            var building=Group("Edifício • fachada e embasamento",chunk);
            Part(PrimitiveType.Cube,building,"Fachada com caixilhos",new Vector3(x,height*.5f,z),new Vector3(width,height,depth),finish);
            Part(PrimitiveType.Cube,building,"Embasamento comercial",new Vector3(x,1.8f,z),new Vector3(width+1.2f,3.6f,depth+1),facades[2]);
            Part(PrimitiveType.Cube,building,"Cornija",new Vector3(x,height+.2f,z),new Vector3(width+.55f,.4f,depth+.55f),pavement);
            Part(PrimitiveType.Cube,building,"Cobertura recuada",new Vector3(x,height+1,z),new Vector3(width*.64f,1.6f,depth*.6f),metalPaint);
            Part(PrimitiveType.Cube,building,"Marquise",new Vector3(x-side*(width*.5f+.65f),3.4f,z),new Vector3(2.5f,.18f,depth*.7f),metalPaint);
            Part(PrimitiveType.Cube,building,"Entrada de vidro",new Vector3(x-side*(width*.5f+.625f),1.3f,z),new Vector3(.05f,2.6f,3),glassPaint);
            for(int floor=1;floor<height/3.2f;floor++)
                Part(PrimitiveType.Cube,building,"Friso entre pavimentos",new Vector3(x,floor*3.2f,z),new Vector3(width+.08f,.09f,depth+.08f),pavement);
            if(index%2==0)
            {
                Part(PrimitiveType.Cube,building,"Ala lateral",new Vector3(x+side*width*.7f,height*.33f,z+5),new Vector3(width*.65f,height*.66f,depth*.7f),facades[(index+1)%3]);
            }
            var sidewalk=Part(PrimitiveType.Cube,chunk,"Calçada",new Vector3(side*16,-.05f,z),new Vector3(10,.45f,35),pavement);
            Part(PrimitiveType.Cube,chunk,"Meio-fio",new Vector3(side*10.9f,.06f,z),new Vector3(.3f,.5f,35),pavement);
            var pole=Part(PrimitiveType.Cylinder,chunk,"Poste de iluminação",new Vector3(side*14,4.3f,z+10),new Vector3(.12f,4.3f,.12f),metalPaint);
            Part(PrimitiveType.Cube,chunk,"Braço do poste",new Vector3(side*12.7f,8.5f,z+10),new Vector3(2.8f,.12f,.12f),metalPaint);
            Part(PrimitiveType.Cube,chunk,"Luminária",new Vector3(side*11.4f,8.4f,z+10),new Vector3(.75f,.07f,.35f),whitePaint);
            for(int bollard=0;bollard<3;bollard++)
                Part(PrimitiveType.Cylinder,chunk,"Balizador",new Vector3(side*11.5f,.6f,z-9+bollard*6),new Vector3(.18f,.6f,.18f),metalPaint);
        }
        void BuildUrbanJunction(Transform chunk,int index)
        {
            if(index%4==2)
            {
                Part(PrimitiveType.Cube,chunk,"Avenida transversal",new Vector3(0,-.4f,17),new Vector3(210,.3f,29),roadPaint);
                for(int stripe=0;stripe<9;stripe++)
                    Part(PrimitiveType.Cube,chunk,"Travessia de pedestres",new Vector3(-8+stripe*2,-.19f,1),new Vector3(1,.02f,4),whitePaint);
                for(int side=-1;side<=1;side+=2)
                {
                    Part(PrimitiveType.Cylinder,chunk,"Coluna semafórica",new Vector3(side*12,3,-2),new Vector3(.18f,3,.18f),metalPaint);
                    Part(PrimitiveType.Cube,chunk,"Semáforo",new Vector3(side*12,5.5f,-2),new Vector3(.5f,1.3f,.4f),tirePaint);
                    Part(PrimitiveType.Sphere,chunk,"Sinal de corredor aberto",new Vector3(side*12,5.2f,-2.23f),Vector3.one*.22f,bluePaint);
                }
            }
            if(index%7==5)
            {
                Part(PrimitiveType.Cube,chunk,"Viaduto urbano",new Vector3(0,7,25),new Vector3(150,1.1f,12),pavement);
                for(int side=-1;side<=1;side+=2)
                    Part(PrimitiveType.Cube,chunk,"Pilar do viaduto",new Vector3(side*18,3,25),new Vector3(2,6,4),pavement);
            }
            if(buildingDistrict==1)
            for(int side=-1;side<=1;side+=2)
            {
                var tower=Group("Torre do distrito financeiro",chunk);
                for(int tier=0;tier<3;tier++)
                    Part(PrimitiveType.Cube,tower,"Volume recuado",new Vector3(side*72,20+tier*30,-20),new Vector3(34-tier*6,40,30-tier*4),facades[(index+tier)%3]);
                Part(PrimitiveType.Cylinder,tower,"Antena",new Vector3(side*72,99,-20),new Vector3(.3f,10,.3f),metalPaint);
            }
        }
        void BuildDestination()
        {
            destination=null;if(Airborne) return;
            BuildForecourt();
        }
    }
}
