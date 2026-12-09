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
        presentDocumentPreview(url, title: PPFResultFiles.titleForPrefix(prefix), text: content)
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
    presentDocumentPreview(url, title: title, text: text)
  }

  private func presentDocumentPreview(_ url: URL, title: String, text: String) {
    documentReport = PPFReport(url: url, title: title, text: text)
    showDocumentPreview = true
  }

  func trackTemporaryResult(_ url: URL) {
    if !temporaryResultFiles.contains(url) {
      temporaryResultFiles.append(url)
    }
  }
}
