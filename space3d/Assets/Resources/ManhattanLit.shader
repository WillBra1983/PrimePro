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
        Tags {"RenderType"="Opaque"} LOD 180
        CGPROGRAM
        #pragma surface surf BlinnPhong addshadow
        #pragma target 3.0
        #pragma multi_compile_instancing
        sampler2D _MainTex;fixed4 _Color;half _Smoothness;half _Metallic;half4 _EmissionColor;
        struct Input {float2 uv_MainTex;};
        void surf(Input i,inout SurfaceOutput o)
        {
            o.Albedo=tex2D(_MainTex,i.uv_MainTex).rgb*_Color.rgb;
            // Broad highlights describe the car's shape without reflection probes.
            o.Specular=lerp(.12,.45,_Smoothness);
            o.Gloss=lerp(.08,.35,_Smoothness)*lerp(1,1.2,_Metallic);
            o.Emission=_EmissionColor.rgb;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
