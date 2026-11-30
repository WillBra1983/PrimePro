import SwiftUI
import UIKit
import CoreMotion

private let cockpitTracks = ["Costa Azul", "Curva da Serra", "Vale do Cedro", "Mirante do Sol",
                             "Travessia da Costa", "Circuito da Montanha"]
private let cockpitTerrain = ["Litoral · Leve", "Serra · Difícil", "Vale · Leve",
                              "Mirante · Média", "Enseadas · Média", "Montanha · Difícil"]

private struct RaceSponsorCatalog: Decodable {
    struct LogoCrop: Decodable {
        let x, y, width, height: Double
    }

    struct Sponsor: Decodable, Identifiable {
        let id: String
        let name, mark: String
        let tagline: String?
        let demo: Bool
        let site, contact: String?
        let logo, facade: String?
        let logoCrop: LogoCrop?

        var siteLink: URL? { https(site) }
        var contactLink: URL? { https(contact) }
        var logoImage: UIImage? { RaceSponsorCatalog.logos[id] }
        var facadeImage: UIImage? { RaceSponsorCatalog.facades[id] }

        private func https(_ value: String?) -> URL? {
            guard let value, let url = URL(string: value), url.scheme == "https", url.host != nil else { return nil }
            return url
        }
    }

    struct Placement: Decodable {
        let sponsor, kind: String
        let metres: Double
        var gantry: Bool { kind == "gantry" }
        var storefront: Bool { kind == "storefront" }
        var lateral: Double { storefront ? -1.90 : gantry ? 0 : kind == "left" ? -1.36 : 1.36 }
    }

    struct FlyoverSign: Decodable {
        let sponsor: String
        let x, y, width, height: Double
    }

    struct Track: Decodable {
        let stage: Int
        let district, asset: String
        let placements: [Placement]
        let flyoverSigns: [FlyoverSign]?

        var photo: UIImage? {
            guard let url = Bundle.main.url(forResource: asset, withExtension: nil, subdirectory: "arcade") else { return nil }
            return UIImage(contentsOfFile: url.path)
        }
    }

    let sponsors: [Sponsor]
    let tracks: [Track]
    var activeSponsors: [Sponsor] {
        let placed = Set(tracks.flatMap { $0.placements.map(\.sponsor) })
        return sponsors.filter { placed.contains($0.id) }
    }

    func track(_ stage: Int) -> Track? { tracks.first { $0.stage == stage } }
    func sponsor(_ id: String) -> Sponsor? { sponsors.first { $0.id == id } }

    static let shared: RaceSponsorCatalog? = {
        guard let url = Bundle.main.url(forResource: "sponsors", withExtension: "json", subdirectory: "arcade"),
              let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(RaceSponsorCatalog.self, from: data)
    }()

    private static let logos: [String: UIImage] = {
        var images: [String: UIImage] = [:]
        for sponsor in shared?.sponsors ?? [] {
            guard let original = image(sponsor.logo) else { continue }
            if let crop = sponsor.logoCrop, let pixels = original.cgImage {
                let width = Double(pixels.width), height = Double(pixels.height)
                let region = CGRect(x: crop.x * width, y: crop.y * height,
                                    width: crop.width * width, height: crop.height * height).integral
                if let cropped = pixels.cropping(to: region) {
                    images[sponsor.id] = UIImage(cgImage: cropped)
                    continue
                }
            }
            images[sponsor.id] = original
        }
        return images
    }()

    private static let facades: [String: UIImage] = {
        var images: [String: UIImage] = [:]
        for sponsor in shared?.sponsors ?? [] { images[sponsor.id] = image(sponsor.facade) }
        return images
    }()

    private static func image(_ asset: String?) -> UIImage? {
        guard let asset, let url = Bundle.main.url(forResource: asset, withExtension: nil,
                                                  subdirectory: "arcade") else { return nil }
        return UIImage(contentsOfFile: url.path)
    }

    static func fittedLogo(_ image: UIImage, in box: CGRect) -> CGRect {
        let scale = min(box.width / image.size.width, box.height / image.size.height)
        let width = image.size.width * scale, height = image.size.height * scale
        return CGRect(x: box.midX - width / 2, y: box.midY - height / 2, width: width, height: height)
    }
}

private struct RaceFlyover: View {
    let photo: UIImage
    let track: RaceSponsorCatalog.Track
    let catalog: RaceSponsorCatalog
    let done: () -> Void
    @State private var started = Date()
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        TimelineView(.animation(minimumInterval: 1 / 30)) { timeline in
            Canvas { context, size in
                let progress = min(1, timeline.date.timeIntervalSince(started) / 6.6)
                let t = reduceMotion ? 0.72 : max(0, progress)
                let ease = t * t * (3 - 2 * t)
                let scale = max(size.width / photo.size.width, size.height / photo.size.height) * CGFloat(1.10 + 0.38 * ease)
                let w = photo.size.width * scale, h = photo.size.height * scale
                let left = (size.width - w) * CGFloat(0.10 + 0.82 * ease)
                let top = (size.height - h) * CGFloat(0.34 + 0.52 * ease)
                context.draw(Image(uiImage: photo), in: CGRect(x: left, y: top, width: w, height: h))
                if t >= 0.42 {
                    for sign in track.flyoverSigns ?? [] {
                        guard track.placements.contains(where: { $0.sponsor == sign.sponsor }),
                              let sponsor = catalog.sponsor(sign.sponsor) else { continue }
                        let centre = CGPoint(x: left + w * CGFloat(sign.x), y: top + h * CGFloat(sign.y))
                        let width = w * CGFloat(sign.width), height = h * CGFloat(sign.height)
                        let box = CGRect(x: centre.x - width / 2, y: centre.y - height / 2, width: width, height: height)
                        context.fill(Path(box), with: .color(.orange))
                        let edge = max(1, height * 0.07)
                        let inner = box.insetBy(dx: edge, dy: edge)
                        if let logo = sponsor.logoImage {
                            context.fill(Path(inner), with: .color(.black))
                            context.draw(Image(uiImage: logo), in: RaceSponsorCatalog.fittedLogo(logo, in: inner))
                        } else {
                            context.fill(Path(inner), with: .color(Color(red: 0.10, green: 0.16, blue: 0.17)))
                            let typeSize = min(box.height * 0.55, box.width / CGFloat(max(1, sponsor.mark.count)) * 1.45)
                            context.draw(Text(sponsor.mark).font(.system(size: typeSize, weight: .bold)).foregroundColor(.white), at: centre)
                        }
                    }
                }
                let shadeTop = size.height * 0.53
                let shade = CGRect(x: 0, y: shadeTop, width: size.width, height: size.height - shadeTop)
                context.fill(Path(shade), with: .linearGradient(Gradient(colors: [.clear, .black.opacity(0.84)]),
                    startPoint: CGPoint(x: 0, y: shadeTop), endPoint: CGPoint(x: 0, y: size.height)))
                let title = t < 0.42 ? track.district : cockpitTracks[track.stage]
                context.draw(Text(title).font(.system(size: size.width < 540 ? 24 : 32, weight: .bold)).foregroundColor(.white),
                             at: CGPoint(x: size.width / 2, y: size.height * 0.83))
                context.draw(Text(t < 0.42 ? "Vista da cidade" : "Circuito e arquibancadas").font(.system(size: 15)).foregroundColor(.white),
                             at: CGPoint(x: size.width / 2, y: size.height * 0.91))
            }
            .ignoresSafeArea()
            .accessibilityLabel(track.district + " · " + cockpitTracks[track.stage])
        }
        .overlay(alignment: .bottomTrailing) {
            Button("Pular", action: done).buttonStyle(.borderedProminent).tint(.black.opacity(0.72)).padding(16)
        }
        .task {
            do {
                try await Task.sleep(nanoseconds: reduceMotion ? 2_800_000_000 : 6_600_000_000)
                done()
            } catch {}
        }
    }
}

