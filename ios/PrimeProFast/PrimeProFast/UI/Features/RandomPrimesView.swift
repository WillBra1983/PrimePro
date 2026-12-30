import SwiftUI

struct RandomPrimesView: View {
    private enum Field: Hashable { case quantity, bits }

    @FocusState private var focusedField: Field?
    @State private var quantidade = "5"
    @State private var bits = "1024"
    @AppStorage("ppf.randomPrimeThreads") private var lastUsedThreads = 6
    @State private var selectedThreads = 6
    @State private var startedAt: Date?
    @State private var cancellation: PPFNative.Cancellation?
    @State private var confirmsLargeRequest = false
    @State private var pendingRequest: GenerationRequest?
    @State private var isVisible = false
    @EnvironmentObject private var appState: AppState

    private struct GenerationRequest {
        let bits: Int
        let quantity: Int
        let threads: Int
        let certified: Bool
    }

    var body: some View {
        FeatureScaffold(
            title: "Primos Aleatórios",
            subtitle: "O tempo de busca pode variar mesmo com a mesma quantidade de bits."
        ) { result, loading in
            NavigationLink {
                RandomPrimeHistoryView()
            } label: {
                Label("Relatórios salvos", systemImage: "clock.arrow.circlepath")
            }
            .disabled(loading.wrappedValue)

            TextField("Quantidade (1–50)", text: $quantidade)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .focused($focusedField, equals: .quantity)
            TextField("Bits por primo", text: $bits)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .focused($focusedField, equals: .bits)

            Picker("Threads", selection: $selectedThreads) {
                ForEach(1...8, id: \.self) { count in
                    Text("\(count)").tag(count)
                }
            }
            .pickerStyle(.menu)
            .disabled(loading.wrappedValue)

            Text("Primos prováveis: passam por testes de primalidade. Primos comprovados: têm confirmação matemática.")
                .font(.footnote)

            Button("Gerar primos prováveis") {
                preparar(certified: false, result: result, loading: loading)
            }
            .buttonStyle(.borderedProminent)
            .tint(PPFTheme.accent)
            .disabled(loading.wrappedValue)

            Button("Gerar primos comprovados") {
                preparar(certified: true, result: result, loading: loading)
            }
            .buttonStyle(.borderedProminent)
            .tint(.green)
            .disabled(loading.wrappedValue)
            .alert("Primos acima de \(appState.limiarBitsNativo) bits", isPresented: $confirmsLargeRequest,
                   presenting: pendingRequest) { request in
                Button("Gerar neste aparelho") {
                    pendingRequest = nil
                    Task { await gerar(request, result: result, loading: loading) }
                }
                Button("Cancelar", role: .cancel) { pendingRequest = nil }
            } message: { _ in
                Text("A geração pode demorar, consumir bateria e aquecer o aparelho.")
            }

            if let startedAt {
                TimelineView(.periodic(from: startedAt, by: 1)) { context in
                    let elapsed = max(0, Int(context.date.timeIntervalSince(startedAt)))
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Tempo: \(elapsed) s")
                            .monospacedDigit()
                        if elapsed >= 120 {
                            Text("A busca ultrapassou 120 segundos. Se desejar, cancele e tente novamente com outra quantidade de threads.")
                                .font(.footnote)
                                .foregroundStyle(.orange)
                                .accessibilityIdentifier("longPrimeSearchAdvice")
                        }
                    }
                }
            }

            if let cancellation {
                Button("Cancelar") {
                    cancellation.request()
                    result.wrappedValue = "Cancelando geração…"
                }
                .buttonStyle(.bordered)
                .disabled(cancellation.isRequested)
            }
        }
        .scrollDismissesKeyboard(.interactively)
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("Concluir") { focusedField = nil }
            }
        }
        .onAppear {
            isVisible = true
            selectedThreads = (1...8).contains(lastUsedThreads) ? lastUsedThreads : 6
        }
        .onDisappear {
            isVisible = false
            cancellation?.request()
        }
    }

    @MainActor private func preparar(certified: Bool, result: Binding<String>, loading: Binding<Bool>) {
        guard let q = Int(quantidade), (1...50).contains(q),
              let b = Int(bits), (1...33000).contains(b) else {
            result.wrappedValue = "Quantidade 1-50 e bits 1-33000."
            return
        }
        focusedField = nil
        let threads = (1...8).contains(selectedThreads) ? selectedThreads : 6
        let request = GenerationRequest(bits: b, quantity: q, threads: threads, certified: certified)
        if b > appState.limiarBitsNativo {
            pendingRequest = request
            confirmsLargeRequest = true
        } else {
            Task { await gerar(request, result: result, loading: loading) }
        }
    }
    @MainActor private func gerar(_ request: GenerationRequest, result: Binding<String>, loading: Binding<Bool>) async {
        guard !loading.wrappedValue else { return }
        let q = request.quantity
        let b = request.bits

        if b <= Int(PPF_SHORT_PRIME_MAX_BITS) {
            guard b > 1 else {
                result.wrappedValue = "Não existe número primo de 1 bit."
                return
            }
            let available = ppf_short_prime_count(Int32(b))
            guard available > 0 else {
                result.wrappedValue = "Não foi possível preparar o sorteio."
                return
            }
            guard q <= Int(available) else {
                result.wrappedValue = "Há apenas \(available) primos distintos de \(b) bits. Reduza a quantidade ou aumente os bits."
                return
            }
            var report = PPFNative.shortPrimes(bits: b, count: q, threads: request.threads)
            guard !report.isEmpty else {
                result.wrappedValue = "Não foi possível preparar o resultado."
                return
            }
            let values = report.split(whereSeparator: \.isNewline).compactMap { Int($0) }
            if values.count == q {
                var proof = "CERTIFICADO DE PRIMALIDADE\nVerificação exata: testar todos os divisores inteiros de 2 até a raiz quadrada de n.\n\n"
                for (index, n) in values.enumerated() {
                    var prime = n >= 2
                    var divisor = 2
                    while prime && divisor <= n / divisor { if n % divisor == 0 { prime = false }; divisor += 1 }
                    guard prime else { result.wrappedValue = "Resultado não confirmado."; return }
                    proof += "Primo #\(index + 1)\nn0=\(n)\n\n"
                }
                report += "\n\nComprovação matemática concluída.\n--- PPF-CERTIFICATE-V1-BEGIN ---\n" + proof + "--- PPF-CERTIFICATE-V1-END ---\n"
            }
            lastUsedThreads = request.threads
            appState.saveTemporaryResultAndOpenViewer(report, prefix: "primos_aleatorios_bits", statusMessage: result)
            return
        }

        lastUsedThreads = request.threads
        let token = PPFNative.Cancellation()
        cancellation = token
        startedAt = Date()
        loading.wrappedValue = true
        result.wrappedValue = "🚀 INICIANDO GERAÇÃO…\n   Buscando primos grandes com algoritmos otimizados."

        let report = await PPFNative.run {
            buildRandomPrimesReport(
                bits: b,
                quantity: q,
                threads: request.threads,
                certified: request.certified,
                token: token,
                onStatus: { status in
                    Task { @MainActor in
                        if cancellation === token && !token.isRequested {
                            result.wrappedValue = status
                        }
                    }
                }
            )
        }

        await MainActor.run {
            loading.wrappedValue = false
            startedAt = nil
            cancellation = nil
            guard isVisible else { return }
            guard !report.isEmpty else {
                result.wrappedValue = token.isRequested ? "Operação cancelada." : "Não foi possível concluir a geração."
                return
            }
            appState.saveTemporaryResultAndOpenViewer(report, prefix: "primos_aleatorios_bits", statusMessage: result)
        }
    }

    /// Espelha `executarThreadPrimosAleatorios` no Android.
    nonisolated private func buildRandomPrimesReport(
        bits: Int,
        quantity: Int,
        threads: Int,
        certified: Bool,
        token: PPFNative.Cancellation,
        onStatus: @escaping (String) -> Void
    ) -> String {
        let arquivoPrimos: URL
        do {
            arquivoPrimos = try PPFResultFiles.createTempGiganticPrimesFile(prefix: "primos_gigantes_")
        } catch {
            return "Erro ao criar arquivo temporário: \(error.localizedDescription)"
        }
        defer { try? FileManager.default.removeItem(at: arquivoPrimos) }

        let relatorio = PPFNative.executarJob(
            bits: bits,
            quantidade: quantity,
            threads: threads,
            caminho: arquivoPrimos,
            onStatus: onStatus,
            shouldCancel: { token.isRequested },
            randomCard: true,
            certified: certified
        )
        guard !relatorio.isEmpty else { return "" }
        return PPFResultFiles.appendFullDecimals(from: arquivoPrimos, to: relatorio)
    }
}

