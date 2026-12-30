import SwiftUI

@MainActor
extension AppState {
  /// Espelha `salvarResultadoTemporario` + `openFileWithHtmlViewer`.
  func saveTemporaryResultAndOpenViewer(
    _ content: String,
    prefix: String,
    statusMessage: Binding<String>? = nil
  ) {
    statusMessage?.wrappedValue = "Preparando arquivo do resultado..."
    Task { @MainActor in
      do {
        let url = try await Task.detached(priority: .userInitiated) {
          try PPFResultFiles.writeTemporaryResult(content, prefix: prefix)
        }.value
        trackTemporaryResult(url)
        statusMessage?.wrappedValue = "Resultado gerado com sucesso! Abrindo visualizador..."
        let parts = PPFResultFiles.splitCertificate(content)
        presentDocumentPreview(url, title: PPFResultFiles.titleForPrefix(prefix), text: parts.text, certificate: parts.certificate)
      } catch {
        statusMessage?.wrappedValue = "Não foi possível preparar o arquivo do resultado. Tente novamente."
      }
    }
  }

  /// Abre arquivo já gravado (ex.: primos_temp_… do intervalo).
  func openExistingResultViewer(
    url: URL,
    title: String,
    text: String,
    statusMessage: Binding<String>? = nil
  ) {
    trackTemporaryResult(url)
    statusMessage?.wrappedValue = "Resultado gerado com sucesso! Abrindo visualizador..."
    let certificate = (try? PPFResultFiles.certificateFromReport(at: url)) ?? ""
    presentDocumentPreview(url, title: title, text: text, certificate: certificate)
  }

  private func presentDocumentPreview(_ url: URL, title: String, text: String, certificate: String = "") {
    documentReport = PPFReport(url: url, title: title, text: text, certificate: certificate)
    showDocumentPreview = true
  }

  func trackTemporaryResult(_ url: URL) {
    if !temporaryResultFiles.contains(url) {
      temporaryResultFiles.append(url)
    }
  }
}
