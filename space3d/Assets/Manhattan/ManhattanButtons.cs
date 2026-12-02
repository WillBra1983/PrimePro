using System.Collections.Generic;
using UnityEngine;

namespace PrimePro.Manhattan
{
    public sealed partial class ManhattanDrive
    {
        readonly HeldButton gasButton=new HeldButton(),brakeButton=new HeldButton(),leftButton=new HeldButton(),rightButton=new HeldButton();
        readonly HeldButton handButton=new HeldButton(),rearButton=new HeldButton(),hornButton=new HeldButton();
        struct ClickGesture {public Vector2 Start,End;public float Time;}
        readonly List<ClickGesture> clicks=new List<ClickGesture>();
        readonly Dictionary<Rect,float> lastClick=new Dictionary<Rect,float>();
        readonly Dictionary<int,Vector2> touchStarts=new Dictionary<int,Vector2>();
        Vector2 mouseStart,guiStart;
        bool mouseStarted,guiStarted;
        void CapturePointerClicks()
        {
            clicks.RemoveAll(click=>Time.realtimeSinceStartup-click.Time>.5f);
            foreach(var touch in Input.touches)
            {
                Vector2 point=new Vector2(touch.position.x,Screen.height-touch.position.y);
                if(touch.phase==TouchPhase.Began)touchStarts[touch.fingerId]=point;
                if(touch.phase==TouchPhase.Ended&&touchStarts.TryGetValue(touch.fingerId,out Vector2 start))
                    clicks.Add(new ClickGesture {Start=start,End=point,Time=Time.realtimeSinceStartup});
                if(touch.phase==TouchPhase.Ended||touch.phase==TouchPhase.Canceled)touchStarts.Remove(touch.fingerId);
            }
            if(Input.touchCount>0) {mouseStarted=false;return;}
            Vector2 mouse=new Vector2(Input.mousePosition.x,Screen.height-Input.mousePosition.y);
            if(Input.GetMouseButtonDown(0)) {mouseStart=mouse;mouseStarted=true;}
            if(Input.GetMouseButtonUp(0)&&mouseStarted)
            {clicks.Add(new ClickGesture {Start=mouseStart,End=mouse,Time=Time.realtimeSinceStartup});mouseStarted=false;}
        }
        void CaptureGuiPointer()
        {
            var e=Event.current;
            if(e.type==EventType.MouseDown&&e.button==0) {guiStart=e.mousePosition;guiStarted=true;}
            if(e.type==EventType.MouseUp&&e.button==0&&guiStarted)
            {clicks.Add(new ClickGesture {Start=guiStart,End=e.mousePosition,Time=Time.realtimeSinceStartup});guiStarted=false;}
        }
        bool ClickButton(Rect rect,string label)
        {
            bool native=GUI.Button(rect,label),pointer=false;
            for(int i=clicks.Count-1;i>=0;i--)
            {
                if(!rect.Contains(clicks[i].Start)||!rect.Contains(clicks[i].End))continue;
                pointer=true;clicks.RemoveAt(i);
            }
            if(!native&&!pointer)return false;
            // Native GUI and touch-to-mouse synthesis can report the same gesture twice.
            if(lastClick.TryGetValue(rect,out float previous)&&Time.realtimeSinceStartup-previous<.2f)return false;
            lastClick[rect]=Time.realtimeSinceStartup;
            Notice("Comando: "+label);
            return true;
        }
        void HeldControl(Rect rect,string label,HeldButton button)
        {
            bool previousEnabled=GUI.enabled;Color previousColor=GUI.backgroundColor;
            GUI.enabled=previousEnabled&&!paused&&!GroundDrivingLocked;
            if(button.Held)GUI.backgroundColor=new Color(.25f,.75f,1);
            bool pressed=GUI.RepeatButton(rect,label);
            // Layout is not an input sample; clearing here loses the preceding mouse event.
            if(Event.current.type!=EventType.Layout)button.Observe(pressed);
            GUI.backgroundColor=previousColor;GUI.enabled=previousEnabled;
        }
        void ClearHeldControls(bool clearClicks=true)
        {
            gasButton.Clear();brakeButton.Clear();leftButton.Clear();rightButton.Clear();
            handButton.Clear();rearButton.Clear();hornButton.Clear();
            fireButton.Clear();pulseRequested=false;
            power=brake=steer=0;touchHandbrake=touchRear=touchHorn=false;
            if(clearClicks) {clicks.Clear();touchStarts.Clear();mouseStarted=guiStarted=false;}
        }
        void SampleDrivingButtons()
        {
            if(paused||GroundDrivingLocked) {ClearHeldControls(false);return;}
            power=Mathf.Max(power,gasButton.Sample()?1:0);
            brake=Mathf.Max(brake,brakeButton.Sample()?1:0);
            if(!tilt)
            {
                bool left=leftButton.Sample(),right=rightButton.Sample();
                if(left||right)steer=(right?1:0)-(left?1:0);
            }
        }
        string DrivingStatus()
        {
            if(paused)return "PAUSADO • pressione Retomar";
            if(!engineRunning)return "MOTOR DESLIGADO • pressione Motor";
            if(Selector==DriveSelector.Park)return "EM P • selecione D ou R para dirigir";
            if(Selector==DriveSelector.Neutral)return "EM N • selecione D ou R para dirigir";
            if(Handbrake)return "FREIO DE MÃO ACIONADO";
            return "Acelerador "+Mathf.RoundToInt(power*100)+"%  |  Freio "+Mathf.RoundToInt(brake*100)+"%";
        }
    }
}