/// Opens the saved report with its complete decimal values and certificates.
private struct RandomPrimeHistoryView: View {
    @EnvironmentObject private var appState: AppState
    @State private var files: [URL] = []
    @State private var warning: String?
    @State private var loading = true
    @State private var pendingDeletion: URL?
    @State private var clearTemporary = false

    var body: some View {
        List {
            if loading {
                ProgressView("Buscando relatórios...")
            } else if files.isEmpty {
                Text("Nenhum relatório disponível. Arquivos temporários que o iOS já removeu não podem ser recuperados.")
                    .foregroundStyle(.secondary)
            }
            if let warning {
                Text(warning).font(.footnote).foregroundStyle(.orange)
            }
            Button("Limpar temporários") { clearTemporary = true }
            ForEach(files, id: \.self) { file in
                Button {
                    do {
                        let text = try PPFResultFiles.randomHistoryText(at: file)
                        appState.openExistingResultViewer(url: file, title: "Primos Aleatórios", text: text)
                    } catch {
                        warning = "Não foi possível abrir este relatório: \(error.localizedDescription)"
                    }
                } label: {
                    Label(dateLabel(file), systemImage: "doc.text")
                }
                .buttonStyle(.plain)
                .swipeActions {
                    Button("Excluir", role: .destructive) { pendingDeletion = file }
                }
            }
        }
        .navigationTitle("Relatórios salvos")
        .confirmationDialog("Limpar visualizações temporárias?", isPresented: $clearTemporary, titleVisibility: .visible) {
            Button("Limpar", role: .destructive) {
                do { try PPFResultFiles.clearPreviews(prefix: "primos_aleatorios_bits") }
                catch { warning = "Não foi possível limpar os temporários." }
            }
            Button("Cancelar", role: .cancel) {}
        } message: { Text("Os relatórios salvos e exportados serão mantidos.") }
        .navigationBarTitleDisplayMode(.inline)
        .task { @MainActor in refresh() }
        .refreshable { await MainActor.run { refresh() } }
        .alert("Excluir relatório?", isPresented: Binding(get: { pendingDeletion != nil }, set: { if !$0 { pendingDeletion = nil } })) {
            Button("Cancelar", role: .cancel) { pendingDeletion = nil }
            Button("Excluir", role: .destructive) {
                if let file = pendingDeletion {
                    do { try PPFResultFiles.deleteRandomHistoryReport(file); refresh() }
                    catch { warning = "Não foi possível excluir este relatório." }
                }
                pendingDeletion = nil
            }
        } message: { Text("A cópia local será removida.") }
    }

    @MainActor private func refresh() {
        loading = true
        warning = nil
        do {
            try PPFResultFiles.recoverRandomPrimeReports()
        } catch {
            warning = "Alguns arquivos antigos não puderam ser recuperados. Os originais foram preservados."
        }
        do {
            files = try PPFResultFiles.randomHistoryURLs()
        } catch {
            warning = "Não foi possível consultar o histórico: \(error.localizedDescription)"
        }
        loading = false
    }

    private func dateLabel(_ file: URL) -> String {
        let pieces = file.deletingPathExtension().lastPathComponent.split(separator: "_")
        guard pieces.count >= 5 else { return file.lastPathComponent }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyyMMdd_HHmmss"
        guard let date = formatter.date(from: "\(pieces[3])_\(pieces[4])") else { return file.lastPathComponent }
        formatter.locale = Locale(identifier: "pt_BR")
        formatter.dateFormat = "dd/MM/yyyy – HH:mm:ss"
        return formatter.string(from: date)
    }
}
