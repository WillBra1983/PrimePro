import SwiftUI
import UIKit
import WebKit

struct PPFReportScreen: View {
    let report: PPFReport
    @Environment(\.dismiss) private var dismiss
    @State private var pdfURL: URL?
    @State private var export: PPFReportExport?
    @State private var preparing = false
    @State private var errorMessage: String?
    @State private var savedURL: URL?
    @State private var showingCertificate = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                if !report.certificate.isEmpty {
                    Button("Ver certificado matemático") { showingCertificate = true }
                        .buttonStyle(.bordered).padding(8)
                }
                PPFPlainReportText(text: report.text)
            }
                .navigationTitle(report.title)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        if preparing {
                            ProgressView().accessibilityLabel("Preparando PDF")
                        } else {
                            Menu {
                                if PPFResultFiles.isPreview(report.url) && savedURL == nil {
                                    Button {
                                        do { savedURL = try PPFResultFiles.persistPreview(report.url) }
                                        catch { errorMessage = error.localizedDescription }
                                    } label: {
                                        Label("Salvar no histórico", systemImage: "tray.and.arrow.down")
                                    }
                                }
                                Button {
                                    prepareTXT(save: true)
                                } label: {
                                    Label("Salvar TXT", systemImage: "doc.text")
                                }
                                Button {
                                    prepareTXT(save: false)
                                } label: {
                                    Label("Compartilhar TXT", systemImage: "square.and.arrow.up")
                                }
                                Button {
                                    preparePDF(save: true)
                                } label: {
                                    Label("Salvar PDF", systemImage: "folder")
                                }
                                Button {
                                    preparePDF(save: false)
                                } label: {
                                    Label("Compartilhar PDF", systemImage: "square.and.arrow.up")
                                }
                            } label: {
                                Label("Exportar", systemImage: "square.and.arrow.up")
                            }
                        }
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        HStack {
                            Button { UIPasteboard.general.string = report.text } label: {
                                Image(systemName: "doc.on.doc").accessibilityLabel("Copiar relatório")
                            }
                            Button("Fechar") { dismiss() }.disabled(preparing)
                        }
                    }
                }
        }
        .sheet(item: $export) { item in
            PPFReportExportSheet(export: item) { _ in export = nil }
        }
        .sheet(isPresented: $showingCertificate) {
            PPFCertificateScreen(certificate: report.certificate)
        }
        .alert("Falha ao preparar arquivo", isPresented: Binding(
            get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } }
        )) {
            Button("OK", role: .cancel) { errorMessage = nil }
        } message: {
            Text(errorMessage ?? "")
        }
    }

    private func prepareTXT(save: Bool) {
        preparing = true
        let source = report
        Task { @MainActor in
            defer { preparing = false }
            do {
                let url = try await Task.detached(priority: .userInitiated) {
                    let directory = try PPFResultFiles.tempDirectory().appendingPathComponent(UUID().uuidString, isDirectory: true)
                    try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
                    let target = directory.appendingPathComponent(source.url.deletingPathExtension().lastPathComponent + ".txt")
                    return try PPFResultFiles.writeText(source.text, to: target)
                }.value
                export = PPFReportExport(url: url, save: save)
            } catch { errorMessage = error.localizedDescription }
        }
    }

    private func preparePDF(save: Bool) {
        if let pdfURL {
            export = PPFReportExport(url: pdfURL, save: save)
            return
        }
        preparing = true
        let source = report
        Task { @MainActor in
            defer { preparing = false }
            do {
                let url = try await Task.detached(priority: .userInitiated) {
                    try PPFResultFiles.writePDF(source)
                }.value
                pdfURL = url
                export = PPFReportExport(url: url, save: save)
            } catch {
                errorMessage = error.localizedDescription
            }
        }
    }
}

private struct PPFCertificateScreen: View {
    let certificate: String
    @Environment(\.dismiss) private var dismiss
    @State private var export: PPFReportExport?
    @State private var error: String?

    var body: some View {
        NavigationStack {
            PPFPlainReportText(text: certificate)
                .navigationTitle("Certificado de primalidade")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        Menu("Exportar") {
                            Button("Salvar TXT") { exportCertificate(save: true) }
                            Button("Compartilhar TXT") { exportCertificate(save: false) }
                        }
                    }
                    ToolbarItem(placement: .topBarTrailing) { Button("Fechar") { dismiss() } }
                }
        }
        .sheet(item: $export) { item in
            PPFReportExportSheet(export: item) { _ in
                try? FileManager.default.removeItem(at: item.url.deletingLastPathComponent())
                export = nil
            }
        }
        .alert("Não foi possível exportar", isPresented: Binding(get: { error != nil }, set: { if !$0 { error = nil } })) {
            Button("OK", role: .cancel) { error = nil }
        } message: { Text(error ?? "") }
    }

    private func exportCertificate(save: Bool) {
        do {
            let directory = try PPFResultFiles.tempDirectory().appendingPathComponent(UUID().uuidString, isDirectory: true)
            try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
            let url = directory.appendingPathComponent("certificado_primalidade.txt")
            try PPFResultFiles.writeText(certificate, to: url)
            export = PPFReportExport(url: url, save: save)
        } catch { self.error = error.localizedDescription }
    }
}

