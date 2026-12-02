Shader "PrimeWar/Terra Surface"
{
    Properties
    {
        _Color("Finish",Color)=(.4,.4,.4,1)
        _MainTex("Detail coordinates",2D)="white"{}
        _Smoothness("Smoothness",Range(0,1))=.28
        _Metallic("Metal",Range(0,1))=0
        _Detail("Asphalt detail",Range(0,1))=0
        [Enum(UnityEngine.Rendering.CullMode)] _Cull("Cull",Float)=2
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"} LOD 300
        Cull [_Cull]
        CGPROGRAM
        #pragma surface surf Standard fullforwardshadows addshadow
        #pragma target 3.0
        fixed4 _Color;half _Smoothness,_Metallic,_Detail;
        struct Input {float2 uv_MainTex;};
        void surf(Input i,inout SurfaceOutputStandard o)
        {
            float2 p=i.uv_MainTex*4;
            float coarse=sin(p.x*.72+sin(p.y*.31))*sin(p.y*.43);
            float grain=frac(sin(dot(floor(p*24),float2(12.9898,78.233)))*43758.54);
            float filter=1/(1+length(fwidth(p*24)));
            o.Albedo=_Color.rgb*(1-_Detail*(.045+.045*coarse+(grain-.5)*.15*filter));
            o.Metallic=_Metallic;o.Smoothness=_Smoothness-_Detail*coarse*.06;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
