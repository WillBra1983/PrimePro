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
        List {
            if let catalog = EducationCatalog.load(language: language) {
                ForEach(catalog.modules) { module in
                    DisclosureGroup(module.title) {
                        ForEach(module.lessons) { lesson in
                            NavigationLink(lesson.title) { EducationLessonView(lesson: lesson, language: language) }
                        }
                    }
                }
                Section(EducationLocalization.text("references", fallback: "Referências", language: language)) {
                    ForEach(catalog.sources, id: \.self) { source in
                        if let url = URL(string: source) { Link(source, destination: url).font(.footnote) }
                    }
                    Text(EducationLocalization.text("cover_credit", fallback: "Ilustração original, sem vínculo institucional.", language: language)).font(.footnote).foregroundStyle(.secondary)
                }
            } else { Text(EducationLocalization.text("unavailable", fallback: "Material indisponível.", language: language)) }
        }
        .navigationTitle(EducationLocalization.text("education", fallback: "Educação", language: language))
        .navigationBarTitleDisplayMode(.inline)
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
                        let result = await PPFNative.run { Self.calculate(kind, n: n) }
                        output = language != "pt-BR" && !["factor","gcd","mod"].contains(kind) ?
                            tr("report_note", "Relatório técnico em português") + "\n\n" + result : result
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
    private static func calculate(_ kind: String, n: Int64) -> String {
        switch kind {
        case "interval": return PPFNative.calcularPrimos(n)
        case "sieve":
            guard n <= 200 else { return "Para acompanhar o crivo passo a passo, escolha até 200." }
            var removed = Array(repeating: false, count: Int(n)+1)
            var steps: [String] = []
            var p = 2
            while p <= Int(n)/p {
                if !removed[p] {
                    var eliminated: [String] = []
                    for k in stride(from: p*p, through: Int(n), by: p) where !removed[k] {
                        removed[k] = true
                        eliminated.append(String(k))
                    }
                    steps.append("Múltiplos de \(p) eliminados: " + eliminated.joined(separator: " "))
                }
                p += 1
            }
            let remaining = n >= 2 ? (2...Int(n)).filter { !removed[$0] }.map { String($0) } : []
            return steps.joined(separator: "\n") + "\n\nPrimos restantes: " + remaining.joined(separator: " ")
        case "sundaram":
            guard n <= 200 else { return "Para acompanhar o crivo, escolha até 200." }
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
            return "Índices eliminados (i+j+2ij): " + indices.joined(separator: " ") + "\nPrimos restantes: " + primes.joined(separator: " ")
        case "atkin":
            guard n <= 200 else { return "Para acompanhar o crivo, escolha até 200." }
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
            return "Candidatos após as regras quadráticas: " + candidates.joined(separator: " ") + "\nPrimos após retirar múltiplos de quadrados: " + primes.joined(separator: " ")
        case "legendre": return PPFNative.calcularPrimosIntervalo(n*n+1,(n+1)*(n+1)-1)
        case "density":
            let approximation = n > 1 ? String(format: "%.3f", Double(n)/log(Double(n))) : "indefinida"
            return PPFNative.primeStats(limit: Int(n)) + "\nAproximação x/ln(x): " + approximation
        case "mersenne": return PPFNative.mersenneReport(exponent: Int(n), list: false)
        case "perfect":
            let m = PPFNative.evaluateInteger("2^\(n)-1") ?? "Indisponível"
            let known: [Int64] = [2,3,5,7,13,17,19,31,61,89,107,127]
            guard known.contains(n) else { return "M(\(n)) = \(m)\nExpoente não pertence à lista de primos de Mersenne conhecidos neste laboratório." }
            let perfect = PPFNative.evaluateInteger("2^(\(n-1))*(2^\(n)-1)") ?? "Indisponível"
            return "M(\(n)) = \(m)\nPerfeito par: \(perfect)"
        case "gcd":
            var a = n, b: Int64 = 30
            while b != 0 { let r = a%b; a = b; b = r }
            return "mdc(\(n), 30) = \(a)"
        case "mod": return "\(n)² mod 10 = \(n*n%10)"
        case "special":
            guard n <= 10_000 else { return "Para comparar as famílias, escolha até 10.000." }
            guard n >= 2 else { return "Sem primos." }
            let twins = n >= 4 ? (2...(n-2)).filter { prime($0) && prime($0+2) }.map { "\($0), \($0+2)" } : []
            let sophie = n >= 5 ? (2...((n-1)/2)).filter { prime($0) && prime(2*$0+1) }.map { "\($0), \(2*$0+1)" } : []
            let palindromes = (2...n).filter { String($0) == String(String($0).reversed()) && prime($0) }.map { String($0) }
            let fermat = [3,5,17,257,65537].filter { Int64($0) <= n }.map { String($0) }
            return "Pares gêmeos até \(n):\n" + twins.joined(separator: "\n") +
                "\n\nSophie Germain (p, 2p+1, ambos no limite):\n" + sophie.joined(separator: "\n") +
                "\n\nPrimos palíndromos: " + palindromes.joined(separator: " ") +
                "\n\nPrimos de Fermat no limite: " + fermat.joined(separator: " ")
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
