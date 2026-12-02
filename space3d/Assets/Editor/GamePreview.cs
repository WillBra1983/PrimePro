using System;
using System.Reflection;
using UnityEditor;
using UnityEngine;

namespace PrimePro.Space3D
{
    [InitializeOnLoad]
    public static class GamePreview
    {
        const BindingFlags Access=BindingFlags.Instance|BindingFlags.Public|BindingFlags.NonPublic;
        static GamePreview() { EditorApplication.playModeStateChanged+=OnPlayState; }
        static void OnPlayState(PlayModeStateChange state)
        {
            if(state==PlayModeStateChange.EnteredPlayMode&&!Application.isBatchMode)
                EditorApplication.delayCall+=NormalizeZoom;
        }
        static Type GameType => typeof(EditorWindow).Assembly.GetType("UnityEditor.GameView");
        static MethodInfo TransformMethod(Type type) => type.GetMethod("SetTransform",Access,null,new[]{typeof(Vector2),typeof(Vector2)},null);
        public static bool CanNormalizeZoom()
        {
            var type=GameType;var zoom=type==null?null:type.GetField("m_ZoomArea",Access);
            return zoom!=null&&TransformMethod(zoom.FieldType)!=null;
        }
        [MenuItem("Prime War/Ajustar prévia à janela (Fit)")]
        public static void NormalizeZoom()
        {
            if(!CanNormalizeZoom())
            {
                Debug.LogWarning("Na aba Game, reduza Scale até a imagem caber. O zoom do Editor não altera o layout no aparelho.");return;
            }
            var type=GameType;var game=EditorWindow.GetWindow(type);
            var zoom=type.GetField("m_ZoomArea",Access).GetValue(game);if(zoom==null) return;
            var minimum=type.GetProperty("minScale",Access);
            float scale=minimum==null?1f:Mathf.Max(.01f,(float)minimum.GetValue(game,null));
            TransformMethod(zoom.GetType()).Invoke(zoom,new object[]{Vector2.zero,Vector2.one*scale});
            var enforce=type.GetMethod("EnforceZoomAreaConstraints",Access);if(enforce!=null) enforce.Invoke(game,null);
            game.Repaint();
        }
    }
}
