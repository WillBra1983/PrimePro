Shader "PrimeProFast/Cabin Alloy"
{
    Properties
    {
        _Color ("Finish", Color) = (.14,.16,.17,1)
        _Polish ("Polish", Range(0,1)) = .5
    }
    SubShader
    {
        Tags { "Queue"="Geometry" "RenderType"="Opaque" }
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            half4 _Color;
            half _Polish;
            struct V { float4 pos : POSITION; float3 n : NORMAL; };
            struct F { float4 pos : SV_POSITION; float3 world : TEXCOORD0; float3 p : TEXCOORD1; float3 n : TEXCOORD2; };
            F vert(V v)
            {
                F o;
                o.pos = UnityObjectToClipPos(v.pos);
                o.world = mul(unity_ObjectToWorld, v.pos).xyz;
                o.p = v.pos.xyz;
                o.n = UnityObjectToWorldNormal(v.n);
                return o;
            }
            half4 frag(F i) : SV_Target
            {
                half3 n = normalize(i.n);
                half3 v = normalize(_WorldSpaceCameraPos - i.world);
                half3 cameraUp = UNITY_MATRIX_V[1].xyz;
                half3 cameraRight = UNITY_MATRIX_V[0].xyz;
                half3 cool = normalize(v * .50h + cameraUp * .78h - cameraRight * .39h);
                half3 warm = normalize(v * .15h - cameraUp * .36h + cameraRight * .82h);
                half diffuse = saturate(dot(n,cool)) * .76h + .24h;
                half sheen = pow(saturate(dot(n, normalize(v + cool))), lerp(13, 46, _Polish));
                half fill = pow(saturate(dot(n, normalize(v + warm))), 14);
                half grain = 1 - .065h * abs(sin(dot(i.p, float3(198,59,93)) + sin(i.p.z * 166)));
                half edge = pow(1 - saturate(dot(n,v)), 3);
                half3 result = _Color.rgb * diffuse * grain +
                    half3(.32h,.44h,.54h) * (sheen * _Polish * .49h + edge * .09h) +
                    half3(.52h,.27h,.12h) * fill * .24h;
                return half4(result, 1);
            }
            ENDCG
        }
    }
}
