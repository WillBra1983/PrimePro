import CryptoKit
import Security
import SwiftUI

private enum RSADemo: String {
    case keys = "Gerar chaves RSA"
    case encryption = "Cifrar e decifrar texto"
    case signature = "Assinar e verificar"

    var reportPrefix: String {
        switch self {
        case .keys: return "seguranca_digital_rsa"
        case .encryption: return "criptografia_rsa"
        case .signature: return "assinatura_rsa"
        }
    }
}

private struct RSADemoError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

private func demoHex<T: Sequence>(_ data: T) -> String where T.Element == UInt8 {
    data.map { String(format: "%02x", $0) }.joined()
}

private func toyRSAReport() -> String {
    let p = 61, q = 53, e = 17, m = 65
    let n = p * q, phi = (p - 1) * (q - 1)
    let d = (1..<phi).first { e * $0 % phi == 1 } ?? 0
    func power(_ base: Int, _ exponent: Int) -> Int {
        var factor = base % n, power = exponent, result = 1
        while power > 0 {
            if power % 2 == 1 { result = result * factor % n }
            factor = factor * factor % n
            power /= 2
        }
        return result
    }
    let c = power(m, e)
    return """
    RSA PASSO A PASSO | EXEMPLO PÚBLICO E DESCARTÁVEL
    1. Escolhemos p = \(p) e q = \(q).
    2. n = p × q = \(n)
    3. φ(n) = (p − 1)(q − 1) = \(phi)
    4. e = \(e) é coprimo com φ(n); d = \(d) satisfaz (e × d) mod φ(n) = 1.
    5. Para m = \(m): c = m^e mod n = \(c); m recuperado = c^d mod n = \(power(c, d))
    Estes valores são públicos e servem apenas para ensinar a conta.
    """
}

private struct RSAKeyPair {
    let bits: Int
    let privateKey: SecKey
    let publicKey: SecKey

    init(bits: Int) throws {
        let attributes: [String: Any] = [
            kSecAttrKeyType as String: kSecAttrKeyTypeRSA,
            kSecAttrKeySizeInBits as String: bits,
            kSecAttrIsPermanent as String: false
        ]
        var error: Unmanaged<CFError>?
        guard let key = SecKeyCreateRandomKey(attributes as CFDictionary, &error) else {
            throw Self.failure(error, "Falha ao gerar a chave RSA.")
        }
        guard let publicKey = SecKeyCopyPublicKey(key) else {
            throw RSADemoError(message: "Falha ao obter a chave pública.")
        }
        self.bits = bits
        self.privateKey = key
        self.publicKey = publicKey
    }

    func report(for demo: RSADemo, message: Data) throws -> String {
        var error: Unmanaged<CFError>?
        switch demo {
        case .keys:
            guard let publicData = SecKeyCopyExternalRepresentation(publicKey, &error) else {
                throw Self.failure(error, "Falha ao exportar a chave pública.")
            }
            return """
            \(toyRSAReport())

            PAR REAL DE CIFRA (TEMPORÁRIO)
            Tamanho do módulo: \(bits) bits
            Chave pública (DER PKCS #1 em Base64):
            \((publicData as Data).base64EncodedString())

            A chave privada real não é exportada. A assinatura usa outro par.
            """
        case .encryption:
            return try cipherReport(message)
        case .signature:
            let algorithm: SecKeyAlgorithm = .rsaSignatureMessagePSSSHA256
            guard let signature = SecKeyCreateSignature(privateKey, algorithm, message as CFData, &error) else {
                throw Self.failure(error, "Falha ao assinar.")
            }
            guard SecKeyVerifySignature(publicKey, algorithm, message as CFData, signature, &error) else {
                throw Self.failure(error, "Falha ao verificar a assinatura original.")
            }
            var modified = message
            modified.append(33)
            let acceptsModified = SecKeyVerifySignature(publicKey, algorithm, modified as CFData, signature, nil)
            guard !acceptsModified else {
                throw RSADemoError(message: "A verificação aceitou os dados alterados.")
            }
            return """
            ASSINATURA RSA-PSS COM SHA-256

            1. Texto original:
            \(String(decoding: message, as: UTF8.self))
            SHA-256: \(demoHex(SHA256.hash(data: message)))

            2. A chave privada assina usando PSS (com aleatoriedade).
            Assinatura (Base64):
            \((signature as Data).base64EncodedString())

            3. A chave pública verifica a mesma assinatura.
            Original: assinatura válida.
            Texto alterado:
            \(String(decoding: modified, as: UTF8.self))
            SHA-256: \(demoHex(SHA256.hash(data: modified)))
            Alterado: assinatura rejeitada. A assinatura não cifra o texto.
            """
        }
    }

