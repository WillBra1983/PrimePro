using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        Rect GroundFireRect => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMax-160,Bottom-60,68,50);
        Rect GroundPulseRect => new Rect(PrimePro.Space3D.GameScreen.SafeArea.xMax-84,Bottom-60,68,50);
        void MissionFill(Rect rect,Color color)
        {Color before=GUI.color;GUI.color=color;GUI.DrawTexture(rect,Texture2D.whiteTexture);GUI.color=before;}
        bool DrawGroundModal()
        {
            if(ground==null)return false;
            if(paused&&!GroundCinematic&&ground.Phase!=GroundPhase.Briefing&&ground.Phase!=GroundPhase.Defeat)return DrawGroundPause();
            bool modal=ground.Phase==GroundPhase.Briefing||ground.Phase==GroundPhase.Defeat||ground.Phase==GroundPhase.SpaceReady;
            if(!modal)return false;
            Rect safe=PrimePro.Space3D.GameScreen.SafeArea;float w=Mathf.Min(640,safe.width-32),h=Mathf.Min(348,safe.height-24);
            var rect=new Rect(safe.center.x-w/2,Screen.height-safe.center.y-h/2,w,h);
            MissionFill(new Rect(0,0,Screen.width,Screen.height),new Color(.015f,.025f,.04f,.72f));GUI.Box(rect,"");
            var title=new GUIStyle(GUI.skin.label) {fontSize=22,fontStyle=FontStyle.Bold,wordWrap=true};
            var text=new GUIStyle(GUI.skin.label) {fontSize=14,wordWrap=true};
            string name=ground.Phase==GroundPhase.Defeat?"VEÍCULO PERDIDO":ground.Phase==GroundPhase.SpaceReady?"PRÓXIMO DESTINO: M1":"OPERAÇÃO MANHATTAN";
            GUI.Label(new Rect(rect.x+22,rect.y+16,w-44,50),name,title);
            if(ground.Phase==GroundPhase.SpaceReady)
            {
                GUI.Label(new Rect(rect.x+22,rect.y+80,w-44,90),transitionPending?"Ícaro: saímos da cidade. Preparando a aproximação ao núcleo M1…":"Não foi possível abrir a cena espacial. O progresso terrestre está salvo.",text);
                if(!transitionPending&&ClickButton(new Rect(rect.x+22,rect.y+h-106,w-44,38),"Tentar abrir primeira fase espacial"))transitionPending=CityCampaignTravel.FirstSpace();
            }
            else
            {
                string description=ground.Phase==GroundPhase.Defeat?"A operação pode ser reiniciada. Cidade, controles e recordes foram preservados.":"Lia: precisamos retomar a rede da cidade.\n\nPersiga os batedores pelas avenidas e combata duas ondas de sentinelas. O comandante tenta fugir pelos cruzamentos. Destrua as escoltas para abrir seu escudo. Depois, alcance a praça do Riverside Park e aguarde a nave de Ícaro.\n\nCtrl: disparar • J: pulso • T: mira assistida.\n1: canhão • 2: duplo • 3: dispersão. No celular, use os botões de combate e o tiro automático.";
                GUI.Label(new Rect(rect.x+22,rect.y+66,w-44,h-174),description,text);
                if(ClickButton(new Rect(rect.x+22,rect.y+h-102,(w-52)/2,40),ground.Phase==GroundPhase.Defeat?"Reiniciar operação":"Iniciar operação"))StartGroundMission();
                if(ClickButton(new Rect(rect.x+w/2+4,rect.y+h-102,(w-52)/2,40),"Explorar cidade"))EnterFreeDrive();
                if(PlayerPrefs.GetInt(GroundClearKey,0)==1&&ClickButton(new Rect(rect.x+22,rect.y+h-54,w-44,36),"Continuar resgate e seguir para M1"))StartGroundMission(true);
            }
            return true;
        }
        void DrawGroundMap(Rect rect)
        {
            if(ground==null)return;
            if(ground.Fighting)foreach(var enemy in groundEnemies)if(enemy.Health>0)MapDot(MapPoint(rect,enemy.Body.position.x,enemy.Body.position.z),enemy.Boss?Color.yellow:Color.red,enemy.Boss?7:4);
            if(ground.Phase==GroundPhase.Extraction)MapDot(MapPoint(rect,ExtractionPoint.x,ExtractionPoint.z),Color.cyan,9);
            if(ground.Phase==GroundPhase.Extraction&&extractionRoute.Count>0)
            {
                Vector2 previous=MapPoint(rect,Car.position.x,Car.position.z);
                for(int i=extractionRouteIndex;i<extractionRoute.Count;i++)
                {var next=MapPoint(rect,extractionRoute[i].x,extractionRoute[i].z);MapLine(previous,next,Color.cyan);previous=next;}
            }
        }
    }
}
