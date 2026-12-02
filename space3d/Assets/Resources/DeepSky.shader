Shader "PrimeProFast/Observed Sky"
{
    Properties { _MainTex ("Celestial survey", 2D) = "black" {} }
    SubShader
    {
        Tags { "Queue"="Background" "RenderType"="Background" }
        Cull Front
        ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            sampler2D _MainTex;
            struct Input { float4 vertex : POSITION; float2 uv : TEXCOORD0; };
            struct Output { float4 pos : SV_POSITION; float2 uv : TEXCOORD0; };
            Output vert(Input v)
            {
                Output o;
                o.pos = UnityObjectToClipPos(v.vertex);
                o.uv = v.uv;
                return o;
            }
            fixed4 frag(Output i) : SV_Target
            {
                half3 survey = tex2D(_MainTex, i.uv).rgb;
                half peak = max(survey.r, max(survey.g, survey.b));
                half gain = lerp(.56h, 1.15h, smoothstep(.03h, .78h, peak));
                return fixed4(saturate(survey * gain), 1);
            }
            ENDCG
        }
    }
}