private struct CockpitCatalog: Decodable {
    struct Car: Decodable { let name: String; let detail: String; let sprite: Int }
    struct Part: Decodable { let name: String; let detail: String; let image: String }
    let cars: [Car]
    let parts: [Part]

    static let shared: CockpitCatalog? = {
        guard let url = Bundle.main.url(forResource: "garage", withExtension: "json", subdirectory: "arcade"),
              let data = try? Data(contentsOf: url),
              let catalog = try? JSONDecoder().decode(CockpitCatalog.self, from: data),
              catalog.cars.count == Int(PPF_DRIVE_CARS), catalog.parts.count == Int(PPF_DRIVE_PARTS) else { return nil }
        return catalog
    }()

    static let partImages: [UIImage?] = shared?.parts.map { part in
        guard let url = Bundle.main.url(forResource: part.image, withExtension: nil, subdirectory: "arcade") else { return nil }
        return UIImage(contentsOfFile: url.path)
    } ?? []

    static let sprites: [UIImage?] = (0..<4).map { index in
        guard let url = Bundle.main.url(forResource: "rival-\(index)", withExtension: "png", subdirectory: "arcade") else { return nil }
        return UIImage(contentsOfFile: url.path)
    }
}

private struct CockpitConfig {
    var stage = 0
    var laps = 2
    var manual = false
    var official = false
    var car = 0
    var parts: UInt32 = 0

    var rankingKey: String { "prime_cockpit_ranking_laps_v1_\(stage)_\(laps)_\(manual ? "manual" : "auto")_\(car)_\(parts)" }
}

struct PrimeCockpitView: View {
    @StateObject private var session = CockpitSession()
    @State private var showTracks = false
    @State private var draft = CockpitConfig()
    @State private var showGarage = false
    @State private var showSponsors = false
    @State private var flyover: RaceSponsorCatalog.Track?
    @State private var flyoverPhoto: UIImage?
    @State private var garageCar = 0
    @State private var garageParts: UInt32 = 0
    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ZStack(alignment: .topLeading) {
            CockpitSurface(session: session)
                .ignoresSafeArea()
                .accessibilityHidden(showTracks || flyover != nil)
            if let flyover, let flyoverPhoto, let catalog = RaceSponsorCatalog.shared {
                RaceFlyover(photo: flyoverPhoto, track: flyover, catalog: catalog) { finishFlyover() }
            } else if showTracks {
                if showSponsors, let catalog = RaceSponsorCatalog.shared {
                    sponsorsMenu(catalog)
                } else if showGarage, let catalog = CockpitCatalog.shared {
                    garageMenu(catalog)
                } else {
                    raceMenu
                }
            } else {
                Button(action: openSetup) {
                    Image(systemName: "line.3.horizontal")
                        .font(.system(size: 20, weight: .semibold))
                        .frame(width: 50, height: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .foregroundStyle(.white)
                .padding(6)
                .accessibilityLabel("Menu da corrida")
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        .alert(session.config.official ? "Corrida Real" : "Fim do teste", isPresented: $session.finishPresented) {
            Button("Menu da corrida") { openSetup() }
            Button("Repetir") { session.reset() }
        } message: { Text(session.finishText) }
        .onChange(of: session.firstSetup) { ready in if ready && !showTracks { openSetup() } }
        .onDisappear { session.pause() }
        .onChange(of: scenePhase) { phase in if phase != .active { session.pause() } }
    }

    private var raceMenu: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("Corrida Prima").font(.title2.bold())
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: 16) { menuActions }
                    VStack(alignment: .leading, spacing: 8) { menuActions }
                }
                if let catalog = RaceSponsorCatalog.shared, !catalog.activeSponsors.isEmpty {
                    Button("Patrocinadores") { showSponsors = true }
                        .buttonStyle(.bordered)
                }
                Divider()
                VStack(alignment: .leading, spacing: 8) {
                    Picker("Local", selection: $draft.stage) {
                        ForEach(cockpitTracks.indices, id: \.self) { stage in
                            Text(cockpitTracks[stage] + " · " + cockpitTerrain[stage]).tag(stage)
                        }
                    }
                    Picker("Voltas", selection: $draft.laps) {
                        ForEach(1...5, id: \.self) { laps in
                            Text(laps == 1 ? "1 volta" : "\(laps) voltas").tag(laps)
                        }
                    }
                    Picker("Câmbio", selection: $draft.manual) {
                        Text("Automático").tag(false)
                        Text("Manual").tag(true)
                    }
                    Picker("Modo", selection: $draft.official) {
                        Text("Teste").tag(false)
                        Text("Corrida Real").tag(true)
                    }
                }
                .pickerStyle(.menu)
                if let catalog = CockpitCatalog.shared {
                    Text(catalog.cars[draft.car].name + "  ·  \(draft.parts.nonzeroBitCount) peças equipadas")
                        .foregroundStyle(.secondary)
                }
                if draft.official {
                    Divider()
                    Text("Ranking local").font(.headline)
                    let ranking = session.ranking(for: draft)
                    if ranking.isEmpty { Text("Nenhuma corrida registrada").foregroundStyle(.secondary) }
                    ForEach(ranking.indices, id: \.self) { index in
                        LabeledContent("\(index + 1).", value: CockpitSession.time(Double(ranking[index]) / 1000))
                    }
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 16)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(red: 0.086, green: 0.137, blue: 0.137).ignoresSafeArea())
        .foregroundStyle(.white)
        .environment(\.colorScheme, .dark)
        .tint(Color(red: 0.48, green: 0.90, blue: 0.74))
    }

    @ViewBuilder
    private var menuActions: some View {
        Button("Preparar largada") {
            session.reset(draft)
            showTracks = false
            if let track = RaceSponsorCatalog.shared?.track(draft.stage), let photo = track.photo {
                flyoverPhoto = photo
                flyover = track
            }
        }
        .buttonStyle(.borderedProminent)
        if CockpitCatalog.shared != nil {
            Button("Garagem") {
                garageCar = draft.car
                garageParts = draft.parts
                showGarage = true
            }
            .buttonStyle(.bordered)
        }
        Button("Voltar à pista") { showTracks = false }
            .buttonStyle(.bordered)
        Button("Sair") { dismiss() }
            .buttonStyle(.bordered)
    }

    private func finishFlyover() {
        flyover = nil
        flyoverPhoto = nil
    }

    private func sponsorsMenu(_ catalog: RaceSponsorCatalog) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text("Patrocinadores").font(.title2.bold())
                Button("Voltar") { showSponsors = false }.buttonStyle(.bordered)
                ForEach(catalog.activeSponsors) { sponsor in
                    Divider()
                    Text(sponsor.name).font(.headline)
                    if sponsor.demo { Text("Demonstração").foregroundStyle(.secondary) }
                    HStack {
                        if let site = sponsor.siteLink { Link("Abrir site", destination: site).buttonStyle(.bordered) }
                        if let contact = sponsor.contactLink { Link("Contato", destination: contact).buttonStyle(.bordered) }
                    }
                    if let logo = sponsor.logoImage {
                        Image(uiImage: logo).resizable().scaledToFit().frame(maxWidth: 220).accessibilityHidden(true)
                    }
                    if let facade = sponsor.facadeImage {
                        Image(uiImage: facade).resizable().scaledToFit().frame(maxWidth: 520)
                            .accessibilityLabel("Fachada da " + sponsor.name)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 24)
            .padding(.vertical, 16)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(red: 0.086, green: 0.137, blue: 0.137).ignoresSafeArea())
        .foregroundStyle(.white)
        .environment(\.colorScheme, .dark)
        .tint(Color(red: 0.48, green: 0.90, blue: 0.74))
    }

    private func garageMenu(_ catalog: CockpitCatalog) -> some View {
        let car = catalog.cars[garageCar]
        let base = ppf_drive_spec(Int32(garageCar), 0), tuned = ppf_drive_spec(Int32(garageCar), garageParts)
        return ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("Garagem").font(.title2.bold())
                HStack(spacing: 16) {
                    Button("Aplicar") {
                        session.equip(car: garageCar, parts: garageParts)
                        draft.car = garageCar
                        draft.parts = garageParts
                        showGarage = false
                    }
                    .buttonStyle(.borderedProminent)
                    Button("Voltar") { showGarage = false }.buttonStyle(.bordered)
                }
                Picker("Carro", selection: $garageCar) {
                    ForEach(catalog.cars.indices, id: \.self) { index in
                        Text(catalog.cars[index].name).tag(index)
                    }
                }
                .pickerStyle(.menu)
                if CockpitCatalog.sprites.indices.contains(car.sprite), let sprite = CockpitCatalog.sprites[car.sprite] {
                    Image(uiImage: sprite).resizable().scaledToFit().frame(width: 245, height: 126)
                        .accessibilityLabel(car.name)
                }
                Text(car.detail).foregroundStyle(.secondary)
                Text(Self.garageStats(base, tuned)).font(.subheadline.monospacedDigit())
                Divider()
                Text("Depósito de peças").font(.headline)
                ForEach(catalog.parts.indices, id: \.self) { index in
                    let part = catalog.parts[index]
                    let bit = UInt32(1) << index
                    Toggle(isOn: Binding(get: { garageParts & bit != 0 }, set: { value in
                        if value { garageParts |= bit } else { garageParts &= ~bit }
                    })) {
                        HStack(spacing: 10) {
                            if CockpitCatalog.partImages.indices.contains(index), let icon = CockpitCatalog.partImages[index] {
                                Image(uiImage: icon).resizable().scaledToFit()
                                    .frame(width: 54, height: 54)
                                    .accessibilityHidden(true)
                            }
                            VStack(alignment: .leading, spacing: 3) {
                                Text(part.name)
                                Text(part.detail).font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Text("\(session.deposited(index))").monospacedDigit()
                                .accessibilityLabel("No depósito: \(session.deposited(index))")
                        }
                    }
                    Divider()
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 16)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(red: 0.086, green: 0.137, blue: 0.137).ignoresSafeArea())
        .foregroundStyle(.white)
        .environment(\.colorScheme, .dark)
        .tint(Color(red: 0.48, green: 0.90, blue: 0.74))
    }

    private static func garageStats(_ base: PPFDriveSpec, _ tuned: PPFDriveSpec) -> String {
        String(format: "Máxima: %.0f → %.0f km/h\n0–100 estimado: %.1f → %.1f s\nAderência: %.0f%% → %.0f%%\nDesaceleração-base: %.1f → %.1f m/s²\nAlcance extra do salto: +%.0f → +%.0f m\nLimite extra no acostamento: +%.0f → +%.0f km/h",
               locale: Locale.current, base.top * 3.6, tuned.top * 3.6, 100 / 3.6 / base.acceleration, 100 / 3.6 / tuned.acceleration,
               base.grip * 100, tuned.grip * 100, base.engine_brake, tuned.engine_brake,
               base.boost_strength > 1 ? 10.0 : 0.0, tuned.boost_strength > 1 ? 10.0 : 0.0,
               base.recovery * 3.6, tuned.recovery * 3.6)
    }

    private func openSetup() {
        session.pause()
        draft = session.config
        showGarage = false
        showSponsors = false
        showTracks = true
    }
}

