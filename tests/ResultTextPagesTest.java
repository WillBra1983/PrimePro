package com.primeprofast.app;

public final class ResultTextPagesTest {
    private static void verify(String source) {
        java.util.ArrayList<Integer> positions = ResultTextPages.boundaries(source);
        if (positions.get(0) != 0 || positions.get(positions.size()-1) != source.length()) throw new AssertionError("Incomplete report");
        StringBuilder restored = new StringBuilder();
        for (int i=0; i+1<positions.size(); i++) {
            int start=positions.get(i),end=positions.get(i+1);
            if (end-start>24000) throw new AssertionError("Oversized page");
            if (end<source.length() && end>0 && Character.isHighSurrogate(source.charAt(end-1))) throw new AssertionError("Broken Unicode");
            restored.append(source,start,end);
        }
        if (!source.contentEquals(restored)) throw new AssertionError("Lost or duplicated text");
    }
    private static String repeat(String value,int times) { StringBuilder out=new StringBuilder();for(int i=0;i<times;i++)out.append(value);return out.toString(); }
    public static void main(String[] args) {
        verify("");verify("2, 3, 5, 7, 11\nResultados completos.");
        verify(repeat("x",23999)+"🚀"+repeat("y",24000));
        verify(repeat("Primos: 2 3 5 7 11 — ação\n",50000));
        System.out.println("Complete result pagination and Unicode tests passed");
    }
}
