import SwiftUI

struct MersenneView: View {
    @State private var expoenteMax = "30"
    @State private var expoente = "127"
    @EnvironmentObject private var appState: AppState
    @State private var decimalReport: MersenneDecimalReport?

    var body: some View {
        FeatureScaffold(title: "Números de Mersenne", subtitle: "Primos da forma 2^p − 1.") { result, loading in
            TextField("Expoente máximo p", text: $expoenteMax)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
            Button("Listar Mersenne primos") {
                Task { await listar(result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .disabled(loading.wrappedValue)

            TextField("Expoente p (ex.: 127 ou 7 + 1)", text: $expoente)
                .textFieldStyle(.roundedBorder)
                .autocorrectionDisabled()
            Button("Calcular número de Mersenne") {
                Task { await calcular(result: result, loading: loading) }
            }
            .buttonStyle(.bordered)
            .disabled(loading.wrappedValue)
            Button("Usar expoente de referência: 136.279.841") {
                expoente = "136279841"
            }
            .buttonStyle(.bordered)
            .disabled(loading.wrappedValue)
            Button("Converter em decimal (TXT)") {
                Task { await converter(result: result, loading: loading) }
            }
            .buttonStyle(.borderedProminent)
            .disabled(loading.wrappedValue)
        }
        .sheet(item: $decimalReport) { MersenneDecimalScreen(report: $0) }
    }

    private func converter(result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        let input = expoente
        loading.wrappedValue = true
        result.wrappedValue = "Convertendo em decimal..."
        let report: MersenneDecimalReport? = await PPFNative.run {
            guard let decimal = PPFNative.evaluateInteger(input),
                  let p = Int(decimal), (2...Int(PPF_MERSENNE_DECIMAL_MAX)).contains(p) else { return nil }
            let digits = Int(floor(Double(p) * log10(2.0))) + 1
            let fm = FileManager.default
            let dir = fm.temporaryDirectory.appendingPathComponent("ppf_mersenne_decimal", isDirectory: true)
            let file = dir.appendingPathComponent("mersenne_\(p)_\(UUID().uuidString).txt")
            let partial = file.appendingPathExtension("part")
            do {
                try fm.createDirectory(at: dir, withIntermediateDirectories: true)
                if let free = try? dir.resourceValues(forKeys: [.volumeAvailableCapacityKey]).volumeAvailableCapacity,
                   free < digits * 2 + 10_000_000 { return nil }
                defer { try? fm.removeItem(at: partial) }
                guard PPFNative.writeMersenneDecimal(exponent: Int32(p), url: partial),
                      try partial.resourceValues(forKeys: [.fileSizeKey]).fileSize == digits else { return nil }
                try fm.moveItem(at: partial, to: file)
                if let files = try? fm.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil) {
                    for old in files where old != file {
                        if old.pathExtension == "txt" || old.pathExtension == "part" { try? fm.removeItem(at: old) }
                    }
                }
                return MersenneDecimalReport(url: file, exponent: p, digits: digits)
            } catch { return nil }
        }
        loading.wrappedValue = false
        guard let report else {
            result.wrappedValue = "Não foi possível converter. Use expoente de 2 a 136.279.841 e verifique o espaço livre."
            return
        }
        result.wrappedValue = "Conversão concluída: \(report.digits) dígitos. A conversão não comprova primalidade."
        decimalReport = report
    }

    private func calcular(result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        let input = expoente
        loading.wrappedValue = true
        let report: String? = await PPFNative.run {
            guard let decimal = PPFNative.evaluateInteger(input),
                  let p = Int(decimal), (2...Int(Int32.max)).contains(p) else { return nil }
            return PPFNative.mersenneReport(exponent: p, list: false)
        }
        loading.wrappedValue = false
        guard let report else {
            result.wrappedValue = "Informe um expoente inteiro entre 2 e 2.147.483.647."
            return
        }
        guard !report.isEmpty else {
            result.wrappedValue = "Não foi possível calcular o número de Mersenne."
            return
        }
        appState.saveTemporaryResultAndOpenViewer(report, prefix: "numeros_mersenne", statusMessage: result)
    }

    private func listar(result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        guard let p = Int(expoenteMax), (2...Int(PPF_MERSENNE_LIST_MAX)).contains(p) else {
            result.wrappedValue = "Use um expoente máximo entre 2 e 10.000."
            return
        }
        loading.wrappedValue = true
        let texto = await PPFNative.run {
            PPFNative.mersenneReport(exponent: p, list: true)
        }
        await MainActor.run {
            loading.wrappedValue = false
            guard !texto.isEmpty else {
                result.wrappedValue = "Não foi possível listar os primos de Mersenne."
                return
            }
            appState.saveTemporaryResultAndOpenViewer(
                texto,
                prefix: "numeros_mersenne",
                statusMessage: result
            )
        }
    }
}

private struct MersenneDecimalReport: Identifiable {
    let url: URL
    let exponent: Int
    let digits: Int
    var id: URL { url }
}

private struct MersenneDecimalScreen: View {
    let report: MersenneDecimalReport
    @Environment(\.dismiss) private var dismiss
    @State private var page = 0
    @State private var text = ""
    @State private var export: PPFReportExport?
    private let pageSize = 24576
    private var total: Int { max(1, (report.digits + pageSize - 1) / pageSize) }

    var body: some View {
        NavigationStack {
            VStack {
                Text("2^\(report.exponent) − 1 · \(report.digits) dígitos")
                    .font(.subheadline).padding(.horizontal)
                ScrollView {
                    Text(text).font(.system(.body, design: .monospaced))
                        .textSelection(.enabled).frame(maxWidth: .infinity, alignment: .leading).padding()
                }
                HStack {
                    Button("Anterior") { page -= 1; load() }.disabled(page == 0)
                    Spacer()
                    Text("\(page + 1) / \(total)").monospacedDigit()
                    Spacer()
                    Button("Próxima") { page += 1; load() }.disabled(page + 1 >= total)
                }.padding()
            }
            .navigationTitle("Decimal completo")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Menu("Exportar") {
                        Button("Salvar TXT") { export = PPFReportExport(url: report.url, save: true) }
                        Button("Compartilhar TXT") { export = PPFReportExport(url: report.url, save: false) }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) { Button("Fechar") { dismiss() } }
            }
            .sheet(item: $export) { PPFReportExportSheet(export: $0) { _ in export = nil } }
            .onAppear { load() }
        }
    }

    private func load() {
        do {
            let handle = try FileHandle(forReadingFrom: report.url)
            defer { try? handle.close() }
            try handle.seek(toOffset: UInt64(page * pageSize))
            let data = try handle.read(upToCount: pageSize) ?? Data()
            let digits = Array(data)
            text = stride(from: 0, to: digits.count, by: 64).map { i in
                String(decoding: digits[i..<min(i + 64, digits.count)], as: UTF8.self)
            }.joined(separator: "\n")
        } catch { text = "Não foi possível ler esta página." }
    }
}
