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

    private var cards: [MenuCard] {
        [
            MenuCard(title: "Primos por Intervalo", emoji: "📊", description: "Liste primos até um limite ou entre dois valores.") { AnyView(IntervalPrimesView()) },
            MenuCard(title: "Primos Especiais", emoji: "✨", description: "Gêmeos, Sophie Germain, Fermat e mais.") { AnyView(SpecialPrimesView()) },
            MenuCard(title: "Primos Aleatórios", emoji: "🎲", description: "Gere primos com o tamanho escolhido.") { AnyView(RandomPrimesView()) },
            MenuCard(title: "Conjectura de Legendre", emoji: "📐", description: "Explore a conjectura de Legendre.") { AnyView(LegendreView()) },
            MenuCard(title: "Números de Mersenne", emoji: "🔷", description: "Números da forma 2^p − 1.") { AnyView(MersenneView()) },
            MenuCard(title: "Números Perfeitos", emoji: "💎", description: "Números iguais à soma dos divisores próprios.") { AnyView(PerfectNumbersView()) },
            MenuCard(title: "Segurança Digital", emoji: "🔐", description: "Chaves RSA, hashes e assinaturas.") { AnyView(SecurityView()) },
            MenuCard(title: "Teste de Primalidade", emoji: "🔍", description: "Analise inteiros e expressões.") { AnyView(PrimeTestView()) },
            MenuCard(title: "Estatísticas", emoji: "📈", description: "Conte e compare a distribuição dos primos.") { AnyView(StatisticsView()) },
            MenuCard(title: "Jogo dos Primos", emoji: "🎯", description: "Combine peças e forme somas primas.") { AnyView(PrimeMatchView()) },
            MenuCard(title: "Trilha dos Primos", emoji: "🧩", description: "Acumule iguais e descubra somas primas.") { AnyView(PrimeChainView()) }
        ]
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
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
        let valid = sections.filter { $0.count == 2 }
        let navigation = valid.enumerated().map { index, section in
            "<a href='#secao\(index)'>\(section[0])</a>"
        }.joined()
        let body = valid.enumerated().map { index, section in
            "<section id='secao\(index)'><h2>\(section[0])</h2>\(section[1])</section>"
        }.joined()
        view.loadHTMLString("""
            <!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
            :root{color-scheme:light dark;--paper:#fff;--ink:#203047;--muted:#506079;--line:#dce4ec;--accent:#156d64;--example:#eef8f5;--nav:#f1f5f9}
            @media(prefers-color-scheme:dark){:root{--paper:#171d26;--ink:#edf2f7;--muted:#b8c4d1;--line:#3a4658;--accent:#76d5bf;--example:#243b36;--nav:#26313e}}
            *{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:var(--paper);color:var(--ink);font:16px/1.65 system-ui,sans-serif;overflow-wrap:break-word}
            main{max-width:46rem;margin:auto;padding:20px 18px 32px}h2{font-size:1.22rem;line-height:1.35;margin:0 0 12px;color:var(--accent)}
            p{margin:0 0 12px}ul,ol{padding-left:1.35rem;margin:0 0 12px}li{margin:7px 0}section{padding:22px 0;border-bottom:1px solid var(--line);scroll-margin-top:12px}
            nav{background:var(--nav);border:1px solid var(--line);border-radius:12px;padding:12px 16px}nav strong{display:block;margin-bottom:4px}nav a{display:block;color:var(--accent);padding:6px 0;text-decoration:underline;text-underline-offset:3px}
            .exemplo{background:var(--example);padding:12px 14px;border-left:3px solid var(--accent);border-radius:6px;margin:12px 0}details{border:1px solid var(--line);border-radius:9px;padding:12px 14px;margin-top:10px}summary{cursor:pointer;color:var(--accent);font-weight:600}details p{margin:12px 0 0}
            </style></head><body><main><nav aria-label="Conteúdo da aula"><strong>Nesta aula</strong>\(navigation)</nav>\(body)</main></body></html>
            """, baseURL: nil)
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}
}
