Shader "PrimeWar/City Facade"
{
    Properties
    {
        _MainTex("Facade atlas",2D)="white"{}
        _Color("Tint",Color)=(1,1,1,1)
        _AtlasRect("Atlas tile",Vector)=(0,.5,.5,.5)
        _Smoothness("Glass smoothness",Range(0,1))=.65
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"} LOD 300
        CGPROGRAM
        #pragma surface surf Standard fullforwardshadows addshadow
        #pragma target 3.0
        sampler2D _MainTex;fixed4 _Color;float4 _AtlasRect;half _Smoothness;
        struct Input {float2 uv_MainTex;float3 worldNormal;INTERNAL_DATA};
        void surf(Input i,inout SurfaceOutputStandard o)
        {
            float2 uv=_AtlasRect.xy+(.005+frac(i.uv_MainTex)*.99)*_AtlasRect.zw;
            half3 photo=tex2Dgrad(_MainTex,uv,ddx(i.uv_MainTex)*_AtlasRect.zw,ddy(i.uv_MainTex)*_AtlasRect.zw).rgb;
            half roof=saturate(abs(WorldNormalVector(i,float3(0,0,1)).y)*3-2);
            half luminance=dot(photo,half3(.21,.72,.07));
            half glass=1-smoothstep(.12,.47,luminance);
            o.Albedo=lerp(photo*_Color.rgb,half3(.27,.28,.29),roof);
            o.Metallic=glass*.18;o.Smoothness=lerp(.23,_Smoothness,glass)*(1-roof*.6);
            o.Occlusion=lerp(.8,1,luminance);o.Emission=max(0,photo.r-photo.b*1.25)*photo*.025;
            o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
