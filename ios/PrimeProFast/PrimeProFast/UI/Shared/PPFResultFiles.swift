import Foundation
import CoreText
import UIKit

struct PPFReport: Sendable {
    let url: URL
    let title: String
    let text: String
    let certificate: String

    init(url: URL, title: String, text: String, certificate: String = "") {
        self.url = url; self.title = title; self.text = text; self.certificate = certificate
    }
}

/// Prepara relatórios e arquivos temporários para visualização ou exportação.
enum PPFResultFiles {
    static let tempSubfolder = "temp_primos"
    static let randomHistoryPrefix = "primos_aleatorios_bits_"
    private static let certificateBegin = "--- PPF-CERTIFICATE-V1-BEGIN ---"
    private static let certificateEnd = "--- PPF-CERTIFICATE-V1-END ---"

    static func splitCertificate(_ report: String) -> (text: String, certificate: String) {
        guard let start = report.range(of: certificateBegin),
              let end = report.range(of: certificateEnd, range: start.upperBound..<report.endIndex) else { return (report, "") }
        let head = report[..<start.lowerBound].trimmingCharacters(in: .whitespacesAndNewlines)
        let tail = report[end.upperBound...].trimmingCharacters(in: .whitespacesAndNewlines)
        return ((head + "\n\n" + tail).trimmingCharacters(in: .whitespacesAndNewlines),
                report[start.upperBound..<end.lowerBound].trimmingCharacters(in: .whitespacesAndNewlines))
    }

    static func certificateFromReport(at url: URL) throws -> String {
        guard isRandomReport(url) else { return "" }
        let content = try readUTF8(at: url)
        if url.pathExtension.lowercased() != "html" { return splitCertificate(content).certificate }
        guard let begin = content.range(of: "<template id=\"ppf-certificate\">"),
              let end = content.range(of: "</template>", range: begin.upperBound..<content.endIndex) else { return "" }
        return decodeReportHTML(String(content[begin.upperBound..<end.lowerBound]))
    }

    private static func decodeReportHTML(_ content: String) -> String {
        content.replacingOccurrences(of: "&lt;", with: "<")
            .replacingOccurrences(of: "&gt;", with: ">")
            .replacingOccurrences(of: "&quot;", with: "\"")
            .replacingOccurrences(of: "&#39;", with: "'")
            .replacingOccurrences(of: "&amp;", with: "&")
    }

