Shader "PrimeProFast/Saturn Bands"
{
    Properties { _SunDir ("Sun direction", Vector) = (-.63,.66,-.40,0) }
    SubShader
    {
        Tags { "Queue"="Transparent-10" "RenderType"="Transparent" }
        Blend SrcAlpha OneMinusSrcAlpha
        Cull Back
        ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma target 3.0
            #include "UnityCG.cginc"
            float4 _SunDir;
            struct V { float4 pos : POSITION; };
            struct F { float4 pos : SV_POSITION; float3 local : TEXCOORD0; float3 radial : TEXCOORD1; };
            F vert(V v)
            {
                F o;
                o.pos = UnityObjectToClipPos(v.pos);
                o.local = v.pos.xyz;
                o.radial = mul((float3x3)unity_ObjectToWorld, v.pos.xyz);
                return o;
            }
            half4 frag(F i) : SV_Target
            {
                float r = length(i.local.xz);
                half lanes = .68h + .14h * sin(r * .66) + .083h * sin(r * 1.45) + .087h * sin(r * .227);
                half fine = lerp(.055h, 0, saturate(fwidth(r) * 1.4));
                lanes += sin(r * 3.65) * fine;
                float3 sun = normalize(_SunDir.xyz);
                float offset = dot(i.radial, sun);
                half shadow = offset < 0 ? smoothstep(296, 315, length(i.radial - sun * offset)) : 1;
                half3 ice = lerp(half3(.38,.32,.27), half3(.83,.76,.65), lanes);
                return half4(ice * lerp(.19h, 1, shadow), saturate(lanes));
            }
            ENDCG
        }
    }
}
