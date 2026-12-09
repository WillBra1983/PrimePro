Shader "PrimeProFast/Orbital Surface"
{
    Properties
    {
        _MainTex ("Surface", 2D) = "white" {}
        _Color ("Tint", Color) = (1,1,1,1)
        _Glow ("Glow", Range(0,1)) = 0
        _Rim ("Atmospheric rim", Range(0,1)) = 0
        _Metal ("Alloy highlights", Range(0,1)) = 0
        _Grain ("Rock grain", Range(0,1)) = 0
        _Paneling ("Stamped panels", Range(0,1)) = 0
        _Planet ("Planet shading", Range(0,1)) = 0
        _Stylized ("Simplified planet palette", Range(0,1)) = 0
        _CloudTex ("Cloud mask", 2D) = "black" {}
        _CloudAmount ("Cloud density", Range(0,1)) = 0
        _CloudOffset ("Cloud drift", Float) = 0
        _NightTex ("Earth at night", 2D) = "black" {}
        _NightStrength ("City lights", Range(0,2)) = 0
        _SunDir ("Sun direction", Vector) = (-.63,.66,-.40,0)
    }
    SubShader
    {
        Tags { "RenderType"="Opaque" "Queue"="Geometry" }
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            sampler2D _MainTex, _CloudTex, _NightTex;
            fixed4 _Color;
            half _Glow, _Rim, _Metal, _Grain, _Planet, _CloudAmount, _Paneling, _Stylized;
            float _CloudOffset;
            half _NightStrength;
            float4 _SunDir;
            struct Vertex { float4 p : POSITION; float3 n : NORMAL; float2 uv : TEXCOORD0; };
            struct Screen { float4 p : SV_POSITION; half3 n : TEXCOORD0; float2 uv : TEXCOORD1; float3 view : TEXCOORD2; float3 modelPos : TEXCOORD3; };
            Screen vert(Vertex input)
            {
                Screen o;
                o.p = UnityObjectToClipPos(input.p);
                o.n = UnityObjectToWorldNormal(input.n);
                o.uv = input.uv;
                o.view = _WorldSpaceCameraPos - mul(unity_ObjectToWorld, input.p).xyz;
                o.modelPos = input.p.xyz;
                return o;
            }
            fixed4 frag(Screen i) : SV_Target
            {
                if (_Glow > 0.99) return tex2D(_MainTex, i.uv) * _Color;
                half3 n = normalize(i.n);
                half3 sunDirection = normalize(_SunDir.xyz);
                half sun = dot(n, sunDirection);
                half light = saturate((sun + 0.09) / 0.48);
                half rim = pow(1 - saturate(dot(normalize(i.view), n)), 3.0h) * _Rim;
                half3 halfAngle = normalize(sunDirection + normalize(i.view));
                half gloss = pow(saturate(dot(n, halfAngle)), 16.0h) * _Metal * light * 0.64h;
                half3 surface = tex2D(_MainTex, i.uv).rgb * _Color.rgb;
                if (_Grain > 0.001)
                {
                    float3 p = i.modelPos;
                    float pores = sin(dot(p, float3(47.2, 122.7, 66.3)) + sin(p.z * 72.1));
                    float bands = sin(dot(p, float3(16.2, 4.7, 8.3)));
                    surface *= 1 - _Grain * (0.27 + 0.20 * pores + 0.24 * bands);
                }
                surface=lerp(surface,floor(surface*7+.5h)/7,_Stylized);
                half clouds = 0;
                if (_CloudAmount > 0.001)
                {
                    clouds = smoothstep(.34h,.83h,tex2D(_CloudTex, i.uv + float2(_CloudOffset, 0)).r) * _CloudAmount;
                    surface = lerp(surface, half3(.88h, .92h, .98h), clouds);
                }
                if (_Paneling > 0.001)
                {
                    float2 plates = frac(float2(i.modelPos.x * 1.8 + floor(i.modelPos.z * 1.22) * 0.5, i.modelPos.z * 1.22));
                    float rimLine = min(min(plates.x, 1 - plates.x), min(plates.y, 1 - plates.y));
                    float seam = 1 - smoothstep(0.009, 0.038, rimLine);
                    float coat = sin(floor(i.modelPos.x * 1.8) * 1.91 + floor(i.modelPos.z * 1.22) * 2.13);
                    surface *= 1 - _Paneling * (seam * 0.28 + coat * 0.08);
                }
                half planetLight = smoothstep(-.09h, .32h, sun);
                half3 daylight = lerp(half3(.045h, .062h, .10h), half3(1.11h, 1.045h, 1.0h), planetLight);
                half3 regular = lerp(0.18h + 0.82h * light, 1.0h, _Glow);
                half3 atmosphere = lerp(half3(0.20h, 0.47h, 0.88h), half3(0.58h, 0.22h, 0.10h), saturate(1.0h - abs(sun) * 9.0h));
                half3 night = 0;
                if (_NightStrength > 0.001h)
                {
                    half3 city = tex2D(_NightTex, i.uv).rgb;
                    half lamps = max(city.r - .055h, 0) * smoothstep(.055h, .28h, city.r);
                    night = lamps * half3(1, .69h, .34h) * _NightStrength * (1 - planetLight) * (1 - clouds * .67h);
                }
                return fixed4(surface * lerp(regular, daylight, _Planet) + night + gloss * half3(0.52h, 0.68h, 0.78h)
                    + rim * atmosphere * saturate(sun + 0.49h), 1);
            }
            ENDCG
        }
    }
}
