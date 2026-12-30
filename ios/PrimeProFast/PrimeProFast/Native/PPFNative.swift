import Foundation

enum PPFNative {
    final class IntervalJob {
        private let handle: OpaquePointer
        init?() {
            guard let handle = ppf_interval_job_create() else { return nil }
            self.handle = handle
        }
        deinit { ppf_interval_job_destroy(handle) }
        var count: Int64 { ppf_interval_job_count(handle) }
        func cancel() { ppf_interval_job_cancel(handle) }
        func write(first: Int64, last: Int64, url: URL) -> Int32 {
            url.path.withCString { ppf_interval_job_write(handle, first, last, $0) }
        }
    }
    final class PrimeProofJob {
        private let handle: OpaquePointer
        init?() {
            guard let handle = ppf_prime_proof_create(15000) else { return nil }
            self.handle = handle
        }
        deinit { ppf_prime_proof_destroy(handle) }
        var phase: Int32 { ppf_prime_proof_phase(handle) }
        var methodName: String {
            let names = ["", "Teste determinístico de 64 bits", "GMP: resultado definitivo", "Lucas-Lehmer", "Pocklington", "Prova elíptica local (ECPP)"]
            let index = Int(ppf_prime_proof_method(handle))
            return names.indices.contains(index) ? names[index] : ""
        }
        func resume() { ppf_prime_proof_continue(handle) }
        func cancel() { ppf_prime_proof_cancel(handle) }
        func factor(_ number: String) -> String? {
            _ = number.withCString { ppf_factor_job_run(handle, $0, 3000) }
            return factorReport()
        }
        func factorReport() -> String? {
            PPFNative.takeOwnedString(ppf_factor_job_copy_report(handle))
        }
        func run(_ number: String) -> Int32 {
            number.withCString { ppf_prime_proof_run(handle, $0) }
        }
    }
    final class Cancellation {
        private let lock = NSLock()
        private var requested = false

        var isRequested: Bool {
            lock.lock()
            defer { lock.unlock() }
            return requested
        }

        func request() {
            lock.lock()
            defer { lock.unlock() }
            requested = true
        }
    }

    static func evaluateInteger(_ expression: String) -> String? {
        guard expression.utf8.count <= 200_000, !expression.utf8.contains(0) else { return nil }
        var normalized = ""
        for scalar in expression.unicodeScalars {
            if (128...0xFFFF).contains(scalar.value), CharacterSet.decimalDigits.contains(scalar),
               let digit = Character(String(scalar)).wholeNumberValue {
                normalized.append(String(digit))
            } else {
                normalized.unicodeScalars.append(scalar)
            }
        }
        return normalized.withCString { pointer in
            takeOwnedString(ppf_evaluate_integer(pointer))
        }
    }

    static func smallFactors(_ number: String) -> String? {
        number.withCString { pointer in
            let report = withCStringResult { ppf_factor_report(pointer) }
            return report.isEmpty ? nil : report
        }
    }

    private static func takeOwnedString(_ pointer: UnsafeMutablePointer<CChar>?) -> String? {
        guard let pointer else { return nil }
        defer { ppf_free_integer(pointer) }
        return String(cString: pointer)
    }
    private static let nativeQueue = DispatchQueue(label: "com.seuprojeto.primeprofast.native", qos: .userInitiated)

    static func calcularPrimos(_ n: Int64) -> String {
        withCStringResult { ppf_calcular_primos(n) }
    }

    static func calcularPrimosIntervalo(_ inicio: Int64, _ fim: Int64) -> String {
        withCStringResult { ppf_calcular_primos_intervalo(inicio, fim) }
    }

    static func specialPrimes(family: Int32, limit: Int, count: Int) -> String {
        withCStringResult { ppf_special_primes(family, Int64(limit), Int32(clamping: count)) }
    }

    static func shortPrimes(bits: Int, count: Int, threads: Int = 6) -> String {
        withCStringResult { ppf_short_primes_com_threads(Int32(bits), Int32(count), Int32(threads)) }
    }

    static func legendreReport(first: String, last: String) -> String? {
        let report = first.withCString { a in
            last.withCString { b in
                withCStringResult { ppf_legendre_report_decimal(a, b) }
            }
        }
        return report.isEmpty ? nil : report
    }

