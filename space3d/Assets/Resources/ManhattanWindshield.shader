Shader "PrimePro/Laminated Windshield"
{
    SubShader
    {
        Tags {"Queue"="Transparent" "RenderType"="Transparent"}
        Blend SrcAlpha OneMinusSrcAlpha Cull Off ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            struct appdata {float4 vertex:POSITION;float3 normal:NORMAL;float2 uv:TEXCOORD0;};
            struct v2f {float4 pos:SV_POSITION;float3 world:TEXCOORD0;float3 normal:TEXCOORD1;float2 uv:TEXCOORD2;};
            v2f vert(appdata i) {v2f o;o.pos=UnityObjectToClipPos(i.vertex);o.world=mul(unity_ObjectToWorld,i.vertex).xyz;o.normal=UnityObjectToWorldNormal(i.normal);o.uv=i.uv;return o;}
            fixed4 frag(v2f i):SV_Target
            {
                float fresnel=pow(1-abs(dot(normalize(i.normal),normalize(_WorldSpaceCameraPos-i.world))),4);
                float sunband=smoothstep(.82,1,i.uv.y);
                float frit=1-smoothstep(0,.018,min(i.uv.x,1-i.uv.x));
                frit=max(frit,1-smoothstep(0,.035,i.uv.y));
                float3 tint=lerp(float3(.25,.4,.46),float3(.06,.1,.12),sunband*.6+frit*.4);
                return float4(tint,.008+fresnel*.07+sunband*.06+frit*.32);
            }
            ENDCG
        }
    }
}
