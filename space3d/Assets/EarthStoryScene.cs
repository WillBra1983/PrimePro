using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        enum StoryMode {None,Intro,Aftermath}
        StoryMode storyMode;
        StoryBeat[] storyLines;
        int storyLine;
        float lineElapsed,storyElapsed;
        Transform hubInterior,destination;
        Material[] skinTones;
        Material hairPaint;
        readonly System.Collections.Generic.List<Transform> hubPeople=new System.Collections.Generic.List<Transform>();
        void BeginStory(bool aftermath)
        {
            storyMode=aftermath?StoryMode.Aftermath:StoryMode.Intro;
            storyLines=EarthStory.Scene(stage,aftermath);storyLine=0;lineElapsed=storyElapsed=0;paused=true;
            radio.Publish(storyLines[0].Speaker,storyLines[0].Text,run.Time);
            if(aftermath&&!Airborne) BuildSafeHouse();
        }
        void StartOperation() {storyMode=StoryMode.None;paused=false;calibrated=false;lineElapsed=0;}
        void AdvanceStory()
        {
            if(storyMode==StoryMode.None) return;
            var line=storyLines[storyLine];
            if(lineElapsed<line.Text.Length/36f) {lineElapsed=line.Text.Length/36f+1;return;}
            storyLine++;lineElapsed=0;
            if(storyLine<storyLines.Length) {radio.Publish(storyLines[storyLine].Speaker,storyLines[storyLine].Text,run.Time);return;}
            bool aftermath=storyMode==StoryMode.Aftermath;storyMode=StoryMode.None;
            if(!aftermath) StartOperation();
            else {paused=true;if(owner!=null) pendingAction=2;}
        }
        void SkipStory()
        {
            if(storyMode==StoryMode.Intro) StartOperation();
            else {storyMode=StoryMode.None;paused=true;if(owner!=null) pendingAction=2;}
        }
        void UpdateStoryScene(float dt)
        {
            lineElapsed+=dt;storyElapsed+=dt;
            if(storyMode==StoryMode.Aftermath&&!Airborne)
            {
                float enter=Mathf.SmoothStep(0,1,Mathf.Clamp01(storyElapsed/4));
                view.transform.position=Vector3.Lerp(new Vector3(0,1.65f,-8),new Vector3(-.3f,1.6f,-3),enter);
                view.transform.rotation=Quaternion.LookRotation(new Vector3(0,1.4f,2)-view.transform.position);
                foreach(var person in hubPeople)
                    person.localRotation=Quaternion.Euler(0,180+Mathf.Sin(storyElapsed*.9f+person.localPosition.x)*3,0);
            }
            else UpdatePresentation(dt);
        }
        void DrawStoryInterface()
        {
            PlateEarth(new Rect(0,0,960,76),new Color(.012f,.02f,.03f,.94f));
            GUI.Label(new Rect(34,16,730,30),"PRIME WAR  /  "+(storyMode==StoryMode.Intro?"CAPÍTULO ":(Airborne?"DEBRIEFING • CAPÍTULO ":"REFÚGIO • CAPÍTULO "))+(stage+1).ToString("00"),bodyText);
            GUI.Label(new Rect(34,45,730,24),operation.Title+"  •  "+operation.Location,smallText);
            if(GUI.Button(new Rect(820,24,110,34),"Pular cena")) SkipStory();
            if(storyMode==StoryMode.None) return;
            var line=storyLines[storyLine];int visible=Mathf.Min(line.Text.Length,Mathf.FloorToInt(lineElapsed*36));
            PlateEarth(new Rect(20,329,920,195),new Color(.018f,.032f,.05f,.95f));
            GUI.Label(new Rect(44,342,840,30),line.Speaker,large);
            var subtitle=new GUIStyle(bodyText){fontSize=19};
            GUI.Label(new Rect(44,379,870,87),line.Text.Substring(0,visible),subtitle);
            if(GUI.Button(new Rect(674,478,242,34),visible<line.Text.Length?"Mostrar texto":"Continuar  →",actionStyle)) pendingAction=4;
            GUI.Label(new Rect(44,487,600,25),"Enter / Espaço • continuar    "+(storyLine+1)+" / "+storyLines.Length,smallText);
            if(storyElapsed<.65f) PlateEarth(new Rect(0,0,960,540),new Color(0,0,0,1-storyElapsed/.65f));
        }
        void BuildSafeHouse()
        {
            if(hubInterior!=null) ReleaseOwned(hubInterior.gameObject);
            hubInterior=Group(stage==0?"Complexo Mersenne • interior":"Terminal seguro • interior",transform);
            world.gameObject.SetActive(false);carInterior.gameObject.SetActive(false);flightPanel.gameObject.SetActive(false);
            RenderSettings.fog=false;hubPeople.Clear();if(engine!=null) engine.Stop();
            var light=Group("Iluminação do saguão",hubInterior).gameObject.AddComponent<Light>();
            light.type=LightType.Point;light.range=18;light.intensity=3;light.transform.localPosition=new Vector3(0,3,1);
            Part(PrimitiveType.Cube,hubInterior,"Piso",new Vector3(0,-.15f,0),new Vector3(12,.3f,22),stage==0?pavement:roadPaint);
            Part(PrimitiveType.Cube,hubInterior,"Parede posterior",new Vector3(0,2,7),new Vector3(12,4,.3f),metalPaint);
            for(int side=-1;side<=1;side+=2)
            {
                Part(PrimitiveType.Cube,hubInterior,"Parede",new Vector3(side*6,2,0),new Vector3(.3f,4,16),whitePaint);
                Part(PrimitiveType.Cube,hubInterior,"Moldura de entrada",new Vector3(side*1.4f,1.5f,-5),new Vector3(.2f,3,.4f),metalPaint);
                Part(PrimitiveType.Cube,hubInterior,"Luz de acesso",new Vector3(side*1.25f,1.5f,-5.15f),new Vector3(.03f,2.8f,.03f),bluePaint);
                for(int p=0;p<4;p++) Part(PrimitiveType.Cube,hubInterior,"Iluminação embutida",new Vector3(side*4.8f,3.7f,-4+p*3),new Vector3(.08f,.03f,1.4f),bluePaint);
            }
            Part(PrimitiveType.Cube,hubInterior,"Teto",new Vector3(0,4,0),new Vector3(12,.2f,20),whitePaint);
            Part(PrimitiveType.Cube,hubInterior,"Mesa de operação",new Vector3(0,.6f,2.3f),new Vector3(3.7f,1.2f,1.2f),metalPaint);
            Part(PrimitiveType.Cube,hubInterior,"Tela da rede",new Vector3(0,2.2f,6.8f),new Vector3(6,2.5f,.04f),glassPaint);
            CabinText(hubInterior,stage==0?"MERSENNE SECURITY\nM1 • ACESSO COMPROMETIDO\nCANAL LOCAL / ISOLADO":"TERMINAL DE TRANSFERÊNCIA\nROTA AÉREA • EVACUAÇÃO\nHANGAR 03",new Vector3(0,2.4f,6.75f),.28f,new Color(.4f,.9f,1));
            if(skinTones==null)
            {
                skinTones=new[]{PaintTerra(new Color(.69f,.49f,.35f)),PaintTerra(new Color(.48f,.31f,.22f)),PaintTerra(new Color(.76f,.6f,.46f))};
                hairPaint=PaintTerra(new Color(.045f,.035f,.029f));
            }
            for(int rack=0;rack<3;rack++)
            {
                Part(PrimitiveType.Cube,hubInterior,"Servidor isolado",new Vector3(-4.8f+rack*.75f,1.2f,4.8f),new Vector3(.65f,2.4f,.8f),tirePaint);
                for(int led=0;led<8;led++) Part(PrimitiveType.Cube,hubInterior,"Estado do servidor",new Vector3(-4.8f+rack*.75f,.4f+led*.22f,4.37f),new Vector3(.3f,.035f,.02f),bluePaint);
            }
            if(stage==1)
            {
                var routeModel=Group("Modelo de evacuação aérea",hubInterior);routeModel.localPosition=new Vector3(3.7f,1.1f,4.5f);
                BuildAircraft(routeModel,EarthVehicle.Aircraft,whitePaint);routeModel.localScale=Vector3.one*.18f;
                Part(PrimitiveType.Cube,hubInterior,"Mesa do plano de voo",new Vector3(3.7f,.5f,4.5f),new Vector3(2.6f,1,2.5f),metalPaint);
            }
            for(int i=0;i<3;i++)
            {
                var person=Group(i==0?"Lia":i==1?"Noa":"Ícaro",hubInterior);person.localPosition=new Vector3((i-1)*1.9f,0,i==1?2.9f:.9f);hubPeople.Add(person);
                Material suit=i==0?whitePaint:i==1?metalPaint:greenPaint;
                Part(PrimitiveType.Capsule,person,"Corpo",new Vector3(0,.95f,0),new Vector3(.44f,.5f,.3f),suit);
                Part(PrimitiveType.Sphere,person,"Cabeça",new Vector3(0,1.6f,0),new Vector3(.27f,.32f,.27f),skinTones[i]);
                Part(PrimitiveType.Sphere,person,"Cabelo",new Vector3(0,1.72f,-.015f),new Vector3(.29f,.14f,.28f),hairPaint);
                Part(PrimitiveType.Sphere,person,"Nariz",new Vector3(0,1.58f,.145f),new Vector3(.055f,.065f,.06f),skinTones[i]);
                for(int eye=-1;eye<=1;eye+=2) Part(PrimitiveType.Sphere,person,"Olho",new Vector3(eye*.055f,1.64f,.132f),Vector3.one*.022f,tirePaint);
                for(int side=-1;side<=1;side+=2)
                {
                    Part(PrimitiveType.Cube,person,"Sapato",new Vector3(side*.11f,.06f,.055f),new Vector3(.16f,.12f,.28f),tirePaint);
                    Part(PrimitiveType.Sphere,person,"Mão",new Vector3(side*.34f,.72f,.015f),new Vector3(.09f,.13f,.085f),skinTones[i]);
                    Part(PrimitiveType.Capsule,person,"Perna",new Vector3(side*.11f,.36f,0),new Vector3(.13f,.36f,.14f),tirePaint);
                    var arm=Part(PrimitiveType.Capsule,person,"Braço",new Vector3(side*.29f,1.02f,0),new Vector3(.13f,.29f,.13f),suit);
                    arm.localRotation=Quaternion.Euler(0,0,side*12);
                }
                Part(PrimitiveType.Cube,person,"Identificação",new Vector3(-.09f,1.13f,.16f),new Vector3(.1f,.08f,.02f),bluePaint);
            }
            UpdateStoryScene(0);
        }
    }
}