struct PPFReportExport: Identifiable {
    let id = UUID()
    let url: URL
    let save: Bool
}

struct PPFReportExportSheet: UIViewControllerRepresentable {
    let export: PPFReportExport
    let onFinish: (Bool) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        if export.save {
            let picker = UIDocumentPickerViewController(forExporting: [export.url], asCopy: true)
            picker.delegate = context.coordinator
            return picker
        }
        let share = UIActivityViewController(activityItems: [export.url], applicationActivities: nil)
        share.completionWithItemsHandler = { _, completed, _, _ in onFinish(completed) }
        return share
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator(onFinish: onFinish) }

    final class Coordinator: NSObject, UIDocumentPickerDelegate {
        let onFinish: (Bool) -> Void

        init(onFinish: @escaping (Bool) -> Void) { self.onFinish = onFinish }

        func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) { onFinish(false) }

        func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
            onFinish(!urls.isEmpty)
        }
    }
}

/// Renderiza o arquivo inteiro. O Quick Look pode limitar resultados muito extensos.
struct PPFDocumentPreview: UIViewControllerRepresentable {
    let url: URL
    let onFailure: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        let controller = UIViewController()
        let configuration = WKWebViewConfiguration()
        configuration.defaultWebpagePreferences.allowsContentJavaScript = true

        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.translatesAutoresizingMaskIntoConstraints = false
        webView.isOpaque = false
        webView.backgroundColor = .systemBackground
        controller.view.addSubview(webView)
        NSLayoutConstraint.activate([
            webView.leadingAnchor.constraint(equalTo: controller.view.leadingAnchor),
            webView.trailingAnchor.constraint(equalTo: controller.view.trailingAnchor),
            webView.topAnchor.constraint(equalTo: controller.view.topAnchor),
            webView.bottomAnchor.constraint(equalTo: controller.view.bottomAnchor)
        ])
        context.coordinator.webView = webView
        webView.navigationDelegate = context.coordinator
        context.coordinator.load(url)
        return controller
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {
        context.coordinator.load(url)
    }

    func makeCoordinator() -> Coordinator {
        Coordinator(onFailure: onFailure)
    }

    final class Coordinator: NSObject, WKNavigationDelegate {
        let onFailure: () -> Void
        init(onFailure: @escaping () -> Void) { self.onFailure = onFailure }
        func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) { if (error as NSError).code != NSURLErrorCancelled { onFailure() } }
        func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) { if (error as NSError).code != NSURLErrorCancelled { onFailure() } }
        func webViewWebContentProcessDidTerminate(_ webView: WKWebView) { onFailure() }
        weak var webView: WKWebView?
        private var loadedURL: URL?

        func load(_ url: URL) {
            guard loadedURL != url, let webView else { return }
            loadedURL = url
            webView.loadFileURL(
                url,
                allowingReadAccessTo: url.deletingLastPathComponent()
            )
        }
    }
}


/// Native presentation for generated results; no WebView required.
/// Pagination preserves the full report.
private struct PPFPlainReportText: View {
    private let text: NSString
    private let boundaries: [Int]
    @State private var page = 0
    init(text: String) {
        let source = text as NSString
        self.text = source
        var positions = [0]
        var start = 0
        while start < source.length {
            var end = min(source.length, start + 24000)
            if end < source.length {
                let last = source.character(at: end - 1)
                if last >= 0xD800 && last <= 0xDBFF { end -= 1 }
            }
            positions.append(end); start = end
        }
        if positions.count == 1 { positions.append(0) }
        boundaries = positions
    }
    var body: some View {
        let current = min(max(0, page), boundaries.count - 2)
        VStack(spacing: 8) {
            if boundaries.count > 2 {
                HStack {
                    Button("Anterior") { page = max(0, current - 1) }.disabled(current == 0)
                    Spacer()
                    Text("\(current + 1) / \(boundaries.count - 1)").font(.caption.monospacedDigit())
                    Spacer()
                    Button("Próxima") { page = min(boundaries.count - 2, current + 1) }.disabled(current + 2 >= boundaries.count)
                }.padding(.horizontal).frame(minHeight: 44)
            }
            ScrollView {
                Text(text.substring(with: NSRange(location: boundaries[current], length: boundaries[current+1] - boundaries[current])))
                    .font(.system(.body, design: .monospaced)).textSelection(.enabled)
                    .frame(maxWidth: .infinity, alignment: .leading).padding()
            }.id(current)
        }
    }
}
