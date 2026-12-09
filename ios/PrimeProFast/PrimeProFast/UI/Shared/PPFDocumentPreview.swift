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
    @State private var plainText = false

    var body: some View {
        NavigationStack {
            Group {
                if plainText { PPFPlainReportText(text: report.text) }
                else { PPFDocumentPreview(url: report.url, onFailure: { plainText = true }) }
            }
                .navigationTitle(report.title)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        if preparing {
                            ProgressView().accessibilityLabel("Preparando PDF")
                        } else {
                            Menu {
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
                                Label("PDF", systemImage: "doc")
                            }
                        }
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        HStack {
                            Button(plainText ? "HTML" : "Ler em texto") { plainText.toggle() }
                            Button("Fechar") { dismiss() }.disabled(preparing)
                        }
                    }
                }
        }
        .sheet(item: $export) { item in
            PPFReportExportSheet(export: item) { _ in export = nil }
        }
        .alert("Falha ao preparar PDF", isPresented: Binding(
            get: { errorMessage != nil }, set: { if !$0 { errorMessage = nil } }
        )) {
            Button("OK", role: .cancel) { errorMessage = nil }
        } message: {
            Text(errorMessage ?? "")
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


/// Created only after a failure or an explicit user request, never in parallel
/// with the normal HTML presentation. Pagination preserves the full report.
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
