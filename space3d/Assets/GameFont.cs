using System;
using UnityEngine;

namespace PrimePro.Space3D
{
    public static class GameFont
    {
        static Font shared;
        public static Font Shared
        {
            get
            {
                if(shared==null)shared=Resources.Load<Font>("Fonts/Inter-Regular");
                if(shared==null)throw new InvalidOperationException("A fonte Fonts/Inter-Regular não foi incluída no jogo.");
                return shared;
            }
        }
        public static void ApplyGUI() { GUI.skin.font=Shared; }
    }
}
