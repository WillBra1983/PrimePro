Shader "PrimePro/Manhattan Sky"
{
    Properties { _Day("Daylight",Range(0,1))=1 _SunDirection("Sun direction",Vector)=(.2,.8,.3,0) }
    SubShader
    {
        Tags {"Queue"="Background" "RenderType"="Background" "PreviewType"="Skybox"}
        Cull Off ZWrite Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma target 3.0
            #include "UnityCG.cginc"
            float _Day;float3 _SunDirection;
            struct v2f {float4 position:SV_POSITION;float3 direction:TEXCOORD0;};
            v2f vert(float4 vertex:POSITION){v2f o;o.position=UnityObjectToClipPos(vertex);o.direction=vertex.xyz;return o;}
            float hash(float2 p){return frac(sin(dot(p,float2(127.1,311.7)))*43758.5453);}
            float noise(float2 p)
            {
                float2 a=floor(p),f=frac(p);f=f*f*(3-2*f);
                return lerp(lerp(hash(a),hash(a+float2(1,0)),f.x),lerp(hash(a+float2(0,1)),hash(a+1),f.x),f.y);
            }
            fixed4 frag(v2f i):SV_Target
            {
                float3 ray=normalize(i.direction),sun=normalize(_SunDirection);
                float elevation=saturate(ray.y);
                float3 day=lerp(float3(.74,.81,.85),float3(.24,.45,.69),sqrt(elevation));
                float3 night=lerp(float3(.045,.065,.13),float3(.008,.015,.045),sqrt(elevation));
                float3 sky=lerp(night,day,_Day);
                float dusk=(1-abs(_Day*2-1))*(1-smoothstep(0,.5,elevation));
                sky=lerp(sky,float3(.95,.38,.17),dusk*.55);
                float2 p=ray.xz/max(ray.y,.12)*1.5+float2(_Time.y*.006,0);
                float cloud=noise(p)*.65+noise(p*2.1)*.25+noise(p*4.2)*.1;
                float coverage=smoothstep(.49,.68,cloud)*smoothstep(.04,.18,ray.y);
                float sunDisc=smoothstep(.9993,.9997,dot(ray,sun))*_Day;
                float halo=pow(saturate(dot(ray,sun)),48)*.25*_Day;
                sky+=float3(1,.77,.36)*(sunDisc+halo)*(1-coverage);
                float2 stars=ray.xz/max(ray.y,.08)*120;
                float2 cell=floor(stars),local=frac(stars)-.5;
                float star=(1-smoothstep(.025,.11,length(local)))*step(.985,hash(cell))*smoothstep(.1,.35,ray.y);
                float moon=smoothstep(.999,.9995,dot(ray,-sun));
                sky+=(star*(.7+.3*sin(_Time.y+hash(cell)*6))+moon*.7)*(1-_Day)*(1-coverage);
                sky=lerp(sky,lerp(float3(.12,.15,.23),float3(.94,.94,.91),_Day),coverage*.9);
                return float4(sky,1);
            }
            ENDCG
        }
    }
}
