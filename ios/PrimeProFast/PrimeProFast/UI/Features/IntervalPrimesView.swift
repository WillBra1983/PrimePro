import SwiftUI

struct IntervalPrimesView: View {
    @State private var maxN = "1000000"
    @State private var minN = ""
    @State private var textExport: PPFReportExport?
    @EnvironmentObject private var appState: AppState

    private let maxAllowed: Int64 = 50_000_000_000

    var body: some View {
        FeatureScaffold(
            title: "Primos por Intervalo",
            subtitle: "Engine nativa C++/GMP — cálculos no próprio iPhone."
        ) { result, loading in
            TextField("Valor máximo N", text: $maxN)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)

            TextField("Limite inicial (opcional)", text: $minN)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
            Text("Em branco: começa em 1.")
                .font(.footnote).foregroundStyle(.secondary)

            Button("📱 Calcular e Mostrar na Tela") {
                Task { await calcular(modo: .mostrarNaTela, result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .tint(PPFTheme.primary)
            .disabled(loading.wrappedValue)

            Button("💾 Calcular e Salvar em TXT") {
                Task { await calcular(modo: .salvarTxt, result: result, loading: loading) }
            }
            .buttonStyle(.bordered)
            .disabled(loading.wrappedValue)
            .sheet(item: $textExport) { item in
                PPFReportExportSheet(export: item) { saved in
                    textExport = nil
                    result.wrappedValue = saved ? "Arquivo TXT salvo." : "Salvamento em TXT cancelado."
                    try? FileManager.default.removeItem(at: item.url.deletingLastPathComponent())
                }
                .interactiveDismissDisabled()
            }
            Text("Para melhor tempo de apresentação, use HTML ou TXT. Listas grandes usam TXT, com menos formatação. A leitura alternativa no aplicativo é usada somente se houver falha ou se você solicitar.")
                .font(.footnote).foregroundStyle(.secondary)
        }
    }

    private enum ModoCalculo {
        case mostrarNaTela
        case salvarTxt
    }

    @MainActor private func calcular(
        modo: ModoCalculo,
        result: Binding<String>,
        loading: Binding<Bool>
    ) async {
        guard !loading.wrappedValue else { return }
        guard let n = Int64(maxN.trimmingCharacters(in: .whitespacesAndNewlines)), n > 0 else {
            result.wrappedValue = "Digite um número maior que 0."
            return
        }
        if n > maxAllowed {
            result.wrappedValue = "Número muito grande. Use até 50.000.000.000."
            return
        }

        let initialText = minN.trimmingCharacters(in: .whitespacesAndNewlines)
        let initialValue: Int64? = initialText.isEmpty ? Int64(1) : Int64(initialText)
        guard let inicio = initialValue, inicio >= 1, inicio <= n else {
            result.wrappedValue = "O limite inicial deve estar entre 1 e o limite final."
            return
        }

        loading.wrappedValue = true
        result.wrappedValue = inicio == 1 ? "Calculando primos até \(n.formatted())."
            : "Calculando primos de \(inicio.formatted()) a \(n.formatted())."

        let texto: String = await PPFNative.run {
            inicio == 1 ? PPFNative.calcularPrimos(n) : PPFNative.calcularPrimosIntervalo(inicio, n)
        }

        guard !texto.isEmpty else {
            loading.wrappedValue = false
            result.wrappedValue = "Não foi possível gerar o intervalo."
            return
        }

        switch modo {
        case .mostrarNaTela:
            do {
                let url = try await Task.detached(priority: .userInitiated) {
                    try PPFResultFiles.writeIntervalTempViewFile(texto)
                }.value
                await MainActor.run {
                    loading.wrappedValue = false
                    appState.openExistingResultViewer(url: url, title: "Primos por Intervalo",
                                                      text: texto, statusMessage: result)
                }
            } catch {
                await MainActor.run {
                    loading.wrappedValue = false
                    result.wrappedValue = "Erro ao salvar arquivo temporário: \(error.localizedDescription)"
                }
            }

        case .salvarTxt:
            do {
                let url = try await Task.detached {
                    try PPFResultFiles.writeIntervalTextExport(texto, n: n, inicio: inicio)
                }.value
                await MainActor.run {
                    loading.wrappedValue = false
                    result.wrappedValue = "Escolha onde salvar o arquivo TXT."
                    textExport = PPFReportExport(url: url, save: true)
                }
            } catch {
                await MainActor.run {
                    loading.wrappedValue = false
                    result.wrappedValue = "Erro ao salvar arquivo TXT: \(error.localizedDescription)"
                }
            }
        }
    }
}
