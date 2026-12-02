using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        Material signGreen,signWhite;
        Transform streetFrame;
        Font roadFont;Material roadTextPaint;
        TextMesh RoadText(Transform parent,string content,Vector3 position,float size)
        {
            var text=CabinText(parent,content,position,size,Color.white);text.fontStyle=FontStyle.Bold;
            if(roadFont==null)
            {
                roadFont=text.font;var shader=Resources.Load<Shader>("RoadLabel");
                roadTextPaint=new Material(shader);ownedMaterials.Add(roadTextPaint);Font.textureRebuilt+=RoadFontRebuilt;
            }
            roadFont.RequestCharactersInTexture(content,64,FontStyle.Bold);RoadFontRebuilt(roadFont);
            text.GetComponent<Renderer>().sharedMaterial=roadTextPaint;return text;
        }
        void RoadFontRebuilt(Font font)
        {
            if(font==roadFont&&roadTextPaint!=null) roadTextPaint.mainTexture=font.material.mainTexture;
        }
        void ReleaseRoadText() {if(roadFont!=null) Font.textureRebuilt-=RoadFontRebuilt;}
        void RoadSign(Transform parent,string label,string distance,float z,bool left=false,float x=0,float yaw=0)
        {
            var gantry=Group("Placa direcional • "+label+" • "+distance,parent);
            gantry.localPosition=new Vector3(x,0,z);gantry.localRotation=Quaternion.Euler(0,yaw,0);
            for(int side=-1;side<=1;side+=2)
                Part(PrimitiveType.Cylinder,gantry,"Suporte lateral",new Vector3(side*16,6,0),new Vector3(.28f,6,.28f),metalPaint);
            Part(PrimitiveType.Cube,gantry,"Travessa",new Vector3(0,11.8f,0),new Vector3(32.5f,.25f,.25f),metalPaint);
            var board=Group("Painel de orientação",gantry);board.localPosition=new Vector3(0,8.3f,-.25f);
            Part(PrimitiveType.Cube,board,"Fundo refletivo",Vector3.zero,new Vector3(28,6.6f,.14f),signGreen);
            for(int side=-1;side<=1;side+=2)
            {
                Part(PrimitiveType.Cube,board,"Borda horizontal",new Vector3(0,side*3.2f,-.085f),new Vector3(27.8f,.1f,.025f),signWhite);
                Part(PrimitiveType.Cube,board,"Borda vertical",new Vector3(side*13.9f,0,-.085f),new Vector3(.1f,6.4f,.025f),signWhite);
            }
            RoadText(board,label,new Vector3(-2.3f,1.3f,-.095f),2.4f);
            RoadText(board,distance,new Vector3(-2.3f,-1.6f,-.095f),1.6f);
            var arrow=Group("Seta direcional",board);arrow.localPosition=new Vector3(11.2f,0,-.11f);
            arrow.localRotation=Quaternion.Euler(0,0,left?90:-45);arrow.localScale=Vector3.one*3.2f;
            Part(PrimitiveType.Cube,arrow,"Haste",new Vector3(0,-.26f,0),new Vector3(.14f,1,.025f),signWhite);
            for(int side=-1;side<=1;side+=2)
            {
                var tip=Part(PrimitiveType.Cube,arrow,"Ponta",new Vector3(side*.19f,.14f,0),new Vector3(.14f,.65f,.025f),signWhite);
                tip.localRotation=Quaternion.Euler(0,0,side*45);
            }
        }
        void BuildReturnRoad(Transform parent)
        {
            var centre=new System.Collections.Generic.List<Vector3>();
            // The two half-circles and parallel street form a real, repeatable return.
            for(int i=0;i<=48;i++)
            {
                float a=i*Mathf.PI/48;
                centre.Add(new Vector3(-20+20*Mathf.Cos(a),-.22f,180+20*Mathf.Sin(a)));
            }
            centre.Add(new Vector3(-40,-.22f,-420));
            for(int i=1;i<=48;i++)
            {
                float a=Mathf.PI+i*Mathf.PI/48;
                centre.Add(new Vector3(-20+20*Mathf.Cos(a),-.22f,-420+20*Mathf.Sin(a)));
            }
            centre.Add(new Vector3(0,-.22f,180));
            var points=centre.ToArray();Ribbon(parent,points,21,roadPaint);
            for(int i=0;i<points.Length;i++) points[i].y=-.195f;
            Ribbon(parent,points,.15f,whitePaint,-9.5f);Ribbon(parent,points,.15f,whitePaint,9.5f);
            RoadSign(parent,"RETORNO","120 m",60,true);
            RoadSign(parent,"RETORNO","30 m",150,true);
            RoadSign(parent,stage==0?"MERSENNE":"TERMINAL","RETORNO",-360,true,-40,180);
            for(int curve=0;curve<2;curve++) for(int i=1;i<6;i++)
            {
                float angle=(curve==0?0:Mathf.PI)+i*Mathf.PI/6;
                var marker=Group("Balizador da curva",parent);
                marker.localPosition=new Vector3(-20+30*Mathf.Cos(angle),1.2f,(curve==0?180:-420)+30*Mathf.Sin(angle));
                marker.localRotation=Quaternion.Euler(0,-angle*Mathf.Rad2Deg,0);
                Part(PrimitiveType.Cube,marker,"Painel da curva",Vector3.zero,new Vector3(1.5f,1.2f,.1f),signGreen);
                for(int arm=-1;arm<=1;arm+=2)
                {
                    var stroke=Part(PrimitiveType.Cube,marker,"Chevron",new Vector3(0,arm*.2f,-.065f),new Vector3(.12f,.65f,.025f),signWhite);
                    stroke.localRotation=Quaternion.Euler(0,0,arm*-45);
                }
            }
        }
        void Ribbon(Transform parent,Vector3[] centre,float width,Material material,float offset=0)
        {
            var vertices=new Vector3[centre.Length*2];var uv=new Vector2[vertices.Length];var normals=new Vector3[vertices.Length];
            var triangles=new int[(centre.Length-1)*6];
            for(int i=0;i<centre.Length;i++)
            {
                Vector3 direction=(centre[Mathf.Min(i+1,centre.Length-1)]-centre[Mathf.Max(0,i-1)]).normalized;
                Vector3 right=Vector3.Cross(Vector3.up,direction).normalized;
                vertices[i*2]=centre[i]+right*(offset-width*.5f);vertices[i*2+1]=centre[i]+right*(offset+width*.5f);
                uv[i*2]=new Vector2(vertices[i*2].x,vertices[i*2].z)*.25f;
                uv[i*2+1]=new Vector2(vertices[i*2+1].x,vertices[i*2+1].z)*.25f;
                normals[i*2]=normals[i*2+1]=Vector3.up;
                if(i==centre.Length-1) continue;int t=i*6,v=i*2;
                triangles[t]=v;triangles[t+1]=v+2;triangles[t+2]=v+1;triangles[t+3]=v+1;triangles[t+4]=v+2;triangles[t+5]=v+3;
            }
            var mesh=new Mesh{name="Pavimento do acesso",vertices=vertices,uv=uv,normals=normals,triangles=triangles};ownedMeshes.Add(mesh);
            var node=Group("Acesso pavimentado",parent);node.gameObject.AddComponent<MeshFilter>().sharedMesh=mesh;
            node.gameObject.AddComponent<MeshRenderer>().sharedMaterial=material;
        }
        void BuildForecourt()
        {
            if(signGreen==null)
            {
                signGreen=PaintTerra(new Color(.035f,.2f,.12f));signWhite=PaintTerra(new Color(.86f,.88f,.82f),true);
            }
            destination=Group(stage==0?"Complexo Mersenne • acesso privado":"Terminal • acesso privado",streetFrame);
            string shortName=stage==0?"MERSENNE":"TERMINAL";
            RoadSign(destination,shortName,"900 m",-900);
            RoadSign(destination,shortName,"600 m",-600);
            RoadSign(destination,shortName,"300 m",-300);
            RoadSign(destination,shortName,"SAÍDA 150 m",-150);
            Vector3[] path={new Vector3(8,-.22f,-180),new Vector3(11,-.22f,-140),new Vector3(18,-.22f,-100),new Vector3(24,-.22f,-55),new Vector3(24,-.22f,20)};
            Ribbon(destination,path,7,roadPaint);
            Vector3[] missed={new Vector3(24,-.22f,20),new Vector3(24,-.22f,55),new Vector3(16,-.22f,95),new Vector3(8,-.22f,140),new Vector3(0,-.22f,180)};
            Ribbon(destination,missed,7,roadPaint);
            var markings=(Vector3[])path.Clone();for(int i=0;i<markings.Length;i++) markings[i].y=-.205f;
            Ribbon(destination,markings,.11f,whitePaint,-3.3f);Ribbon(destination,markings,.11f,whitePaint,3.3f);
            Part(PrimitiveType.Cube,destination,"Pátio fora da avenida",new Vector3(24,-.4f,0),new Vector3(23,.3f,78),roadPaint);
            Part(PrimitiveType.Cube,destination,"Passeio do edifício",new Vector3(37,.0f,5),new Vector3(4,.5f,82),pavement);
            Part(PrimitiveType.Cube,destination,"Base do prédio",new Vector3(52,4,10),new Vector3(28,8,50),facades[2]);
            Part(PrimitiveType.Cube,destination,"Torre do prédio",new Vector3(56,38,18),new Vector3(24,68,35),facades[0]);
            Part(PrimitiveType.Cube,destination,"Marquise da recepção",new Vector3(37,5,-4),new Vector3(13,.4f,26),metalPaint);
            for(int pillar=0;pillar<3;pillar++) Part(PrimitiveType.Cube,destination,"Pórtico",new Vector3(32,2.5f,-14+pillar*10),new Vector3(.5f,5,.5f),whitePaint);
            Part(PrimitiveType.Cube,destination,"Porta do saguão",new Vector3(37.9f,2,-4),new Vector3(.08f,4,7),glassPaint);
            CabinText(destination,stage==0?"MERSENNE SECURITY":"TERMINAL  /  RECEPCAO",new Vector3(36,5.7f,-18),.22f,Color.white);
            for(int side=-1;side<=1;side+=2)
                Part(PrimitiveType.Cube,destination,"Vaga de recepção",new Vector3(24+side*2.2f,-.19f,0),new Vector3(.11f,.025f,30),whitePaint);
            Part(PrimitiveType.Cube,destination,"Linha de retenção",new Vector3(24,-.19f,15),new Vector3(4.5f,.025f,.15f),whitePaint);
            var parking=Group("Estacionamento da recepção",destination);parking.localPosition=new Vector3(30,2.2f,15);
            Part(PrimitiveType.Cube,parking,"Placa de estacionamento",Vector3.zero,new Vector3(1.25f,1.4f,.08f),glassPaint);
            CabinText(parking,"P",new Vector3(0,0,-.05f),.55f,Color.white);
            CabinText(parking,"RECEPCAO",new Vector3(0,-1.0f,-.05f),.16f,Color.white);
            BuildReturnRoad(destination);
            destination.localPosition=new Vector3(0,0,operation.Distance);
        }
    }
}