private final class CockpitSession: ObservableObject {
    private let defaults = UserDefaults.standard
    private(set) var config = CockpitConfig()
    var race = ppf_drive_start(0, 2, false)
    var racing = false
    var giftUntil: CFTimeInterval = 0
    weak var surface: CockpitTrackView?
    @Published var finishPresented = false
    @Published var firstSetup = false
    private(set) var finishText = ""
    var stage: Int { Int(race.stage) }
    func deposited(_ index: Int) -> Int { defaults.integer(forKey: "prime_cockpit_deposit_\(index)") }

    init() {
        config.car = min(Int(PPF_DRIVE_CARS) - 1, max(0, defaults.integer(forKey: "prime_cockpit_garage_car")))
        config.parts = UInt32(truncatingIfNeeded: defaults.integer(forKey: "prime_cockpit_garage_parts")) & 255
        ppf_drive_equip(&race, Int32(config.car), config.parts)
    }

    func equip(car: Int, parts: UInt32) {
        guard car != config.car || parts != config.parts else { return }
        var next = config
        next.car = car
        next.parts = parts
        defaults.set(car, forKey: "prime_cockpit_garage_car")
        defaults.set(Int(parts), forKey: "prime_cockpit_garage_parts")
        reset(next)
    }
    func ranking(for config: CockpitConfig) -> [Int] {
        (defaults.array(forKey: config.rankingKey) ?? []).compactMap { $0 as? Int }.filter { $0 > 0 }
    }

    static func time(_ seconds: Double) -> String {
        let ms = Int((max(0, seconds) * 1000).rounded())
        return String(format: "%d:%02d.%03d", ms / 60_000, (ms / 1000) % 60, ms % 1000)
    }

    func reset(_ next: CockpitConfig? = nil) {
        if let next { config = next }
        race = ppf_drive_start(Int32(config.stage), Int32(config.laps), config.manual)
        ppf_drive_equip(&race, Int32(config.car), config.parts)
        giftUntil = 0
        finishPresented = false
        pause()
    }

    func pause() {
        racing = false
        surface?.clearControls()
        surface?.setNeedsDisplay()
    }

    func update(steer: Double, throttle: Double, brake: Double, clutch: Bool, delta: Double, now: CFTimeInterval) {
        guard racing else { return }
        let collected = race.collected
        ppf_drive_step_with_brake(&race, steer, throttle, brake, clutch, delta)
        if race.collected > collected {
            let part = Int(race.rewardPart)
            giftUntil = part >= 0 ? now + 2.45 : 0
            if part >= 0 && config.official {
                let stock = deposited(part)
                if stock < Int.max { defaults.set(stock + 1, forKey: "prime_cockpit_deposit_\(part)") }
            }
        }
        guard race.finished != 0 else { return }
        let time = Int((race.elapsed * 1000).rounded())
        finishText = "Voltas: \(config.laps)\nTempo total: \(Self.time(race.elapsed))\nMelhor volta: \(Self.time(race.bestLap))\nPrimos coletados: \(race.collected)"
        if config.official {
            var top = ranking(for: config)
            if time > 0 {
                top = Array((top + [time]).sorted().prefix(5))
                defaults.set(top, forKey: config.rankingKey)
            }
            finishText += "\nPosição na prova: \(ppf_drive_place(&race)) de \(Int(PPF_DRIVE_RIVALS) + 1)\n\nRanking local"
            for (index, time) in top.enumerated() { finishText += "\n\(index + 1). \(Self.time(Double(time) / 1000))" }
        } else {
            finishText += "\nVelocidade média: \(Int((race.distance * 3.6 / max(1, race.elapsed)).rounded())) km/h\nTeste não registrado"
        }
        pause()
        finishPresented = true
    }
}

private struct CockpitSurface: UIViewRepresentable {
    let session: CockpitSession
    func makeUIView(context: Context) -> CockpitTrackView { CockpitTrackView(session: session) }
    func updateUIView(_ uiView: CockpitTrackView, context: Context) {}
}

private final class CockpitTick: NSObject {
    weak var view: CockpitTrackView?
    @objc func tick(_ link: CADisplayLink) { view?.tick(link) }
}

