Shader "PrimeProFast/Stellar Point"
{
    SubShader
    {
        Tags { "Queue"="Transparent-100" "RenderType"="Transparent" }
        Cull Off
        ZWrite Off
        Blend One One
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            struct V { float4 vertex : POSITION; float2 uv : TEXCOORD0; fixed4 color : COLOR; };
            struct F { float4 pos : SV_POSITION; float2 uv : TEXCOORD0; fixed4 color : COLOR; };
            F vert(V v)
            {
                F o; o.pos = UnityObjectToClipPos(v.vertex); o.uv = v.uv * 2 - 1;
                o.color = v.color; return o;
            }
            fixed4 frag(F i) : SV_Target
            {
                float radius2 = dot(i.uv, i.uv);
                float stellarIntensity = exp2(-radius2 * 28) + .12 * exp2(-radius2 * 5);
                return fixed4(i.color.rgb * stellarIntensity * saturate((1 - radius2) * 4), 0);
            }
            ENDCG
        }
    }
}
