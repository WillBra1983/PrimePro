Shader "PrimePro/Manhattan Surface"
{
    Properties
    {
        _Color("Color",Color)=(.18,.24,.29,1)
        _Kind("Pavement",Float)=0
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"} LOD 150
        CGPROGRAM
        #pragma surface surf Lambert addshadow
        #pragma target 3.0
        #pragma multi_compile_instancing
        fixed4 _Color;float _Kind;
        struct Input {float3 worldPos;};
        void surf(Input i,inout SurfaceOutput o)
        {
            float shade=1;
            if(_Kind>.5)
            {
                float2 tile=frac(i.worldPos.xz/3.6);
                float edge=min(min(tile.x,1-tile.x),min(tile.y,1-tile.y));
                float aa=max(fwidth(edge),.002);
                shade=lerp(.82,1,smoothstep(.012-aa,.012+aa,edge));
            }
            o.Albedo=_Color.rgb*shade;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