private final class CockpitTrackView: UIView {
    private let session: CockpitSession
    private let displayTick = CockpitTick()
    private var link: CADisplayLink?
    private var lastFrame: CFTimeInterval = 0
    private var steeringTouch: UITouch?
    private var powerTouch: UITouch?
    private var brakeTouch: UITouch?
    private var startAt: CFTimeInterval = 0
    private var clutchTouch: UITouch?
    private var gateTouch: UITouch?
    private var gate = ppf_drive_gate_at(1)
    private var gateOffset = CGPoint.zero
    private let gearFeedback = UISelectionFeedbackGenerator()
    private var anchor: CGFloat = 0
    private var steering = 0.0
    private var neutral: Double?
    private var lastOrientation: UIInterfaceOrientation?
    private let motion = CMMotionManager()
    private var useTilt = true
    private weak var raceWindow: UIWindow?
    private let scenery = CockpitTrackView.backdrops()
    private static let surfaces: [[UIImage]] = {
        guard let image = asset("road", "jpg")?.cgImage else { return [] }
        let regions: [(u: Double, width: Double, v: Double, step: Double)] = [
            (0, 0.36, 0.59, 0.006), (0.78, 0.20, 0.52, 0.006), (0, 1, 0.84, 0.009)
        ]
        return regions.map { region in
            (0..<16).compactMap { band in
                let x = Int(region.u * Double(image.width))
                let y = Int((region.v + Double(15 - band) * region.step) * Double(image.height))
                let width = Int((region.u + region.width) * Double(image.width)) - x
                let height = min(image.height - y, max(1, Int(region.step * Double(image.height))))
                guard let crop = image.cropping(to: CGRect(x: x, y: y, width: width, height: height)) else { return nil }
                return UIImage(cgImage: crop)
            }
        }
    }()
    private let tree = CockpitTrackView.asset("road-tree", "png")
    private let dashboard = CockpitTrackView.asset("cockpit", "png")
    private let driverPortrait = CockpitTrackView.asset("race-driver", "png")
    private static let terrain = [0x615D42, 0x4D5D43, 0x576646, 0x74694D, 0x666047, 0x53574D].map { color($0) }
    private static let sand = color(0xAB9777)
    private static let shallows = color(0x69898B)
    private static let water = color(0x537982)
    private static let deepWater = color(0x456873)
    private static let foam = color(0xE6E3D4).withAlphaComponent(0.64)
    private let rivals = [UIColor(red: 0.87, green: 0.31, blue: 0.23, alpha: 1),
                          UIColor(red: 0.25, green: 0.55, blue: 0.80, alpha: 1),
                          UIColor(red: 0.89, green: 0.67, blue: 0.24, alpha: 1)]

    init(session: CockpitSession) {
        self.session = session
        super.init(frame: .zero)
        session.surface = self
        displayTick.view = self
        isMultipleTouchEnabled = true
        useTilt = motion.isDeviceMotionAvailable
        clipsToBounds = true
        contentMode = .redraw
        backgroundColor = .black
        accessibilityLabel = "Corrida Prima"
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }

    private static func asset(_ name: String, _ ext: String) -> UIImage? {
        guard let url = Bundle.main.url(forResource: name, withExtension: ext, subdirectory: "arcade") else { return nil }
        return UIImage(contentsOfFile: url.path)
    }

    private static func color(_ rgb: Int) -> UIColor {
        UIColor(red: CGFloat((rgb >> 16) & 255) / 255, green: CGFloat((rgb >> 8) & 255) / 255,
                blue: CGFloat(rgb & 255) / 255, alpha: 1)
    }

