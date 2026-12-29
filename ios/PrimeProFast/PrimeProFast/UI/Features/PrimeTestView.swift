import SwiftUI

struct PrimeTestView: View {
    @State private var entrada = "97"
    @State private var job: PPFNative.PrimeProofJob?
    @State private var started: Date?
    @State private var stopping = false
    @State private var visible = false
    @EnvironmentObject private var appState: AppState

    var body: some View {
        FeatureScaffold(
            title: "Teste de Primalidade",
            subtitle: "Busca uma comprovação matemática no dispositivo. Você decide se deseja continuar após 15 segundos de comprovação ou 3 segundos de fatoração."
        ) { result, loading in
            TextField("Inteiro ou expressão (ex.: 2^31-1)", text: $entrada)
                .textFieldStyle(.roundedBorder)
                .autocorrectionDisabled()
                .disabled(loading.wrappedValue)

            Button("Analisar primalidade") {
                Task { await analisar(result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .tint(PPFTheme.primary)
            .disabled(loading.wrappedValue)

            if let job, let started {
                TimelineView(.periodic(from: started, by: 0.2)) { context in
                    let phase = job.phase
                    let elapsed = max(0, Int(context.date.timeIntervalSince(started)))
                    VStack(alignment: .leading, spacing: 8) {
                        if stopping {
                            Text("Encerrando cálculo...")
                        } else if phase == 6 {
                            Text("NÚMERO COMPOSTO — fatoração parcial")
                                .font(.headline)
                            if let report = job.factorReport() {
                                Text(String(report.prefix(1200)) + (report.count > 1200 ? "… (relatório completo ao encerrar)" : ""))
                                    .font(.footnote)
                            }
                            Text("A fatoração completa pode demorar. Deseja continuar?")
                                .foregroundStyle(.orange)
                            Button("Buscar fatoração completa") { job.resume() }
                                .buttonStyle(.borderedProminent)
                        } else if phase == 5 || phase == 7 {
                            Text("Número composto — procurando fatores.")
                        } else if phase == 2 {
                            Text("A comprovação está demorando. O número passou no teste de primalidade, mas ainda não foi comprovado.")
                                .foregroundStyle(.orange)
                            Button("Continuar comprovação") { job.resume() }
                                .buttonStyle(.borderedProminent)
                        } else if phase == 1 || phase == 3 {
                            Text("Primo provável — buscando comprovação matemática.")
                        }
                        Text("Tempo: \(elapsed) s").monospacedDigit()
                        if phase == 5 || phase == 6 || phase == 7 {
                            Button("Encerrar com resultado parcial") {
                                stopping = true
                                job.cancel()
                            }
                            .buttonStyle(.bordered)
                            .disabled(stopping)
                        } else if phase == 1 || phase == 2 || phase == 3 {
                            Button("Encerrar como primo provável") {
                                stopping = true
                                job.cancel()
                            }
                            .buttonStyle(.bordered)
                            .disabled(stopping)
                        }
                    }
                }
            }
        }
        .onAppear { visible = true }
        .onDisappear {
            visible = false
            job?.cancel()
        }
    }

    @MainActor private func analisar(result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        let expression = entrada.trimmingCharacters(in: .whitespacesAndNewlines)
        loading.wrappedValue = true
        stopping = false
        result.wrappedValue = "Testando primalidade..."
        let inicio = Date()
        let evaluated = await PPFNative.run { PPFNative.evaluateInteger(expression) }
        guard visible, let number = evaluated, !number.hasPrefix("-"), number.utf8.count <= 10_000 else {
            loading.wrappedValue = false
            if visible { result.wrappedValue = "Informe um inteiro não negativo ou expressão válida com até 10.000 dígitos." }
            return
        }
        guard let proof = PPFNative.PrimeProofJob() else {
            loading.wrappedValue = false
            result.wrappedValue = "Não foi possível iniciar a comprovação."
            return
        }
        job = proof
        started = inicio
        let analysis = await PPFNative.run { () -> (Int32, String?) in
            let state = proof.run(number)
            return (state, state == 0 ? proof.factor(number) : nil)
        }
        job = nil
        started = nil
        loading.wrappedValue = false
        stopping = false
        guard visible else { return }
        let (state, factors) = analysis
        let status: String
        switch state {
        case 0: status = "NÚMERO COMPOSTO"
        case 1: status = "PRIMO PROVÁVEL — comprovação não concluída"
        case 2: status = "PRIMO COMPROVADO"
        case 3: status = "Nem primo nem composto"
        default:
            result.wrappedValue = "Não foi possível concluir a análise."
            return
        }
        let methodLine = state == 2 && !proof.methodName.isEmpty ? "Método de prova: \(proof.methodName)\n" : ""
        let tempo = Date().timeIntervalSince(inicio)
        let f = DateFormatter()
        f.locale = Locale(identifier: "pt_BR")
        f.dateFormat = "yyyy-MM-dd HH:mm:ss"
        let report = """
        TESTE DE PRIMALIDADE
        =======================

        Expressão: \(expression)
        Número: \(number)
        Dígitos: \(number.count)

        Status: \(status)
        \(methodLine)\(factors ?? "")

        Tempo total: \(String(format: "%.3f", tempo)) s
        TIMESTAMP: \(f.string(from: Date()))
        """
        appState.saveTemporaryResultAndOpenViewer(report, prefix: "teste_primalidade", statusMessage: result)
    }
}
