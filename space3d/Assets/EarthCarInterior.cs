using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        Material cabinTrim, cabinLeather;
        TextMesh integrityReadout;
        Transform protectionLamp;
        TextMesh CabinText(Transform parent,string content,Vector3 position,float size,Color color)
        {
            var node=Group("Instrumento • "+content,parent);node.localPosition=position;
            var text=node.gameObject.AddComponent<TextMesh>();text.text=content;text.fontSize=64;text.characterSize=size*.22f;
            text.anchor=TextAnchor.MiddleCenter;text.alignment=TextAlignment.Center;text.color=color;
            var font=Resources.GetBuiltinResource<Font>(Application.unityVersion.StartsWith("2021.")?"Arial.ttf":"LegacyRuntime.ttf");
            text.font=font;text.GetComponent<Renderer>().sharedMaterial=font.material;
            return text;
        }
        Transform Ring(Transform parent,Vector3 center,float radius,float tube,Material paint)
        {
            const int sides=56,cross=8;
            var vertices=new Vector3[sides*cross];var triangles=new int[sides*cross*6];
            for(int i=0;i<sides;i++) for(int j=0;j<cross;j++)
            {
                float a=i*Mathf.PI*2/sides,b=j*Mathf.PI*2/cross;
                vertices[i*cross+j]=new Vector3(Mathf.Cos(a)*(radius+Mathf.Cos(b)*tube),Mathf.Sin(a)*(radius+Mathf.Cos(b)*tube),Mathf.Sin(b)*tube);
                int k=(i*cross+j)*6,p=i*cross+j,q=((i+1)%sides)*cross+j,r=i*cross+(j+1)%cross,s=((i+1)%sides)*cross+(j+1)%cross;
                triangles[k]=p;triangles[k+1]=r;triangles[k+2]=q;triangles[k+3]=q;triangles[k+4]=r;triangles[k+5]=s;
            }
            var mesh=new Mesh{name="Aro moldado",vertices=vertices,triangles=triangles};mesh.RecalculateNormals();ownedMeshes.Add(mesh);
            var node=Group("Aro",parent);node.localPosition=center;node.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;
            node.gameObject.AddComponent<MeshRenderer>().sharedMaterial=paint;return node;
        }
        void BuildCarInterior()
        {
            if(carInterior!=null) ReleaseOwned(carInterior.gameObject);
            if(cabinTrim==null) { cabinTrim=PaintTerra(new Color(.12f,.135f,.15f));cabinLeather=PaintTerra(new Color(.045f,.05f,.055f)); }
            carInterior=Group("Interior do carro • visão do condutor",view.transform);
            Part(PrimitiveType.Cube,carInterior,"Painel superior",new Vector3(.25f,-.47f,1.13f),new Vector3(2.3f,.27f,.55f),cabinLeather);
            Part(PrimitiveType.Cube,carInterior,"Acabamento escovado",new Vector3(.25f,-.37f,.85f),new Vector3(2.3f,.035f,.025f),metalPaint);
            Part(PrimitiveType.Cube,carInterior,"Capô além do para-brisa",new Vector3(.35f,-.67f,2.2f),new Vector3(1.95f,.12f,1.65f),whitePaint);
            for(int side=-1;side<=1;side+=2)
            {
                var pillar=Part(PrimitiveType.Cube,carInterior,"Coluna do para-brisa",new Vector3(side<0?-.84f:1.26f,.05f,1.4f),new Vector3(.095f,1.55f,.12f),cabinTrim);
                pillar.localRotation=Quaternion.Euler(-15,0,side*-14);
                Part(PrimitiveType.Cube,carInterior,"Base do vidro",new Vector3(side*.75f,-.35f,1.48f),new Vector3(.8f,.055f,.08f),cabinTrim);
            }
            Part(PrimitiveType.Cube,carInterior,"Forro do teto",new Vector3(.2f,.72f,1.2f),new Vector3(2.6f,.12f,.5f),cabinLeather);
            Part(PrimitiveType.Cube,carInterior,"Retrovisor",new Vector3(.55f,.39f,1.1f),new Vector3(.45f,.15f,.045f),cabinTrim);
            var mirror=Part(PrimitiveType.Cube,carInterior,"Superfície do retrovisor",new Vector3(.55f,.39f,1.074f),new Vector3(.4f,.11f,.006f),glassPaint);
            SetupRoadMirror(mirror);
            steeringWheel=Group("Volante",carInterior);steeringWheel.localPosition=new Vector3(-.16f,-.48f,.68f);
            Ring(steeringWheel,Vector3.zero,.235f,.027f,cabinLeather);
            Part(PrimitiveType.Cube,steeringWheel,"Travessa",Vector3.zero,new Vector3(.4f,.055f,.04f),cabinTrim);
            Part(PrimitiveType.Cube,steeringWheel,"Raio inferior",new Vector3(0,-.1f,0),new Vector3(.05f,.2f,.04f),cabinTrim);
            Part(PrimitiveType.Sphere,steeringWheel,"Cubo do volante",Vector3.zero,new Vector3(.14f,.11f,.055f),cabinLeather);
            CabinText(steeringWheel,"M",new Vector3(0,0,-.034f),.025f,new Color(.75f,.8f,.83f));
            for(int dial=0;dial<2;dial++)
            {
                float x=-.32f+dial*.32f;
                var face=Part(PrimitiveType.Cylinder,carInterior,"Mostrador",new Vector3(x,-.265f,.98f),new Vector3(.25f,.008f,.25f),cabinLeather);
                face.localRotation=Quaternion.Euler(90,0,0);
                Ring(carInterior,new Vector3(x,-.265f,.967f),.125f,.006f,metalPaint);
                for(int tick=0;tick<11;tick++)
                {
                    float angle=(-220+tick*26)*Mathf.Deg2Rad;
                    var mark=Part(PrimitiveType.Cube,carInterior,"Escala",new Vector3(x+Mathf.Cos(angle)*.103f,-.265f+Mathf.Sin(angle)*.103f,.956f),new Vector3(.013f,.004f,.003f),whitePaint);
                    mark.localRotation=Quaternion.Euler(0,0,angle*Mathf.Rad2Deg);
                }
            }
            speedReadout=CabinText(carInterior,"000",new Vector3(-.32f,-.265f,.95f),.036f,new Color(.6f,.92f,1));
            CabinText(carInterior,"km/h",new Vector3(-.32f,-.315f,.95f),.013f,Color.white);
            gearReadout=CabinText(carInterior,"D1",new Vector3(0,-.265f,.95f),.031f,new Color(.7f,.9f,.85f));
            Part(PrimitiveType.Cube,carInterior,"Tela do navegador",new Vector3(.58f,-.23f,.99f),new Vector3(.53f,.29f,.035f),cabinLeather);
            CabinText(carInterior,"MERSENNE  /  M1",new Vector3(.58f,-.17f,.967f),.016f,new Color(.35f,.85f,.9f));
            integrityReadout=CabinText(carInterior,"100%",new Vector3(.58f,-.27f,.965f),.025f,new Color(.8f,.9f,.92f));
            protectionLamp=Part(PrimitiveType.Sphere,carInterior,"Proteção temporária",new Vector3(.8f,-.29f,.955f),Vector3.one*.022f,metalPaint);
            for(int vent=0;vent<5;vent++)
                Part(PrimitiveType.Cube,carInterior,"Saída de ar",new Vector3(.58f,-.45f+vent*.013f,.84f),new Vector3(.4f,.004f,.01f),metalPaint);
        }
    }
}
