using UnityEngine;

namespace PrimePro.Space3D
{
    public sealed partial class EarthOperations
    {
        GUIStyle large, bodyText, smallText, actionStyle;
        Vector2 briefingScroll;
        bool journalOpen,driveSubtitles;
        static readonly Color Accent=new Color(.2f,.87f,.94f);
        void SetupEarthHud()
        {
            large=new GUIStyle(GUI.skin.label) { fontSize=25,fontStyle=FontStyle.Bold,wordWrap=true };
            bodyText=new GUIStyle(GUI.skin.label) { fontSize=16,wordWrap=true };
            smallText=new GUIStyle(bodyText) { fontSize=13 };
            actionStyle=new GUIStyle(GUI.skin.button) { fontSize=16,fontStyle=FontStyle.Bold,wordWrap=true };
        }
        static void PlateEarth(Rect rect,Color color)
        {
            Color old=GUI.color;GUI.color=color;GUI.DrawTexture(rect,Texture2D.whiteTexture);GUI.color=old;
        }
        void OnGUI()
        {
            if(run==null||view==null) return;
            PrimePro.Space3D.GameFont.ApplyGUI();
            if(large==null) SetupEarthHud();
            MobileAppEntry.MarkReady("Prólogo terrestre");
            Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float unit=Mathf.Min(safe.width/960f,safe.height/540f);
            float offsetX=safe.xMin+(safe.width-960*unit)*.5f,offsetY=Screen.height-safe.yMax+(safe.height-540*unit)*.5f;
            var old=GUI.matrix;
            try
            {
                GUI.matrix=Matrix4x4.TRS(new Vector3(offsetX,offsetY,0),Quaternion.identity,Vector3.one*unit);
                if(storyMode!=StoryMode.None) {DrawStoryInterface();return;}
                if(!Airborne&&Flying) {DrawRoadControls();return;}
                PlateEarth(new Rect(20,16,650,76),new Color(.025f,.055f,.085f,.87f));
                GUI.Label(new Rect(34,24,620,29),"TERRA "+(stage+1).ToString("00")+" / "+operation.Title,bodyText);
                string metric=!Airborne?"VELOCIDADE "+(run.Speed*3.6f).ToString("0")+" km/h":"VELOCIDADE "+run.Speed.ToString("0")+" m/s";
                GUI.Label(new Rect(34,54,620,28),metric+"    INTEGRIDADE "+run.Hull.ToString("0")+"%    "+run.Score+" pts",smallText);
                PlateEarth(new Rect(20,96,650,4),new Color(.2f,.3f,.37f));
                PlateEarth(new Rect(20,96,650*Mathf.Clamp01(run.Distance/operation.Distance),4),Accent);
                if(GUI.Button(new Rect(816,20,124,48),"Pausa",actionStyle)&&!run.Ended) { paused=!paused;ClearInput(); }
                GUI.Label(new Rect(24,109,690,29),"ROTA "+(run.Distance/1000).ToString("0.0")+" / "+(operation.Distance/1000).ToString("0.0")+" km"+
                    (operation.DataNeeded>0?"    DADOS "+run.Data+"/"+operation.DataNeeded:"")+
                    (operation.KillsNeeded>0?"    INTERCEPTAÇÕES "+run.Kills+"/"+operation.KillsNeeded:""),smallText);
                if(Flying)
                {
                    DrawFlightMarkers(unit,offsetX,offsetY);
                    if(Application.isMobilePlatform)
                    {
                        PlateEarth(new Rect(20,425,200,90),new Color(.025f,.055f,.085f,.48f));
                        GUI.Label(new Rect(32,437,176,64),"INCLINAÇÃO / ARRASTE\nDireção alternativa nesta área",smallText);
                        if(GUI.Button(new Rect(240,465,125,43),"Calibrar",actionStyle)) calibrated=false;
                    }
                    else GUI.Label(new Rect(22,511,610,24),Airborne?"WASD • pilotar   Espaço • tiro   F • automático   Esc • pausa":"A D • direção   W / Shift • acelerar   S / Espaço • frear   E • cobertura",smallText);
                    if(Airborne)
                    {
                        if(GUI.Button(new Rect(650,394,140,48),autoAim?"MIRA • LIGADA":"MIRA • LIVRE",actionStyle)) autoAim=!autoAim;
                        if(GUI.Button(new Rect(800,394,140,48),autoFire?"TIRO • LIGADO":"TIRO • DESLIG.",actionStyle)) autoFire=!autoFire;
                    }
                    if(Airborne)
                    {
                        GUI.Label(new Rect(652,455,270,25),"POTÊNCIA "+(throttle*100).ToString("0")+"%",smallText);
                        throttle=GUI.HorizontalSlider(new Rect(652,490,282,22),throttle,0,1);
                    }
                    else
                    {
                        Color buttonColor=GUI.backgroundColor;
                        GUI.backgroundColor=brakeInput>0?new Color(.85f,.35f,.2f):buttonColor;
                        GUI.Box(BrakePedal,"FREAR\nSEGURE",actionStyle);
                        GUI.backgroundColor=throttle>0?new Color(.15f,.7f,.55f):buttonColor;
                        GUI.Box(GasPedal,"ACELERAR\nSEGURE",actionStyle);GUI.backgroundColor=buttonColor;
                        bool ready=run.Time>=coverReady;
                        if(GUI.Button(new Rect(650,350,290,48),ready?"PEDIR COBERTURA  [E]":"COBERTURA • "+Mathf.CeilToInt(coverReady-run.Time)+" s",actionStyle)&&ready) supportRequested=true;
                        PlateEarth(new Rect(710,104,230,130),new Color(.025f,.055f,.085f,.84f));
                        GUI.Label(new Rect(721,112,210,108),pursuit.Clear?"PERSEGUIÇÃO DESPISTADA\n"+(operation.Distance-run.Distance<300?"Encoste à direita no acesso.\nPare com o freio pressionado.":"Siga para o prédio seguro."):
                            "PERSEGUIÇÃO ATIVA\nAmeaças: "+ActiveRoadThreats()+"\nÍcaro e Noa • escolta\nAcelere e peça cobertura.",smallText);
                        GUI.Label(new Rect(23,241,230,54),"DESTINO\n"+Mathf.Max(0,operation.Distance-run.Distance).ToString("0")+" m • acesso à direita",smallText);
                    }
                    if(driveSubtitles)
                    {
                        string transmission=radio.Speaker+"  /  "+radio.Message;
                        PlateEarth(new Rect(255,146,460,84),new Color(.025f,.055f,.085f,.77f));
                        GUI.Label(new Rect(267,152,435,72),transmission,smallText);
                    }
                    if(invulnerable>0) PlateEarth(new Rect(0,0,960,5),new Color(1,.3f,.1f,.8f));
                }
                else DrawOperationOverlay();
            }
            finally { GUI.matrix=old; }
        }
        void DrawRoadControls()
        {
            if(GUI.Button(new Rect(902,18,38,34),"II",actionStyle)) {paused=true;ClearInput();}
            if(Application.isMobilePlatform)
            {
                PlateEarth(new Rect(20,425,200,90),new Color(.04f,.07f,.09f,.17f));
                GUI.Box(BrakePedal,"FREAR",actionStyle);GUI.Box(GasPedal,"ACELERAR",actionStyle);
                if(GUI.Button(new Rect(550,466,85,40),"APOIO",actionStyle)&&run.Time>=coverReady) supportRequested=true;
            }
            if(driveSubtitles)
            {
                PlateEarth(new Rect(210,160,540,80),new Color(.02f,.035f,.05f,.72f));
                GUI.Label(new Rect(226,171,508,60),radio.Speaker+": "+radio.Message,smallText);
            }
            if(invulnerable>0) PlateEarth(new Rect(0,0,960,3),new Color(1,.3f,.1f,.7f));
        }
        void DrawFlightMarkers(float unit,float offsetX,float offsetY)
        {
            Contact module = null;
            foreach(var item in contacts)
                if(item.Active && item.Kind==1 && item.Position.z>0 && (module==null || item.Position.z<module.Position.z)) module=item;
            if(module!=null)
            {
                var marker=view.WorldToScreenPoint(module.Position);
                float mx=(marker.x-offsetX)/unit,my=(Screen.height-marker.y-offsetY)/unit;
                if(marker.z>0 && mx>32 && mx<925 && my>140 && my<385)
                    GUI.Label(new Rect(mx-43,my-33,110,28),"DADOS • "+module.Position.z.ToString("0")+" m",smallText);
            }
            if(!Airborne) return;
            var contact=AcquireTarget();
            if(contact!=null)
            {
                var p=view.WorldToScreenPoint(contact.Position);
                float x=(p.x-offsetX)/unit,y=(Screen.height-p.y-offsetY)/unit;
                if(p.z>0&&x>30&&x<930&&y>140&&y<385)
                {
                    GUI.Label(new Rect(x-45,y-35,90,28),autoAim?"[ ALVO ]":"[ DRONE ]",smallText);
                    GUI.Label(new Rect(x-35,y+20,90,25),contact.Position.z.ToString("0")+" m",smallText);
                }
            }
            PlateEarth(new Rect(471,267,18,2),Accent);PlateEarth(new Rect(479,260,2,16),Accent);
        }
        void DrawOperationOverlay()
        {
            PlateEarth(new Rect(196,145,568,365),new Color(.025f,.055f,.085f,.97f));
            PlateEarth(new Rect(196,145,568,3),Accent);
            GUI.Label(new Rect(220,161,520,42),run.Ended?(run.Won?"Operação concluída":"Operação interrompida"):operation.Title,large);
            GUI.Label(new Rect(220,205,520,28),operation.Location+"  •  NÚCLEO M1",smallText);
            string description=run.Ended?(run.Won?operation.Debrief:run.Hull<=0?"O veículo foi perdido. Recomece para proteger a equipe e completar a rota.":Airborne?"A rota terminou, mas faltaram módulos ou interceptações. Use o relatório acima e tente novamente.":"Proteja a equipe, siga as placas e pare na recepção. Se passar da entrada, use o retorno sinalizado."):operation.Briefing;
            driveSubtitles=GUI.Toggle(new Rect(220,224,520,20),driveSubtitles,"Legendas do rádio durante a condução");
            if(journalOpen) description=string.Join("\n\n",radio.History.ToArray());
            briefingScroll=GUI.BeginScrollView(new Rect(220,240,520,132),briefingScroll,new Rect(0,0,495,Mathf.Max(120,bodyText.CalcHeight(new GUIContent(description),485))));
            GUI.Label(new Rect(0,0,485,bodyText.CalcHeight(new GUIContent(description),485)),description,bodyText);
            GUI.EndScrollView();
            if(run.Ended)
            {
                if(run.Won&&GUI.Button(new Rect(220,390,250,48),stage==5?"Entrar no núcleo M1":"Próxima operação",actionStyle)) pendingAction=2;
                if(GUI.Button(new Rect(run.Won?490:220,390,run.Won?250:520,48),"Repetir operação",actionStyle)) pendingAction=1;
            }
            else
            {
                if(GUI.Button(new Rect(220,390,250,48),run.Time>0?"Continuar":"Iniciar operação",actionStyle)) pendingAction=0;
                if(GUI.Button(new Rect(490,390,250,48),reducedMotion?"Movimento reduzido":"Reduzir movimento",actionStyle)) reducedMotion=!reducedMotion;
            }
            if(GUI.Button(new Rect(220,449,250,40),journalOpen?"Objetivos":"Comunicações",actionStyle)) journalOpen=!journalOpen;
            if(GUI.Button(new Rect(490,449,250,40),"Central da campanha",actionStyle)) pendingAction=3;
        }
    }
}
