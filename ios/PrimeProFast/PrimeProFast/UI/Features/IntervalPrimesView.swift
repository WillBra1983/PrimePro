import SwiftUI
import UIKit

struct IntervalPrimesView: View {
    @State private var maxN = "1000000"
    @State private var minN = ""
    @State private var between = false
    @State private var streamJob: PPFNative.IntervalJob?
    @State private var streamReport: PPFIntervalFileReport?
    @State private var visible = false

    private let maxAllowed: Int64 = 50_000_000_000

    var body: some View {
        FeatureScaffold(
            title: "Primos por Intervalo",
            subtitle: "Liste os primos até um número ou entre dois limites."
        ) { result, loading in
            VStack(alignment: .leading, spacing: 12) {
                Text("Escolha a busca").font(.headline)
                Picker("Modo de busca", selection: $between) {
                    Text("Até um número").tag(false)
                    Text("Entre dois números").tag(true)
                }
                .pickerStyle(.segmented)
                .accessibilityLabel("Modo de busca")
                if between {
                    Text("De (início)").font(.subheadline.weight(.semibold))
                    TextField("Ex.: 1000000", text: $minN)
                        .keyboardType(.numberPad)
                        .textFieldStyle(.roundedBorder)
                }
                Text(between ? "Até (fim)" : "Até (limite final)")
                    .font(.subheadline.weight(.semibold))
                TextField("Ex.: 2000000", text: $maxN)
                    .keyboardType(.numberPad)
                    .textFieldStyle(.roundedBorder)
            }
            .disabled(loading.wrappedValue)

            Button("Calcular primos") {
                Task { await calcular(result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .tint(PPFTheme.primary)
            .disabled(loading.wrappedValue)

            NavigationLink {
                PPFIntervalHistoryView()
            } label: {
                Label("Relatórios salvos", systemImage: "clock.arrow.circlepath")
            }
            .disabled(loading.wrappedValue)

            if let streamJob {
                TimelineView(.periodic(from: Date(), by: 0.4)) { _ in
                    Text("Primos gravados: \(streamJob.count.formatted())").monospacedDigit()
                }
                Button("Cancelar intervalo") { streamJob.cancel() }
                    .buttonStyle(.bordered)
            }
            Text("O relatório abre automaticamente.")
                .font(.footnote).foregroundStyle(.secondary)
        }
        .sheet(item: $streamReport) { report in
            PPFIntervalReportScreen(report: report)
        }
        .onAppear { visible = true }
        .onDisappear { visible = false; streamJob?.cancel() }
    }

    @MainActor private func calcular(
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
        if between && initialText.isEmpty {
            result.wrappedValue = "Informe o início do intervalo."
            return
        }
        let initialValue: Int64? = between ? Int64(initialText) : Int64(1)
        guard let inicio = initialValue, inicio >= 1, inicio <= n else {
            result.wrappedValue = "O limite inicial deve estar entre 1 e o limite final."
            return
        }

        loading.wrappedValue = true
        result.wrappedValue = inicio == 1 ? "Calculando primos até \(n.formatted())."
            : "Calculando primos de \(inicio.formatted()) a \(n.formatted())."

        if n - inicio + 1 > 10_000_000 {
            await calcularArquivo(inicio: inicio, n: n, result: result, loading: loading)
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

        do {
            let url = try await Task.detached(priority: .userInitiated) {
                let url = try PPFResultFiles.newIntervalPreviewURL(inicio: inicio, n: n)
                return try PPFResultFiles.writeText(texto, to: url)
            }.value
            result.wrappedValue = "Lista concluída. Salve se desejar conservar."
            streamReport = PPFIntervalFileReport(url: url)
        } catch {
            result.wrappedValue = "Não foi possível salvar o relatório: \(error.localizedDescription)"
            // Preserve the already computed result in the view if storage failed.
            result.wrappedValue += "\n\n" + texto
        }
        loading.wrappedValue = false
    }

    @MainActor private func calcularArquivo(inicio: Int64, n: Int64,
                                           result: Binding<String>, loading: Binding<Bool>) async {
        guard let job = PPFNative.IntervalJob() else {
            loading.wrappedValue = false
            result.wrappedValue = "Não foi possível iniciar."
            return
        }
        let finalURL: URL
        do { finalURL = try PPFResultFiles.newIntervalPreviewURL(inicio: inicio, n: n) }
        catch { loading.wrappedValue = false; result.wrappedValue = "Não foi possível preparar o arquivo."; return }
        let url = finalURL.deletingPathExtension().appendingPathExtension("part")
        streamJob = job
        let code = await PPFNative.run { job.write(first: inicio, last: n, url: url) }
        streamJob = nil
        loading.wrappedValue = false
        guard visible, code == 1 else {
            try? FileManager.default.removeItem(at: url)
            if visible {
                result.wrappedValue = code == 0 ? "Operação cancelada." : (code == -3 ? "Espaço insuficiente." : "Não foi possível gerar a lista.")
            }
            return
        }
        result.wrappedValue = "Lista completa: \(job.count.formatted()) primos."
        do {
            try FileManager.default.moveItem(at: url, to: finalURL)
            streamReport = PPFIntervalFileReport(url: finalURL)
        } catch {
            try? FileManager.default.removeItem(at: url)
            result.wrappedValue = "Não foi possível concluir o relatório."
        }
    }
}

private struct PPFIntervalHistoryView: View {
    @State private var files: [URL] = []
    @State private var report: PPFIntervalFileReport?
    @State private var deleting: URL?
    @State private var error: String?
    @State private var clearTemporary = false

    var body: some View {
        List {
            if files.isEmpty { Text("Nenhum relatório salvo.").foregroundStyle(.secondary) }
            if let error { Text(error).foregroundStyle(.orange) }
            Button("Limpar temporários") { clearTemporary = true }
            ForEach(files, id: \.self) { file in
                Button {
                    report = PPFIntervalFileReport(url: file)
                } label: {
                    let date = (try? file.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate) ?? Date.distantPast
                    Label(date.formatted(date: .numeric, time: .standard), systemImage: "doc.text")
                }
                .swipeActions {
                    Button("Excluir", role: .destructive) { deleting = file }
                }
            }
        }
        .navigationTitle("Relatórios salvos")
        .confirmationDialog("Limpar visualizações temporárias?", isPresented: $clearTemporary, titleVisibility: .visible) {
            Button("Limpar", role: .destructive) {
                do { try PPFResultFiles.clearPreviews(prefix: "primos_intervalo") }
                catch { self.error = "Não foi possível limpar os temporários." }
            }
            Button("Cancelar", role: .cancel) {}
        } message: { Text("Os relatórios salvos e exportados serão mantidos.") }
        .task { refresh() }
        .refreshable { refresh() }
        .sheet(item: $report) { PPFIntervalReportScreen(report: $0) }
        .alert("Excluir relatório?", isPresented: Binding(get: { deleting != nil }, set: { if !$0 { deleting = nil } })) {
            Button("Cancelar", role: .cancel) { deleting = nil }
            Button("Excluir", role: .destructive) {
                if let deleting {
                    do { try FileManager.default.removeItem(at: deleting) }
                    catch { self.error = "Não foi possível excluir o relatório." }
                }
                deleting = nil
                refresh()
            }
        } message: { Text("A cópia local será removida.") }
    }

    private func refresh() {
        do { files = try PPFResultFiles.intervalHistoryURLs() }
        catch { self.error = "Não foi possível consultar o histórico." }
    }
}

private struct PPFIntervalFileReport: Identifiable {
    let id = UUID()
    let url: URL
}

private struct PPFIntervalReportScreen: View {
    let report: PPFIntervalFileReport
    var body: some View {
        if let size = try? report.url.resourceValues(forKeys: [.fileSizeKey]).fileSize,
           size <= 500_000, let text = try? PPFResultFiles.readUTF8(at: report.url) {
            PPFReportScreen(report: PPFReport(url: report.url, title: "Primos por Intervalo", text: text))
        } else {
            PPFIntervalPagedScreen(report: report)
        }
    }
}

private struct PPFIntervalPagedScreen: View {
    let report: PPFIntervalFileReport
    @Environment(\.dismiss) private var dismiss
    @State private var page: UInt64 = 0
    @State private var total: UInt64 = 1
    @State private var text = ""
    @State private var export: PPFReportExport?
    @State private var savedURL: URL?
    @State private var saveMessage: String?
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
                    Menu("Exportar") {
                        if PPFResultFiles.isPreview(report.url) && savedURL == nil {
                            Button("Salvar no histórico") {
                                do {
                                    savedURL = try PPFResultFiles.persistPreview(report.url)
                                    saveMessage = "Relatório salvo."
                                } catch { saveMessage = "Não foi possível salvar o relatório." }
                            }
                        }
                        Button("Salvar TXT") { export = PPFReportExport(url: savedURL ?? report.url, save: true) }
                        Button("Compartilhar TXT") { export = PPFReportExport(url: savedURL ?? report.url, save: false) }
                        Button("Copiar página") { UIPasteboard.general.string = text }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) { Button("Fechar") { dismiss() } }
            }
            .sheet(item: $export) { item in
                PPFReportExportSheet(export: item) { _ in export = nil }
            }
            .alert(saveMessage ?? "", isPresented: Binding(get: { saveMessage != nil }, set: { if !$0 { saveMessage = nil } })) {
                Button("OK", role: .cancel) { saveMessage = nil }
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
            let handle = try FileHandle(forReadingFrom: savedURL ?? report.url)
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