    static func legendreWitness(_ n: String) -> String {
        n.withCString { decimal in
            withCStringResult { ppf_legendre_witness_decimal(decimal) }
        }
    }

    static func primeStats(limit: Int) -> String {
        withCStringResult { ppf_prime_stats(Int64(limit)) }
    }

    static func primeApproximation(limit: String) -> String {
        limit.withCString { decimal in
            withCStringResult { ppf_prime_approximation(decimal) }
        }
    }

    static func mersenneReport(exponent: Int, list: Bool) -> String {
        withCStringResult { ppf_mersenne_report(Int32(exponent), list) }
    }

    static func writeMersenneDecimal(exponent: Int32, url: URL) -> Bool {
        url.path.withCString { ppf_write_mersenne_decimal(exponent, $0) }
    }
    static func perfectReport(mode: Int32, value: Int) -> String {
        withCStringResult { ppf_perfect_report(mode, Int64(value)) }
    }

    static func verifyPerfect(_ number: String) -> String {
        number.withCString { decimal in
            withCStringResult { ppf_perfect_verify_decimal(decimal) }
        }
    }

    static func superPrimos(bits: Int32, quantidade: Int32, threads: Int32, caminho: String) -> String {
        caminho.withCString { path in
            withCStringResult { ppf_super_primos_nativo(bits, quantidade, threads, path) }
        }
    }

    static func testarPrimalidade(_ numero: String, repeticoes: Int32 = 25) -> Bool {
        if let value = UInt64(numero) { return ppf_is_prime_u64(value) }
        return numero.withCString { ptr in
            ppf_testar_primalidade_gigante(ptr, repeticoes)
        }
    }

    static func iniciarJob(bits: Int32, quantidade: Int32, threads: Int32, caminho: String) {
        caminho.withCString { ptr in
            ppf_iniciar_geracao_job(bits, quantidade, threads, ptr)
        }
    }

    static func statusJob() -> String {
        withCStringResult { ppf_obter_status_job() }
    }

    static func jobConcluido() -> Bool {
        ppf_geracao_job_concluido()
    }

    static func resultadoJob(includeCertificate: Bool = false) -> String {
        withCStringResult { includeCertificate ? ppf_obter_resultado_com_certificado_job() : ppf_obter_resultado_job() }
    }

    static func cancelarJob() {
        ppf_cancelar_job()
    }

    static func executarJob(
        bits: Int,
        quantidade: Int,
        threads: Int,
        caminho: URL,
        onStatus: @escaping (String) -> Void,
        shouldCancel: @escaping () -> Bool,
        randomCard: Bool = false,
        certified: Bool = false
    ) -> String {
        guard !shouldCancel() else { return "Operação cancelada." }
        let path = caminho.path
        if randomCard {
            let started = path.withCString {
                certified ? ppf_iniciar_primos_comprovados_job(Int32(bits), Int32(quantidade), Int32(threads), $0)
                    : ppf_iniciar_primos_aleatorios_job_com_threads(Int32(bits), Int32(quantidade), Int32(threads), $0)
            }
            guard started else { return "Não foi possível iniciar a geração." }
        } else {
            iniciarJob(
                bits: Int32(bits),
                quantidade: Int32(quantidade),
                threads: Int32(clamping: max(0, threads)),
                caminho: path
            )
        }
        while !jobConcluido() {
            if shouldCancel() {
                cancelarJob()
                return randomCard ? resultadoJob(includeCertificate: certified) : "Operação cancelada."
            }
            onStatus(statusJob())
            Thread.sleep(forTimeInterval: 0.25)
        }
        return resultadoJob(includeCertificate: randomCard && certified)
    }

    static func run<T>(_ work: @escaping () -> T) async -> T {
        await withCheckedContinuation { continuation in
            nativeQueue.async {
                continuation.resume(returning: work())
            }
        }
    }

    private static func withCStringResult(_ block: () -> UnsafePointer<CChar>?) -> String {
        guard let c = block() else { return "" }
        defer { ppf_release_string(c) }
        return String(cString: c)
    }
}
