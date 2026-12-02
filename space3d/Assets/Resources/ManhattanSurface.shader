Shader "PrimePro/Manhattan Surface"
{
    Properties
    {
        _Color("Color",Color)=(.2,.2,.2,1)
        _Kind("Pavement",Float)=0
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"}
        CGPROGRAM
        #pragma surface surf Standard fullforwardshadows addshadow
        #pragma target 3.0
        fixed4 _Color; float _Kind;
        struct Input {float3 worldPos;};
        float hash(float2 p) {return frac(sin(dot(p,float2(127.1,311.7)))*43758.5453);}
        float noise(float2 p)
        {
            float2 i=floor(p),f=frac(p);f=f*f*(3-2*f);
            return lerp(lerp(hash(i),hash(i+float2(1,0)),f.x),lerp(hash(i+float2(0,1)),hash(i+1),f.x),f.y);
        }
        void surf(Input i,inout SurfaceOutputStandard o)
        {
            float2 p=i.worldPos.xz;
            float resolved=saturate(1-max(fwidth(p.x),fwidth(p.y))*95);
            float grain=lerp(.5,noise(p*95),resolved),patch=noise(p*.35);
            float shade=.8+grain*.25+patch*.12;
            if(_Kind>.5)
            {
                float2 tile=frac(p/1.8);
                float joint=1-smoothstep(.009,.022,min(min(tile.x,1-tile.x),min(tile.y,1-tile.y)));
                shade=shade*(1-joint*.3)+hash(floor(p/1.8))*.08;
            }
            else
            {
                float seam=1-smoothstep(.01,.035,abs(sin(p.x*.31+noise(p*.18)*3)));
                shade*=1-seam*.15;
            }
            o.Albedo=_Color.rgb*shade;
            o.Smoothness=_Kind>.5?.16:.23;
            o.Metallic=0;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Standard"
}
