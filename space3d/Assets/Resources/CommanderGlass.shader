Shader "PrimeProFast/Commander Glass"
{
    Properties { _Color ("Glass tint", Color) = (0.28,0.58,0.67,0.24) }
    SubShader
    {
        Tags { "Queue"="Transparent" "RenderType"="Transparent" }
        Pass
        {
            Blend SrcAlpha OneMinusSrcAlpha
            ZWrite Off
            Cull Off
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            fixed4 _Color;
            struct Input { float4 vertex : POSITION; float3 normal : NORMAL; };
            struct Output { float4 pos : SV_POSITION; float3 normal : TEXCOORD0; float3 view : TEXCOORD1; };
            Output vert(Input v)
            {
                Output o;
                o.pos = UnityObjectToClipPos(v.vertex);
                o.normal = UnityObjectToWorldNormal(v.normal);
                o.view = _WorldSpaceCameraPos - mul(unity_ObjectToWorld, v.vertex).xyz;
                return o;
            }
            fixed4 frag(Output i) : SV_Target
            {
                float grazing = 1 - abs(dot(normalize(i.normal), normalize(i.view)));
                float reflection = grazing * grazing;
                return fixed4(lerp(_Color.rgb, fixed3(0.69,0.87,0.94), reflection * 0.6),
                    _Color.a + reflection * 0.28);
            }
            ENDCG
        }
    }
}
