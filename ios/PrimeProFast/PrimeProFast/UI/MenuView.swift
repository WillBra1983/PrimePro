import SwiftUI
import WebKit

private struct MenuCard: Identifiable {
    var id: String { title }
    let title: String
    let emoji: String
    let description: String
    let destination: () -> AnyView
    var isArcade: Bool { title == "Corrida Prima" || title == "Resgate Espacial" }
}

struct MenuView: View {
    @EnvironmentObject private var appState: AppState
    @State private var selectedGuide: MenuCard?
    @State private var selectedArcade: MenuCard?
    @State private var unityError: String?

    private var cards: [MenuCard] {
        [
            MenuCard(title: "Primos por Intervalo", emoji: "📊", description: "Liste todos os primos até N.") { AnyView(IntervalPrimesView()) },
            MenuCard(title: "Primos Especiais", emoji: "✨", description: "Gêmeos, Sophie Germain, Fermat e mais.") { AnyView(SpecialPrimesView()) },
            MenuCard(title: "Primos Aleatórios", emoji: "🎲", description: "Gere primos com o tamanho escolhido.") { AnyView(RandomPrimesView()) },
            MenuCard(title: "Conjectura de Legendre", emoji: "📐", description: "Explore a conjectura de Legendre.") { AnyView(LegendreView()) },
            MenuCard(title: "Números de Mersenne", emoji: "🔷", description: "Números da forma 2^p − 1.") { AnyView(MersenneView()) },
            MenuCard(title: "Números Perfeitos", emoji: "💎", description: "Números iguais à soma dos divisores próprios.") { AnyView(PerfectNumbersView()) },
            MenuCard(title: "Segurança Digital", emoji: "🔐", description: "Chaves RSA, hashes e assinaturas.") { AnyView(SecurityView()) },
            MenuCard(title: "Teste de Primalidade", emoji: "🔍", description: "Analise inteiros e expressões.") { AnyView(PrimeTestView()) },
            MenuCard(title: "Estatísticas", emoji: "📈", description: "Conte e compare a distribuição dos primos.") { AnyView(StatisticsView()) },
            MenuCard(title: "Jogo dos Primos", emoji: "🎯", description: "Combine peças e forme somas primas.") { AnyView(PrimeMatchView()) },
            MenuCard(title: "Corrida Prima", emoji: "🚗", description: "Dirija em primeira pessoa e dispute o melhor tempo.") { AnyView(PrimeCockpitView()) },
            MenuCard(title: "Resgate Espacial", emoji: "🚀", description: "Atire em compostos e resgate primos.") { AnyView(PrimeArcadeView(mode: .shooter)) }
        ]
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                ForEach([("Manhattan 3D", "city"), ("Prólogo terrestre 3D", "earth"), ("Campanha espacial 3D", "space")], id: \.1) { game in
                    Button { openUnity(game.1) } label: {
                        HStack {
                            Text(game.1 == "space" ? "🚀" : "🚗").font(.largeTitle)
                            VStack(alignment: .leading) {
                                Text(game.0).font(.headline)
                                Text("Campanha Unity · direção e combate 3D").font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                        }.padding(12).frame(maxWidth: .infinity)
                    }.buttonStyle(.plain)
                        .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 8))
                }
                ForEach(cards) { card in
                    HStack(spacing: 4) {
                        Group {
                            if card.isArcade {
                                Button { selectedArcade = card } label: { cardLabel(card) }
                            } else {
                                NavigationLink {
                                    card.destination()
                                } label: { cardLabel(card) }
                            }
                        }
                        .buttonStyle(.plain)
                        Button {
                            selectedGuide = card
                        } label: {
                            Image(systemName: "info.circle")
                                .font(.title3)
                                .frame(width: 44, height: 44)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel("Tutorial de \(card.title)")
                    }
                    .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 8))
                }
                Text(buildDescription)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .padding(.bottom, 16)
                    .accessibilityLabel(buildDescription)
            }
            .padding()
        }
        .background(PPFTheme.background(appState.darkMode))
        .alert("Campanha 3D", isPresented: Binding(get: { unityError != nil }, set: { if !$0 { unityError = nil } })) {
            Button("Entendi", role: .cancel) { unityError = nil }
        } message: { Text(unityError ?? "") }
        .onReceive(NotificationCenter.default.publisher(for: Notification.Name("PPFUnityReturned"))) { _ in
            if let window = nativeWindow { PrimeProFastAppDelegate.setRaceOrientation(false, in: window) }
        }
        .fullScreenCover(item: $selectedArcade) { card in
            NavigationStack { card.destination() }
                .interactiveDismissDisabled()
        }
        .sheet(item: $selectedGuide) { card in
            NavigationStack {
                Group {
                    if let sections = GuideContent.catalog[card.title] {
                        GuideContent(sections: sections)
                    } else {
                        Text("Guia indisponível.")
                    }
                }
                .navigationTitle(card.title)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { Button("Fechar") { selectedGuide = nil } }
            }
        }
    }

    private var nativeWindow: UIWindow? {
        UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }.first { $0.isKeyWindow }
    }

    private func openUnity(_ entry: String) {
        guard let window = nativeWindow else { unityError = "Não foi possível abrir a janela do jogo."; return }
        PrimeProFastAppDelegate.setRaceOrientation(true, in: window)
        DispatchQueue.main.async {
            if let error = PPFOpenUnity(entry, CommandLine.argc, CommandLine.unsafeArgv) {
                unityError = error
                PrimeProFastAppDelegate.setRaceOrientation(false, in: window)
            }
        }
    }

    private var buildDescription: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "?"
        let commit = Bundle.main.object(forInfoDictionaryKey: "PPFSourceCommit") as? String ?? "local"
        return "Versão \(version) · build \(build) · código \(commit.prefix(7))"
    }

    private func cardLabel(_ card: MenuCard) -> some View {
        HStack(spacing: 12) {
            Text(card.emoji).font(.largeTitle)
            VStack(alignment: .leading, spacing: 4) {
                Text(card.title).font(.headline)
                Text(card.description).font(.caption).foregroundStyle(.secondary)
            }
            Spacer(minLength: 0)
        }
        .padding(12)
        .contentShape(Rectangle())
    }
}

private struct GuideContent: UIViewRepresentable {
    let sections: [[String]]

    static let catalog: [String: [[String]]] = {
        guard let url = Bundle.main.url(forResource: "primeprofast-tutorials", withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return [:] }
        return (try? JSONDecoder().decode([String: [[String]]].self, from: data)) ?? [:]
    }()

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.defaultWebpagePreferences.allowsContentJavaScript = false
        let view = WKWebView(frame: .zero, configuration: configuration)
        let body = sections.compactMap { section -> String? in
            guard section.count == 2 else { return nil }
            return "<section><h2>\(section[0])</h2>\(section[1])</section>"
        }.joined()
        view.loadHTMLString("""
            <!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
            :root { color-scheme: light dark; }
            body { margin: 0 auto; max-width: 46rem; padding: 0 18px 24px;
                   font: -apple-system-body; line-height: 1.55; }
            h2 { font-size: 1.15em; margin: 0 0 8px; }
            p { margin: 0 0 10px; }
            section { padding: 18px 0; border-bottom: 1px solid rgba(128,128,128,.35); }
            .exemplo { padding: 8px 12px; border-left: 3px solid #2e7d6f; }
            </style></head><body>\(body)</body></html>
            """, baseURL: nil)
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}
}
