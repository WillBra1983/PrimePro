Shader "PrimeWar/Vehicle Finish"
{
    Properties
    {
        _Color("Tint",Color)=(.2,.24,.28,1)
        _MainTex("Surface atlas",2D)="white"{}
        _Style("Leather / metal / alloy / carbon / paint",Float)=0
        _Smoothness("Smoothness",Range(0,1))=.4
        _Glossiness("Gloss",Range(0,1))=.4
        _Metallic("Metallic",Range(0,1))=0
        _TextureScale("Grain scale",Float)=2
        _EmissionColor("Emission",Color)=(0,0,0,0)
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"} LOD 300
        CGPROGRAM
        #pragma surface surf Standard fullforwardshadows addshadow vertex:vert
        #pragma target 3.0
        #pragma multi_compile_instancing
        sampler2D _MainTex;fixed4 _Color,_EmissionColor;half _Style,_Smoothness,_Metallic,_TextureScale;
        struct Input {float3 localPos;float3 localNormal;};
        void vert(inout appdata_full v,out Input o)
        {
            UNITY_INITIALIZE_OUTPUT(Input,o);
            float3 scale=float3(length(unity_ObjectToWorld._m00_m10_m20),length(unity_ObjectToWorld._m01_m11_m21),length(unity_ObjectToWorld._m02_m12_m22));
            o.localPos=v.vertex.xyz*scale;o.localNormal=v.normal;
        }
        half3 tile(float2 uv,float2 offset)
        {
            float2 dx=ddx(uv)*.49,dy=ddy(uv)*.49;
            return tex2Dgrad(_MainTex,offset+.005+frac(uv)*.49,dx,dy).rgb;
        }
        void surf(Input i,inout SurfaceOutputStandard o)
        {
            half3 detail=1;half rough=1;
            if(_Style<3.5)
            {
                float2 offset=_Style<.5?float2(0,.5):_Style<1.5?float2(.5,.5):_Style<2.5?float2(0,0):float2(.5,0);
                float3 weights=pow(abs(normalize(i.localNormal)),6);weights/=max(dot(weights,1),.001);
                float3 p=i.localPos*_TextureScale;
                half3 grain=tile(p.zy,offset)*weights.x+tile(p.xz,offset)*weights.y+tile(p.xy,offset)*weights.z;
                half mean=_Style<.5?.115:_Style<1.5?.235:_Style<2.5?.5:.19;
                #ifndef UNITY_COLORSPACE_GAMMA
                mean=GammaToLinearSpace(half3(mean,mean,mean)).r;
                #endif
                detail=lerp(1,clamp(grain/max(mean,.005),.4,1.8),.55);
                rough=saturate(dot(detail,half3(.33,.34,.33)));
            }
            o.Albedo=_Color.rgb*detail;
            o.Metallic=_Metallic;o.Smoothness=saturate(_Smoothness*(.88+.12*rough));
            o.Emission=_EmissionColor.rgb;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Standard"
}
