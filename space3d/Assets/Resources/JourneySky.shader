Shader "PrimePro/Journey Sky" {
Properties {_Atmosphere("Atmosphere",Float)=0 _Tint("Tint",Color)=(.04,.12,.2,1)}
SubShader {Tags {"Queue"="Background" "RenderType"="Background" "PreviewType"="Skybox"} Cull Off ZWrite Off
Pass {CGPROGRAM
#pragma vertex vert
#pragma fragment frag
#include "UnityCG.cginc"
float _Atmosphere;fixed4 _Tint;
struct V {float4 vertex:POSITION;};struct F {float4 pos:SV_POSITION;float3 dir:TEXCOORD0;};
F vert(V v){F o;o.pos=UnityObjectToClipPos(v.vertex);o.dir=v.vertex.xyz;return o;}
fixed4 frag(F i):SV_Target {float3 d=normalize(i.dir);float h=saturate(d.y*.8+.2);
float3 sky=lerp(float3(.64,.81,.88),float3(.12,.38,.66),h);
float sun=pow(saturate(dot(d,normalize(float3(-.5,.3,.7)))),800);
float3 space=lerp(_Tint.rgb*.18,_Tint.rgb*.5,saturate(1-abs(d.y)));
return float4(lerp(space,sky,_Atmosphere)+sun*float3(1,.85,.5),1);}
ENDCG}}}
