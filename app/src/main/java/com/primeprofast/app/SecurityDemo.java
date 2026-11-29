package com.primeprofast.app;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import java.security.spec.RSAKeyGenParameterSpec;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Function;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;

final class SecurityDemo {
    enum Action {
        KEYS("Gerar chaves RSA", "seguranca_digital_rsa"),
        CIPHER("Cifrar e decifrar texto", "criptografia_rsa"),
        HASH("Gerar hashes", "hashes_criptograficos"),
        SIGN("Assinar e verificar", "assinatura_digital");

        final String title, prefix;
        Action(String title, String prefix) { this.title = title; this.prefix = prefix; }
    }

    private static final OAEPParameterSpec OAEP = new OAEPParameterSpec(
        "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);
    private static final PSSParameterSpec PSS = new PSSParameterSpec(
        "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, 32, 1);
    private final Function<byte[], String> base64;
    private final SecureRandom random = new SecureRandom();
    private KeyPair cipherPair, signaturePair;

    SecurityDemo(Function<byte[], String> base64) { this.base64 = base64; }

    synchronized String report(Action action, int bits, String text) throws GeneralSecurityException {
        if (bits != 2048 && bits != 3072 && bits != 4096) throw new IllegalArgumentException("Tamanho RSA inválido.");
        byte[] input = text.getBytes(StandardCharsets.UTF_8);
        if (action != Action.KEYS && (input.length == 0 || input.length > 65536)) {
            throw new IllegalArgumentException("Informe uma mensagem de exemplo de 1 a 65.536 bytes UTF-8.");
        }
        switch (action) {
            case KEYS:
                cipherPair = generate(bits);
                return toyReport() + "\n\nPAR REAL DE CIFRA (TEMPORÁRIO)\nMódulo: " + size(cipherPair)
                    + " bits\nChave pública (DER X.509 em Base64):\n" + base64.apply(cipherPair.getPublic().getEncoded())
                    + "\nA chave privada real não é exportada. A assinatura usa outro par.";
            case CIPHER:
                if (cipherPair == null || size(cipherPair) != bits) cipherPair = generate(bits);
                return cipher(input, cipherPair);
            case SIGN:
                if (signaturePair == null || size(signaturePair) != bits) signaturePair = generate(bits);
                return sign(input, signaturePair);
            case HASH:
                return hashes(input);
            default:
                throw new AssertionError(action);
        }
    }

    private KeyPair generate(int bits) throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(new RSAKeyGenParameterSpec(bits, RSAKeyGenParameterSpec.F4), random);
        return generator.generateKeyPair();
    }

    private static int size(KeyPair pair) { return ((RSAPublicKey) pair.getPublic()).getModulus().bitLength(); }

    private static String toyReport() {
        BigInteger p = BigInteger.valueOf(61), q = BigInteger.valueOf(53), e = BigInteger.valueOf(17);
        BigInteger n = p.multiply(q), phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
        BigInteger d = e.modInverse(phi), m = BigInteger.valueOf(65), c = m.modPow(e, n);
        return "RSA PASSO A PASSO | EXEMPLO PÚBLICO E DESCARTÁVEL\n"
            + "1. Escolhemos p = 61 e q = 53.\n2. n = p × q = " + n
            + "\n3. φ(n) = (p − 1)(q − 1) = " + phi
            + "\n4. e = 17 é coprimo com φ(n); d = " + d + " satisfaz (e × d) mod φ(n) = 1."
            + "\n5. Para m = 65: c = m^e mod n = " + c + "; m recuperado = c^d mod n = " + c.modPow(d, n)
            + "\nEstes valores são públicos e servem apenas para ensinar a conta.";
    }

    private byte[] oaep(int mode, Key key, byte[] data) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        cipher.init(mode, key, OAEP, random);
        return cipher.doFinal(data);
    }

