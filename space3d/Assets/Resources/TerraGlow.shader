Shader "PrimeWar/Terra Glow"
{
    Properties { _Color ("Light",Color) = (0,1,1,1) }
    SubShader
    {
        Tags { "RenderType"="Opaque" }
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma multi_compile_fog
            #include "UnityCG.cginc"
            fixed4 _Color;
            struct V { float4 vertex:POSITION; };
            struct F { float4 pos:SV_POSITION;UNITY_FOG_COORDS(0) };
            F vert(V v) { F o;o.pos=UnityObjectToClipPos(v.vertex);UNITY_TRANSFER_FOG(o,o.pos);return o; }
            fixed4 frag(F i):SV_Target { fixed4 color=_Color;UNITY_APPLY_FOG(i.fogCoord,color);return color; }
            ENDCG
        }
    }
}
