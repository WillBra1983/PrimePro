import SwiftUI
import WebKit
import UIKit

private struct MenuCard: Identifiable {
    var id: String { title }
    let title: String
    let formula: String
    let accent: UInt32
    let description: String
    let destination: () -> AnyView
    var isArcade: Bool { title == "Corrida Prima" || title == "Resgate Espacial" }
}

struct MenuView: View {
    @EnvironmentObject private var appState: AppState
    @State private var selectedGuide: MenuCard?
    @State private var selectedArcade: MenuCard?
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @AppStorage("ppf_education_language") private var educationLanguage = "pt-BR"

    private var groups: [(String, [MenuCard])] {
        [
            ("Calcular e analisar", [
                MenuCard(title: "Primos por Intervalo", formula: "2, 3, 5, 7", accent: 0x90CCFF, description: "Liste primos entre limites.") { AnyView(IntervalPrimesView()) },
                MenuCard(title: "Primos Aleatórios", formula: "101…011₂", accent: 0xB6EAC8, description: "Gere primos de vários tamanhos.") { AnyView(RandomPrimesView()) },
                MenuCard(title: "Teste de Primalidade", formula: "n ÷ p", accent: 0xBBD9FF, description: "Verifique e fatore números.") { AnyView(PrimeTestView()) },
                MenuCard(title: "Estatísticas", formula: "π(x)", accent: 0x83DEDF, description: "Conte e compare os primos.") { AnyView(StatisticsView()) }
            ]),
            ("Investigar", [
                MenuCard(title: "Primos Especiais", formula: "p, p + 2", accent: 0xE0B9F5, description: "Gêmeos, Fermat e outras famílias.") { AnyView(SpecialPrimesView()) },
                MenuCard(title: "Números de Mersenne", formula: "2ᵖ − 1", accent: 0xC3B8FF, description: "Explore os números de Mersenne.") { AnyView(MersenneView()) },
                MenuCard(title: "Números Perfeitos", formula: "6 = 1+2+3", accent: 0xFFD593, description: "Investigue a soma dos divisores.") { AnyView(PerfectNumbersView()) },
                MenuCard(title: "Conjectura de Legendre", formula: "n² … (n+1)²", accent: 0xF9B99D, description: "Primos entre quadrados.") { AnyView(LegendreView()) }
            ]),
            ("Aplicações", [
                MenuCard(title: "Segurança Digital", formula: "RSA", accent: 0x80DCC5, description: "RSA, criptografia, hashes e assinaturas.") { AnyView(SecurityView()) }
            ]),
            ("Jogos", [
                MenuCard(title: "Jogo dos Primos", formula: "2 + 3 = 5", accent: 0xA8E6AE, description: "Combine peças e forme somas primas.") { AnyView(PrimeMatchView()) },
                MenuCard(title: "Trilha dos Primos", formula: "2 · 3 · 5", accent: 0xB8D5FF, description: "Acumule peças e descubra somas primas.") { AnyView(PrimeChainView()) }
            ])
        ]
    }

