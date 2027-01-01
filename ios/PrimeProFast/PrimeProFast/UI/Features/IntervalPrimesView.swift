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
    @Environment(\.dismiss) private var dismiss
    @StateObject private var source: PPFIntervalScrollSource
    @State private var export: PPFReportExport?
    @State private var savedURL: URL?
    @State private var saveMessage: String?
    @State private var pdfURL: URL?
    @State private var preparing = false

    init(report: PPFIntervalFileReport) {
        self.report = report
        _source = StateObject(wrappedValue: PPFIntervalScrollSource(url: report.url))
    }

    var body: some View {
        NavigationStack {
            Group {
                if let error = source.openError {
                    Text(error).padding()
                } else {
                    PPFIntervalContinuousText(source: source)
                }
            }
            .navigationTitle("Primos por Intervalo")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    if preparing {
                        ProgressView().accessibilityLabel("Preparando PDF")
                    } else {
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
                            if source.size <= 500_000 {
                                Button("Salvar PDF") { preparePDF(save: true) }
                                Button("Compartilhar PDF") { preparePDF(save: false) }
                            }
                            Button(source.size <= 500_000 ? "Copiar relatório" : "Copiar trecho em exibição") {
                                do {
                                    let text = source.size <= 500_000
                                        ? try PPFResultFiles.readUTF8(at: savedURL ?? report.url)
                                        : source.visibleText()
                                    UIPasteboard.general.string = text
                                } catch { saveMessage = "Não foi possível copiar o relatório." }
                            }
                        }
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
        }
    }

    private func preparePDF(save: Bool) {
        if let pdfURL {
            export = PPFReportExport(url: pdfURL, save: save)
            return
        }
        guard source.size <= 500_000 else { return }
        let url = savedURL ?? report.url
        preparing = true
        Task { @MainActor in
            defer { preparing = false }
            do {
                let created = try await Task.detached(priority: .userInitiated) {
                    let text = try PPFResultFiles.readUTF8(at: url)
                    return try PPFResultFiles.writePDF(PPFReport(url: url, title: "Primos por Intervalo", text: text))
                }.value
                pdfURL = created
                export = PPFReportExport(url: created, save: save)
            } catch { saveMessage = "Não foi possível preparar o PDF." }
        }
    }
}

/// The TXT stays whole. Reusable table rows read only neighboring chunks from disk.
private final class PPFIntervalScrollSource: NSObject, ObservableObject, UITableViewDataSource {
    private static let chunkSize: UInt64 = 4096
    private static let lookahead = 256
    private var handle: FileHandle?
    private let cache = NSCache<NSNumber, NSString>()
    private(set) var size: UInt64 = 0
    private(set) var rows = 0
    private(set) var openError: String?
    weak var table: UITableView?

    init(url: URL) {
        super.init()
        cache.countLimit = 24
        do {
            let reader = try FileHandle(forReadingFrom: url)
            handle = reader
            size = try reader.seekToEnd()
            let n = max(UInt64(1), size / Self.chunkSize + (size % Self.chunkSize == 0 ? 0 : 1))
            var count = n
            if count > 1, try boundary((count - 1) * Self.chunkSize) == size { count -= 1 }
            guard let rowCount = Int(exactly: count) else { throw CocoaError(.fileReadTooLarge) }
            rows = rowCount
        } catch {
            openError = "Não foi possível ler o relatório."
        }
    }

    deinit { try? handle?.close() }

    private func boundary(_ offset: UInt64) throws -> UInt64 {
        if offset == 0 { return 0 }
        if offset >= size { return size }
        guard let handle else { throw CocoaError(.fileReadUnknown) }
        var pos = offset - 1
        try handle.seek(toOffset: pos)
        let data = try handle.read(upToCount: Self.lookahead) ?? Data()
        var firstSpace: UInt64?
        for byte in data {
            pos += 1
            if byte == 10 { return pos }
            if firstSpace == nil && (byte == 32 || byte == 13 || byte == 9) { firstSpace = pos }
        }
        if let firstSpace { return firstSpace }
        while pos < size {
            let next = try handle.read(upToCount: Self.lookahead) ?? Data()
            if next.isEmpty { break }
            for byte in next {
                pos += 1
                if byte == 10 || byte == 32 || byte == 13 || byte == 9 { return pos }
            }
        }
        return size
    }

