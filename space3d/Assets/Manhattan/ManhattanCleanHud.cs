using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        bool showDrivingControls=true,auxiliaryControls=true;
        int settingsPage;
        bool showVehicleCredits;
        GUIStyle compactText,centerText;
        void HudStyles()
        {
            if(compactText!=null)return;
            compactText=new GUIStyle(GUI.skin.label){fontSize=12,normal={textColor=new Color(.9f,.94f,.96f)},wordWrap=true};
            centerText=new GUIStyle(compactText){alignment=TextAnchor.MiddleCenter};
        }
        void DrawCleanDrivingHud()
        {
            HudStyles();Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float top=Screen.height-safe.yMax+12;
            if(ClickButton(new Rect(safe.xMin+12,top,58,32),"MENU")){paused=true;ClearHeldControls();}
            if(!engineRunning||Selector==DriveSelector.Park||Selector==DriveSelector.Neutral||parkingBrake)
                GUI.Label(new Rect(safe.xMin+80,top,230,24),!engineRunning?"Motor desligado":parkingBrake?"Freio de mão acionado":"Câmbio em "+GearLabel(),compactText);
            DrawLiveVehicleActions(safe,top+42);
            if(!showDrivingControls)return;
            if(!tilt){HeldControl(Left,"◀",leftButton);HeldControl(Right,"▶",rightButton);}
            HeldControl(Gas,"ACELERAR",gasButton);HeldControl(Brake,"FREIO",brakeButton);HeldControl(HandbrakeRect,"MÃO",handButton);
            if(ClickButton(new Rect(HandbrakeRect.x,Bottom-48,64,38),Selector==DriveSelector.Reverse?"R → D":"D → R"))SelectGear(Selector==DriveSelector.Reverse?DriveSelector.Drive:DriveSelector.Reverse);
            if(auxiliaryControls){HeldControl(HornRect,"BUZINA",hornButton);HeldControl(RearRect,"ATRÁS",rearButton);}
        }
        // These are live commands: no pause, modal panel or settings page.
        void DrawLiveVehicleActions(Rect safe,float y)
        {
            string[] labels={"D / R: "+GearLabel(),"N","P",engineRunning?"Motor ON":"Motor OFF",
                groundAim?"Mira ON":"Mira OFF",autoGroundFire?"Auto ON":"Auto OFF",GroundWeaponName,
                headlights?"Faróis ON":"Faróis OFF",wipersOn?"Limpador ON":"Limpador OFF",
                tilt?"Inclinação":"Setas",indicator==-1?"← ON":"Seta ←",indicator==1?"→ ON":"Seta →",
                hazards?"Alerta ON":"Alerta OFF","Repor",showCityMap?"Mapa ON":"Mapa OFF"};
            float width=Mathf.Min(90,(safe.width-48)/4);
            // Two narrow columns on either side leave the road and aiming area unobstructed.
            for(int i=0;i<labels.Length;i++)
            {
                int slot=i<8?i:i-8;
                float x=i<8?safe.xMin+12+(slot%2)*width:safe.xMax-12-2*width+(slot%2)*width;
                if(!ClickButton(new Rect(x,y+(slot/2)*32,width-4,28),labels[i]))continue;
                switch(i)
                {
                    case 0:SelectGear(Selector==DriveSelector.Reverse?DriveSelector.Drive:DriveSelector.Reverse);break;
                    case 1:SelectGear(DriveSelector.Neutral);break;
                    case 2:SelectGear(DriveSelector.Park);break;
                    case 3:engineRunning=!engineRunning;break;
                    case 4:groundAim=!groundAim;break;
                    case 5:autoGroundFire=!autoGroundFire;break;
                    case 6:SelectGroundWeapon((groundWeapon+1)%3);break;
                    case 7:headlights=!headlights;break;
                    case 8:wipersOn=!wipersOn;break;
                    case 9:tilt=!tilt;tiltZero=SteeringGravity;ClearHeldControls();break;
                    case 10:indicator=indicator==-1?0:-1;hazards=false;break;
                    case 11:indicator=indicator==1?0:1;hazards=false;break;
                    case 12:hazards=!hazards;break;
                    case 13:ResetCar();break;
                    case 14:showCityMap=!showCityMap;break;
                }
            }
        }
        bool DrawGroundPause()
        {
            HudStyles();Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float w=Mathf.Min(520,safe.width-28),h=Mathf.Min(354,safe.height-20);
            var r=new Rect(safe.center.x-w/2,Screen.height-safe.center.y-h/2,w,h);
            MissionFill(new Rect(0,0,Screen.width,Screen.height),new Color(.015f,.025f,.035f,.8f));GUI.Box(r,"");
            GUI.Label(new Rect(r.x+20,r.y+12,w-40,26),"PAUSADO",new GUIStyle(centerText){fontSize=18,fontStyle=FontStyle.Bold});
            float tab=(w-48)/3;
            for(int i=0;i<3;i++)if(ClickButton(new Rect(r.x+20+i*(tab+4),r.y+44,tab,30),new[]{"Jogo","Carro • "+GearLabel(),"Combate / imagem"}[i]))settingsPage=i;
            float x=r.x+20,y=r.y+86,c=(w-44)/2;
            if(showVehicleCredits)
            {
                GUI.Label(new Rect(x,y,w-40,166),"CAR CONCEPT\nEric Chadwick / Darmstadt Graphics Group GmbH, 2024.\nLicença Creative Commons Attribution 4.0.\nFonte: Khronos glTF Sample Assets.\nAdaptações: marcas removidas, materiais, escala, controles e níveis de detalhe.\nMateriais adicionais produzidos para Prime War.",compactText);
                if(ClickButton(new Rect(x,r.yMax-90,c,30),"Licença"))Application.OpenURL("https://creativecommons.org/licenses/by/4.0/");
                if(ClickButton(new Rect(x+c+4,r.yMax-90,c,30),"Voltar"))showVehicleCredits=false;
                if(ClickButton(new Rect(x,r.yMax-48,w-40,34),"RETOMAR")){showVehicleCredits=false;paused=false;ClearHeldControls();}
                return true;
            }
            if(settingsPage==0)
            {
                if(ClickButton(new Rect(x,y,w-40,32),GroundActivities?"Iniciar operação":"Reiniciar operação"))StartGroundMission();
                if(ClickButton(new Rect(x,y+38,w-40,32),"Explorar cidade"))EnterFreeDrive();
                if(ClickButton(new Rect(x,y+76,w-40,32),GroundActivities?(trial.Active?"Cancelar contrarrelógio":"Iniciar contrarrelógio"):"Central da campanha"))
                {
                    if(GroundActivities){if(trial.Active)CancelTrial();else StartTrial();paused=false;}else CityCampaignTravel.OpenCentral();
                }
                if(h>=330&&ClickButton(new Rect(x,y+152,w-40,30),"Créditos dos modelos"))showVehicleCredits=true;
                if(ClickButton(new Rect(x,y+114,c,32),"Central"))CityCampaignTravel.OpenCentral();
                if(ClickButton(new Rect(x+c+4,y+114,c,32),"Encerrar jogo"))
                {
#if UNITY_EDITOR
                    UnityEditor.EditorApplication.isPlaying=false;
#else
                    Application.Quit();
#endif
                }
            }
            else if(settingsPage==1)
            {
                if(ClickButton(new Rect(x,y,c,32),showDrivingControls?"Botões na tela: ON":"Botões na tela: OFF")){showDrivingControls=!showDrivingControls;ClearHeldControls();}
                if(ClickButton(new Rect(x+c+4,y,c,32),tilt?"Direção: inclinação":"Direção: virtual / teclado")){tilt=!tilt;tiltZero=SteeringGravity;}
                for(int i=0;i<4;i++)if(ClickButton(new Rect(x+i*(w-40)/4,y+38,(w-40)/4-4,32),new[]{"D","R","N","P"}[i]))SelectGear(new[]{DriveSelector.Drive,DriveSelector.Reverse,DriveSelector.Neutral,DriveSelector.Park}[i]);
                if(ClickButton(new Rect(x,y+76,c,32),engineRunning?"Motor ligado":"Motor desligado"))engineRunning=!engineRunning;
                if(ClickButton(new Rect(x+c+4,y+76,c,32),headlights?"Faróis: ON":"Faróis: OFF"))headlights=!headlights;
                if(ClickButton(new Rect(x,y+114,c,32),wipersOn?"Limpador: ON":"Limpador: OFF"))wipersOn=!wipersOn;
                if(ClickButton(new Rect(x+c+4,y+114,c,32),parkingBrake?"Freio de mão: ON":"Freio de mão: OFF"))parkingBrake=!parkingBrake;
                if(h>=330&&ClickButton(new Rect(x,y+152,w-40,30),auxiliaryControls?"Buzina / olhar atrás na tela: ON":"Buzina / olhar atrás na tela: OFF")){auxiliaryControls=!auxiliaryControls;ClearHeldControls();}
            }
            else
            {
                if(ClickButton(new Rect(x,y,c,32),groundAim?"Mira assistida: ON":"Mira assistida: OFF"))groundAim=!groundAim;
                if(ClickButton(new Rect(x+c+4,y,c,32),autoGroundFire?"Tiro automático: ON":"Tiro automático: OFF"))autoGroundFire=!autoGroundFire;
                if(ClickButton(new Rect(x,y+38,c,32),"Qualidade: "+new[]{"Econômico","Equilibrado","Alto"}[profile])){profile=(profile+1)%3;ApplyProfile();}
                if(ClickButton(new Rect(x+c+4,y+38,c,32),showCityMap?"Mapa: ON":"Mapa: OFF"))showCityMap=!showCityMap;
                if(ClickButton(new Rect(x,y+76,c,32),"Seta esquerda")){indicator=indicator==-1?0:-1;hazards=false;}
                if(ClickButton(new Rect(x+c+4,y+76,c,32),"Seta direita")){indicator=indicator==1?0:1;hazards=false;}
                if(ClickButton(new Rect(x+c+4,y+114,c,32),"Arma: "+GroundWeaponName))SelectGroundWeapon((groundWeapon+1)%3);
                if(h>=330&&ClickButton(new Rect(x,y+152,w-40,30),"Horário: "+cityHour.ToString("00.0")+"h • avançar 6h"))ApplyCityTime(cityHour+6);
                if(ClickButton(new Rect(x,y+114,c,32),hazards?"Pisca-alerta: ON":"Pisca-alerta: OFF"))hazards=!hazards;
            }
            if(ClickButton(new Rect(x,r.yMax-48,w-40,34),"RETOMAR")){paused=false;ClearHeldControls();}
            return true;
        }
        void SmallMeter(float x,float y,float value,float maximum,Color color,string label)
        {
            GUI.Label(new Rect(x,y,170,16),label,compactText);
            MissionFill(new Rect(x,y+18,170,4),new Color(.02f,.03f,.04f,.6f));MissionFill(new Rect(x,y+18,170*Mathf.Clamp01(value/maximum),4),color);
        }
        void DrawGroundHud()
        {
            if(ground==null||GroundActivities)return;
            HudStyles();Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float top=Screen.height-safe.yMax+12;
            if(ground.Fighting)
            {
                float x=safe.xMax-188;
                bool immersive=detailedCockpit&&detailedCockpit.Visible;
                if(!immersive)MissionFill(new Rect(x-6,top-4,182,110),new Color(.01f,.02f,.03f,.24f));
                GUI.Label(new Rect(x,top,176,20),ground.Phase==GroundPhase.Commander?"COMANDANTE • "+ground.Remaining+" ALVOS":"ONDA "+(ground.Phase==GroundPhase.WaveOne?1:2)+" • "+ground.Remaining+" ALVOS",compactText);
                if(!immersive)
                {
                SmallMeter(x,top+24,ground.Hull,100,new Color(.9f,.72f,.4f),"Blindagem "+Mathf.CeilToInt(ground.Hull));
                SmallMeter(x,top+52,ground.Shield,60,new Color(.3f,.8f,1),"Escudo "+Mathf.CeilToInt(ground.Shield));
                GUI.Label(new Rect(x,top+82,176,18),GroundWeaponName+" • "+(groundWeapons.Cooling?"RESFRIANDO":Mathf.RoundToInt(ground.Energy)+" EN"),compactText);
                MissionFill(new Rect(x,top+102,170*Mathf.Clamp01(groundWeapons.Heat/100),2),groundWeapons.Cooling?Color.red:Color.cyan);
                }
                if(showDrivingControls)
                {
                    HeldControl(GroundFireRect,GroundWeaponName,fireButton);
                    if(ClickButton(GroundPulseRect,ground.PulseCooldown>0?"PULSO "+Mathf.CeilToInt(ground.PulseCooldown):"PULSO"))pulseRequested=true;
                }
                GUI.Label(new Rect(safe.center.x-160,top,320,24),PursuitHint(),centerText);
                Vector3 aim=groundAim&&groundTarget!=null?DriverCamera.WorldToScreenPoint(groundTarget.Body.position):DriverCamera.WorldToScreenPoint(DriverCamera.transform.position+DriverCamera.transform.forward*80);
                if(aim.z>0)
                {
                    float ax=aim.x,ay=Screen.height-aim.y;Color color=groundTarget!=null?Color.cyan:new Color(1,1,1,.7f);
                    MissionFill(new Rect(ax-8,ay,4,1),color);MissionFill(new Rect(ax+4,ay,4,1),color);MissionFill(new Rect(ax,ay-8,1,4),color);MissionFill(new Rect(ax,ay+4,1,4),color);
                    if(groundTarget!=null&&(groundTarget.Boss||groundTarget.Health<groundTarget.Maximum))
                    {
                        MissionFill(new Rect(ax-24,ay+14,48,3),Color.black);MissionFill(new Rect(ax-24,ay+14,48f*groundTarget.Health/groundTarget.Maximum,3),color);
                        if(CommanderShielded(groundTarget))GUI.Label(new Rect(ax-40,ay+20,80,18),"ESCUDO",centerText);
                    }
                }
            }
            else if(ground.Phase==GroundPhase.Extraction)
            {
                Vector3 target=extractionRoute.Count>0?extractionRoute[extractionRouteIndex]:ExtractionPoint,delta=target-Car.position;delta.y=0;
                float angle=Vector3.SignedAngle(Car.transform.forward,delta,Vector3.up);
                GUI.Label(new Rect(safe.center.x-155,top,310,38),"EXTRAÇÃO  •  "+(Mathf.Abs(angle)>140?"Retorne":angle>30?"Direita":angle< -30?"Esquerda":"Em frente")+"  "+Mathf.RoundToInt(delta.magnitude)+" m",centerText);
            }
            if(radioUntil>Time.unscaledTime)
            {
                float width=Mathf.Min(600,safe.width-40),y=showDrivingControls?Bottom-104:Screen.height-safe.yMin-44;
                Color previous=GUI.color;GUI.color=new Color(1,1,1,Mathf.Clamp01(radioUntil-Time.unscaledTime));
                GUI.Label(new Rect(safe.center.x-width/2,y,width,36),radioMessage,centerText);GUI.color=previous;
            }
            if(GroundCinematic)
            {
                float fade=ground.Phase==GroundPhase.Boarding?(ground.PhaseTime<1.4f?ground.PhaseTime/1.4f:1-(ground.PhaseTime-1.4f)/1.6f):ground.Phase==GroundPhase.Ascent?Mathf.Clamp01(ground.PhaseTime-8):0;
                if(fade>0)MissionFill(new Rect(0,0,Screen.width,Screen.height),new Color(0,0,0,fade));
                if(ClickButton(new Rect(safe.xMax-124,top,112,30),"Pular resgate"))ground.SkipRescue();
                if(ClickButton(new Rect(safe.xMin+12,top,82,30),paused?"Retomar":"Pausar")){paused=!paused;ClearHeldControls();}
            }
            if(damageFlashUntil>Time.unscaledTime)MissionFill(new Rect(0,0,Screen.width,3),new Color(1,.12f,.04f,.7f));
        }
        void DrawRouteHud()
        {
            if(trial==null)return;HudStyles();Rect safe=PrimePro.Space3D.GameScreen.SafeArea;
            if(showCityMap&&safe.width>=680&&safe.height>=480)DrawMiniMap(new Rect(safe.center.x-81,Screen.height-safe.yMin-144,162,126));
            if(GroundActivities&&trial.Active)GUI.Label(new Rect(safe.center.x-160,Screen.height-safe.yMax+12,320,38),(trial.Next+1)+" / "+trial.Count+"  •  "+FormatTrial(trial.Total)+"\n"+NextRouteHint(),centerText);
        }
    }
}