    private func columns(for count: Int) -> [GridItem] {
        Array(repeating: GridItem(.flexible(minimum: 0), spacing: 10),
              count: dynamicTypeSize.isAccessibilitySize || count == 1 ? 1 : 2)
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                educationHeader
                ForEach(groups.indices, id: \.self) { index in
                    let group = groups[index]
                    VStack(alignment: .leading, spacing: 10) {
                        Text(EducationLocalization.group(group.0, language: educationLanguage))
                            .font(.title3.weight(.bold))
                            .foregroundStyle(PPFTheme.textPrimary(appState.darkMode))
                            .accessibilityAddTraits(.isHeader)
                        LazyVGrid(columns: columns(for: group.1.count), spacing: 10) {
                            ForEach(group.1) { card in
                                ZStack(alignment: .topTrailing) {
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
                                            .font(.system(size: 23, weight: .medium))
                                            .foregroundStyle(menuColor(card.accent))
                                            .frame(width: 44, height: 44)
                                            .background(menuColor(0x142A40), in: Circle())
                                            .overlay(Circle().strokeBorder(menuColor(card.accent).opacity(0.65), lineWidth: 1))
                                    }
                                    .buttonStyle(.plain)
                                    .accessibilityLabel(EducationLocalization.text("guide", fallback: "Guia", language: educationLanguage) + " · " + EducationLocalization.card(card.title, index: 0, fallback: card.title, language: educationLanguage))
                                    .padding(8)
                                }
                            }
                        }
                    }
                    .padding(.bottom, 6)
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
                .toolbar {
                    ToolbarItem(placement: .topBarLeading) {
                        NavigationLink("Educação") {
                            EducationIndexView(language: educationLanguage)
                        }
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        Button("Fechar") { selectedGuide = nil }
                    }
                }
            }
        }
    }

    private var educationHeader: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Spacer()
                Menu {
                    ForEach(EducationLocalization.codes, id: \.self) { code in
                        Button {
                            educationLanguage = code
                        } label: {
                            if educationLanguage == code {
                                Label(EducationLocalization.text("name", fallback: code, language: code), systemImage: "checkmark")
                            } else {
                                Text(EducationLocalization.text("name", fallback: code, language: code))
                            }
                        }
                    }
                } label: {
                    Label(EducationLocalization.text("name", fallback: "🇧🇷 Português", language: educationLanguage), systemImage: "chevron.down")
                        .font(.subheadline.weight(.semibold))
                        .padding(10)
                        .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 10))
                }
            }
            NavigationLink {
                EducationIndexView(language: educationLanguage)
            } label: {
                EducationHero(language: educationLanguage)
            }
            .buttonStyle(.plain)
            if educationLanguage != "pt-BR" {
                Text(EducationLocalization.text("notice", fallback: "Conteúdo em português", language: educationLanguage))
                    .font(.caption).foregroundStyle(.secondary)
            }
        }
    }
    private var buildDescription: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "?"
        let commit = Bundle.main.object(forInfoDictionaryKey: "PPFSourceCommit") as? String ?? "local"
        return "Versão \(version) · build \(build) · código \(commit.prefix(7))"
    }

    private func menuColor(_ rgb: UInt32) -> Color {
        Color(red: Double((rgb >> 16) & 255) / 255,
              green: Double((rgb >> 8) & 255) / 255,
              blue: Double(rgb & 255) / 255)
    }

    private func cardLabel(_ card: MenuCard) -> some View {
        let accent = menuColor(card.accent)
        return VStack(alignment: .leading, spacing: 0) {
            ZStack(alignment: .leading) {
                Canvas { context, size in
                    var grid = Path()
                    for x in stride(from: 0.0, to: Double(size.width), by: 18.0) {
                        grid.move(to: CGPoint(x: CGFloat(x), y: 0))
                        grid.addLine(to: CGPoint(x: CGFloat(x), y: size.height))
                    }
                    for y in stride(from: 0.0, to: Double(size.height), by: 18.0) {
                        grid.move(to: CGPoint(x: 0, y: CGFloat(y)))
                        grid.addLine(to: CGPoint(x: size.width, y: CGFloat(y)))
                    }
                    context.stroke(grid, with: .color(accent.opacity(0.12)), lineWidth: 1)
                    for scale in [0.54, 0.35] {
                        let radius = size.height * CGFloat(scale)
                        let rect = CGRect(x: size.width * 0.88 - radius, y: size.height * 0.40 - radius,
                                          width: radius * 2, height: radius * 2)
                        context.stroke(Path(ellipseIn: rect), with: .color(accent.opacity(0.33)), lineWidth: 1)
                    }
                }
                .accessibilityHidden(true)
                Text(card.formula)
                    .font(.system(size: 25, weight: .bold))
                    .foregroundStyle(accent)
                    .lineLimit(1)
                    .minimumScaleFactor(0.55)
                    .padding(.leading, 12)
                    .padding(.trailing, 52)
                    .accessibilityHidden(true)
            }
            .frame(height: 72)
            VStack(alignment: .leading, spacing: 5) {
                Text(EducationLocalization.card(card.title, index: 0, fallback: card.title, language: educationLanguage))
                    .font(.headline)
                    .foregroundStyle(.white)
                    .fixedSize(horizontal: false, vertical: true)
                Text(EducationLocalization.card(card.title, index: 1, fallback: card.description, language: educationLanguage))
                    .font(.subheadline)
                    .foregroundStyle(menuColor(0xD9E5EF))
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.horizontal, 12)
            .padding(.top, 8)
            Spacer(minLength: 6)
            HStack {
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(accent)
            }
            .padding(.horizontal, 12)
            .padding(.bottom, 12)
            .accessibilityHidden(true)
        }
        .frame(maxWidth: .infinity, minHeight: 188, alignment: .topLeading)
        .background(LinearGradient(colors: [menuColor(0x263F59), menuColor(0x102235)],
                                   startPoint: .topLeading, endPoint: .bottomTrailing))
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(accent.opacity(0.55), lineWidth: 1))
        .contentShape(RoundedRectangle(cornerRadius: 16))
        .accessibilityElement(children: .combine)
    }
}

