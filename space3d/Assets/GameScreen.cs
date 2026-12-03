using UnityEngine;

namespace PrimePro.Space3D
{
    public static class GameScreen
    {
        public static Rect SafeArea => ClampSafeArea(Screen.safeArea,Screen.width,Screen.height);
        public static Rect ClampSafeArea(Rect area,int width,int height)
        {
            var screen=new Rect(0,0,Mathf.Max(1,width),Mathf.Max(1,height));
            if(float.IsNaN(area.x)||float.IsNaN(area.y)||float.IsNaN(area.width)||float.IsNaN(area.height)||
               float.IsInfinity(area.x)||float.IsInfinity(area.y)||float.IsInfinity(area.width)||float.IsInfinity(area.height)||
               area.width<=1||area.height<=1)return screen;
            // During a UIKit scene/orientation handover iOS can return the previous portrait area.
            if((width>height)!=(area.width>area.height))return screen;
            float left=Mathf.Clamp(area.xMin,0,screen.width),right=Mathf.Clamp(area.xMax,0,screen.width);
            float bottom=Mathf.Clamp(area.yMin,0,screen.height),top=Mathf.Clamp(area.yMax,0,screen.height);
            return right-left>1&&top-bottom>1?Rect.MinMaxRect(left,bottom,right,top):screen;
        }
    }
}
