Shader "PrimeWar/Terra Sky"
{
    Properties { _SpaceBlend ("Ascent",Range(0,1))=0 }
    SubShader
    {
        Tags { "Queue"="Background" "RenderType"="Background" }
        Cull Front ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma target 3.0
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            half _SpaceBlend;float3 _SunDirection=float3(-.55,.32,.77);
            struct V { float4 vertex:POSITION; };
            struct F { float4 pos:SV_POSITION;float3 direction:TEXCOORD0; };
            F vert(V v) { F o;o.pos=UnityObjectToClipPos(v.vertex);o.direction=mul(unity_ObjectToWorld,v.vertex).xyz-_WorldSpaceCameraPos;return o; }
            fixed4 frag(F i):SV_Target
            {
                half3 ray=normalize(i.direction);
                half3 day=lerp(half3(.82,.68,.53),half3(.20,.35,.54),saturate(ray.y*2.5+.35));
                half sunlight=saturate(dot(ray,normalize(_SunDirection)));
                day+=half3(1,.83,.56)*(pow(sunlight,512)*.7+pow(sunlight,32)*.08);
                return fixed4(lerp(day,half3(.006,.012,.027),_SpaceBlend),1);
            }
            ENDCG
        }
    }
}
