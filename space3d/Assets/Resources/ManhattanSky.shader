Shader "PrimePro/Manhattan Sky"
{
    SubShader
    {
        Tags {"Queue"="Background" "RenderType"="Background" "PreviewType"="Skybox"}
        Cull Off ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            struct v2f {float4 position:SV_POSITION;float3 direction:TEXCOORD0;};
            v2f vert(float4 vertex:POSITION) {v2f o;o.position=UnityObjectToClipPos(vertex);o.direction=vertex.xyz;return o;}
            fixed4 frag(v2f i):SV_Target
            {
                float3 ray=normalize(i.direction);
                float elevation=saturate(ray.y);
                float3 sky=lerp(float3(.74,.81,.85),float3(.24,.45,.69),pow(elevation,.5));
                float cloud=sin(ray.x*18+ray.z*9)*sin(ray.z*23-ray.x*6);
                sky=lerp(sky,float3(.87,.89,.9),smoothstep(.18,.62,cloud)*smoothstep(.1,.5,elevation)*.24);
                return float4(sky,1);
            }
            ENDCG
        }
    }
}
