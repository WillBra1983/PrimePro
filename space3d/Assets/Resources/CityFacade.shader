Shader "PrimeWar/City Facade"
{
    Properties
    {
        _Color("Building color",Color)=(.42,.65,.7,1)
        _Style("Facade style",Float)=0
    }
    SubShader
    {
        Tags {"RenderType"="Opaque"} LOD 150
        CGPROGRAM
        #pragma surface surf Lambert addshadow
        #pragma target 3.0
        #pragma multi_compile_instancing
        fixed4 _Color;float _Style;
        struct Input {float3 worldPos;float3 worldNormal;};
        void surf(Input i,inout SurfaceOutput o)
        {
            // World metres keep windows consistent on cubes and custom facade meshes.
            float horizontal=abs(i.worldNormal.x)>.5?i.worldPos.z:i.worldPos.x;
            float2 cell=frac(float2(horizontal/3.2,i.worldPos.y/3.6));
            float2 aa=max(fwidth(float2(horizontal/3.2,i.worldPos.y/3.6)),.002);
            float2 pane=smoothstep(float2(.15,.18)-aa,float2(.15,.18)+aa,cell)
                       *(1-smoothstep(float2(.82,.8)-aa,float2(.82,.8)+aa,cell));
            float window=pane.x*pane.y*(1-step(.5,abs(i.worldNormal.y)));
            fixed3 glazing=lerp(fixed3(.12,.27,.36),fixed3(.31,.48,.54),step(1.5,_Style));
            float band=1-smoothstep(.03,.07,cell.y);
            o.Albedo=lerp(_Color.rgb*(1-band*.12),glazing,window);
            o.Emission=glazing*window*.07;o.Alpha=1;
        }
        ENDCG
    }
    Fallback "Diffuse"
}