    private static func backdrops() -> [UIImage?] {
        var coast = asset("road", "jpg")
        if let image = coast?.cgImage,
           let cropped = image.cropping(to: CGRect(x: 0, y: 0, width: CGFloat(image.width),
                                                   height: CGFloat(image.height) * 0.79)) {
            coast = UIImage(cgImage: cropped)
        }
        return [coast, asset("track-0", "jpg"), asset("track-1", "jpg"),
                asset("track-2", "jpg"), coast, asset("track-3", "jpg")]
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if let window, link == nil {
            raceWindow = window
            PrimeProFastAppDelegate.setRaceOrientation(true, in: window)
            if motion.isDeviceMotionAvailable {
                motion.deviceMotionUpdateInterval = 1.0 / 60
                motion.startDeviceMotionUpdates()
            }
            let displayLink = CADisplayLink(target: displayTick, selector: #selector(CockpitTick.tick(_:)))
            displayLink.add(to: .main, forMode: .common)
            link = displayLink
        } else if window == nil {
            if let raceWindow { PrimeProFastAppDelegate.setRaceOrientation(false, in: raceWindow) }
            raceWindow = nil
            motion.stopDeviceMotionUpdates()
            link?.invalidate()
            link = nil
            session.pause()
        }
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        if bounds.width <= bounds.height && session.racing { session.pause() }
        if bounds.width > bounds.height && !session.firstSetup {
            DispatchQueue.main.async { [weak self] in
                guard let self, self.window != nil, self.bounds.width > self.bounds.height else { return }
                self.session.firstSetup = true
            }
        }
    }

    func tick(_ link: CADisplayLink) {
        guard session.racing else { lastFrame = 0; return }
        let delta = lastFrame > 0 ? max(0, link.timestamp - max(lastFrame, startAt)) : 0
        lastFrame = link.timestamp
        guard link.timestamp >= startAt else { setNeedsDisplay(); return }
        var direction = useTilt ? 0.0 : steering
        if useTilt, let horizontal = horizontalGravity() {
            if neutral == nil { neutral = horizontal }
            direction = ppf_drive_tilt(horizontal, neutral ?? horizontal)
        }
        session.update(steer: direction, throttle: powerTouch == nil ? 0 : 1,
                       brake: brakeTouch == nil ? 0 : 1, clutch: clutchTouch != nil,
                       delta: delta, now: link.timestamp)
        setNeedsDisplay()
    }

    func clearControls() {
        steeringTouch = nil
        powerTouch = nil
        brakeTouch = nil
        startAt = 0
        clutchTouch = nil
        gateTouch = nil
        steering = 0
        neutral = nil
        lastFrame = 0
    }

    private var powerBox: CGRect {
        let width = min(96, bounds.width * 0.22)
        return CGRect(x: bounds.width - safe.right - width - 12, y: bounds.height - safe.bottom - 78, width: width, height: 66)
    }
    private var brakeBox: CGRect {
        let power = powerBox
        return power.offsetBy(dx: -power.width - 8, dy: 0)
    }
    private var safe: UIEdgeInsets { window?.safeAreaInsets ?? safeAreaInsets }
    private var modeBox: CGRect { CGRect(x: safe.left + 12, y: bounds.height - safe.bottom - 57, width: 84, height: 45) }
    private var centerBox: CGRect { CGRect(x: safe.left + 12, y: bounds.height - safe.bottom - 108, width: 84, height: 45) }
    private var clutchBox: CGRect { CGRect(x: safe.left + 102, y: powerBox.minY - 74, width: 92, height: 66) }
    private var gateBox: CGRect {
        let power = powerBox
        let width = min(155, bounds.width * 0.25), bottom = power.minY - 8
        let height = min(min(144, bounds.height * 0.43), max(48, bottom - safe.top - 70))
        return CGRect(x: power.maxX - width, y: bottom - height, width: width, height: height)
    }

    private func gatePoint(_ x: Double, _ y: Double) -> CGPoint {
        let box = gateBox
        return CGPoint(x: box.minX + CGFloat(x) * box.width, y: box.minY + CGFloat(y) * box.height)
    }

    private func moveGate(_ point: CGPoint) {
        let box = gateBox
        let x = (point.x - gateOffset.x - box.minX) / box.width
        let y = (point.y - gateOffset.y - box.minY) / box.height
        gate = ppf_drive_gate_move(gate, Double(x), Double(y))
    }

    private func horizontalGravity() -> Double? {
        guard let gravity = motion.deviceMotion?.gravity,
              let orientation = window?.windowScene?.interfaceOrientation else { return nil }
        if orientation != lastOrientation {
            lastOrientation = orientation
            neutral = nil
        }
        switch orientation {
        case .landscapeLeft: return gravity.y
        case .landscapeRight: return -gravity.y
        case .portraitUpsideDown: return -gravity.x
        default: return gravity.x
        }
    }

    private func recenter() {
        neutral = horizontalGravity()
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard !session.finishPresented, bounds.width > bounds.height else { return }
        for touch in touches {
            let point = touch.location(in: self)
            if powerBox.contains(point), powerTouch == nil {
                if session.race.finished != 0 { session.reset() }
                powerTouch = touch
                gateTouch = nil
                if !session.racing {
                    recenter()
                    lastFrame = 0
                    session.racing = true
                    if session.race.elapsed == 0 { startAt = CACurrentMediaTime() + 3 }
                }
            } else if brakeBox.contains(point) {
                if brakeTouch == nil { brakeTouch = touch }
            } else if session.config.manual && clutchBox.contains(point), clutchTouch == nil {
                clutchTouch = touch
            } else if session.config.manual && gateBox.contains(point) {
                if gateTouch == nil && clutchTouch != nil && powerTouch == nil {
                    gate = ppf_drive_gate_at(session.race.gear)
                    let anchor = gatePoint(gate.x, gate.y)
                    let dx = point.x - anchor.x, dy = point.y - anchor.y
                    if dx * dx + dy * dy <= 23 * 23 {
                        gateOffset = CGPoint(x: dx, y: dy)
                        gateTouch = touch
                        gearFeedback.prepare()
                    }
                }
            } else if motion.isDeviceMotionAvailable, modeBox.contains(point) {
                useTilt.toggle()
                steering = 0
                steeringTouch = nil
                recenter()
            } else if useTilt, centerBox.contains(point) {
                recenter()
            } else if !useTilt, steeringTouch == nil {
                steeringTouch = touch
                anchor = point.x
            }
        }
        setNeedsDisplay()
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let lever = gateTouch, touches.contains(lever) {
            for sample in event?.coalescedTouches(for: lever) ?? [lever] { moveGate(sample.location(in: self)) }
            setNeedsDisplay()
        }
        if let pilot = steeringTouch, touches.contains(pilot) {
            steering = Double(min(1, max(-1, (pilot.location(in: self).x - anchor) / max(42, bounds.width * 0.16))))
        }
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let lever = gateTouch, touches.contains(lever) {
            moveGate(lever.location(in: self))
            let prior = session.race.gear
            let clutchHeld = clutchTouch.map { !touches.contains($0) } ?? false
            ppf_drive_shift(&session.race, ppf_drive_gate_gear(gate), clutchHeld, powerTouch != nil)
            if prior != session.race.gear { gearFeedback.selectionChanged() }
            gateTouch = nil
        }
        if let pilot = steeringTouch, touches.contains(pilot) { steeringTouch = nil; steering = 0 }
        if let slider = powerTouch, touches.contains(slider) { powerTouch = nil }
        if let pedal = brakeTouch, touches.contains(pedal) { brakeTouch = nil }
        if let clutch = clutchTouch, touches.contains(clutch) { clutchTouch = nil; gateTouch = nil }
        setNeedsDisplay()
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) {
        gateTouch = nil
        touchesEnded(touches, with: event)
    }

    private struct Actor {
        let marker: PPFDriveMarker
        let kind: Int
        let value: Int
    }

    override func draw(_ rect: CGRect) {
        guard let c = UIGraphicsGetCurrentContext(), bounds.width > 0, bounds.height > 0 else { return }
        var race = session.race
        let w = bounds.width, h = bounds.height
        guard w > h else {
            fill(c, bounds, Self.color(0x172729))
            label("Vire o celular", w / 2, h / 2, 19, .white)
            return
        }
        let viewSpan = min(w, h * 1.65)
        let rowCount = 66
        let far = ppf_drive_project(&race, 325, 0)
        let shoreHere = ppf_drive_shore(race.stage, race.distance)
        let coastal = shoreHere > 0
        fill(c, bounds, UIColor(red: 0.33, green: 0.41, blue: 0.42, alpha: 1))
        if let sky = scenery[session.stage] {
            let height = h * 0.43
            let width = max(w * 1.25, height * sky.size.width / sky.size.height)
            let shoreNear = coastal ? max(0, 1 - shoreHere / 10) : 0
            let heading = race.turn * 0.20 + race.lateral * 0.035
            let framing = min(0.95, max(0.05, 0.38 + 0.40 * shoreNear + heading + 0.38 * (far.x - 0.5)))
            let left = (w - width) * CGFloat(framing)
            sky.draw(in: CGRect(x: left, y: 0, width: width, height: height))
        }
        let band = Int(race.distance / 5)
        let offset = race.distance.truncatingRemainder(dividingBy: 5)
        let strips = (0..<rowCount).map { row -> (projection: PPFDriveProjection, shore: CGFloat) in
            let z = row == 0 ? 0 : Double(row) * 5 - offset
            return (ppf_drive_project(&race, z, 0), CGFloat(ppf_drive_shore(race.stage, race.distance + z)))
        }
        for row in stride(from: rowCount - 2, through: 0, by: -1) {
            let (a, aShore) = strips[row + 1], (b, bShore) = strips[row]
            let bx = w / 2 + (CGFloat(b.x) - 0.5) * viewSpan
            let by = CGFloat(b.y) * h, br = CGFloat(b.scale) * viewSpan * 0.70
            let ax = w / 2 + (CGFloat(a.x) - 0.5) * viewSpan
            let ay = CGFloat(a.y) * h, ar = CGFloat(a.scale) * viewSpan * 0.70
            let alternate = ((band + row) & 2) == 0
            fill(c, CGRect(x: 0, y: ay - 0.4, width: w, height: by - ay + 0.8), Self.terrain[session.stage])
            drawSurfaceTexture(c, leftFar: 0, rightFar: w, yFar: ay, leftNear: 0, rightNear: w,
                               yNear: by, band: band + row, surface: 0, alpha: min(0.54, br / 100))
            if coastal {
                let s1 = ax + ar * aShore, s2 = bx + br * bShore
                let limit = max(w + 2, max(s1 + ar, s2 + br))
                bank(c, s1 - ar * 0.37, s2 - br * 0.37, limit, ay, by, Self.sand)
                bank(c, s1, s2, limit, ay, by, Self.shallows)
                bank(c, s1 + ar * 0.55, s2 + br * 0.55, limit, ay, by, Self.water)
                bank(c, s1 + ar * 1.20, s2 + br * 1.20, limit + max(ar, br), ay, by, Self.deepWater)
                drawSurfaceTexture(c, leftFar: s1 + ar * 0.12, rightFar: limit, yFar: ay,
                    leftNear: s2 + br * 0.12, rightNear: limit, yNear: by, band: band + row, surface: 1,
                    alpha: min(0.65, 0.20 + br / 190))
                if (band + row) % 7 < 5 {
                    let tide = CGFloat(0.06 + 0.05 * sin(race.elapsed * 1.5 + Double(band + row) * 0.47))
                    strip(c, s1 + ar * tide, ay, ar * 0.015, s2 + br * tide, by, br * 0.015, Self.foam)
                }
                if (band + row) % 9 == 2 {
                    strip(c, s1 + ar * 0.65, ay, ar * 0.22, s2 + br * 0.86, by, br * 0.24,
                          Self.color(0x7DD0CE).withAlphaComponent(0.16))
                }
            }
            strip(c, ax, ay, ar * 1.05, bx, by, br * 1.05, UIColor(red: 0.68, green: 0.59, blue: 0.46, alpha: 1))
            strip(c, ax, ay, ar, bx, by, br, UIColor(white: alternate ? 0.22 : 0.24, alpha: 1))
            drawSurfaceTexture(c, leftFar: ax - ar, rightFar: ax + ar, yFar: ay,
                leftNear: bx - br, rightNear: bx + br, yNear: by, band: band + row, surface: 2,
                alpha: min(0.82, 0.24 + br / 195))
            for sign in [CGFloat(-1), CGFloat(1)] {
                strip(c, ax + sign * ar * 0.98, ay, ar * 0.016, bx + sign * br * 0.98, by, br * 0.016, .systemGray5)
                if alternate { strip(c, ax + sign * ar / 3, ay, ar * 0.012, bx + sign * br / 3, by, br * 0.012, .systemGray4) }
            }
            if row > 0 && (race.stage == 1 || race.stage == 5 || (coastal && aShore < 3.6 && bShore < 3.6)) {
                let side: CGFloat = race.stage == 1 ? -1 : 1
                let r1 = ax + side * ar * 1.12, r2 = bx + side * br * 1.12
                if (band + row) % 3 == 0 {
                    fill(c, CGRect(x: r2 - br * 0.014, y: by - br * 0.14, width: br * 0.028, height: br * 0.14),
                         Self.color(0x545956))
                }
                strip(c, r1, ay - ar * 0.14, ar * 0.021, r2, by - br * 0.14, br * 0.021,
                      Self.color(alternate ? 0xC6C4B8 : 0x9B9D95))
            }
            let side: CGFloat = (band + row) % 2 == 0 ? -1 : 1
            if let tree, (band + row) % 11 == 0, row > 0, !coastal || side < 0 || bShore > 2.25 {
                let treeIndex = (band + row) / 11
                let scale = br * (0.98 + CGFloat(treeIndex * 7 % 5) * 0.13)
                let x = bx + side * br * (1.52 + CGFloat(treeIndex * 7 % 4) * 0.16)
                tree.draw(in: CGRect(x: x - scale * 0.43, y: by - scale * 0.95, width: scale, height: scale))
            }
        }
        drawBirds(c, width: w, height: h, race: race)
        drawStartLine(c, race: &race, width: w, height: h, span: viewSpan)
        drawSponsorSigns(c, race: &race, width: w, height: h, span: viewSpan)
        var actors: [Actor] = []
        for index in 0..<Int(PPF_DRIVE_RIVALS) {
            var marker = ppf_drive_rival(&race, Int32(index))
            marker.distance = race.distance + ppf_drive_ahead(race.stage, race.distance, marker.distance)
            actors.append(Actor(marker: marker, kind: 3, value: index))
        }
        for bonus in [false, true] {
            let first = bonus ? Int(race.nextPickup) : Int(ppf_drive_first_road_marker(race.stage, race.distance))
            for index in first..<(first + 5) {
                let marker = ppf_drive_marker(race.stage, Int32(index), bonus)
                guard marker.prime != 0 else { continue }
                if bonus {
                    let kind = ppf_drive_bonus_part(race.stage, Int32(index)) < 0 ? 5 : 2
                    actors.append(Actor(marker: marker, kind: kind, value: Int(marker.prime)))
                }
                else {
                    for index in 0..<10 {
                        let glyph = ppf_drive_glyph(marker, Int32(index))
                        if glyph.distance == 0 { break }
                        let position = PPFDriveMarker(distance: glyph.distance, lateral: marker.lateral, prime: 0)
                        actors.append(Actor(marker: position, kind: 1, value: Int(glyph.digit)))
                    }
                }
            }
        }
        for actor in actors.sorted(by: { $0.marker.distance > $1.marker.distance }) {
            let ahead = actor.marker.distance - race.distance
            if ahead < 3 || ahead >= 320 { continue }
            let p = ppf_drive_project(&race, ahead, actor.marker.lateral)
            let x = w / 2 + (CGFloat(p.x) - 0.5) * viewSpan
            drawActor(c, actor, x, CGFloat(p.y) * h, CGFloat(p.scale) * viewSpan)
        }
        drawDashboard(c, &race, w, h)
    }

    private func drawBirds(_ c: CGContext, width: CGFloat, height: CGFloat, race: PPFDriveRace) {
        let time = race.elapsed
        let crossing = (time * 0.049 + Double(race.stage) * 0.14 + 0.12).truncatingRemainder(dividingBy: 1)
        c.saveGState()
        c.setStrokeColor(Self.color(0x25373D).withAlphaComponent(0.62).cgColor)
        c.setLineWidth(0.8)
        c.setLineCap(.round)
        c.beginPath()
        for bird in 0..<4 {
            let x = (CGFloat(crossing) * 1.4 - 0.20) * width - CGFloat(bird) * 17
                - CGFloat(race.turn) * width * 0.035
            let y = height * 0.19 + CGFloat(bird) * 4 + CGFloat(sin(time * 1.1 + Double(bird))) * 3
            let wing = 4.8 - CGFloat(bird) * 0.35
            let flap = CGFloat(sin(time * 11 + Double(bird) * 1.7)) * wing * 0.66
            c.move(to: CGPoint(x: x - wing, y: y + flap))
            c.addQuadCurve(to: CGPoint(x: x, y: y), control: CGPoint(x: x - wing * 0.45, y: y - wing * 0.30))
            c.addQuadCurve(to: CGPoint(x: x + wing, y: y + flap), control: CGPoint(x: x + wing * 0.45, y: y - wing * 0.30))
        }
        c.strokePath()
        c.restoreGState()
    }

    private func drawSurfaceTexture(_ c: CGContext, leftFar: CGFloat, rightFar: CGFloat, yFar: CGFloat,
                                    leftNear: CGFloat, rightNear: CGFloat, yNear: CGFloat,
                                    band: Int, surface: Int, alpha: CGFloat) {
        let frame = band & 15
        guard Self.surfaces.indices.contains(surface), Self.surfaces[surface].indices.contains(frame),
              yNear > yFar + 0.2, rightNear > leftNear else { return }
        let left = min(leftFar, leftNear), right = max(rightFar, rightNear)
        c.saveGState()
        c.beginPath()
        c.move(to: CGPoint(x: leftFar, y: yFar))
        c.addLine(to: CGPoint(x: rightFar, y: yFar))
        c.addLine(to: CGPoint(x: rightNear, y: yNear))
        c.addLine(to: CGPoint(x: leftNear, y: yNear))
        c.closePath()
        c.clip()
        Self.surfaces[surface][frame].draw(in: CGRect(x: left, y: yFar, width: right - left, height: yNear - yFar),
                                          blendMode: .normal, alpha: alpha)
        c.restoreGState()
    }

    private func drawSponsorSigns(_ c: CGContext, race: inout PPFDriveRace, width: CGFloat, height: CGFloat, span: CGFloat) {
        guard let catalog = RaceSponsorCatalog.shared, let track = catalog.track(Int(race.stage)) else { return }
        for placement in track.placements {
            let ahead = ppf_drive_sign_ahead(race.stage, race.distance, placement.metres)
            guard ahead > 0, let sponsor = catalog.sponsor(placement.sponsor) else { continue }
            let p = ppf_drive_project(&race, ahead, placement.lateral)
            let size = CGFloat(p.scale) * span
            guard size >= 17 else { continue }
            let x = width / 2 + (CGFloat(p.x) - 0.5) * span, y = CGFloat(p.y) * height
            if placement.storefront {
                if let facade = sponsor.facadeImage { drawStorefront(c, x: x, y: y, size: size, facade: facade) }
                continue
            }
            let half = size * (placement.gantry ? 0.79 : 0.33)
            let top = y - size * (placement.gantry ? 0.60 : 0.32)
            let plateHeight = size * (placement.gantry ? 0.17 : 0.19)
            let bottom = top + plateHeight
            let support = max(1, size * 0.017)
            for sign in [CGFloat(-1), CGFloat(1)] {
                let post = x + sign * half * 0.94
                fill(c, CGRect(x: post - support, y: bottom, width: support * 2, height: y - bottom), Self.color(0x8C9591))
            }
            let box = CGRect(x: x - half, y: top, width: half * 2, height: plateHeight)
            fill(c, box, Self.color(0xED9B41))
            let edge = max(0.55, plateHeight * 0.07)
            let inner = box.insetBy(dx: edge, dy: edge)
            if let logo = sponsor.logoImage {
                fill(c, inner, .black)
                logo.draw(in: RaceSponsorCatalog.fittedLogo(logo, in: inner))
                continue
            }
            fill(c, inner, Self.color(0x192729))
            let tagline = sponsor.tagline ?? ""
            let showTag = !tagline.isEmpty && plateHeight >= 28
            let cap = box.width / CGFloat(max(1, sponsor.mark.count)) * 1.45
            label(sponsor.mark, x, top + plateHeight * (showTag ? 0.44 : 0.50),
                  min(plateHeight * (showTag ? 0.43 : 0.56), cap), Self.color(0xFFF3DF))
            if showTag { label(tagline, x, top + plateHeight * 0.78, plateHeight * 0.23, Self.color(0xFFBC75)) }
        }
    }

    private func drawStartLine(_ c: CGContext, race: inout PPFDriveRace, width: CGFloat, height: CGFloat, span: CGFloat) {
        let ahead = ppf_drive_sign_ahead(race.stage, race.distance, 0)
        guard ahead > 0 else { return }
        let p = ppf_drive_project(&race, ahead, 0)
        let size = CGFloat(p.scale) * span
        let x = width / 2 + (CGFloat(p.x) - 0.5) * span - size * 0.67
        let y = CGFloat(p.y) * height
        let cell = size * 1.34 / 14, depth = max(1, size * 0.034)
        for row in 0..<2 { for column in 0..<14 {
            let box = CGRect(x: x + CGFloat(column) * cell, y: y - CGFloat(row + 1) * depth, width: cell, height: depth)
            fill(c, box, Self.color((row + column).isMultiple(of: 2) ? 0xEDEDE4 : 0x24262A))
        } }
    }

    private func drawStorefront(_ c: CGContext, x: CGFloat, y: CGFloat, size: CGFloat, facade: UIImage) {
        let left = x - size * 0.48, right = x + size * 0.48
        for west in [true, false] {
            let bx = west ? left - size * 0.47 : right, bh = size * (west ? 0.92 : 0.72)
            fill(c, CGRect(x: bx, y: y - bh, width: size * 0.47, height: bh),
                 Self.color(west ? 0x414C4D : 0x62584F))
            for floor in 1..<5 { for column in 0..<3 {
                let wx = bx + size * (0.068 + CGFloat(column) * 0.13)
                let sill = y - bh + bh * CGFloat(floor) * 0.16
                fill(c, CGRect(x: wx, y: sill, width: size * 0.06, height: size * 0.047), Self.color(0xBAB999))
            } }
        }
        facade.draw(in: CGRect(x: left, y: y - size * 0.48, width: right - left, height: size * 0.48))
    }

    private func drawActor(_ c: CGContext, _ actor: Actor, _ x: CGFloat, _ y: CGFloat, _ span: CGFloat) {
        switch actor.kind {
        case 1:
            c.saveGState()
            c.translateBy(x: x, y: y)
            c.scaleBy(x: 1, y: 0.49)
            label(String(actor.value), 0, 0, max(6, span * 0.27), .init(white: 0.88, alpha: 1))
            c.restoreGState()
        case 2, 5:
            let r = max(2, span * 0.077)
            let cy = y - r * (2.45 + CGFloat(sin(CACurrentMediaTime() * 3.8)) * 0.2)
            oval(c, CGRect(x: x-r, y: y-r*0.22, width: r*2, height: r*0.44), .black.withAlphaComponent(0.3))
            let warp = actor.kind == 5
            oval(c, CGRect(x: x-r*1.19, y: cy-r*1.19, width: r*2.38, height: r*2.38),
                 (warp ? Self.color(0xFFD180) : .systemMint).withAlphaComponent(0.86))
            oval(c, CGRect(x: x-r, y: cy-r, width: r*2, height: r*2), warp ? Self.color(0x784413) : .systemTeal)
            label(String(actor.value), x, cy, r * (warp ? 0.72 : 1), .white)
        case 3:
            let r = span * 0.23, height = span * 0.22
            oval(c, CGRect(x: x-r*1.07, y: y-height*0.19, width: r*2.14, height: height*0.31), .black.withAlphaComponent(0.48))
            if let sprite = CockpitCatalog.sprites[actor.value % CockpitCatalog.sprites.count] {
                let carHeight = min(r * 1.2, r * 2 * sprite.size.height / sprite.size.width)
                sprite.draw(in: CGRect(x: x-r, y: y-carHeight, width: r*2, height: carHeight))
                if let driverPortrait, r > 9 {
                    let lean = CGFloat(sin(session.race.elapsed * 2 + Double(actor.value)))
                    let headX = x - r * 0.32 + r * 0.04 * lean
                    let top = y - carHeight * (actor.value % 4 == 2 ? 0.76 : 0.86)
                    driverPortrait.draw(in: CGRect(x: headX-r*0.14, y: top, width: r*0.28, height: carHeight*0.22),
                                blendMode: .normal, alpha: 0.67)
                }
                return
            }
            let color = rivals[actor.value % rivals.count]
            strip(c, x, y-height, r*0.56, x, y-height*0.45, r*0.94, color)
            strip(c, x, y-height*0.89, r*0.48, x, y-height*0.58, r*0.70, UIColor(white: 0.16, alpha: 1))
            fill(c, CGRect(x: x-r, y: y-height*0.57, width: r*2, height: height*0.47), color, radius: r*0.10)
            for offset in [CGFloat(-0.88), CGFloat(0.54)] {
                fill(c, CGRect(x: x+r*offset, y: y-height*0.49, width: r*0.34, height: height*0.15), .systemRed)
            }
            for offset in [CGFloat(-0.93), CGFloat(0.72)] {
                fill(c, CGRect(x: x+r*offset, y: y-height*0.21, width: r*0.21, height: height*0.21), .black)
            }
        default: break
        }
    }

    private func drawDashboard(_ c: CGContext, _ race: inout PPFDriveRace, _ w: CGFloat, _ h: CGFloat) {
        let height = min(w * 0.42, h * 0.37)
        if let dashboard {
            c.saveGState()
            c.translateBy(x: w / 2, y: h)
            c.rotate(by: CGFloat(race.turn) * .pi / 90)
            dashboard.draw(in: CGRect(x: -w * 0.525, y: -height, width: w * 1.05, height: height + 2))
            c.restoreGState()
        } else {
            oval(c, CGRect(x: -w*0.22, y: h-height*0.8, width: w*1.44, height: height*1.80), UIColor(white: 0.08, alpha: 1))
        }
        fill(c, powerBox, Self.color(powerTouch != nil ? 0x227B6D : 0x263338), radius: 7)
        label("Acelerar", powerBox.midX, powerBox.midY, 13, .white)
        fill(c, brakeBox, Self.color(brakeTouch != nil ? 0x227B6D : 0x263338), radius: 7)
        label("Frear", brakeBox.midX, brakeBox.midY, 13, .white)
        if session.config.manual {
            fill(c, clutchBox, Self.color(clutchTouch != nil ? 0x227B6D : 0x263338), radius: 7)
            label("Embreagem", clutchBox.midX, clutchBox.midY, 12, .white)
            drawGate(c, engaged: race.gear)
        }
        if motion.isDeviceMotionAvailable {
            fill(c, modeBox, Self.color(useTilt ? 0x227B6D : 0x263338), radius: 6)
            label(useTilt ? "Inclinar" : "Toque", modeBox.midX, modeBox.midY, 12, .white)
            if useTilt {
                fill(c, centerBox, Self.color(0x263338), radius: 6)
                label("Centrar", centerBox.midX, centerBox.midY, 12, .white)
            }
        }
        let gear = race.gear == 0 ? "N" : (session.config.manual ? "M" : "A") + String(race.gear)
        label("\(gear)   ·   \(Int((race.speed * 3.6).rounded())) km/h", w / 2, h - safe.bottom - 90, 16, race.boost > 0 ? .systemMint : .white)
        let hudWidth = min(w - 20, 326)
        fill(c, CGRect(x: (w - hudWidth) / 2, y: safe.top + 9, width: hudWidth, height: 55),
             UIColor(white: 0.09, alpha: 0.90), radius: 6)
        label(cockpitTracks[session.stage] + "  ·  " + (session.config.official ? "Corrida Real" : "Teste"), w/2, safe.top + 22, 14, .systemMint)
        let position = session.config.official ? "\(ppf_drive_place(&race))/\(Int(PPF_DRIVE_RIVALS) + 1)   ·   " : ""
        let lap = ppf_drive_current_lap(&race)
        label(position + "Volta \(lap)/\(race.laps)   ·   " + CockpitSession.time(race.elapsed), w/2, safe.top + 47, 15, .white)
        let now = CACurrentMediaTime()
        if session.racing && race.warpRemaining > 0 { drawLeap(c, w: w, h: h, race: race, now: now) }
        if session.racing && now < session.giftUntil && race.rewardPart >= 0 {
            drawReward(c, x: w - safe.right - 27, y: safe.top + 29, part: Int(race.rewardPart), now: now)
        }
        if session.racing && race.impact > 0.55 { label("Contato", w/2, 108, 14, .systemOrange) }
        if session.racing && abs(race.lateral) > 1.02 { label("Fora da pista", w / 2, h - safe.bottom - 113, 14, .systemOrange) }
        if session.racing && startAt > 0 && now - startAt < 0.65 {
            let lights = now < startAt ? String(Int(ceil(startAt - now))) : "VAI!"
            label(lights, w / 2, h / 2, 44, now < startAt ? .systemOrange : .systemMint)
        }
        if !session.racing && race.finished == 0 {
            fill(c, CGRect(x: w/2-87, y: h/2-24, width: 174, height: 48), UIColor(white: 0.12, alpha: 0.95), radius: 6)
            label(race.elapsed == 0 ? "Largada" : "Pausado", w/2, h/2, 16, .white)
        }
    }

    private func drawReward(_ c: CGContext, x: CGFloat, y: CGFloat, part: Int, now: CFTimeInterval) {
        guard CockpitCatalog.partImages.indices.contains(part), let icon = CockpitCatalog.partImages[part] else { return }
        let turn = CGFloat(cos((now + 2.45 - session.giftUntil) * 5.236))
        let width = max(0.23, abs(turn))
        c.saveGState()
        c.translateBy(x: x, y: y)
        c.scaleBy(x: turn < 0 ? -width : width, y: 1)
        icon.draw(in: CGRect(x: -17, y: -17, width: 34, height: 34))
        c.restoreGState()
    }

    private func drawLeap(_ c: CGContext, w: CGFloat, h: CGFloat, race: PPFDriveRace, now: CFTimeInterval) {
        let x = w / 2, y = h * 0.44
        c.saveGState()
        c.setLineWidth(2)
        for i in 0..<20 {
            let direction = Double(i) * .pi / 10
            let dx = CGFloat(cos(direction)) * w * 0.58, dy = CGFloat(sin(direction)) * h * 0.65
            let offset = (now * 59 + Double(i) * 7).truncatingRemainder(dividingBy: 17)
            let start = 0.32 + CGFloat(offset) * 0.028
            c.setStrokeColor(Self.color(i.isMultiple(of: 2) ? 0xFFF2CA : 0xFFA63F).withAlphaComponent(0.63).cgColor)
            c.move(to: CGPoint(x: x + dx * start, y: y + dy * start))
            c.addLine(to: CGPoint(x: x + dx * (start + 0.24), y: y + dy * (start + 0.24)))
            c.strokePath()
        }
        c.restoreGState()
        let advanced = Int((race.warpTotal - race.warpRemaining).rounded())
        label("+\(advanced) / \(Int(race.warpTotal)) m", x, y, 28, Self.color(0xFFE6A8))
    }

    private func drawGate(_ c: CGContext, engaged: Int32) {
        fill(c, gateBox, Self.color(0x1A2326).withAlphaComponent(0.91), radius: 8)
        c.setLineCap(.round)
        c.setLineWidth(4)
        c.setStrokeColor(Self.color(clutchTouch != nil && powerTouch == nil ? 0x7A9F94 : 0x526461).cgColor)
        c.beginPath()
        c.move(to: gatePoint(0.18, 0.50))
        c.addLine(to: gatePoint(0.82, 0.50))
        for column in 0..<3 {
            let x = 0.18 + Double(column) * 0.32
            c.move(to: gatePoint(x, 0.18))
            c.addLine(to: gatePoint(x, column == 2 ? 0.50 : 0.82))
        }
        c.strokePath()
        let radius = min(13, gateBox.height * 0.11)
        for gear in Int32(0)...5 {
            let slot = ppf_drive_gate_at(gear)
            let p = gatePoint(slot.x, slot.y)
            let selected = gear == engaged
            let light = Self.color(gear == 0 ? 0xFFD690 : 0x90FDC7)
            if selected {
                oval(c, CGRect(x: p.x - radius - 4, y: p.y - radius - 4, width: 2 * radius + 8, height: 2 * radius + 8),
                     light.withAlphaComponent(0.44))
            }
            oval(c, CGRect(x: p.x - radius, y: p.y - radius, width: 2 * radius, height: 2 * radius),
                 selected ? light : Self.color(0x283639))
            label(gear == 0 ? "N" : String(gear), p.x, p.y, 12, selected ? Self.color(0x10211A) : .white)
        }
        if gateTouch != nil {
            let p = gatePoint(gate.x, gate.y)
            oval(c, CGRect(x: p.x - 6, y: p.y - 6, width: 12, height: 12), Self.color(0xEDF5EF))
        }
    }

    private func fill(_ c: CGContext, _ box: CGRect, _ color: UIColor, radius: CGFloat = 0) {
        c.setFillColor(color.cgColor)
        if radius > 0 {
            c.addPath(UIBezierPath(roundedRect: box, cornerRadius: radius).cgPath)
            c.fillPath()
        } else { c.fill(box) }
    }

    private func oval(_ c: CGContext, _ box: CGRect, _ color: UIColor) {
        c.setFillColor(color.cgColor)
        c.fillEllipse(in: box)
    }

    private func bank(_ c: CGContext, _ left1: CGFloat, _ left2: CGFloat, _ right: CGFloat,
                      _ y1: CGFloat, _ y2: CGFloat, _ color: UIColor) {
        guard left1 < bounds.width || left2 < bounds.width else { return }
        strip(c, (left1 + right) / 2, y1 - 0.4, (right - left1) / 2,
              (left2 + right) / 2, y2 + 0.4, (right - left2) / 2, color)
    }

    private func strip(_ c: CGContext, _ x1: CGFloat, _ y1: CGFloat, _ r1: CGFloat,
                       _ x2: CGFloat, _ y2: CGFloat, _ r2: CGFloat, _ color: UIColor) {
        c.setFillColor(color.cgColor)
        c.beginPath()
        c.move(to: CGPoint(x: x1-r1, y: y1))
        c.addLine(to: CGPoint(x: x1+r1, y: y1))
        c.addLine(to: CGPoint(x: x2+r2, y: y2))
        c.addLine(to: CGPoint(x: x2-r2, y: y2))
        c.closePath()
        c.fillPath()
    }

    private func label(_ text: String, _ x: CGFloat, _ y: CGFloat, _ size: CGFloat, _ color: UIColor) {
        let attributes: [NSAttributedString.Key: Any] = [.font: UIFont.monospacedDigitSystemFont(ofSize: size, weight: .semibold),
                                                          .foregroundColor: color]
        let value = text as NSString, bounds = value.size(withAttributes: attributes)
        value.draw(at: CGPoint(x: x-bounds.width/2, y: y-bounds.height/2), withAttributes: attributes)
    }
}