    private func chunk(_ index: Int) -> String {
        let key = NSNumber(value: index)
        if let cached = cache.object(forKey: key) { return cached as String }
        do {
            guard let handle else { throw CocoaError(.fileReadUnknown) }
            let start = try boundary(UInt64(index) * Self.chunkSize)
            let end = try boundary(UInt64(index + 1) * Self.chunkSize)
            try handle.seek(toOffset: start)
            let data = try handle.read(upToCount: Int(end - start)) ?? Data()
            let text = String(decoding: data, as: UTF8.self)
            cache.setObject(text as NSString, forKey: key)
            return text
        } catch { return "Não foi possível ler este trecho." }
    }

    func visibleText() -> String {
        let indices = (table?.indexPathsForVisibleRows ?? []).sorted { $0.row < $1.row }
        return indices.map { chunk($0.row) }.joined()
    }

    func tableView(_ tableView: UITableView, numberOfRowsInSection section: Int) -> Int { rows }

    func tableView(_ tableView: UITableView, cellForRowAt indexPath: IndexPath) -> UITableViewCell {
        let cell = tableView.dequeueReusableCell(withIdentifier: "intervalText", for: indexPath)
        guard let readerCell = cell as? PPFIntervalTextCell else { return cell }
        var text = chunk(indexPath.row)
        if text.hasSuffix("\n") { text.removeLast() }
        readerCell.reader.text = text
        return readerCell
    }
}

private final class PPFIntervalTextCell: UITableViewCell {
    let reader = UITextView()

    override init(style: UITableViewCell.CellStyle, reuseIdentifier: String?) {
        super.init(style: style, reuseIdentifier: reuseIdentifier)
        selectionStyle = .none
        backgroundColor = .systemBackground
        reader.translatesAutoresizingMaskIntoConstraints = false
        reader.isEditable = false
        reader.isSelectable = true
        reader.isScrollEnabled = false
        reader.backgroundColor = .clear
        reader.textColor = .label
        reader.font = .monospacedSystemFont(ofSize: UIFont.preferredFont(forTextStyle: .body).pointSize, weight: .regular)
        reader.adjustsFontForContentSizeCategory = true
        reader.textContainerInset = .zero
        reader.textContainer.lineFragmentPadding = 0
        reader.textContainer.lineBreakMode = .byWordWrapping
        reader.setContentCompressionResistancePriority(.required, for: .vertical)
        contentView.addSubview(reader)
        NSLayoutConstraint.activate([
            reader.leadingAnchor.constraint(equalTo: contentView.leadingAnchor, constant: 16),
            reader.trailingAnchor.constraint(equalTo: contentView.trailingAnchor, constant: -16),
            reader.topAnchor.constraint(equalTo: contentView.topAnchor),
            reader.bottomAnchor.constraint(equalTo: contentView.bottomAnchor)
        ])
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }
}

private struct PPFIntervalContinuousText: UIViewRepresentable {
    let source: PPFIntervalScrollSource

    func makeUIView(context: Context) -> UITableView {
        let table = UITableView(frame: .zero, style: .plain)
        table.register(PPFIntervalTextCell.self, forCellReuseIdentifier: "intervalText")
        table.separatorStyle = .none
        table.allowsSelection = false
        table.rowHeight = UITableView.automaticDimension
        table.estimatedRowHeight = 1800
        table.backgroundColor = .systemBackground
        table.contentInset = UIEdgeInsets(top: 10, left: 0, bottom: 10, right: 0)
        table.dataSource = source
        source.table = table
        return table
    }

    func updateUIView(_ uiView: UITableView, context: Context) {}
}
