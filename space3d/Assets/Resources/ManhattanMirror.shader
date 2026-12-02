Shader "PrimePro/Manhattan Mirror"
{
    Properties {_MainTex("Rear camera",2D)="black"{}}
    SubShader
    {
        Tags {"RenderType"="Opaque"}
        Pass
        {
            CGPROGRAM
            #pragma vertex vert_img
            #pragma fragment frag
            #include "UnityCG.cginc"
            sampler2D _MainTex;
            fixed4 frag(v2f_img i):SV_Target {return tex2D(_MainTex,float2(1-i.uv.x,i.uv.y));}
            ENDCG
        }
    }
}