private enum EducationLocalization {
    static let codes = ["pt-BR", "en", "fr", "es", "zh-Hans", "hi"]
    private static let catalog: [String: [String: Any]] = {
        guard let url = Bundle.main.url(forResource: "primeprofast-locales", withExtension: "json"),
              let data = try? Data(contentsOf: url),
              let raw = try? JSONSerialization.jsonObject(with: data) as? [String: [String: Any]] else { return [:] }
        return raw
    }()
    static func text(_ key: String, fallback: String, language: String) -> String {
        catalog[language]?[key] as? String ?? fallback
    }
    static func card(_ key: String, index: Int, fallback: String, language: String) -> String {
        guard let cards = catalog[language]?["cards"] as? [String: [String]],
              let data = cards[key], data.indices.contains(index) else { return fallback }
        return data[index]
    }
    static func group(_ title: String, language: String) -> String {
        let keys = ["Calcular e analisar":"calculate", "Investigar":"investigate", "Aplicações":"applications", "Jogos":"games"]
        return text(keys[title] ?? "", fallback: title, language: language)
    }
}

private struct EducationHero: View {
    let language: String
    var body: some View {
        ZStack(alignment: .bottomLeading) {
            GeometryReader { geometry in
                let safe = EducationLocalization.codes.contains(language) ? language : "pt-BR"
                if let url = Bundle.main.url(forResource: safe, withExtension: "jpg", subdirectory: "education-covers"),
                   let photo = UIImage(contentsOfFile: url.path) {
                    Image(uiImage: photo).resizable().scaledToFill()
                        .frame(width: geometry.size.width, height: geometry.size.height).clipped()
                } else {
                    LinearGradient(colors: [Color(red: 0.21, green: 0.33, blue: 0.43),
                                             Color(red: 0.06, green: 0.13, blue: 0.21)],
                                   startPoint: .topLeading, endPoint: .bottomTrailing)
                }
            }
            LinearGradient(stops: [.init(color: .clear, location: 0),
                                   .init(color: .black.opacity(0.35), location: 0.45),
                                   .init(color: Color(red: 0.04, green: 0.09, blue: 0.15).opacity(0.96), location: 1)],
                           startPoint: .top, endPoint: .bottom)
            HStack(alignment: .bottom, spacing: 12) {
                VStack(alignment: .leading, spacing: 5) {
                    Text(EducationLocalization.text("education", fallback: "Educação", language: language))
                        .font(.title.bold()).foregroundStyle(Color(red: 1, green: 0.84, blue: 0.58))
                    Text(EducationLocalization.text("subtitle", fallback: "Conheça tudo sobre os números primos.", language: language))
                        .font(.body.weight(.medium)).foregroundStyle(.white)
                }
                .shadow(color: .black.opacity(0.8), radius: 2, y: 1)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").foregroundStyle(Color(red: 1, green: 0.84, blue: 0.58))
            }
            .padding(18)
        }
        .frame(minHeight: 195)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .contentShape(RoundedRectangle(cornerRadius: 16))
        .accessibilityElement(children: .combine)
    }
}
private struct EducationCatalog: Decodable {
    struct Module: Decodable, Identifiable {
        var id: String { title }
        let title: String
        let lessons: [Lesson]
    }
    struct Lesson: Decodable, Identifiable {
        var id: String { title }
        let title: String
        let body: String
        let question: String
        let answer: String
        let experiment: String
    }
    let modules: [Module]
    let sources: [String]
    static func load(language: String) -> EducationCatalog? {
        let safe = EducationLocalization.codes.contains(language) ? language : "pt-BR"
        let resource = safe == "pt-BR" ? Bundle.main.url(forResource: "primeprofast-education", withExtension: "json") :
            Bundle.main.url(forResource: safe, withExtension: "json", subdirectory: "education-catalogs")
        guard let url = resource,
              let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(EducationCatalog.self, from: data)
    }
}
private struct EducationIndexView: View {
    let language: String
    var body: some View {
        if let url = Bundle.main.url(forResource: "educacao", withExtension: "html", subdirectory: "education-interactive") {
            EducationInteractiveView(documentURL: url, language: language)
                .navigationTitle(EducationLocalization.text("education", fallback: "Educação", language: language))
                .navigationBarTitleDisplayMode(.inline)
                .toolbarBackground(educationColor(0x172D42), for: .navigationBar)
                .toolbarBackground(.visible, for: .navigationBar)
                .toolbarColorScheme(.dark, for: .navigationBar)
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        NavigationLink {
                            EducationNativeIndexView(language: language)
                        } label: {
                            Text(EducationLocalization.text("native_examples", fallback: "Exemplos", language: language))
                        }
                    }
                }

        } else {
            EducationNativeIndexView(language: language)
        }
    }
}
private struct EducationInteractiveView: UIViewRepresentable {
    let documentURL: URL
    let language: String
    private static let progressKey = "ppf_education_progress_v2"
    func makeCoordinator() -> Coordinator { Coordinator() }
    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.websiteDataStore = .default()
        configuration.defaultWebpagePreferences.allowsContentJavaScript = true
        let progress = UserDefaults.standard.string(forKey: Self.progressKey) ?? ""
        func jsString(_ value: String) -> String {
            guard let data = try? JSONEncoder().encode(value),
                  let text = String(data: data, encoding: .utf8) else { return "\"\"" }
            return text
        }
        let bootstrap = "window.PPF_EMBEDDED=true;window.PPF_INITIAL_LANGUAGE=\(jsString(language));window.PPF_INITIAL_STATE=\(jsString(progress));"
        let controller = configuration.userContentController
        controller.addUserScript(WKUserScript(source: bootstrap, injectionTime: .atDocumentStart, forMainFrameOnly: true))
        controller.add(context.coordinator, name: "ppfEducation")
        let view = WKWebView(frame: .zero, configuration: configuration)
        context.coordinator.web = view
        context.coordinator.documentURL = documentURL
        view.navigationDelegate = context.coordinator
        view.uiDelegate = context.coordinator
        view.loadFileURL(documentURL, allowingReadAccessTo: documentURL)
        return view
    }
    func updateUIView(_ view: WKWebView, context: Context) {}
    static func dismantleUIView(_ view: WKWebView, coordinator: Coordinator) {
        view.configuration.userContentController.removeScriptMessageHandler(forName: "ppfEducation")
        view.navigationDelegate = nil
        view.uiDelegate = nil
        view.stopLoading()
    }
    final class Coordinator: NSObject, WKNavigationDelegate, WKUIDelegate, WKScriptMessageHandler {
        weak var web: WKWebView?
        var documentURL: URL?
        func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction,
                     decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            guard let url = navigationAction.request.url else { decisionHandler(.cancel); return }
            if url.absoluteString == "about:blank" || (url.isFileURL && url.standardizedFileURL == documentURL?.standardizedFileURL) {
                decisionHandler(.allow)
            } else {
                if navigationAction.navigationType == .linkActivated, url.scheme == "https" {
                    UIApplication.shared.open(url)
                }
                decisionHandler(.cancel)
            }
        }
        func webView(_ webView: WKWebView, runJavaScriptConfirmPanelWithMessage message: String,
                     initiatedByFrame frame: WKFrameInfo, completionHandler: @escaping (Bool) -> Void) {
            guard frame.isMainFrame, let root = webView.window?.rootViewController else { completionHandler(false); return }
            var presenter = root
            while let presented = presenter.presentedViewController { presenter = presented }
            let alert = UIAlertController(title: nil, message: message, preferredStyle: .alert)
            alert.addAction(UIAlertAction(title: NSLocalizedString("Cancel", comment: ""), style: .cancel) { _ in completionHandler(false) })
            alert.addAction(UIAlertAction(title: "OK", style: .default) { _ in completionHandler(true) })
            presenter.present(alert, animated: true)
        }

        func userContentController(_ userContentController: WKUserContentController, didReceive message: WKScriptMessage) {
            guard message.frameInfo.isMainFrame, message.name == "ppfEducation",
                  let body = message.body as? [String: Any], let action = body["action"] as? String else { return }
            switch action {
            case "save":
                guard let value = body["value"] as? String, value.utf8.count <= 65_536,
                      let data = value.data(using: .utf8),
                      let state = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any],
                      state["lessons"] is [String: Any], state["quizzes"] is [String: Any] else { return }
                UserDefaults.standard.set(value, forKey: EducationInteractiveView.progressKey)
            case "print":
                guard let web = web else { return }
                let printer = UIPrintInteractionController.shared
                let info = UIPrintInfo(dictionary: nil)
                info.jobName = "PrimeProFast"
                info.outputType = .general
                printer.printInfo = info
                printer.printFormatter = web.viewPrintFormatter()
                printer.present(animated: true, completionHandler: nil)
            default: break
            }
        }
    }
}