    private String cipher(byte[] input, KeyPair pair) throws GeneralSecurityException {
        int directLimit = (size(pair) + 7) / 8 - 66;
        String steps;
        byte[] recovered;
        if (input.length <= directLimit) {
            byte[] encrypted = oaep(Cipher.ENCRYPT_MODE, pair.getPublic(), input);
            recovered = oaep(Cipher.DECRYPT_MODE, pair.getPrivate(), encrypted);
            steps = "2. Chave pública: RSA-OAEP com SHA-256 cifra os bytes.\n"
                + "Conteúdo cifrado (Base64):\n" + base64.apply(encrypted)
                + "\n\n3. Chave privada: abre o conteúdo cifrado.";
        } else {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(256, random);
            SecretKey secret = generator.generateKey();
            byte[] nonce = new byte[12];
            random.nextBytes(nonce);
            GCMParameterSpec params = new GCMParameterSpec(128, nonce);
            Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
            aes.init(Cipher.ENCRYPT_MODE, secret, params);
            byte[] sealed = aes.doFinal(input);
            byte[] wrapped = oaep(Cipher.ENCRYPT_MODE, pair.getPublic(), secret.getEncoded());
            byte[] unwrapped = oaep(Cipher.DECRYPT_MODE, pair.getPrivate(), wrapped);
            try {
                aes.init(Cipher.DECRYPT_MODE, new SecretKeySpec(unwrapped, "AES"), params);
                recovered = aes.doFinal(sealed);
            } finally {
                Arrays.fill(unwrapped, (byte) 0);
            }
            byte[] combined = ByteBuffer.allocate(nonce.length + sealed.length).put(nonce).put(sealed).array();
            steps = "2. Texto acima do limite do RSA direto (" + directLimit + " bytes): AES-256-GCM cifra o texto.\n"
                + "Conteúdo cifrado (nonce, cifra e etiqueta; Base64):\n" + base64.apply(combined)
                + "\n\n3. A chave pública RSA-OAEP protege apenas a chave AES.\n"
                + "Chave AES cifrada (Base64):\n" + base64.apply(wrapped)
                + "\n\n4. A chave privada RSA recupera a chave AES, que autentica e abre o texto.";
        }
        if (!Arrays.equals(input, recovered)) throw new GeneralSecurityException("O texto recuperado difere da entrada.");
        return "CIFRA E DECIFRA | DEMONSTRAÇÃO\n\n1. Texto original (" + input.length + " bytes UTF-8):\n"
            + utf8(input) + "\n\n" + steps + "\n\nTexto recuperado:\n" + utf8(recovered)
            + "\n\nVerificação: os bytes recuperados são idênticos aos originais.";
    }

    private static Signature pss() throws NoSuchAlgorithmException {
        try {
            return Signature.getInstance("SHA256withRSA/PSS");
        } catch (NoSuchAlgorithmException ignored) {
            return Signature.getInstance("RSASSA-PSS");
        }
    }

    private String sign(byte[] input, KeyPair pair) throws GeneralSecurityException {
        byte[] modified = modified(input);
        Signature signer = pss();
        signer.initSign(pair.getPrivate(), random);
        signer.setParameter(PSS);
        signer.update(input);
        byte[] signed = signer.sign();
        if (!verify(pair, input, signed) || verify(pair, modified, signed)) {
            throw new GeneralSecurityException("Resultado inesperado na verificação da assinatura.");
        }
        return "ASSINATURA RSA-PSS COM SHA-256\n\n1. Texto original:\n" + utf8(input)
            + "\nSHA-256: " + hex(digest("SHA-256", input))
            + "\n\n2. A chave privada assina usando PSS (com aleatoriedade).\nAssinatura (Base64):\n" + base64.apply(signed)
            + "\n\n3. A chave pública verifica a mesma assinatura.\nOriginal: assinatura válida.\nTexto alterado:\n"
            + utf8(modified) + "\nSHA-256: " + hex(digest("SHA-256", modified))
            + "\nAlterado: assinatura rejeitada. A assinatura não cifra o texto.";
    }

    private static boolean verify(KeyPair pair, byte[] input, byte[] signed) throws GeneralSecurityException {
        Signature verifier = pss();
        verifier.initVerify(pair.getPublic());
        verifier.setParameter(PSS);
        verifier.update(input);
        return verifier.verify(signed);
    }

    private static String hashes(byte[] input) throws GeneralSecurityException {
        byte[] changed = modified(input);
        byte[] first = digest("SHA-256", input), second = digest("SHA-256", changed);
        int different = 0;
        for (int i = 0; i < first.length; i++) different += Integer.bitCount((first[i] ^ second[i]) & 0xff);
        return "HASHES CRIPTOGRÁFICOS\n\n1. Texto original (" + input.length + " bytes UTF-8):\n" + utf8(input)
            + "\n\n2. Resumos da entrada:\nMD5 (legado): " + hex(digest("MD5", input))
            + "\nSHA-1 (legado): " + hex(digest("SHA-1", input))
            + "\nSHA-256: " + hex(first) + "\nSHA-512: " + hex(digest("SHA-512", input))
            + "\n\n3. Acrescentamos ! e calculamos SHA-256 outra vez.\nTexto alterado:\n" + utf8(changed)
            + "\nSHA-256: " + hex(second) + "\nBits diferentes: " + different + " de 256."
            + "\n\nHash não é uma cifra reversível. MD5 e SHA-1 estão aqui só para comparação histórica.";
    }

    private static byte[] digest(String name, byte[] bytes) throws GeneralSecurityException {
        return MessageDigest.getInstance(name).digest(bytes);
    }

    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) result.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return result.toString();
    }

    private static byte[] modified(byte[] input) {
        byte[] result = Arrays.copyOf(input, input.length + 1);
        result[input.length] = '!';
        return result;
    }

    private static String utf8(byte[] bytes) { return new String(bytes, StandardCharsets.UTF_8); }
}