    private func cipherReport(_ message: Data) throws -> String {
        let limit = SecKeyGetBlockSize(publicKey) - 2 * SHA256.Digest.byteCount - 2
        let recovered: Data
        let steps: String
        if message.count <= limit {
            let encrypted = try encryptOAEP(message)
            recovered = try decryptOAEP(encrypted)
            steps = """
            2. Chave pública: RSA-OAEP com SHA-256 cifra os bytes.
            Conteúdo cifrado (Base64):
            \(encrypted.base64EncodedString())

            3. Chave privada: abre o conteúdo cifrado.
            """
        } else {
            let secret = SymmetricKey(size: .bits256)
            guard let combined = try AES.GCM.seal(message, using: secret).combined else {
                throw RSADemoError(message: "Falha ao preparar o conteúdo cifrado.")
            }
            let wrapped = try encryptOAEP(secret.withUnsafeBytes { Data($0) })
            let recoveredKey = SymmetricKey(data: try decryptOAEP(wrapped))
            recovered = try AES.GCM.open(AES.GCM.SealedBox(combined: combined), using: recoveredKey)
            steps = """
            2. Texto acima do limite do RSA direto (\(limit) bytes): AES-256-GCM cifra o texto.
            Conteúdo cifrado (nonce, cifra e etiqueta; Base64):
            \(combined.base64EncodedString())

            3. A chave pública RSA-OAEP protege apenas a chave AES.
            Chave AES cifrada (Base64):
            \(wrapped.base64EncodedString())

            4. A chave privada RSA recupera a chave AES, que autentica e abre o texto.
            """
        }
        guard recovered == message else { throw RSADemoError(message: "O texto recuperado difere da entrada.") }
        return """
        CIFRA E DECIFRA | DEMONSTRAÇÃO

        1. Texto original (\(message.count) bytes UTF-8):
        \(String(decoding: message, as: UTF8.self))

        \(steps)

        Texto recuperado:
        \(String(decoding: recovered, as: UTF8.self))

        Verificação: os bytes recuperados são idênticos aos originais.
        """
    }

    private func encryptOAEP(_ data: Data) throws -> Data {
        var error: Unmanaged<CFError>?
        guard let out = SecKeyCreateEncryptedData(publicKey, .rsaEncryptionOAEPSHA256, data as CFData, &error) else {
            throw Self.failure(error, "Falha ao cifrar.")
        }
        return out as Data
    }

    private func decryptOAEP(_ data: Data) throws -> Data {
        var error: Unmanaged<CFError>?
        guard let out = SecKeyCreateDecryptedData(privateKey, .rsaEncryptionOAEPSHA256, data as CFData, &error) else {
            throw Self.failure(error, "Falha ao decifrar.")
        }
        return out as Data
    }

    private static func failure(_ error: Unmanaged<CFError>?, _ fallback: String) -> RSADemoError {
        guard let error else { return RSADemoError(message: fallback) }
        let description = CFErrorCopyDescription(error.takeRetainedValue()) as String
        return RSADemoError(message: description)
    }
}

struct SecurityView: View {
    @State private var bits = "2048"
    @State private var message = ""
    @State private var demoBits = 2048
    @State private var cipherPair: RSAKeyPair?
    @State private var signaturePair: RSAKeyPair?
    @State private var primeJob: PPFNative.Cancellation?
    @EnvironmentObject private var appState: AppState

