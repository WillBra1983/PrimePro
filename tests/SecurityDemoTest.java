package com.primeprofast.app;

import java.util.Base64;

public final class SecurityDemoTest {
    public static void main(String[] args) throws Exception {
        SecurityDemo demo = new SecurityDemo(Base64.getEncoder()::encodeToString);
        String keys = demo.report(SecurityDemo.Action.KEYS, 2048, "");
        require(keys.contains("p = 61 e q = 53") && keys.contains("n = p × q = 3233"), "RSA toy factors");
        require(keys.contains("d = 2753") && keys.contains("c^d mod n = 65"), "RSA toy inverse and round trip");
        String realKeyReport = keys.substring(keys.indexOf("PAR REAL"));
        require(realKeyReport.contains("Módulo: 2048 bits") && !realKeyReport.contains("d ="), "public-only real key report");

        String small = "A\u00e7\u00e3o de teste";
        String cipher = demo.report(SecurityDemo.Action.CIPHER, 2048, small);
        require(cipher.contains("RSA-OAEP com SHA-256") && cipher.contains("Texto recuperado:\n" + small), "direct RSA-OAEP");
        require(!cipher.equals(demo.report(SecurityDemo.Action.CIPHER, 2048, small)), "randomized OAEP");
        String limit = repeated('a', 190);
        require(!demo.report(SecurityDemo.Action.CIPHER, 2048, limit).contains("AES-256-GCM"), "190-byte OAEP boundary");
        String large = limit + "\u00e3";
        String hybrid = demo.report(SecurityDemo.Action.CIPHER, 2048, large);
        require(hybrid.contains("AES-256-GCM") && hybrid.contains("Chave AES cifrada")
            && hybrid.contains("Texto recuperado:\n" + large), "hybrid UTF-8 round trip");

        String signature = demo.report(SecurityDemo.Action.SIGN, 2048, small);
        require(signature.contains("Original: assinatura válida.") && signature.contains("Alterado: assinatura rejeitada.")
            && signature.contains(small + "!"), "PSS verifies original and rejects edited text");
        String hashes = demo.report(SecurityDemo.Action.HASH, 2048, "abc");
        require(hashes.contains("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
            && hashes.contains("Bits diferentes: "), "SHA-256 vector and bit comparison");
        System.out.println("SecurityDemo: OK");
    }

    private static String repeated(char value, int count) {
        StringBuilder str = new StringBuilder(count);
        for (int i = 0; i < count; i++) str.append(value);
        return str.toString();
    }

    private static void require(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
