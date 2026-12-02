Shader "PrimeWar/Vehicle Screen"
{
    Properties { _MainTex("Screen",2D)="black"{} }
    SubShader { Tags {"RenderType"="Opaque"} Pass {
        CGPROGRAM
        #pragma vertex vert
        #pragma fragment frag
        #include "UnityCG.cginc"
        sampler2D _MainTex;
        struct V {float4 vertex:POSITION;float2 uv:TEXCOORD0;};
        struct F {float4 pos:SV_POSITION;float2 uv:TEXCOORD0;};
        F vert(V v)
        {
            F o;o.pos=UnityObjectToClipPos(v.vertex);o.uv=float2(1-v.uv.x,v.uv.y);
            #if UNITY_UV_STARTS_AT_TOP
                o.uv.y=1-o.uv.y;
            #endif
            return o;
        }
        fixed4 frag(F i):SV_Target{return tex2D(_MainTex,i.uv);}
        ENDCG
    }}
}