    static func randomHistoryDirectory() throws -> URL {
        let documents = try FileManager.default.url(
            for: .documentDirectory, in: .userDomainMask, appropriateFor: nil, create: true
        )
        let directory = documents.appendingPathComponent("Historico dos Primos", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        return directory
    }

    private static func isRandomReport(_ url: URL) -> Bool {
        url.lastPathComponent.hasPrefix(randomHistoryPrefix)
            && ["html", "txt"].contains(url.pathExtension.lowercased())
    }

    /// The old build wrote full reports to tmp. Copy them verbatim; never erase
    /// the source or overwrite a different existing report.
    static func recoverRandomPrimeReports() throws {
        let directory = try randomHistoryDirectory()
        let source = try tempDirectory()
        let files = try FileManager.default.contentsOfDirectory(
            at: source, includingPropertiesForKeys: [.isRegularFileKey], options: [.skipsHiddenFiles]
        )
        var firstError: Error?
        for file in files where isRandomReport(file) {
            do {
                guard try file.resourceValues(forKeys: [.isRegularFileKey]).isRegularFile == true else { continue }
                let data = try Data(contentsOf: file)
                guard !data.isEmpty else { continue }
                let target = directory.appendingPathComponent(file.lastPathComponent)
                if FileManager.default.fileExists(atPath: target.path) {
                    guard try Data(contentsOf: target) == data else {
                        throw CocoaError(.fileWriteFileExists)
                    }
                } else {
                    try FileManager.default.copyItem(at: file, to: target)
                    guard try Data(contentsOf: target) == data else {
                        throw CocoaError(.fileWriteUnknown)
                    }
                }
            } catch {
                if firstError == nil { firstError = error }
            }
        }
        if let firstError { throw firstError }
    }

    static func randomHistoryURLs() throws -> [URL] {
        try FileManager.default.contentsOfDirectory(
            at: randomHistoryDirectory(), includingPropertiesForKeys: [.isRegularFileKey],
            options: [.skipsHiddenFiles]
        ).filter { isRandomReport($0) }.sorted {
            $0.lastPathComponent > $1.lastPathComponent
        }
    }

    static func deleteRandomHistoryReport(_ url: URL) throws {
        guard isRandomReport(url) else { throw CocoaError(.fileWriteUnknown) }
        let legacy = try tempDirectory().appendingPathComponent(url.lastPathComponent)
        // Prevent the previously recovered copy from appearing again on refresh.
        if FileManager.default.fileExists(atPath: legacy.path) {
            guard try Data(contentsOf: legacy) == Data(contentsOf: url) else {
                throw CocoaError(.fileWriteFileExists)
            }
            try FileManager.default.removeItem(at: legacy)
        }
        try FileManager.default.removeItem(at: url)
    }

    static func previewDirectory() throws -> URL {
        let directory = FileManager.default.temporaryDirectory.appendingPathComponent("visualizacoes_primos", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        return directory
    }

    static func clearPreviews(prefix: String? = nil) throws {
        let directory = try previewDirectory()
        for file in try FileManager.default.contentsOfDirectory(at: directory, includingPropertiesForKeys: nil) {
            if prefix == nil || file.lastPathComponent.hasPrefix(prefix! + "_") {
                try FileManager.default.removeItem(at: file)
            }
        }
    }

    static func isPreview(_ url: URL) -> Bool {
        url.deletingLastPathComponent().lastPathComponent == "visualizacoes_primos"
    }

    static func persistPreview(_ url: URL) throws -> URL {
        guard isPreview(url) else { return url }
        let destination = try randomHistoryDirectory().appendingPathComponent(url.lastPathComponent)
        if FileManager.default.fileExists(atPath: destination.path) { throw CocoaError(.fileWriteFileExists) }
        try FileManager.default.moveItem(at: url, to: destination)
        return destination
    }

    static func newIntervalPreviewURL(inicio: Int64, n: Int64) throws -> URL {
        try clearPreviews(prefix: "primos_intervalo")
        return try previewDirectory().appendingPathComponent("primos_intervalo_\(timestamp())_\(inicio)_a_\(n)_\(UUID().uuidString).txt")
    }

    static func intervalHistoryURLs() throws -> [URL] {
        try FileManager.default.contentsOfDirectory(at: randomHistoryDirectory(),
            includingPropertiesForKeys: [.isRegularFileKey], options: [.skipsHiddenFiles])
            .filter { $0.lastPathComponent.hasPrefix("primos_intervalo_") && $0.pathExtension == "txt" }
            .sorted { $0.lastPathComponent > $1.lastPathComponent }
    }

    static func randomHistoryText(at url: URL) throws -> String {
        let content = try readUTF8(at: url)
        guard url.pathExtension.lowercased() == "html" else { return splitCertificate(content).text }
        guard let start = content.range(of: "<pre id=\"raw\">"),
              let end = content.range(of: "</pre>", range: start.upperBound..<content.endIndex) else {
            throw CocoaError(.fileReadCorruptFile)
        }
        return decodeReportHTML(String(content[start.upperBound..<end.lowerBound]))
    }

    static func timestamp() -> String {
        let f = DateFormatter()
        f.locale = Locale(identifier: "pt_BR")
        f.dateFormat = "yyyyMMdd_HHmmss"
        return f.string(from: Date())
    }

    static func tempDirectory() throws -> URL {
        let base = FileManager.default.temporaryDirectory
        let dir = base.appendingPathComponent(tempSubfolder, isDirectory: true)
        try FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    static func extensionForPrefix(_ prefix: String) -> String {
        "html"
    }

    static func escapeHTML(_ value: String) -> String {
        value
            .replacingOccurrences(of: "&", with: "&amp;")
            .replacingOccurrences(of: "<", with: "&lt;")
            .replacingOccurrences(of: ">", with: "&gt;")
            .replacingOccurrences(of: "\"", with: "&quot;")
            .replacingOccurrences(of: "'", with: "&#39;")
    }

    static func titleForPrefix(_ prefix: String) -> String {
        if prefix.contains("primos_aleatorios") { return "Primos Aleatórios" }
        if prefix.contains("primos_especiais") { return "Primos Especiais" }
        if prefix.contains("conjectura_legendre") { return "Conjectura de Legendre" }
        if prefix.contains("mersenne") { return "Números de Mersenne" }
        if prefix.contains("perfeitos") { return "Números Perfeitos" }
        if prefix.contains("seguranca") || prefix.contains("criptografia") || prefix.contains("hash") || prefix.contains("assinatura") { return "Segurança Digital" }
        if prefix.contains("estatisticas") || prefix.contains("aproximacao") { return "Estatísticas" }
        if prefix.contains("primalidade") { return "Teste de Primalidade" }
        if prefix.contains("intervalo") || prefix.contains("primos_temp") { return "Primos por Intervalo" }
        return "Resultado"
    }

    static func writePDF(_ report: PPFReport) throws -> URL {
        let directory = try tempDirectory().appendingPathComponent(UUID().uuidString, isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let url = directory.appendingPathComponent("PrimeProFast - \(report.title).pdf")
        let page = CGRect(x: 0, y: 0, width: 595, height: 842)
        let body = CGRect(x: 42, y: 46, width: page.width - 84, height: page.height - 147)
        let format = UIGraphicsPDFRendererFormat()
        format.documentInfo = [kCGPDFContextTitle as String: report.title,
                               kCGPDFContextCreator as String: "PrimeProFast"]
        let renderer = UIGraphicsPDFRenderer(bounds: page, format: format)
        let lineLayout = NSMutableParagraphStyle()
        lineLayout.lineBreakMode = .byCharWrapping
        lineLayout.lineSpacing = 3
        let bodyText = NSAttributedString(string: report.text, attributes: [
            .font: UIFont.monospacedSystemFont(ofSize: 10, weight: .regular),
            .foregroundColor: UIColor(red: 0.10, green: 0.15, blue: 0.20, alpha: 1),
            .paragraphStyle: lineLayout
        ])
        let framesetter = CTFramesetterCreateWithAttributedString(bodyText as CFAttributedString)
        let path = CGPath(rect: body, transform: nil)
        guard let logoURL = Bundle.main.url(forResource: "AppIcon-1024", withExtension: "png"),
              let logo = UIImage(contentsOfFile: logoURL.path) else {
            throw CocoaError(.fileReadNoSuchFile)
        }
        let titleStyle: [NSAttributedString.Key: Any] = [
            .font: UIFont.systemFont(ofSize: 18, weight: .bold), .foregroundColor: UIColor.black
        ]
        let noteStyle: [NSAttributedString.Key: Any] = [
            .font: UIFont.systemFont(ofSize: 11), .foregroundColor: UIColor.darkGray
        ]
        var offset = 0
        var pageNumber = 0

        try renderer.writePDF(to: url) { context in
            repeat {
                pageNumber += 1
                context.beginPage()
                logo.draw(in: CGRect(x: 42, y: 34, width: 44, height: 44))
                ("PrimeProFast" as NSString).draw(at: CGPoint(x: 98, y: 36), withAttributes: titleStyle)
                (report.title as NSString).draw(at: CGPoint(x: 98, y: 60), withAttributes: noteStyle)
                ("PrimeProFast  |  Página \(pageNumber)" as NSString)
                    .draw(at: CGPoint(x: 42, y: 810), withAttributes: noteStyle)

                guard offset < bodyText.length else { break }
                let frame = CTFramesetterCreateFrame(framesetter, CFRange(location: offset, length: 0), path, nil)
                let visible = CTFrameGetVisibleStringRange(frame)
                guard visible.length > 0 else { break }
                let graphics = context.cgContext
                graphics.saveGState()
                graphics.translateBy(x: 0, y: page.height)
                graphics.scaleBy(x: 1, y: -1)
                graphics.textMatrix = .identity
                CTFrameDraw(frame, graphics)
                graphics.restoreGState()
                offset = visible.location + visible.length
            } while offset < bodyText.length
        }
        guard offset == bodyText.length else {
            try? FileManager.default.removeItem(at: url)
            throw CocoaError(.fileWriteUnknown)
        }
        return url
    }

    static func typeForPrefix(_ prefix: String) -> String {
        let normalized = prefix.replacingOccurrences(of: "_", with: " ").trimmingCharacters(in: .whitespacesAndNewlines)
        return normalized.isEmpty ? "Relatório gerado" : normalized
    }

    static func makeResultHTML(title: String, result: String, type: String) -> String {
        let generatedAtFormatter = DateFormatter()
        generatedAtFormatter.locale = Locale(identifier: "pt_BR")
        generatedAtFormatter.dateFormat = "dd/MM/yyyy HH:mm"
        let generatedAt = generatedAtFormatter.string(from: Date())
        let count = NumberFormatter.localizedString(from: NSNumber(value: result.count), number: .decimal)
        return """
        <!DOCTYPE html>
        <html lang="pt-BR">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <title>\(escapeHTML(title)) - PrimeProFast</title>
          <style>
            :root { color-scheme: light dark; --bg:#f6f8fb; --bg2:#e8eff7; --surface:#ffffff; --surface-2:#f7fafc; --text:#142033; --muted:#5c697a; --border:#d6e1ec; --brand:#1d4e89; --accent:#2e7d6f; --code:#0f1720; --code-text:#e8edf3; }
            @media (prefers-color-scheme: dark) { :root { --bg:#0e131a; --bg2:#161e29; --surface:#1a222e; --surface-2:#202a39; --text:#eef3f8; --muted:#aab6c5; --border:#364458; --code:#0b1118; --code-text:#edf4fb; } }
            * { box-sizing: border-box; }
            body { margin:0; min-height:100vh; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif; color:var(--text); background:linear-gradient(180deg,var(--bg),var(--bg2)); }
            .progress { position:fixed; top:0; left:0; right:0; height:4px; z-index:10; }
            .progress span { display:block; width:0%; height:100%; background:linear-gradient(90deg,var(--brand),var(--accent)); }
            .shell { width:min(1100px,100%); margin:0 auto; padding:18px; }
            .hero { background:linear-gradient(135deg,var(--brand),#266276,var(--accent)); color:white; border-radius:8px; padding:22px; box-shadow:0 12px 28px rgba(15,23,42,.18); }
            .brand { font-size:.78rem; font-weight:700; letter-spacing:.08em; text-transform:uppercase; opacity:.82; }
            h1 { margin:.35rem 0 .25rem; font-size:clamp(1.45rem,4vw,2.4rem); line-height:1.08; }
            .subtitle { margin:0; color:rgba(255,255,255,.86); }
            .meta { display:flex; flex-wrap:wrap; gap:8px; margin-top:16px; }
            .chip { border:1px solid rgba(255,255,255,.28); background:rgba(255,255,255,.12); color:white; border-radius:999px; padding:7px 10px; font-size:.86rem; }
            .panel { margin-top:14px; border:1px solid var(--border); background:var(--surface); border-radius:8px; overflow:hidden; box-shadow:0 8px 20px rgba(15,23,42,.08); }
            .panel-head { display:flex; gap:12px; align-items:center; justify-content:space-between; padding:14px 16px; border-bottom:1px solid var(--border); background:var(--surface-2); }
            .panel-title { font-weight:700; }
            button { border:1px solid var(--border); background:var(--surface); color:var(--text); border-radius:8px; padding:9px 12px; font-weight:700; }
            pre { margin:0; padding:16px; background:var(--code); color:var(--code-text); overflow:auto; white-space:pre-wrap; overflow-wrap:anywhere; word-break:break-word; font:13px/1.55 'SFMono-Regular',Consolas,'Liberation Mono',monospace; }
            .footer { color:var(--muted); text-align:center; padding:16px 8px 4px; font-size:.86rem; }
            @media (max-width:600px) { .shell { padding:10px; } .hero { padding:18px; } .panel-head { align-items:flex-start; flex-direction:column; } button { width:100%; } pre { font-size:12px; padding:13px; } }
          </style>
        </head>
        <body>
          <div class="progress"><span id="progress"></span></div>
          <main class="shell">
            <header class="hero">
              <div class="brand">PrimeProFast</div>
              <h1>\(escapeHTML(title))</h1>
              <p class="subtitle">\(escapeHTML(type))</p>
              <div class="meta">
                <span class="chip">Gerado em \(escapeHTML(generatedAt))</span>
                <span class="chip">\(escapeHTML(count)) caracteres</span>
              </div>
            </header>
            <section class="panel">
              <div class="panel-head">
                <div class="panel-title">Resultado completo</div>
                <button type="button" onclick="copyResult()">Copiar resultado</button>
              </div>
              <pre id="raw">\(escapeHTML(result))</pre>
            </section>
            <div class="footer">PrimeProFast - visualização otimizada para leitura, seleção e compartilhamento</div>
          </main>
          <script>
            window.addEventListener('scroll', () => {
              const scrollTop = window.pageYOffset || document.documentElement.scrollTop;
              const scrollHeight = document.documentElement.scrollHeight - window.innerHeight;
              const scrollPercent = scrollHeight > 0 ? (scrollTop / scrollHeight) * 100 : 100;
              document.getElementById('progress').style.width = scrollPercent + '%';
            });
            function copyResult() { const text = document.getElementById('raw').innerText; if (navigator.clipboard) { navigator.clipboard.writeText(text); } }
          </script>
        </body>
        </html>
        """
    }

    @discardableResult
    static func writeText(_ content: String, to url: URL) throws -> URL {
        try content.write(to: url, atomically: true, encoding: .utf8)
        return url
    }

    /// `salvarResultadoTemporario` — cache/temp_primos/{prefix}_{timestamp}.html
    static func writeTemporaryResult(_ content: String, prefix: String) throws -> URL {
        let parts = splitCertificate(content)
        let plain = !prefix.hasPrefix("tutorial_") && parts.text.utf8.count > 500_000
        let ext = plain ? "txt" : extensionForPrefix(prefix)
        let name = "\(prefix)_\(timestamp())_\(UUID().uuidString).\(ext)"
        let directory: URL
        if prefix == "primos_aleatorios_bits" {
            // Separate from the legacy temp folder so recovery never saves new previews.
            try clearPreviews(prefix: prefix)
            directory = try previewDirectory()
        } else {
            directory = try tempDirectory()
        }
        let url = directory.appendingPathComponent(name)
        let finalContent: String
        if prefix.hasPrefix("tutorial_") || plain {
            finalContent = content
        } else {
            let html = makeResultHTML(title: titleForPrefix(prefix), result: parts.text, type: typeForPrefix(prefix))
            finalContent = parts.certificate.isEmpty ? html : html.replacingOccurrences(of: "</body>", with:
                "<template id=\"ppf-certificate\">\(escapeHTML(parts.certificate))</template></body>")
        }
        return try writeText(finalContent, to: url)
    }

    /// Arquivo temporário para primos gigantes (job nativo / RSA).
    static func createTempGiganticPrimesFile(prefix: String = "primos_gigantes_") throws -> URL {
        let name = "\(prefix)\(timestamp()).txt"
        let url = try tempDirectory().appendingPathComponent(name)
        FileManager.default.createFile(atPath: url.path, contents: nil)
        return url
    }

    /// Botão “Calcular e Mostrar na Tela” — `primos_temp_{timestamp}.html`
    static func writeIntervalTempViewFile(_ content: String) throws -> URL {
        let plain = content.utf8.count > 500_000
        let name = "primos_temp_\(timestamp())_\(UUID().uuidString).\(plain ? "txt" : "html")"
        let url = try tempDirectory().appendingPathComponent(name)
        let finalContent = plain ? content : makeResultHTML(title: "Primos por Intervalo", result: content, type: "primos temp")
        return try writeText(finalContent, to: url)
    }

    static func writeIntervalTextExport(_ content: String, n: Int64, inicio: Int64 = 1) throws -> URL {
        let range = inicio == 1 ? "\(n)" : "\(inicio)_a_\(n)"
        let name = "primos_\(range)_\(timestamp()).txt"
        let directory = try tempDirectory().appendingPathComponent(UUID().uuidString, isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let url = directory.appendingPathComponent(name)
        return try writeText(content, to: url)
    }

    static func readUTF8(at url: URL) throws -> String {
        try String(contentsOf: url, encoding: .utf8)
    }

    /// Mesmo padrão do Android: relatório + bloco com decimais completos do arquivo.
    static func appendFullDecimals(from fileURL: URL, to report: String) -> String {
        do {
            let decimals = try readUTF8(at: fileURL)
                .trimmingCharacters(in: .whitespacesAndNewlines)
            guard !decimals.isEmpty else {
                return report + "\n\n--- PRIMOS (DECIMAL COMPLETO) ---\n(arquivo sem conteúdo)\n"
            }
            return """
            \(report)

            ==========================================
            PRIMOS GERADOS - DECIMAL COMPLETO
            ==========================================
            \(decimals)
            """
        } catch {
            return report + "\n\n--- PRIMOS (DECIMAL COMPLETO) ---\n(erro ao ler arquivo: \(error.localizedDescription))\n"
        }
    }

    static func purgeOldTemporaryResults() {
        guard let dir = try? tempDirectory() else { return }
        guard let items = try? FileManager.default.contentsOfDirectory(
            at: dir,
            includingPropertiesForKeys: nil
        ) else { return }
        for item in items {
            try? FileManager.default.removeItem(at: item)
        }
    }
}
