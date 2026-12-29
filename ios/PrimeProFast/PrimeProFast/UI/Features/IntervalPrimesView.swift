import SwiftUI

struct IntervalPrimesView: View {
    @State private var maxN = "1000000"
    @State private var minN = ""
    @State private var textExport: PPFReportExport?
    @State private var streamJob: PPFNative.IntervalJob?
    @State private var streamReport: PPFIntervalFileReport?
    @State private var streamReportDirectory: URL?
    @State private var visible = false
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
                .disabled(loading.wrappedValue)

            TextField("Limite inicial (opcional)", text: $minN)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .disabled(loading.wrappedValue)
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
            if let streamJob {
                TimelineView(.periodic(from: Date(), by: 0.4)) { _ in
                    Text("Primos gravados: \(streamJob.count.formatted())").monospacedDigit()
                }
                Button("Cancelar intervalo") { streamJob.cancel() }
                    .buttonStyle(.bordered)
            }
            Text("Para melhor tempo de apresentação, use HTML ou TXT. Listas grandes usam TXT, com menos formatação. A leitura alternativa no aplicativo é usada somente se houver falha ou se você solicitar.")
                .font(.footnote).foregroundStyle(.secondary)
        }
        .sheet(item: $streamReport, onDismiss: {
            if let directory = streamReportDirectory { try? FileManager.default.removeItem(at: directory) }
            streamReportDirectory = nil
        }) { report in
            PPFIntervalPagedScreen(report: report)
        }
        .onAppear { visible = true }
        .onDisappear { visible = false; streamJob?.cancel() }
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

        if n - inicio + 1 > 10_000_000 {
            await calcularArquivo(inicio: inicio, n: n, modo: modo, result: result, loading: loading)
            return
        }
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
    @MainActor private func calcularArquivo(inicio: Int64, n: Int64, modo: ModoCalculo,
                                           result: Binding<String>, loading: Binding<Bool>) async {
        guard let job = PPFNative.IntervalJob() else {
            loading.wrappedValue = false
            result.wrappedValue = "Não foi possível iniciar."
            return
        }
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
        let url = dir.appendingPathComponent("primos_\(inicio)_a_\(n).txt")
        do { try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true) }
        catch { loading.wrappedValue = false; result.wrappedValue = "Não foi possível preparar o arquivo."; return }
        streamJob = job
        let code = await PPFNative.run { job.write(first: inicio, last: n, url: url) }
        streamJob = nil
        loading.wrappedValue = false
        guard visible, code == 1 else {
            try? FileManager.default.removeItem(at: dir)
            if visible {
                result.wrappedValue = code == 0 ? "Operação cancelada." : (code == -3 ? "Espaço insuficiente." : "Não foi possível gerar a lista.")
            }
            return
        }
        result.wrappedValue = "Lista completa: \(job.count.formatted()) primos."
        switch modo {
        case .salvarTxt:
            textExport = PPFReportExport(url: url, save: true)
        case .mostrarNaTela:
            streamReportDirectory = dir
            streamReport = PPFIntervalFileReport(url: url)
        }
    }
}

private struct PPFIntervalFileReport: Identifiable {
    let id = UUID()
    let url: URL
}

private struct PPFIntervalPagedScreen: View {
    let report: PPFIntervalFileReport
    @Environment(\.dismiss) private var dismiss
    @State private var page: UInt64 = 0
    @State private var total: UInt64 = 1
    @State private var text = ""
    @State private var export: PPFReportExport?
    private let pageSize: UInt64 = 24_576

    var body: some View {
        NavigationStack {
            VStack {
                ScrollView {
                    Text(text).font(.system(.body, design: .monospaced))
                        .textSelection(.enabled).frame(maxWidth: .infinity, alignment: .leading).padding()
                }
                HStack {
                    Button("Anterior") { if page > 0 { page -= 1; load() } }.disabled(page == 0)
                    Spacer()
                    Text("Página \(page + 1) de \(total)").monospacedDigit()
                    Spacer()
                    Button("Próxima") { if page + 1 < total { page += 1; load() } }.disabled(page + 1 >= total)
                }.padding()
            }
            .navigationTitle("Primos por Intervalo")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Salvar TXT") { export = PPFReportExport(url: report.url, save: true) }
                }
                ToolbarItem(placement: .topBarTrailing) { Button("Fechar") { dismiss() } }
            }
            .sheet(item: $export) { item in
                PPFReportExportSheet(export: item) { _ in export = nil }
            }
            .onAppear { load() }

        }
    }

    private func boundary(_ handle: FileHandle, _ offset: UInt64, _ size: UInt64) throws -> UInt64 {
        if offset == 0 { return 0 }
        if offset >= size { return size }
        var position = offset - 1
        try handle.seek(toOffset: position)
        while position < size {
            let data = try handle.read(upToCount: 32) ?? Data()
            if data.isEmpty { return size }
            for byte in data {
                position += 1
                if byte == 32 || byte == 10 || byte == 13 || byte == 9 { return position }
            }
        }
        return size
    }

    private func load() {
        do {
            let handle = try FileHandle(forReadingFrom: report.url)
            defer { try? handle.close() }
            let size = try handle.seekToEnd()
            total = max(1, (size + pageSize - 1) / pageSize)
            if total > 1, try boundary(handle, (total - 1) * pageSize, size) == size { total -= 1 }
            let start = try boundary(handle, page * pageSize, size)
            let end = try boundary(handle, (page + 1) * pageSize, size)
            try handle.seek(toOffset: start)
            let data = try handle.read(upToCount: Int(end - start)) ?? Data()
            text = String(decoding: data, as: UTF8.self)
        } catch { text = "Não foi possível ler a página." }
    }
}
