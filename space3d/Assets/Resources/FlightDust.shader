Shader "PrimeProFast/Flight Dust"
{
    SubShader
    {
        Tags { "Queue"="Transparent" "RenderType"="Transparent" }
        Blend SrcAlpha One
        ZWrite Off
        Cull Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #include "UnityCG.cginc"
            struct Input { float4 pos : POSITION; fixed4 tint : COLOR; };
            struct Output { float4 pos : SV_POSITION; fixed4 tint : COLOR; };
            Output vert(Input i)
            {
                Output o;
                o.pos = UnityObjectToClipPos(i.pos);
                o.tint = i.tint;
                return o;
            }
            fixed4 frag(Output i) : SV_Target { return i.tint; }
            ENDCG
        }
    }
}