private struct EducationNativeIndexView: View {
    let language: String
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    private let accents: [UInt32] = [0x90CCFF,0xFFD593,0x83DEDF,0xB6EAC8,0xBBD9FF,0xE0B9F5,0x80DCC5,0xF9B99D]
    private let formulas = ["2, 3, 5, 7","∞","π(x)","2 · 3 · 5","n ∈ ℙ","p, p + 2","RSA","n²"]
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let catalog = EducationCatalog.load(language: language) {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 12), count: dynamicTypeSize.isAccessibilitySize ? 1 : 2), spacing: 12) {
                        ForEach(catalog.modules.indices, id: \.self) { index in
                            let module = catalog.modules[index]
                            let accent = educationColor(accents[index % accents.count])
                            NavigationLink {
                                EducationModuleView(module: module, language: language, accent: accent)
                            } label: {
                                VStack(alignment: .leading, spacing: 8) {
                                    Text(formulas[index % formulas.count])
                                        .font(.title2.bold()).foregroundStyle(accent)
                                        .frame(maxWidth: .infinity, minHeight: 62, alignment: .leading)
                                        .accessibilityHidden(true)
                                    Text(module.title).font(.headline).foregroundStyle(.white)
                                        .fixedSize(horizontal: false, vertical: true)
                                    Text(EducationLocalization.text("lessons", fallback: "Aulas", language: language) + ": \(module.lessons.count)")
                                        .font(.subheadline).foregroundStyle(educationColor(0xD9E5EF))
                                    Spacer(minLength: 4)
                                    Image(systemName: "chevron.right").foregroundStyle(accent)
                                        .frame(maxWidth: .infinity, alignment: .trailing)
                                        .accessibilityHidden(true)
                                }
                                .padding(12)
                                .frame(maxWidth: .infinity, minHeight: 168, alignment: .topLeading)
                                .background(LinearGradient(colors: [educationColor(0x263F59), educationColor(0x102235)], startPoint: .topLeading, endPoint: .bottomTrailing))
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(accent.opacity(0.55), lineWidth: 1))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    Text(EducationLocalization.text("references", fallback: "Referências", language: language))
                        .font(.headline).foregroundStyle(educationColor(0xFFD593)).padding(.top, 8)
                    ForEach(catalog.sources, id: \.self) { source in
                        if let url = URL(string: source) { Link(source, destination: url).font(.footnote).foregroundStyle(educationColor(0xBBD9FF)) }
                    }
                    Text(EducationLocalization.text("cover_credit", fallback: "Ilustração original, sem vínculo institucional.", language: language))
                        .font(.footnote).foregroundStyle(educationColor(0xD9E5EF))
                } else {
                    Text(EducationLocalization.text("unavailable", fallback: "Material indisponível.", language: language)).foregroundStyle(.white)
                }
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(educationColor(0x102235))
        .navigationTitle(EducationLocalization.text("education", fallback: "Educação", language: language))
        .navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(educationColor(0x172D42), for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbarColorScheme(.dark, for: .navigationBar)
    }
}
private func educationColor(_ rgb: UInt32) -> Color {
    Color(red: Double((rgb >> 16) & 255) / 255, green: Double((rgb >> 8) & 255) / 255, blue: Double(rgb & 255) / 255)
}
private struct EducationModuleView: View {
    let module: EducationCatalog.Module
    let language: String
    let accent: Color
    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                ForEach(module.lessons) { lesson in
                    NavigationLink {
                        EducationLessonView(lesson: lesson, language: language)
                    } label: {
                        HStack(spacing: 12) {
                            Text(lesson.title).font(.headline).foregroundStyle(.white)
                                .fixedSize(horizontal: false, vertical: true)
                            Spacer(minLength: 8)
                            Image(systemName: "chevron.right").foregroundStyle(accent)
                        }
                        .padding(16)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(educationColor(0x263F59), in: RoundedRectangle(cornerRadius: 12))
                        .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(accent.opacity(0.55), lineWidth: 1))
                    }.buttonStyle(.plain)
                }
            }.padding(14)
        }
        .background(educationColor(0x102235))
        .navigationTitle(module.title).navigationBarTitleDisplayMode(.inline)
        .toolbarBackground(educationColor(0x172D42), for: .navigationBar)
        .toolbarBackground(.visible, for: .navigationBar)
        .toolbarColorScheme(.dark, for: .navigationBar)
    }
}

