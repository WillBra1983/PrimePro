Shader "PrimeProFast/Planet Limb"
{
    Properties
    {
        _Color ("Atmosphere", Color) = (.13,.41,1,1)
        _SunDir ("Sun direction", Vector) = (-.63,.66,-.40,0)
        _InnerRadius ("Solid sphere ratio", Range(.9,1)) = .974
    }
    SubShader
    {
        Tags { "Queue"="Transparent-15" "RenderType"="Transparent" }
        Cull Back
        ZWrite Off
        Blend One One
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            half4 _Color;
            float4 _SunDir;
            float _InnerRadius;
            struct V { float4 pos : POSITION; float3 normal : NORMAL; };
            struct F { float4 pos : SV_POSITION; float3 world : TEXCOORD0; float3 n : TEXCOORD1; };
            F vert(V v)
            {
                F o;
                o.pos = UnityObjectToClipPos(v.pos);
                o.world = mul(unity_ObjectToWorld, v.pos).xyz;
                o.n = UnityObjectToWorldNormal(v.normal);
                return o;
            }
            half4 frag(F i) : SV_Target
            {
                float3 n = normalize(i.n);
                float mu = saturate(dot(n, normalize(_WorldSpaceCameraPos - i.world)));
                float tangent = sqrt(max(0, 1 - mu * mu));
                float peak = exp2(-abs(tangent - _InnerRadius) * 188);
                float halo = exp2(-abs(tangent - _InnerRadius) * 58);
                float sun = smoothstep(-.14, .61, dot(n, normalize(_SunDir.xyz)));
                return half4(_Color.rgb * (peak * .49 + halo * .22) * sun, 0);
            }
            ENDCG
        }
    }
}