    var body: some View {
        FeatureScaffold(
            title: "Segurança Digital",
            subtitle: "Chaves RSA, assinatura digital e hashes."
        ) { result, loading in
            Picker("Tamanho da chave RSA", selection: $demoBits) {
                ForEach([2048, 3072, 4096], id: \.self) { size in
                    Text("\(size) bits").tag(size)
                }
            }
            .pickerStyle(.segmented)
            .disabled(loading.wrappedValue)
            rsaButton(.keys, result: result, loading: loading)

            TextField("Mensagem de exemplo (não use dados sensíveis)", text: $message, axis: .vertical)
                .textFieldStyle(.roundedBorder)
            rsaButton(.encryption, result: result, loading: loading)
            Button("Gerar hashes") {
                showHashes(result: result)
            }
            .buttonStyle(.bordered)
            .disabled(loading.wrappedValue || message.isEmpty)
            rsaButton(.signature, result: result, loading: loading)

            Divider()
            TextField("Tamanho para o par de primos", text: $bits)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
            Button("Gerar par de primos (didático)") {
                Task { await gerarRSA(result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .disabled(loading.wrappedValue)
            if let primeJob {
                Button("Cancelar geração") { primeJob.request() }
                    .buttonStyle(.bordered)
            }
        }
        .onDisappear { primeJob?.request() }
    }

    private func rsaButton(_ demo: RSADemo, result: Binding<String>, loading: Binding<Bool>) -> some View {
        Button(demo.rawValue) {
            Task { await runDemo(demo, result: result, loading: loading) }
        }
        .buttonStyle(.bordered)
        .disabled(loading.wrappedValue || (demo != .keys && message.isEmpty))
    }

    @MainActor
    private func runDemo(_ demo: RSADemo, result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        let data = Data(message.utf8)
        if demo != .keys && !(1...65536).contains(data.count) {
            result.wrappedValue = "Informe uma mensagem de exemplo de 1 a 65.536 bytes UTF-8."
            return
        }
        let size = demoBits
        let stored = demo == .signature ? signaturePair : cipherPair
        let existing = demo != .keys && stored?.bits == size ? stored : nil
        loading.wrappedValue = true
        result.wrappedValue = "Processando RSA…"
        defer { loading.wrappedValue = false }

        let output: Result<(RSAKeyPair, String), Error> = await PPFNative.run {
            Result {
                let pair = try existing ?? RSAKeyPair(bits: size)
                return (pair, try pair.report(for: demo, message: data))
            }
        }
        switch output {
        case let .success((pair, report)):
            if demo == .signature { signaturePair = pair }
            else { cipherPair = pair }
            appState.saveTemporaryResultAndOpenViewer(report, prefix: demo.reportPrefix, statusMessage: result)
        case let .failure(error):
            result.wrappedValue = error.localizedDescription
        }
    }

    private func showHashes(result: Binding<String>) {
        let data = Data(message.utf8)
        guard (1...65536).contains(data.count) else {
            result.wrappedValue = "Informe uma mensagem de exemplo de 1 a 65.536 bytes UTF-8."
            return
        }
        let modified = Data((message + "!").utf8)
        let originalHash = SHA256.hash(data: data)
        let modifiedHash = SHA256.hash(data: modified)
        let different = zip(originalHash, modifiedHash).reduce(0) { $0 + ($1.0 ^ $1.1).nonzeroBitCount }
        let report = """
        HASHES CRIPTOGRÁFICOS

        1. Texto original (\(data.count) bytes UTF-8):
        \(message)

        2. Resumos da entrada:
        MD5 (legado): \(demoHex(Insecure.MD5.hash(data: data)))
        SHA-1 (legado): \(demoHex(Insecure.SHA1.hash(data: data)))
        SHA-256: \(demoHex(originalHash))
        SHA-512: \(demoHex(SHA512.hash(data: data)))

        3. Acrescentamos ! e calculamos SHA-256 outra vez.
        Texto alterado:
        \(message)!
        SHA-256: \(demoHex(modifiedHash))
        Bits diferentes: \(different) de 256.

        Hash não é uma cifra reversível. MD5 e SHA-1 estão aqui só para comparação histórica.
        """
        appState.saveTemporaryResultAndOpenViewer(report, prefix: "seguranca_hash", statusMessage: result)
    }

    @MainActor
    private func gerarRSA(result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        guard let b = Int(bits), b >= 512, b <= 16384 else {
            result.wrappedValue = "Use entre 512 e 16384 bits."
            return
        }
        let half = b / 2
        let token = PPFNative.Cancellation()
        primeJob = token
        loading.wrappedValue = true
        result.wrappedValue = "⏳ Gerando dois primos de ~\(half) bits…"

        let report = await PPFNative.run {
            let file: URL
            do {
                file = try PPFResultFiles.createTempGiganticPrimesFile(prefix: "primos_nativo_rsa_")
            } catch {
                return "Erro ao criar arquivo: \(error.localizedDescription)"
            }
            let relatorio = PPFNative.executarJob(
                bits: half,
                quantidade: 2,
                threads: ProcessInfo.processInfo.processorCount,
                caminho: file,
                onStatus: { status in
                    Task { @MainActor in
                        if primeJob === token && !token.isRequested {
                            result.wrappedValue = status
                        }
                    }
                },
                shouldCancel: { token.isRequested }
            )
            guard !token.isRequested else { return relatorio }
            return PPFResultFiles.appendFullDecimals(from: file, to: relatorio)
                + "\n\nNenhuma chave real foi criada. Não use estes primos em uma chave privada."
        }

        await MainActor.run {
            primeJob = nil
            loading.wrappedValue = false
            if token.isRequested {
                result.wrappedValue = "Operação cancelada."
                return
            }
            appState.saveTemporaryResultAndOpenViewer(
                report,
                prefix: "seguranca_digital_rsa",
                statusMessage: result
            )
        }
    }
}