private struct EducationLessonView: View {
    let lesson: EducationCatalog.Lesson
    let language: String
    @State private var answerVisible = false
    @State private var input = ""
    @State private var output = ""
    @State private var busy = false

    private func tr(_ key: String, _ fallback: String) -> String {
        EducationLocalization.text(key, fallback: fallback, language: language)
    }

    private var placeholder: String {
        switch lesson.experiment {
        case "perfect", "mersenne": return tr("exp_exponent", "Expoente p (2-127)")
        case "legendre": return tr("exp_n", "Valor de n (1-1000)")
        case "gcd": return tr("exp_gcd", "Primeiro inteiro (segundo = 30)")
        case "mod": return tr("exp_mod", "Base (calcula a² mod 10)")
        case "sieve", "sundaram", "atkin": return tr("exp_sieve", "Limite (2-200)")
        case "special": return tr("exp_special", "Limite (2-10.000)")
        case "interval": return tr("exp_limit", "Limite final (2-100.000)")
        default: return tr("exp_integer", "Inteiro (1-100.000)")
        }
    }
    private var suggested: String {
        switch lesson.experiment {
        case "perfect", "mersenne": return "7"
        case "legendre": return "5"
        case "gcd": return "84"
        case "factor": return "360"
        default: return "100"
        }
    }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                Text(lesson.title).font(.title2.bold()).foregroundStyle(Color(red: 0.09, green: 0.40, blue: 0.36))
                Text(lesson.body).font(.body).lineSpacing(5).textSelection(.enabled)
                Divider()
                Text(tr("challenge", "Desafio")).font(.title3.bold())
                Text(lesson.question).lineSpacing(4)
                Button(answerVisible ? tr("hide", "Ocultar resposta") : tr("reveal", "Ver resposta")) { answerVisible.toggle() }
                    .buttonStyle(.bordered)
                if answerVisible {
                    Text(lesson.answer).padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.green.opacity(0.09), in: RoundedRectangle(cornerRadius: 8))
                }
                Divider()
                Text(tr("experiment", "Experimente")).font(.title3.bold())
                Text(placeholder).font(.subheadline)
                TextField(placeholder, text: $input).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
                Button(busy ? tr("calculating", "Calculando…") : tr("calculate_example", "Calcular exemplo")) {
                    guard let n = Int64(input), n >= 1, n <= 100_000,
                          !["perfect","mersenne"].contains(lesson.experiment) || (2...127).contains(n),
                          lesson.experiment != "legendre" || n <= 1000,
                          !["sieve","sundaram","atkin"].contains(lesson.experiment) || (2...200).contains(n),
                          lesson.experiment != "special" || (2...10000).contains(n),
                          lesson.experiment != "interval" || n >= 2 else { output = tr("invalid_value", "Valor fora do limite do exemplo."); return }
                    busy = true
                    let kind = lesson.experiment
                    Task {
                        let result = await PPFNative.run { Self.calculate(kind, n: n, language: language) }
                        output = result
                        busy = false
                    }
                }
                .buttonStyle(.borderedProminent).disabled(busy)
                if !output.isEmpty {
                    Text(output).font(.system(.footnote, design: .monospaced)).textSelection(.enabled)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(10).background(Color.gray.opacity(0.1), in: RoundedRectangle(cornerRadius: 8))
                }
            }
            .padding(20)
            .background(Color.white, in: RoundedRectangle(cornerRadius: 10))
            .padding(12)
        }
        .background(Color(red: 0.91, green: 0.93, blue: 0.95))
        .environment(\.colorScheme, .light)
        .navigationTitle(tr("lesson", "Aula")).navigationBarTitleDisplayMode(.inline)
        .onAppear { if input.isEmpty { input = suggested } }
    }
    private static func prime(_ n: Int64) -> Bool {
        if n < 2 { return false }
        var d: Int64 = 2
        while d <= n/d { if n%d == 0 { return false }; d += 1 }
        return true
    }
    private static func calculate(_ kind: String, n: Int64, language: String) -> String {
        func t(_ key: String) -> String { EducationLocalization.text(key, fallback: key, language: language) }
        func range(_ first: Int64, _ last: Int64, density: Bool = false) -> String {
            var composite = Array(repeating: false, count: Int(last)+1)
            var p = 2
            while p <= Int(last)/p {
                if !composite[p] {
                    for k in stride(from: p*p, through: Int(last), by: p) { composite[k] = true }
                }
                p += 1
            }
            let primes = first <= last ? (Int(max(2, first))...Int(last)).filter { !composite[$0] } : []
            let count = t("count") + ": \(primes.count)"
            if density {
                let ratio = String(format: "%.4f%%", 100.0*Double(primes.count)/Double(last))
                let approx = last > 1 ? String(format: "%.3f", Double(last)/log(Double(last))) : t("undefined")
                return count + "\n" + t("density_label") + ": " + ratio + "\n" + t("approximation") + ": " + approx
            }
            return count + "\n\n" + t("primes") + " [\(first), \(last)]:\n" + (primes.isEmpty ? "—" : primes.map { String($0) }.joined(separator: " "))
        }
        switch kind {
        case "interval": return range(2,n)
        case "legendre": return range(n*n+1,(n+1)*(n+1)-1)
        case "density": return range(2,n,density:true)
        case "sieve":
            var removed = Array(repeating: false, count: Int(n)+1)
            var steps: [String] = []
            var p = 2
            while p <= Int(n)/p {
                if !removed[p] {
                    var eliminated: [String] = []
                    for k in stride(from: p*p, through: Int(n), by: p) where !removed[k] {
                        removed[k] = true; eliminated.append(String(k))
                    }
                    steps.append(t("eliminated") + " (\(p)): " + eliminated.joined(separator: " "))
                }
                p += 1
            }
            let remaining = n >= 2 ? (2...Int(n)).filter { !removed[$0] }.map { String($0) } : []
            return steps.joined(separator: "\n") + "\n\n" + t("remaining") + ": " + remaining.joined(separator: " ")
        case "sundaram":
            let m = Int((n-1)/2)
            var skipped = Array(repeating: false, count: m+1)
            if m >= 1 {
                for i in 1...m {
                    var j = i
                    while i+j+2*i*j <= m { skipped[i+j+2*i*j] = true; j += 1 }
                }
            }
            let indices = m >= 1 ? (1...m).filter { skipped[$0] }.map { String($0) } : []
            let odds = m >= 1 ? (1...m).filter { !skipped[$0] }.map { String(2*$0+1) } : []
            let primes = (n >= 2 ? ["2"] : []) + odds
            return t("eliminated") + " (i+j+2ij): " + indices.joined(separator: " ") + "\n" + t("remaining") + ": " + primes.joined(separator: " ")
        case "atkin":
            let limit = Int(n)
            var flags = Array(repeating: false, count: limit+1)
            var x = 1
            while x*x <= limit {
                var y = 1
                while y*y <= limit {
                    var k = 4*x*x+y*y
                    if k <= limit && (k%12 == 1 || k%12 == 5) { flags[k].toggle() }
                    k = 3*x*x+y*y
                    if k <= limit && k%12 == 7 { flags[k].toggle() }
                    k = 3*x*x-y*y
                    if x > y && k <= limit && k%12 == 11 { flags[k].toggle() }
                    y += 1
                }
                x += 1
            }
            let candidates = limit >= 5 ? (5...limit).filter { flags[$0] }.map { String($0) } : []
            var p = 5
            while p*p <= limit {
                if flags[p] { for k in stride(from: p*p, through: limit, by: p*p) { flags[k] = false } }
                p += 1
            }
            var primes: [String] = []
            if limit >= 2 { primes.append("2") }
            if limit >= 3 { primes.append("3") }
            if limit >= 5 { primes += (5...limit).filter { flags[$0] }.map { String($0) } }
            return t("candidates") + ": " + candidates.joined(separator: " ") + "\n" + t("squares_remaining") + ": " + primes.joined(separator: " ")
        case "mersenne", "perfect":
            guard let m = PPFNative.evaluateInteger("2^\(n)-1") else { return t("calc_error") }
            let known: [Int64] = [2,3,5,7,13,17,19,31,61,89,107,127]
            let value = "M(\(n)) = \(m)"
            if kind == "mersenne" { return value + "\n" + t(known.contains(n) ? "prime_status" : "composite_status") }
            guard known.contains(n) else { return value + "\n" + t("unknown_exponent") }
            guard let perfect = PPFNative.evaluateInteger("2^(\(n-1))*(2^\(n)-1)") else { return t("calc_error") }
            return value + "\n" + t("perfect_number") + ": " + perfect
        case "gcd":
            var a = n, b: Int64 = 30
            while b != 0 { let r = a%b; a = b; b = r }
            return "gcd(\(n), 30) = \(a)"
        case "mod": return "\(n)² mod 10 = \(n*n%10)"
        case "special":
            let twins = n >= 4 ? (2...(n-2)).filter { prime($0) && prime($0+2) }.map { "\($0), \($0+2)" } : []
            let sophie = n >= 5 ? (2...((n-1)/2)).filter { prime($0) && prime(2*$0+1) }.map { "\($0), \(2*$0+1)" } : []
            let palindromes = n >= 2 ? (2...n).filter { String($0) == String(String($0).reversed()) && prime($0) }.map { String($0) } : []
            let fermat = [3,5,17,257,65537].filter { Int64($0) <= n }.map { String($0) }
            return t("twins") + " ≤ \(n):\n" + twins.joined(separator: "\n") +
                "\n\n" + t("sophie") + " ≤ \(n):\n" + sophie.joined(separator: "\n") +
                "\n\n" + t("palindrome") + ": " + palindromes.joined(separator: " ") +
                "\n\n" + t("fermat") + ": " + fermat.joined(separator: " ")
        default:
            var value = n, d: Int64 = 2
            var factors: [String] = []
            while d <= value/d {
                while value % d == 0 { factors.append(String(d)); value /= d }
                d += 1
            }
            if value > 1 { factors.append(String(value)) }
            return "\(n) = " + (factors.isEmpty ? "1" : factors.joined(separator: " × "))
        }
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
        let body = valid.enumerated().map { index, section in
            "<section id='secao\(index)'><h2>\(section[0])</h2>\(section[1])</section>"
        }.joined()
        view.loadHTMLString("""
            <!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
            :root{color-scheme:light;--paper:#fff;--ink:#26374a;--line:#dce4ea;--accent:#17655d;--example:#eff7f4}
            *{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:#e9eef2;color:var(--ink);font:16px/1.65 -apple-system,system-ui,sans-serif;overflow-wrap:break-word;padding:12px}
            main{max-width:46rem;margin:auto;padding:24px 18px;background:var(--paper);border:1px solid #d9e1e8;border-radius:8px;min-height:calc(100vh - 24px)}
            h2{font-size:1.25rem;line-height:1.35;margin:0 0 12px;color:var(--accent);font-weight:700}
            p{margin:0 0 12px}ul,ol{padding-left:1.35rem;margin:0 0 12px}li{margin:8px 0}
            section{padding:0 0 22px;margin:0 0 22px;border-bottom:1px solid var(--line)}section:last-child{border:0;margin:0;padding:0}
            .exemplo{background:var(--example);padding:14px;border:1px solid #9abfb5;border-radius:10px;margin:12px 0}
            details{border:1px solid #9abfb5;background:var(--example);border-radius:10px;padding:12px 14px;margin-top:12px}
            summary{cursor:pointer;color:var(--accent);font-weight:600;min-height:24px}details p{margin:12px 0 0}
            details[open] summary{border-bottom:1px solid #c7ded7;padding-bottom:9px}
            </style></head><body><main>\(body)</main></body></html>
            """, baseURL: nil)
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}
}
