Shader "PrimePro/Manhattan Lit"
{
    Properties
    {
        _Color("Color",Color)=(.5,.5,.5,1)
        _MainTex("Albedo",2D)="white"{}
        _Metallic("Metallic",Range(0,1))=.08
        _Smoothness("Smoothness",Range(0,1))=.3
        _Glossiness("Gloss",Range(0,1))=.3
        [HDR] _EmissionColor("Emission",Color)=(0,0,0,0)
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"}
        CGPROGRAM
        #pragma surface surf Standard fullforwardshadows addshadow
        #pragma target 3.0
        #pragma multi_compile_instancing
        sampler2D _MainTex;fixed4 _Color;half _Smoothness;half _Metallic;half4 _EmissionColor;
        struct Input {float2 uv_MainTex;};
        void surf(Input i,inout SurfaceOutputStandard o)
        {
            o.Albedo=tex2D(_MainTex,i.uv_MainTex).rgb*_Color.rgb;
            o.Metallic=_Metallic;o.Smoothness=_Smoothness;o.Emission=_EmissionColor.rgb;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
