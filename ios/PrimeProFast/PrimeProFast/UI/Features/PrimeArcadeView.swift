import SpriteKit
import SwiftUI
import UIKit
import CoreMotion

private let arcadeRules = ppf_arcade_rules()

enum PrimeArcadeMode {
    case shooter

    var title: String { "Resgate Espacial" }
    var storageKey: String { "prime_shooter" }
}

private struct ArcadePhaseResult {
    let number: Int
    let earned: Int
    let target: Int
    let record: Int?
    let lives: Int?
    let passed: Bool
    let crashed: Bool
}

struct PrimeArcadeView: View {
    let mode: PrimeArcadeMode
    @State private var scene: PrimeArcadeScene
    @State private var phaseResult: ArcadePhaseResult?
    @State private var showPhases = false
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.dismiss) private var dismiss

    init(mode: PrimeArcadeMode) {
        self.mode = mode
        _scene = State(initialValue: PrimeArcadeScene(mode: mode))
    }

    var body: some View {
        ZStack {
            PrimeArcadeSurface(scene: scene)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .clipped()
                .contentShape(Rectangle())
                .accessibilityLabel(mode.title)
                .accessibilityHidden(phaseResult != nil)
                .ignoresSafeArea()
            if let phaseResult {
                Color(red: 0.04, green: 0.08, blue: 0.12).opacity(0.82)
                resultPanel(phaseResult)
                    .padding(20)
                    .transition(.opacity)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(red: 0.06, green: 0.11, blue: 0.16).ignoresSafeArea())
        .toolbar(.hidden, for: .navigationBar)
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        .overlay(alignment: .topLeading) {
            HStack(spacing: 0) {
                Button { dismiss() } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }
                    .accessibilityLabel("Voltar ao menu")
                Button {
                    scene.suspend()
                    showPhases = true
                } label: { Image(systemName: "list.number").frame(width: 44, height: 44) }
                    .accessibilityLabel("Fases")
                Button {
                    phaseResult = nil
                    scene.retryPhase()
                } label: { Image(systemName: "arrow.counterclockwise").frame(width: 44, height: 44) }
                    .accessibilityLabel("Reiniciar")
            }
            .buttonStyle(.plain)
            .foregroundStyle(.white)
            .padding(4)
        }
        .sheet(isPresented: $showPhases) {
            NavigationStack {
                List(0...scene.unlockedStage, id: \.self) { index in
                    let title = mode == .shooter && index == 50 ? "M51 · Defesa da Terra"
                        : mode == .shooter && index == 51 ? "M52 · Missão bônus" : "Fase \(index + 1)"
                    Button {
                        showPhases = false
                        phaseResult = nil
                        scene.selectPhase(index)
                    } label: {
                        if let best = scene.phaseRecord(index) {
                            LabeledContent(title, value: "Recorde \(best.formatted())")
                        } else {
                            Text(title)
                        }
                    }
                }
                .navigationTitle("Fases")
                .toolbar { Button("Fechar") { showPhases = false } }
            }
        }
        .onAppear {
            let result = $phaseResult
            scene.phaseReady = { value in
                withAnimation(.easeOut(duration: 0.20)) { result.wrappedValue = value }
            }
        }
        .onDisappear {
            scene.phaseReady = nil
            scene.suspend()
        }
        .onChange(of: scenePhase) { phase in
            if phase != .active { scene.suspend() }
        }
    }

    private func resultPanel(_ result: ArcadePhaseResult) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Label(result.passed ? "Fase \(result.number) concluída" : "Fase \(result.number) não superada",
                  systemImage: result.passed ? "flag.checkered" : "flag")
                .font(.title3.bold())
                .foregroundStyle(Color(red: 1, green: 0.86, blue: 0.57))
                .accessibilityAddTraits(.isHeader)
            if result.crashed { Text("Percurso interrompido").foregroundStyle(.secondary) }
            LabeledContent("Pontos na fase", value: result.earned.formatted())
            if result.lives == nil { LabeledContent("Mínimo", value: result.target.formatted()) }
            LabeledContent("Recorde da fase", value: result.record?.formatted() ?? "—")
            if let lives = result.lives { LabeledContent("Vidas", value: lives.formatted()) }
            if result.passed && (result.lives == nil || result.number < Int(PPF_ARCADE_CAMPAIGN_STAGES)) {
                Button {
                    phaseResult = nil
                    scene.advancePhase()
                } label: {
                    Label(result.lives != nil && result.number == 51 ? "Missão bônus" : "Próxima fase",
                          systemImage: "arrow.right")
                        .frame(maxWidth: .infinity, minHeight: 44)
                }
                .buttonStyle(.borderedProminent)
                .tint(Color(red: 0.08, green: 0.44, blue: 0.39))
            }
            Button {
                phaseResult = nil
                scene.retryPhase()
            } label: {
                Label("Rejogar fase", systemImage: "arrow.counterclockwise")
                    .frame(maxWidth: .infinity, minHeight: 44)
            }
            .buttonStyle(.bordered)
        }
        .monospacedDigit()
        .foregroundStyle(.white)
        .padding(20)
        .frame(maxWidth: 420)
        .background(Color(red: 0.09, green: 0.15, blue: 0.19),
                    in: RoundedRectangle(cornerRadius: 8))
    }
}

private struct PrimeArcadeSurface: UIViewRepresentable {
    let scene: PrimeArcadeScene

    func makeUIView(context: Context) -> SKView {
        let view = FlightWindowView()
        view.clipsToBounds = true
        view.isMultipleTouchEnabled = true
        view.preferredFramesPerSecond = 60
        view.presentScene(scene)
        return view
    }

    func updateUIView(_ view: SKView, context: Context) {
        if view.scene !== scene { view.presentScene(scene) }
    }
}

private final class FlightWindowView: SKView {
    private weak var flightWindow: UIWindow?

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if let window {
            flightWindow = window
            PrimeProFastAppDelegate.setRaceOrientation(true, in: window)
        } else if let previous = flightWindow {
            flightWindow = nil
            (scene as? PrimeArcadeScene)?.suspend()
            PrimeProFastAppDelegate.setRaceOrientation(false, in: previous)
        }
    }

    override func safeAreaInsetsDidChange() {
        super.safeAreaInsetsDidChange()
        (scene as? PrimeArcadeScene)?.refreshCockpit()
    }
}

private final class PrimeArcadePiece: SKShapeNode {
    let number: Int
    let isPrime: Bool
    let travelSpeed: CGFloat
    let role: Int32
    var nextAttack = 0.0
    var tactics: Int32 = 0
    var escortOffset: CGFloat?
    var loot: Int32 = 0

    init(number: Int, prime: Bool, travelSpeed: CGFloat, role: Int32) {
        self.number = number
        self.isPrime = prime
        self.travelSpeed = travelSpeed
        self.role = role
        super.init()
        let radius: CGFloat = prime ? 22 : 20
        path = CGPath(ellipseIn: CGRect(x: -radius, y: -radius, width: radius * 2, height: radius * 2), transform: nil)
        fillColor = prime ? SKColor(red: 0.11, green: 0.69, blue: 0.49, alpha: 1)
                          : SKColor(red: 0.72, green: 0.20, blue: 0.29, alpha: 1)
        strokeColor = .white.withAlphaComponent(0.6)
        if role == Int32(PPF_ARCADE_ARMED) {
            strokeColor = .systemOrange
            lineWidth = 2
            glowWidth = 5
        } else if role == Int32(PPF_ARCADE_REPAIR) {
            fillColor = .systemBlue
        }
        let label = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
        label.text = role == Int32(PPF_ARCADE_REPAIR) ? "+1" : String(number)
        label.fontSize = 17
        label.verticalAlignmentMode = .center
        addChild(label)
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }

    func markLoot(_ kind: Int32) {
        loot = kind
        fillColor = kind == Int32(PPF_ARCADE_LOOT_SHIELD) ? .systemTeal : .systemBlue
        strokeColor = .cyan
        if let label = children.first as? SKLabelNode {
            label.text = kind == Int32(PPF_ARCADE_LOOT_LIFE) ? "+1" :
                kind == Int32(PPF_ARCADE_LOOT_PART) ? "PEÇA" :
                kind == Int32(PPF_ARCADE_LOOT_SHIELD) ? "ESCUDO" : "ARMA"
            label.fontSize = kind == Int32(PPF_ARCADE_LOOT_SHIELD) ? 9 : 12
        }
    }
}

private final class PrimeArcadeBolt: SKShapeNode {
    let velocity: CGVector
    let hostile: Bool

    init(at center: CGPoint, velocity: CGVector, hostile: Bool, number: Int) {
        self.velocity = velocity
        self.hostile = hostile
        super.init()
        let rect = hostile ? CGRect(x: -10, y: -10, width: 20, height: 20)
            : CGRect(x: -5, y: -10, width: 10, height: 29)
        path = CGPath(roundedRect: rect, cornerWidth: hostile ? 10 : 3, cornerHeight: hostile ? 10 : 3, transform: nil)
        fillColor = hostile ? .systemOrange : .white
        strokeColor = hostile ? .systemRed : .cyan
        glowWidth = 3
        position = center
        if hostile {
            let label = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
            label.text = String(number)
            label.fontSize = 12
            label.fontColor = .black
            label.verticalAlignmentMode = .center
            addChild(label)
        }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }
}

private final class PrimeArcadeScene: SKScene {
    private let mode: PrimeArcadeMode
    private let defaults = UserDefaults.standard
    private let player = SKShapeNode()
    private let hud = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let goalHUD = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let message = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let field = SKNode()
    private let scenery = SKNode()
    private let flightPanel = SKSpriteNode()
    private let canopy = SKShapeNode()
    private let sight = SKShapeNode()
    private let firePanel = SKShapeNode(), modePanel = SKShapeNode(), centerPanel = SKShapeNode()
    private let fireLabel = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let modeLabel = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let centerLabel = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let lookPanel = SKShapeNode()
    private let lookLabel = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let aimPanel = SKShapeNode()
    private let aimLabel = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private var aimTouch: UITouch?
    private var aiming = false
    private var aimX = 0.0, aimY = 0.14
    private var previousPilot: CGFloat?
    private var pilotVelocity = 0.0
    private var lookTouch: UITouch?
    private var lookPoint = CGPoint.zero
    private var looking = false
    private var yaw = 0.0, pitch = 0.0
    private struct ProjectedNode {
        let node: SKNode
        let position: CGPoint
        let x, y, z: CGFloat
        let hidden: Bool
    }
    private var projectedNodes: [ProjectedNode] = []
    private let motion = CMMotionManager()
    private var useTilt = true
    private var motionWait = 0.0
    private var reference: CGPoint?
    private var attitudeOrientation: UIInterfaceOrientation?
    private let enemyFighter = PrimeArcadeScene.texture("flight-enemy", ext: "png")
    private let vehicleSprite = SKSpriteNode()
    private let pulse = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let exhaust = (0..<6).map { _ in SKShapeNode(circleOfRadius: 4) }
    private let vehicleTextures: [SKTexture?]
    private let backdrop: SKTexture?
    private let shieldRing = SKShapeNode(circleOfRadius: 44)
    private var pieces: [PrimeArcadePiece] = []
    private var shots: [PrimeArcadeBolt] = []
    private let bossNode = SKNode()
    private let bossShip = SKSpriteNode()
    private let bossAura = SKShapeNode(ellipseOf: CGSize(width: 114, height: 78))
    private let bossCore = SKShapeNode(circleOfRadius: 12)
    private let bossBar = SKSpriteNode(color: .systemOrange, size: CGSize(width: 86, height: 6))
    private var bossHealth: Int32 = -1
    private var nextBossWave = 0.0
    private var bossStarted = 0.0
    private var bossGuarded: Bool {
        bossHealth > 0 && ppf_arcade_boss_guarded(Int32(stage),
            Int32(clamping: Int(max(0, combatClock - bossStarted) * 1000)),
            pieces.contains { $0.parent != nil && $0.escortOffset != nil })
    }
    private var wave = 0
    private var charge: Int32 = 0
    private var parts = 0
    private var weapon = 0
    private var destroyed = 0
    private var escortPrepared = false
    private var bossScale: CGFloat { CGFloat(ppf_arcade_boss_scale_percent(Int32(stage))) / 100 }
    private var combatClock = 0.0
    private var stars: [SKShapeNode] = []
    private static let zoneNames = ["Órbita azul", "Nebulosa", "Cinturão rochoso", "Gigante anelado", "Terra"]
    private static let zoneAnchors: [CGFloat] = [0.78, 0.82, 0.16, 0.035, 0.50]
    private lazy var zoneTextures = (0..<4).map { Self.texture("flight-zone-\($0)", ext: "jpg") }
    private var flightBackdrops: [SKSpriteNode] = []
    private var zoneBlend: CGFloat {
        min(1, max(0, CGFloat((phaseElapsed / phaseDuration - 0.44) / 0.17)))
    }
    private var planet: SKSpriteNode?
    private let earth = PrimeArcadeScene.texture("earth", ext: "png")
    private static let earthStage = Int(PPF_ARCADE_CAMPAIGN_STAGES) - 2
    private static let bonusStage = Int(PPF_ARCADE_CAMPAIGN_STAGES) - 1
    private var bossData: PPFArcadeBoss { ppf_arcade_boss(Int32(stage)) }
    private var bossName: String { "M\(stage + 1) · \(bossData.prefix)" + (stage >= 4 ? "∞" : "") }
    private var lastFrame: TimeInterval?
    private var spawnIn = Double(arcadeRules.spawn_start_ms) / 1000
    private var previousNumber: Int32 = 0
    private var played = false
    private var sinceSave: TimeInterval = 0
    private var shotDelay = 0.0
    private var shieldTime = 0.0
    private var shieldFlashUntil = 0.0
    private var hitGrace = 0.0
    private var pilotTouch: UITouch?
    private var fireTouch: UITouch?
    private var lastTouchCenter: CGPoint?
    private let flightStatus = SKLabelNode(fontNamed: "AvenirNext-DemiBold")
    private let flightHelp = SKLabelNode(fontNamed: "AvenirNext-Medium")
    private let flightSteeringHelp = SKLabelNode(fontNamed: "AvenirNext-Medium")
    private let flightTally = SKLabelNode(fontNamed: "AvenirNext-Medium")
    private var flightResultUntil = 0.0
    private var rescuedPrimes = 0
    private var missedPrimes = 0
    private var dragRemaining = CGVector.zero
    private var drift = CGVector.zero
    private var firing = false
    private var pendingShot = false
    private var visualTier = -1
    private var stage = 0
    private var phaseBaseScore: Int32 = 0
    private var phaseElapsed: TimeInterval = 0
    private var finishedPhase: ArcadePhaseResult?
    private var exitOrigin = CGPoint.zero
    private var exitStartTime: TimeInterval?
    private var phaseShown = false
    private var autoAdvance = false
    var phaseReady: ((ArcadePhaseResult) -> Void)?
    private let sound = PrimeMatchSoundPlayer()
    private var score: Int32 = 0
    private var lives = Int(arcadeRules.lives)
    private var running = false
    private var ended = false
    private var installed = false
    private var highScore = 0
    private var flight: Bool { mode == .shooter }
    private var phaseDuration: TimeInterval {
        Double(flight ? ppf_arcade_flight_duration_ms(Int32(stage)) : ppf_arcade_phase_duration_ms(false)) / 1000
    }
    private var phasePoints: Int32 { max(0, score - phaseBaseScore) }
    private var pace: Int32 { Int32(min(25, stage) * (flight ? 600 : 40)) }
    var unlockedStage: Int {
        let stored = max(0, defaults.integer(forKey: mode.storageKey + (flight ? "_campaign_unlocked" : "_timed_unlocked")))
        return flight ? min(Self.bonusStage, stored) : stored
    }

    func phaseRecord(_ index: Int) -> Int? {
        defaults.object(forKey: mode.storageKey + "_timed_best_\(index)") as? Int
    }

    init(mode: PrimeArcadeMode) {
        self.mode = mode
        let names = ["airplane", "rocket", "spaceship"]
        vehicleTextures = names.map { Self.texture($0, ext: "png") }
        backdrop = Self.texture("space", ext: "jpg")
        super.init(size: CGSize(width: 360, height: 420))
        scaleMode = .resizeFill
        highScore = max(0, defaults.integer(forKey: mode.storageKey + "_best_score"))
        if mode == .shooter, defaults.object(forKey: mode.storageKey + "_campaign_boss_hp") != nil {
            score = Int32(clamping: max(0, defaults.integer(forKey: mode.storageKey + "_last_score")))
            stage = min(unlockedStage, max(0, defaults.integer(forKey: mode.storageKey + "_timed_phase_index")))
            let storedBase = defaults.integer(forKey: mode.storageKey + "_timed_phase_base")
            phaseBaseScore = Int32(min(Int(score), max(0, storedBase)))
            phaseElapsed = min(phaseDuration, Double(max(0, defaults.integer(forKey: mode.storageKey + "_timed_elapsed"))) / 1000)
            let savedLives = defaults.object(forKey: mode.storageKey + "_remaining_lives") as? Int
            parts = min(12, max(0, defaults.integer(forKey: mode.storageKey + "_parts")))
            weapon = min(12, max(0, defaults.integer(forKey: mode.storageKey + "_weapon")))
            destroyed = max(0, defaults.integer(forKey: mode.storageKey + "_destroyed"))
            rescuedPrimes = max(0, defaults.integer(forKey: mode.storageKey + "_rescued_primes"))
            missedPrimes = max(0, defaults.integer(forKey: mode.storageKey + "_missed_primes"))
            lives = min(Int(ppf_arcade_max_lives(Int32(parts))), max(0, savedLives ?? Int(arcadeRules.lives)))
            charge = Int32(clamping: max(0, min(100, defaults.integer(forKey: mode.storageKey + "_campaign_charge"))))
            let savedHealth = defaults.object(forKey: mode.storageKey + "_campaign_boss_hp") as? Int ?? -1
            bossHealth = max(-1, min(bossData.health, Int32(clamping: savedHealth)))
            nextBossWave = 1.45
            let savedShield = defaults.integer(forKey: mode.storageKey + "_remaining_shield_ms")
            shieldTime = Double(min(Int(PPF_ARCADE_PICKUP_SHIELD_MS), max(0, savedShield))) / 1000
        }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is unavailable") }

    private static func texture(_ name: String, ext: String) -> SKTexture? {
        guard let url = Bundle.main.url(forResource: name, withExtension: ext, subdirectory: "arcade"),
              let image = UIImage(contentsOfFile: url.path) else { return nil }
        return SKTexture(image: image)
    }

    override func didMove(to view: SKView) {
        isUserInteractionEnabled = true
        guard !installed else { return }
        installed = true
        useTilt = hasFlightMotion && (UserDefaults.standard.object(forKey: mode.storageKey + "_tilt_enabled") as? Bool ?? true)
        backgroundColor = SKColor(red: 0.06, green: 0.10, blue: 0.15, alpha: 1)
        addChild(field)
        scenery.zPosition = -1
        addChild(scenery)

        let ship = CGMutablePath()
        ship.move(to: CGPoint(x: 0, y: 20))
        ship.addLines(between: [CGPoint(x: 0, y: 20), CGPoint(x: -18, y: -15),
                                CGPoint(x: 0, y: -8), CGPoint(x: 18, y: -15)])
        ship.closeSubpath()
        player.path = ship
        player.fillColor = SKColor(red: 0.27, green: 0.76, blue: 0.97, alpha: 1)
        player.strokeColor = .white
        player.zPosition = 2
        player.addChild(vehicleSprite)
        exhaust.forEach {
            $0.strokeColor = .clear
            $0.zPosition = 1
            $0.isHidden = true
            field.addChild($0)
        }
        player.isHidden = true
        shieldRing.fillColor = .cyan.withAlphaComponent(0.16)
        shieldRing.strokeColor = .cyan
        shieldRing.lineWidth = 3
        shieldRing.glowWidth = 5
        shieldRing.zPosition = 3
        shieldRing.isHidden = shieldTime <= 0
        shieldRing.isHidden = true
        flightPanel.texture = Self.texture("flight-cockpit", ext: "png")
        flightPanel.anchorPoint = CGPoint(x: 0.5, y: 0)
        flightPanel.color = SKColor(red: 0.07, green: 0.12, blue: 0.16, alpha: 1)
        flightPanel.zPosition = 8
        addChild(flightPanel)
        for frame in [canopy, sight, firePanel, modePanel, centerPanel, lookPanel, aimPanel] {
            frame.zPosition = 9
            addChild(frame)
        }
        for caption in [fireLabel, modeLabel, centerLabel, lookLabel, aimLabel] {
            caption.zPosition = 10
            caption.fontColor = .white
            caption.verticalAlignmentMode = .center
            addChild(caption)
        }
        if flight {
            bossNode.zPosition = 2
            bossNode.isHidden = true
            bossAura.fillColor = .systemRed.withAlphaComponent(0.24)
            bossAura.strokeColor = .systemOrange
            bossShip.texture = Self.texture("flight-commander", ext: "png") ?? vehicleTextures[2]
            let source = bossShip.texture?.size() ?? CGSize(width: 1, height: 1)
            bossShip.size = CGSize(width: 108, height: min(78, 108 * source.height / source.width))
            let track = SKSpriteNode(color: .systemRed, size: CGSize(width: 86, height: 6))
            track.position.y = -47
            bossBar.anchorPoint = CGPoint(x: 0, y: 0.5)
            bossBar.position = CGPoint(x: -43, y: -47)
            bossNode.addChild(bossAura)
            bossNode.addChild(bossShip)
            bossCore.fillColor = .clear
            bossCore.strokeColor = .systemYellow
            bossCore.glowWidth = 7
            bossCore.zPosition = 1
            bossNode.addChild(bossCore)
            bossNode.addChild(track)
            bossNode.addChild(bossBar)
            field.addChild(bossNode)
            positionBoss()
        }
        positionPlayer()
        shieldRing.position = player.position
        updateScenery()

        hud.fontSize = 14
        hud.position = CGPoint(x: size.width / 2, y: size.height - 26)
        hud.zPosition = 5
        addChild(hud)
        goalHUD.fontSize = 12
        goalHUD.fontColor = SKColor(red: 0.65, green: 0.92, blue: 0.83, alpha: 1)
        goalHUD.zPosition = 5
        addChild(goalHUD)
        message.fontSize = 17
        message.position = CGPoint(x: size.width / 2, y: size.height / 2)
        message.zPosition = 5
        addChild(message)
        pulse.fontSize = 16
        pulse.zPosition = 5
        pulse.alpha = 0
        addChild(pulse)
        for label in [flightStatus, flightHelp, flightSteeringHelp, flightTally] {
            label.fontSize = 13
            label.zPosition = 12
            addChild(label)
        }
        layoutScene()
        setPrompt()
        refreshHUD()
        _ = completePhaseIfNeeded(crashed: flight && lives == 0, restored: true)
    }

    override func didChangeSize(_ oldSize: CGSize) {
        super.didChangeSize(oldSize)
        restoreProjection()
        resetFlightMotion()
        if installed {
            if oldSize.width > 0 && oldSize.height > 0 {
                let sx = size.width / oldSize.width, sy = size.height / oldSize.height
                player.position.x *= sx
                player.position.y *= sy
                for piece in pieces {
                    piece.position.x *= sx
                    piece.position.y *= sy
                }
                for shot in shots {
                    shot.position.x *= sx
                    shot.position.y *= sy
                }
            }
            layoutScene()
        }
    }

    private func layoutScene() {
        hud.position = CGPoint(x: size.width / 2, y: size.height - 25)
        hud.fontSize = size.width < 350 ? 11 : 14
        goalHUD.position = CGPoint(x: size.width / 2, y: size.height - 44)
        message.position = CGPoint(x: size.width / 2, y: size.height / 2)
        flightTally.position = CGPoint(x: size.width / 2, y: size.height - 60)
        flightTally.fontSize = 11
        positionBoss()
        movePlayer(to: player.position)
        refreshCockpit()
        visualTier = -1
        updateScenery()
    }

    private func updateScenery() {
        let tier = Int(ppf_arcade_vehicle(Int32(stage)))
        if stage == visualTier {
            moveStars()
            return
        }
        visualTier = stage
        scenery.removeAllChildren()
        configureVehicle(tier)
        backgroundColor = SKColor(red: 0.035, green: 0.06, blue: 0.095, alpha: 1)
        let first = Int(ppf_arcade_flight_zone(Int32(stage), false))
        let second = Int(ppf_arcade_flight_zone(Int32(stage), true))
        flightBackdrops = (first == second ? [first] : [first, second]).enumerated().map { layer, zone in
            let texture = zone < zoneTextures.count ? (zoneTextures[zone] ?? backdrop) : backdrop
            let photo = SKSpriteNode(texture: texture, color: backgroundColor, size: size)
            if let texture {
                let image = texture.size()
                let scale = 1.12 * max(size.width / image.width, size.height / image.height)
                photo.size = CGSize(width: image.width * scale, height: image.height * scale)
            }
            photo.zPosition = CGFloat(-4 + layer)
            scenery.addChild(photo)
            return photo
        }

        planet = nil
        if let earth {
            let globe = SKSpriteNode(texture: earth)
            globe.alpha = stage == Self.earthStage ? 1 : 0.77
            globe.zPosition = -1
            scenery.addChild(globe)
            planet = globe
        }
        stars = (0..<160).map { index in
            let dot = SKShapeNode(circleOfRadius: index.isMultiple(of: 5) ? 1.7 : 0.8)
            dot.fillColor = .white.withAlphaComponent(index.isMultiple(of: 5) ? 0.5 : 0.23)
            dot.strokeColor = .clear
            dot.zPosition = -2
            scenery.addChild(dot)
            return dot
        }
        moveStars()
    }

    private func moveStars() {
        let w = max(1, size.width), h = max(1, size.height)
        let skyYaw = yaw + Double(player.position.x / w - 0.5) * 0.55
        let skyPitch = pitch - Double(0.42 - player.position.y / h) * 0.35
        let visibility = CGFloat(max(0, 1 - abs(skyYaw) * 0.56 - abs(skyPitch) * 0.52))
        for (index, photo) in flightBackdrops.enumerated() {
            photo.alpha = (index == 0 ? 1 : zoneBlend) * visibility
            let zone = Int(ppf_arcade_flight_zone(Int32(stage), index != 0))
            let anchor = Self.zoneAnchors[zone]
            let drift = 0.42 * min(anchor, 1 - anchor)
            let overflow = photo.size.width - size.width
            let offset = -overflow * anchor + CGFloat(sin(combatClock / 18)) * overflow * drift
            let pan = CGFloat(tan(max(-1.15, min(1.15, yaw)))) * h * 0.78
            let rise = CGFloat(tan(max(-0.9, min(0.9, pitch)))) * h * 0.66
            photo.position.x = photo.size.width / 2 + offset - pan - (player.position.x - w / 2) * 0.33
            photo.position.y = h / 2 - CGFloat(sin(combatClock / 23)) * (photo.size.height - h) * 0.24
            photo.position.y += rise + (player.position.y - h * 0.42) * 0.23
        }
        for (index, star) in stars.enumerated() {
            let p = ppf_flight_star(Int32(index), skyYaw, skyPitch)
            star.isHidden = p.scale <= 0
            if !star.isHidden { star.position = screenPoint(p) }
        }
        if let planet {
            let p = ppf_flight_projection(stage == Self.earthStage ? 0.72 : 1.30, -0.18, 1.65, skyYaw, skyPitch)
            planet.isHidden = p.scale <= 0
            if !planet.isHidden {
                let d = min(size.height * 0.74, size.height * 0.98 * CGFloat(p.scale))
                planet.size = CGSize(width: d, height: d)
                planet.position = screenPoint(p)
            }
        }
    }

    private func configureVehicle(_ tier: Int) {
        let texture = vehicleTextures[tier]
        vehicleSprite.texture = texture
        vehicleSprite.setScale(1 + CGFloat(parts) * 0.012)
        vehicleSprite.isHidden = texture == nil
        player.fillColor = texture == nil ? .systemTeal : .clear
        player.strokeColor = texture == nil ? .white : .clear
        guard let texture else { return }
        let source = texture.size()
        let scale = min(72 / source.width, 70 / source.height)
        vehicleSprite.size = CGSize(width: source.width * scale, height: source.height * scale)
        vehicleSprite.position = .zero
    }

    private func animateVehicle(_ time: TimeInterval) {
        for (index, puff) in exhaust.enumerated() {
            let life = (time * 2.2 + Double(index) / 6).truncatingRemainder(dividingBy: 1)
            let p = CGFloat(life)
            puff.isHidden = false
            puff.position = CGPoint(x: player.position.x + CGFloat(index % 3 - 1) * p * 11,
                                    y: player.position.y - 32 - p * 32)
            puff.setScale(0.65 + p * 1.45)
            puff.fillColor = SKColor.cyan.withAlphaComponent((1 - p) * 0.35)
        }
    }

    private func playEffect(_ name: String) {
        let enabled = defaults.object(forKey: "prime_match_sound_enabled") as? Bool ?? true
        sound.play(name, enabled: enabled)
    }

    @discardableResult
    private func completePhaseIfNeeded(crashed: Bool = false, restored: Bool = false) -> Bool {
        guard finishedPhase == nil else { return false }
        let elapsed = Int32((phaseElapsed * 1000).rounded(.down))
        let remainingLives = Int32(crashed ? 0 : lives)
        let outcome = flight ? ppf_arcade_flight_outcome(remainingLives, bossHealth)
            : ppf_arcade_phase_outcome(Int32(stage), false, elapsed, phasePoints, crashed)
        guard outcome != Int32(PPF_ARCADE_PHASE_RUNNING) else { return false }
        let passed = outcome == Int32(PPF_ARCADE_PHASE_PASSED)
        let bestKey = mode.storageKey + "_timed_best_\(stage)"
        if flight || !crashed, Int(phasePoints) > (phaseRecord(stage) ?? -1) {
            defaults.set(Int(phasePoints), forKey: bestKey)
        }
        if passed {
            let next = flight ? min(Self.bonusStage, stage + 1) : stage + 1
            defaults.set(max(unlockedStage, next), forKey: mode.storageKey + (flight ? "_campaign_unlocked" : "_timed_unlocked"))
            if flight && next > stage { storeKit(for: next) }
        }
        running = false
        firing = false
        pilotTouch = nil
        fireTouch = nil
        motion.stopDeviceMotionUpdates()
        motion.stopAccelerometerUpdates()
        updateCockpit()
        message.text = ""
        exitOrigin = player.position
        exitStartTime = restored ? -1 : nil
        saveProgress()
        finishedPhase = ArcadePhaseResult(number: stage + 1, earned: Int(phasePoints),
                                         target: Int(ppf_arcade_phase_target(Int32(stage), flight)),
                                         record: phaseRecord(stage), lives: flight ? lives : nil,
                                         passed: passed, crashed: crashed)
        if passed && !restored {
            autoAdvance = true
            playEffect("ppf_pm_victory")
            if flight { showPulse("Fase \(stage + 1) concluída") }
        }
        return true
    }

    private func animatePhaseExit(_ time: TimeInterval, result: ArcadePhaseResult) {
        if exitStartTime == nil { exitStartTime = time }
        let start = exitStartTime ?? time
        let t = start < 0 ? 1 : min(1, max(0, (time - start) / 0.85))
        let ease = CGFloat(t * t * (3 - 2 * t))
        if !result.crashed {
            player.position.y = exitOrigin.y + (size.height + 120 - exitOrigin.y) * ease
        }
        shieldRing.position = player.position
        if t < 1 {
            animateVehicle(time)
        } else {
            player.isHidden = !result.crashed
            shieldRing.isHidden = true
            exhaust.forEach { $0.isHidden = true }
            field.isPaused = true
            if flight && result.passed && stage < Self.earthStage && autoAdvance {
                if start < 0 || time - start >= 1.45 { advancePhase() }
            } else if !phaseShown, let phaseReady {
                phaseShown = true
                phaseReady(result)
            }
        }
    }

    func advancePhase() {
        guard finishedPhase?.passed == true, !flight || stage < Self.bonusStage else { return }
        preparePhase(stage + 1, base: score)
    }

    func retryPhase() {
        preparePhase(stage, base: phaseBaseScore)
    }

    func selectPhase(_ index: Int) {
        guard (0...unlockedStage).contains(index) else { return }
        preparePhase(index, base: 0, start: false)
    }

    private func flightOutcome(_ text: String, _ color: SKColor) {
        flightStatus.text = text
        flightStatus.fontColor = color
        flightResultUntil = combatClock + 2.6
    }

    private func showPulse(_ label: String) {
        pulse.removeAllActions()
        pulse.text = label
        pulse.alpha = 1
        pulse.run(.sequence([.wait(forDuration: 0.65), .fadeOut(withDuration: 0.3)]))
    }

    private func beginIfNeeded() {
        guard installed, finishedPhase == nil, size.width > size.height else { return }
        if !running {
            running = true
            field.isPaused = false
            lastFrame = nil
            reference = nil
            startFlightMotion()
            message.text = ""
            if flight && phaseElapsed == 0 {
                if stage == 0 { showPulse("Defesa digital da Terra") }
                else if stage == Self.earthStage { showPulse("Terra  ·  Defesa final") }
            }
        }
    }

    private func shoot() {
        guard shotDelay <= 0 else { return }
        let start = CGPoint(x: player.position.x, y: player.position.y + CGFloat(arcadeRules.shot_offset))
        let aim = readAim()
        let velocity = aiming ? CGVector(dx: CGFloat(aim.vx), dy: CGFloat(aim.forward))
                              : CGVector(dx: 0, dy: CGFloat(arcadeRules.shot_speed))
        launch(at: start, velocity: velocity, hostile: false)
        pendingShot = false
        shotDelay = Double(max(105, Int(arcadeRules.shot_cooldown_ms) - 6 * weapon)) / 1000
    }

    private func launch(at center: CGPoint, velocity: CGVector, hostile: Bool, number: Int = 4) {
        let shot = PrimeArcadeBolt(at: center, velocity: velocity, hostile: hostile, number: number)
        field.addChild(shot)
        shots.append(shot)
    }

    private func preparePhase(_ index: Int, base: Int32, start: Bool = true) {
        guard installed else { return }
        suspend()
        resetView()
        aimX = 0
        aimY = 0.14
        score = base
        stage = index
        phaseBaseScore = base
        phaseElapsed = 0
        finishedPhase = nil
        phaseShown = false
        exitStartTime = nil
        player.isHidden = false
        lives = Int(arcadeRules.lives)
        if flight {
            let loadout = kit(for: stage)
            parts = loadout[0]
            weapon = loadout[1]
            lives = loadout[2]
        }
        destroyed = 0
        escortPrepared = false
        ended = false
        pieces.forEach { $0.removeFromParent() }
        shots.forEach { $0.removeFromParent() }
        pieces.removeAll()
        shots.removeAll()
        spawnIn = Double(arcadeRules.spawn_start_ms) / 1000
        previousNumber = 0
        bossHealth = -1
        bossStarted = 0
        bossNode.isHidden = true
        wave = 0
        charge = 0
        combatClock = 0
        flightResultUntil = 0
        rescuedPrimes = 0
        missedPrimes = 0
        visualTier = -1
        field.children.filter { $0.name == "particleBurst" }.forEach { $0.removeFromParent() }
        played = false
        sinceSave = 0
        shotDelay = 0
        shieldTime = 0
        shieldFlashUntil = 0
        hitGrace = 0
        shieldRing.isHidden = true
        pulse.removeAllActions()
        pulse.alpha = 0
        exhaust.forEach { $0.isHidden = true }
        positionPlayer()
        updateScenery()
        setPrompt()
        refreshHUD()
        if start { beginIfNeeded() }
        saveProgress()
    }

    func suspend() {
        restoreProjection()
        running = false
        autoAdvance = false
        lastFrame = nil
        field.isPaused = true
        resetFlightMotion()
        pilotTouch = nil
        fireTouch = nil
        lookTouch = nil
        aimTouch = nil
        previousPilot = nil
        pilotVelocity = 0
        motion.stopDeviceMotionUpdates()
        motion.stopAccelerometerUpdates()
        pendingShot = false
        lastTouchCenter = nil
        firing = false
        updateCockpit()
        saveProgress()
        if !ended && finishedPhase == nil { setPrompt() }
    }

    private func positionPlayer() {
        player.removeAllActions()
        resetFlightMotion()
        movePlayer(to: CGPoint(x: size.width / 2, y: CGFloat(arcadeRules.ship_y)))
    }

    private func setPrompt() {
        message.text = size.width <= size.height ? "Vire o celular" :
            (played || phaseElapsed > 0) ? "Toque para continuar" : "Toque para começar"
    }

    private var safe: UIEdgeInsets { view?.window?.safeAreaInsets ?? .zero }
    private var hasFlightMotion: Bool { motion.isDeviceMotionAvailable || motion.isAccelerometerAvailable }
    private var fireRect: CGRect { CGRect(x: size.width - safe.right - 104, y: safe.bottom + 12, width: 92, height: 64) }
    private var lookRect: CGRect { CGRect(x: size.width - safe.right - 193, y: safe.bottom + 12, width: 81, height: 45) }
    private var aimRect: CGRect { CGRect(x: size.width - safe.right - 275, y: safe.bottom + 12, width: 74, height: 45) }
    private var modeRect: CGRect { CGRect(x: safe.left + 12, y: safe.bottom + 12, width: 86, height: 45) }
    private var centerRect: CGRect { CGRect(x: safe.left + 12, y: safe.bottom + 61, width: 86, height: 45) }

    func refreshCockpit() {
        guard installed else { return }
        flightPanel.size = CGSize(width: size.width * 1.05, height: size.height * 0.36)
        flightPanel.position = CGPoint(x: size.width / 2, y: -size.height * 0.09)
        flightPanel.isHidden = size.width <= size.height
        let screen = CGRect(x: 4, y: 4, width: max(1, size.width - 8), height: max(1, size.height - 8))
        canopy.path = CGPath(roundedRect: screen, cornerWidth: 17, cornerHeight: 17, transform: nil)
        canopy.lineWidth = 2
        canopy.fillColor = .clear
        sight.lineWidth = 2
        for (node, caption, box) in [(firePanel, fireLabel, fireRect), (modePanel, modeLabel, modeRect),
                                      (centerPanel, centerLabel, centerRect), (lookPanel, lookLabel, lookRect),
                                      (aimPanel, aimLabel, aimRect)] {
            node.path = CGPath(roundedRect: box, cornerWidth: 7, cornerHeight: 7, transform: nil)
            node.strokeColor = .clear
            caption.position = CGPoint(x: box.midX, y: box.midY)
            caption.fontSize = node === firePanel ? 15 : 12
        }
        if !running && finishedPhase == nil { setPrompt() }
        updateCockpit()
    }

    private func updateCockpit() {
        let landscape = size.width > size.height
        flightPanel.zRotation = CGFloat(Double(player.position.x / max(1, size.width) - 0.5) * 11 * .pi / 180)
        sight.isHidden = !landscape || looking
        canopy.isHidden = !landscape || shieldTime <= 0
        canopy.strokeColor = .cyan.withAlphaComponent(combatClock < shieldFlashUntil ? 0.84 : 0.40)
        sight.strokeColor = aiming ? .systemYellow : .cyan.withAlphaComponent(shieldTime > 0 ? 0.85 : 0.58)
        firePanel.isHidden = !landscape
        fireLabel.isHidden = firePanel.isHidden
        lookPanel.isHidden = !landscape
        lookLabel.isHidden = !landscape
        aimPanel.isHidden = !landscape
        aimLabel.isHidden = !landscape
        modePanel.isHidden = !landscape || !hasFlightMotion
        modeLabel.isHidden = modePanel.isHidden
        centerPanel.isHidden = modePanel.isHidden || !useTilt
        centerLabel.isHidden = centerPanel.isHidden
        fireLabel.text = "Atirar"
        lookLabel.text = looking ? "Frente" : "Olhar"
        aimLabel.text = "Mira livre"
        aimPanel.fillColor = aiming ? .systemOrange.withAlphaComponent(0.54) : .darkGray.withAlphaComponent(0.87)
        lookPanel.fillColor = looking ? .systemTeal.withAlphaComponent(0.62) : .darkGray.withAlphaComponent(0.87)
        modeLabel.text = useTilt ? "Inclinação ON" : "Toque"
        centerLabel.text = "Recalibrar"
        firePanel.fillColor = SKColor(red: firing ? 0.68 : 0.38, green: firing ? 0.32 : 0.21, blue: 0.15, alpha: 0.96)
        modePanel.fillColor = useTilt ? .systemTeal.withAlphaComponent(0.62) : .darkGray.withAlphaComponent(0.87)
        centerPanel.fillColor = .darkGray.withAlphaComponent(0.87)
        if !sight.isHidden { drawAim() }
        let showingResult = combatClock < flightResultUntil
        let showingHelp = stage == 0 && combatClock < 16 && !showingResult
        flightStatus.isHidden = !landscape || (!showingResult && !showingHelp)
        flightHelp.isHidden = !landscape || !showingHelp
        let motionWarning = useTilt && motionWait > 2
        flightSteeringHelp.isHidden = !landscape || (!showingHelp && !motionWarning)
        pulse.isHidden = !landscape || showingResult || showingHelp
        if showingHelp {
            flightStatus.fontColor = .white
            flightStatus.text = "Verde: aproxime para resgatar"
            flightHelp.fontColor = SKColor(red: 1, green: 0.71, blue: 0.71, alpha: 1)
            flightHelp.text = "Vermelho: atire ou desvie"
            flightSteeringHelp.text = useTilt ? "Incline para alinhar a mira" : "Arraste para alinhar a mira"
        }
        if motionWarning { flightSteeringHelp.text = "Sem dados do sensor: selecione Toque para jogar" }
        let x = size.width - safe.right - 20
        let top = size.height - safe.top - 96
        let width = max(36, (size.width - safe.left - safe.right) * 0.46 - 16)
        for (label, y) in [(pulse, top), (flightStatus, top), (flightHelp, top - 23), (flightSteeringHelp, top - 46)] {
            label.horizontalAlignmentMode = .right
            label.verticalAlignmentMode = .center
            label.position = CGPoint(x: x, y: y)
            label.setScale(1)
            label.fontSize = 12
            if label.frame.width > width { label.fontSize *= width / label.frame.width }
        }
    }

    private func readAim() -> PPFFlightAim {
        let height = max(1, Double(size.height)), muzzle = Double(arcadeRules.shot_offset)
        let travel = (height - Double(player.position.y) - muzzle) / height
        return ppf_flight_aim(aimX, aimY, muzzle / height, travel, Double(arcadeRules.shot_speed))
    }

    private func aimPoint() -> CGPoint {
        let aim = readAim()
        return CGPoint(x: size.width / 2 + CGFloat(aim.x) * size.height,
                       y: size.height * (0.56 - CGFloat(aim.y)))
    }

    private func setAimPoint(_ point: CGPoint) {
        let height = max(1, Double(size.height))
        aimX = Double(point.x - size.width / 2) / height
        aimY = 0.56 - Double(point.y) / height
    }

    private func drawAim() {
        let point = aiming ? aimPoint() : CGPoint(x: size.width / 2, y: size.height * 0.35)
        let line = CGMutablePath()
        line.move(to: CGPoint(x: point.x - 20, y: point.y))
        line.addLine(to: CGPoint(x: point.x - 8, y: point.y))
        line.move(to: CGPoint(x: point.x + 8, y: point.y))
        line.addLine(to: CGPoint(x: point.x + 20, y: point.y))
        line.move(to: CGPoint(x: point.x, y: point.y - 5))
        line.addLine(to: CGPoint(x: point.x, y: point.y + 5))
        if aiming {
            line.addEllipse(in: CGRect(x: point.x - 12, y: point.y - 12, width: 24, height: 24))
        } else {
            for index in 0..<9 {
                let y = size.height * (0.51 - CGFloat(index) * 0.025)
                line.addEllipse(in: CGRect(x: point.x - 1, y: y - 1, width: 2, height: 2))
            }
        }
        sight.path = line
    }

    private func startFlightMotion() {
        motionWait = 0
        if motion.isDeviceMotionAvailable {
            if !motion.isDeviceMotionActive {
                motion.deviceMotionUpdateInterval = 1.0 / 60
                motion.startDeviceMotionUpdates()
            }
        } else if motion.isAccelerometerAvailable && !motion.isAccelerometerActive {
            motion.accelerometerUpdateInterval = 1.0 / 60
            motion.startAccelerometerUpdates()
        }
    }

    private func attitude() -> CGPoint? {
        guard let gravity = motion.deviceMotion?.gravity ?? motion.accelerometerData?.acceleration,
              gravity.x.isFinite, gravity.y.isFinite, gravity.z.isFinite,
              gravity.x * gravity.x + gravity.y * gravity.y + gravity.z * gravity.z > 0.04 else { return nil }
        let orientation = view?.window?.windowScene?.interfaceOrientation ?? .landscapeLeft
        if attitudeOrientation != orientation {
            attitudeOrientation = orientation
            reference = nil
        }
        switch orientation {
        case .landscapeRight: return CGPoint(x: -gravity.y, y: -gravity.z)
        case .portraitUpsideDown: return CGPoint(x: -gravity.x, y: -gravity.z)
        case .portrait: return CGPoint(x: gravity.x, y: -gravity.z)
        default: return CGPoint(x: gravity.y, y: -gravity.z)
        }
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard finishedPhase == nil, size.width > size.height else { return }
        for touch in touches {
            let point = touch.location(in: self)
            if aimRect.contains(point) {
                aiming.toggle()
                aimTouch = nil
                resetView()
            } else if lookRect.contains(point) {
                if looking { resetView() } else { looking = true }
            } else if hasFlightMotion && modeRect.contains(point) {
                useTilt.toggle()
                UserDefaults.standard.set(useTilt, forKey: mode.storageKey + "_tilt_enabled")
                resetFlightMotion()
                pilotTouch = nil
                if useTilt { beginIfNeeded() }
                reference = attitude()
            } else if useTilt && centerRect.contains(point) {
                resetFlightMotion()
                beginIfNeeded()
                reference = attitude()
                showPulse(reference == nil ? "Mantenha o celular firme" : "Inclinação recalibrada")
            } else {
                beginIfNeeded()
                if fireRect.contains(point) && fireTouch == nil {
                    resetView()
                    fireTouch = touch
                    firing = true
                    pendingShot = true
                    shoot()
                    playEffect("ppf_pm_tap")
                } else if looking && lookTouch == nil {
                    lookTouch = touch
                    lookPoint = point
                } else if !looking && aiming && aimTouch == nil {
                    if useTilt || point.y > size.height * 0.27 {
                        aimTouch = touch
                        setAimPoint(point)
                    } else if pilotTouch == nil {
                        pilotTouch = touch
                        lastTouchCenter = point
                    }
                } else if !useTilt && pilotTouch == nil {
                    pilotTouch = touch
                    lastTouchCenter = point
                }
            }
        }
        updateCockpit()
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent?) {
        if looking, let touch = lookTouch, touches.contains(touch) {
            let p = touch.location(in: self)
            yaw = (yaw + Double(p.x - lookPoint.x) * .pi / max(1, Double(size.width) * 0.58)).remainder(dividingBy: 2 * .pi)
            pitch = min(1.42, max(-1.42, pitch - Double(p.y - lookPoint.y) * 0.008))
            lookPoint = p
            moveStars()
            return
        }
        if !looking, let touch = aimTouch, touches.contains(touch) {
            setAimPoint(touch.location(in: self))
            drawAim()
        }
        guard running, !looking, !useTilt, let pilot = pilotTouch, touches.contains(pilot),
              let previous = lastTouchCenter else { return }
        let center = pilot.location(in: self)
        dragRemaining.dx = min(size.width, max(-size.width, dragRemaining.dx + center.x - previous.x))
        dragRemaining.dy = min(size.height, max(-size.height, dragRemaining.dy + center.y - previous.y))
        lastTouchCenter = center
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let pilot = pilotTouch, touches.contains(pilot) { pilotTouch = nil; lastTouchCenter = nil }
        if let trigger = fireTouch, touches.contains(trigger) { fireTouch = nil; firing = false }
        if let camera = lookTouch, touches.contains(camera) { lookTouch = nil }
        if let crosshair = aimTouch, touches.contains(crosshair) { aimTouch = nil }
        updateCockpit()
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let pilot = pilotTouch, touches.contains(pilot) { resetFlightMotion() }
        pendingShot = false
        touchesEnded(touches, with: event)
    }

    private func resetFlightMotion() {
        dragRemaining = .zero
        drift = .zero
    }

    private func updateFlightMotion(_ dt: Double) {
        guard dt > 0 else { return }
        let dx: CGFloat
        let dy: CGFloat
        if useTilt {
            let response = CGFloat(-expm1(-dt * 10))
            var target = CGVector.zero
            let sample = attitude()
            if sample == nil {
                motionWait += dt
                // DeviceMotion can be available without delivering samples; try the accelerometer.
                if motionWait > 0.8 && motion.isAccelerometerAvailable && !motion.isAccelerometerActive {
                    motion.accelerometerUpdateInterval = 1.0 / 60
                    motion.startAccelerometerUpdates()
                    reference = nil
                }
            } else { motionWait = 0 }
            if let sample = sample {
                if reference == nil { reference = sample }
                let center = reference ?? sample
                target = CGVector(dx: CGFloat(ppf_drive_tilt(Double(sample.x), Double(center.x))) * 315,
                                  dy: CGFloat(ppf_drive_tilt(Double(sample.y), Double(center.y))) * -205)
            }
            dx = target.dx * CGFloat(dt) + (drift.dx - target.dx) * response / 10
            dy = target.dy * CGFloat(dt) + (drift.dy - target.dy) * response / 10
            drift.dx += (target.dx - drift.dx) * response
            drift.dy += (target.dy - drift.dy) * response
        } else {
            let response = CGFloat(-expm1(-dt * 18))
            dx = abs(dragRemaining.dx) < 0.25 ? dragRemaining.dx : dragRemaining.dx * response
            dy = abs(dragRemaining.dy) < 0.25 ? dragRemaining.dy : dragRemaining.dy * response
            dragRemaining.dx -= dx
            dragRemaining.dy -= dy
        }
        let target = CGPoint(x: player.position.x + dx, y: player.position.y + dy)
        movePlayer(to: target)
        if player.position.x != target.x {
            dragRemaining.dx = 0
            drift.dx = 0
        }
        if player.position.y != target.y {
            dragRemaining.dy = 0
            drift.dy = 0
        }
    }

    private func movePlayer(to target: CGPoint) {
        let minX = min(size.width / 2, CGFloat(arcadeRules.ship_margin))
        let maxX = size.width - minX
        let top = min(size.height / 2, 92)
        let bossLimit = bossHealth > 0 ? min(size.height * 0.58, size.height - bossNode.position.y + 55) : top
        let maxY = size.height - max(top, bossLimit)
        let minY = min(maxY, CGFloat(arcadeRules.control_height) + 36)
        let x = min(maxX, max(minX, target.x))
        let y = min(maxY, max(minY, target.y))
        player.position = CGPoint(x: x, y: y)
        shieldRing.position = player.position
    }

    override func update(_ currentTime: TimeInterval) {
        restoreProjection()
        if let finishedPhase {
            animatePhaseExit(currentTime, result: finishedPhase)
            return
        }
        guard running else { return }
        defer { if running { lastFrame = currentTime } }
        guard let lastFrame else { return }
        let frame = min(Double(arcadeRules.max_frame_ms) / 1000, max(0, currentTime - lastFrame))
        let delta = flight && bossHealth >= 0 ? frame : min(max(0, phaseDuration - phaseElapsed), frame)
        updateFlightMotion(delta)
        if let previous = previousPilot, delta > 0 {
            let estimate = Double(player.position.x - previous) / (max(1, Double(size.width)) * delta)
            pilotVelocity += (min(0.72, max(-0.72, estimate)) - pilotVelocity) * 0.15
        }
        previousPilot = player.position.x
        phaseElapsed = min(phaseDuration, phaseElapsed + delta)
        combatClock += delta
        played = true
        spawnIn -= delta
        shotDelay = max(0, shotDelay - delta)
        shieldTime = max(0, shieldTime - delta)
        hitGrace = max(0, hitGrace - delta)
        shieldRing.position = player.position
        shieldRing.isHidden = shieldTime <= 0
        let shieldFlashing = combatClock < shieldFlashUntil
        shieldRing.strokeColor = shieldFlashing ? .white : .cyan
        shieldRing.glowWidth = shieldFlashing ? 10 : 5
        if firing || pendingShot { shoot() }
        if spawnIn <= 0 && bossHealth < 0 && phaseDuration - phaseElapsed > 8.5 { spawn() }
        updateFlight(delta)
        if lives > 0 && bossHealth < 0 && phaseElapsed >= phaseDuration - 0.00001 { startBoss() }
        updateCockpit()
        pieces.removeAll { $0.parent == nil }
        shots.removeAll { $0.parent == nil }
        _ = completePhaseIfNeeded()
        updateScenery()
        refreshHUD()
        if mode == .shooter && running {
            sinceSave += delta
            if sinceSave >= 1.8 { saveProgress() }
        }
    }

    private func resetView() {
        looking = false
        lookTouch = nil
        yaw = 0
        pitch = 0
        moveStars()
    }

    private func screenPoint(_ p: PPFDriveProjection) -> CGPoint {
        CGPoint(x: size.width / 2 + CGFloat(p.x) * size.height,
                y: size.height * 0.56 - CGFloat(p.y) * size.height)
    }

    private func restoreProjection() {
        for old in projectedNodes {
            old.node.position = old.position
            old.node.xScale = old.x
            old.node.yScale = old.y
            old.node.zPosition = old.z
            old.node.isHidden = old.hidden
        }
        projectedNodes.removeAll(keepingCapacity: true)
    }

    override func didFinishUpdate() {
        let height = max(1, Double(size.height))
        for node in field.children where node is PrimeArcadePiece || node is PrimeArcadeBolt ||
            node === bossNode || node.name == "particleBurst" {
            let origin = node.position
            projectedNodes.append(ProjectedNode(node: node, position: origin, x: node.xScale,
                                               y: node.yScale, z: node.zPosition, hidden: node.isHidden))
            let x = Double(origin.x - player.position.x) * 0.85 / height
            let depth = 0.85 + Double(origin.y - player.position.y) * 3.2 / height
            let p = ppf_flight_projection(x, 0.23, depth, yaw, pitch)
            node.isHidden = node.isHidden || p.scale <= 0
            if node.isHidden { continue }
            node.position = screenPoint(p)
            if let shot = node as? PrimeArcadeBolt, !shot.hostile {
                let end = ppf_flight_projection(x + Double(shot.velocity.dx) * 0.05 * 0.85 / height,
                    0.23, depth + Double(shot.velocity.dy) * 0.05 * 3.2 / height, yaw, pitch)
                if end.scale > 0 {
                    node.zRotation = CGFloat(atan2(p.x - end.x, p.y - end.y))
                }
            }
            node.xScale *= CGFloat(p.scale)
            node.yScale *= CGFloat(p.scale)
            node.zPosition = 1 + CGFloat(p.scale) * 2
        }
    }

    private func particleBurst(at center: CGPoint, prime: Bool, scale: CGFloat = 1) {
        let parent = SKNode()
        parent.name = "particleBurst"
        parent.position = center
        parent.setScale(scale)
        parent.zPosition = 4
        field.addChild(parent)
        let color = prime ? SKColor(red: 1, green: 0.85, blue: 0.51, alpha: 1)
                          : SKColor(red: 1, green: 0.50, blue: 0.40, alpha: 1)
        let ring = SKShapeNode(circleOfRadius: 8)
        ring.strokeColor = color
        ring.lineWidth = 2.5
        parent.addChild(ring)
        ring.run(.group([.scale(to: 7.6, duration: 0.42), .fadeOut(withDuration: 0.42)]))
        for index in 0..<14 {
            let angle = Double(index) * .pi / 7
            let distance = Double(16 + (index * 29) % 53)
            let spark = SKShapeNode(rectOf: CGSize(width: 11, height: 2), cornerRadius: 1)
            spark.fillColor = color
            spark.strokeColor = .clear
            spark.zRotation = CGFloat(angle)
            parent.addChild(spark)
            let motion = SKAction.move(to: CGPoint(x: CGFloat(cos(angle) * distance),
                                                   y: CGFloat(sin(angle) * distance)), duration: 0.42)
            motion.timingMode = .easeOut
            spark.run(.group([motion, .fadeOut(withDuration: 0.42), .scale(to: 0.3, duration: 0.42)]))
        }
        parent.run(.sequence([.wait(forDuration: 0.43), .removeFromParent()]))
    }

    private func updateFlight(_ delta: TimeInterval) {
        let margin = CGFloat(arcadeRules.spawn_margin)
        if bossHealth > 0 { updateBoss(delta) }
        collectBeforeShots(delta)
        for shot in shots.reversed() where shot.parent != nil {
            if !advance(shot, delta: delta) { continue }
            if shot.hostile {
                let dx = Double(shot.position.x - player.position.x)
                let dy = Double(shot.position.y - player.position.y)
                if shieldTime > 0 && ppf_arcade_shield_intercepts(dx, dy) {
                    shot.removeFromParent()
                    shieldFlashUntil = combatClock + 0.2
                    showPulse("Tiro bloqueado")
                    playEffect("ppf_pm_power")
                } else if near(shot.position, player.position, x: 24, y: 26) {
                    shot.removeFromParent()
                    takeFlightHit()
                    if lives <= 0 { return }
                }
                continue
            }
            if let escort = pieces.first(where: {
                $0.parent != nil && $0.escortOffset != nil && near(shot.position, $0.position, x: 25, y: 25)
            }) {
                shot.removeFromParent()
                destroy(escort)
                continue
            }
            if bossHealth > 0 && near(shot.position, bossNode.position, x: 53 * bossScale, y: 34 * bossScale) {
                shot.removeFromParent()
                if bossGuarded || abs(shot.position.x - bossNode.position.x) >= 22 * bossScale { continue }
                let previousHealth = bossHealth
                bossHealth = max(0, bossHealth - ppf_arcade_upgrade_damage(charge, Int32(weapon)))
                dropBossLoot(afterHitFrom: previousHealth)
                if bossHealth == 0 {
                    particleBurst(at: bossNode.position, prime: true, scale: 2.1)
                    playEffect("ppf_pm_composite")
                    bossNode.isHidden = true
                    _ = completePhaseIfNeeded()
                    return
                }
                positionBoss()
                continue
            }
            if let hit = pieces.reversed().first(where: { piece in
                piece.parent != nil && piece.loot == 0 && piece.escortOffset == nil &&
                    collides(Int32(PPF_ARCADE_SHOT), shot.position,
                    with: spaceBox(for: piece), piece.position)
            }) {
                shot.removeFromParent()
                destroy(hit)
            }
        }
        for piece in pieces.reversed() where piece.parent != nil {
            if piece.escortOffset != nil { continue }
            piece.position.y -= CGFloat(delta) * piece.travelSpeed
            if piece.role == Int32(PPF_ARCADE_ARMED) && piece.position.y < size.height - 20
                && piece.position.y > player.position.y + 36 {
                let plan = enemyPlan(at: piece.position, seed: piece.tactics, commander: false, speed: 260)
                piece.position.x = max(24, min(size.width - 24, piece.position.x + CGFloat(plan.lateral * delta) * size.width))
                if combatClock >= piece.nextAttack && piece.position.y < size.height - 55 &&
                    piece.position.y > player.position.y + 84 {
                    let point = CGPoint(x: piece.position.x, y: piece.position.y - 21)
                    launch(at: point, velocity: CGVector(dx: enemyShot(at: point, speed: 260, lead: plan.lead), dy: -260),
                           hostile: true, number: piece.number)
                    piece.nextAttack = combatClock + plan.interval
                }
            }
            if (piece.isPrime || piece.loot != 0) && piece.position.y < player.position.y - 44 {
                piece.removeFromParent()
                if piece.isPrime { missedPrimes += 1 }
                if combatClock >= flightResultUntil {
                    flightOutcome(piece.isPrime ? "Resgate perdido: \(piece.number)" : "Bônus passou", .systemYellow)
                }
                continue
            }
            if piece.position.y < -margin {
                piece.removeFromParent()
                continue
            }
            guard !piece.isPrime, piece.loot == 0,
                  collides(Int32(PPF_ARCADE_SHIP), player.position, with: spaceBox(for: piece), piece.position) else {
                continue
            }
            piece.removeFromParent()
            takeFlightHit()
            if lives <= 0 { return }
        }
    }

    private func collectBeforeShots(_ delta: TimeInterval) {
        for piece in pieces.reversed() where piece.parent != nil && (piece.isPrime || piece.loot > 0) {
            let next = CGPoint(x: piece.position.x, y: piece.position.y - CGFloat(delta) * piece.travelSpeed)
            guard collides(Int32(PPF_ARCADE_SHIP), player.position, with: spaceBox(for: piece), next) else { continue }
            piece.removeFromParent()
            if piece.loot > 0 {
                collect(piece.loot)
            } else {
                let points = ppf_arcade_points(Int32(piece.number), true, true)
                score = ppf_arcade_add_score(score, points)
                rescuedPrimes += 1
                flightOutcome("Primo \(piece.number) resgatado  +\(points)", .systemMint)
                charge = ppf_arcade_add_charge(charge, Int32(piece.number))
                shieldTime = max(shieldTime, Double(arcadeRules.shield_ms) / 1000)
                shieldRing.isHidden = false
                playEffect("ppf_pm_prime")
            }
        }
    }

    private func kit(for level: Int) -> [Int] {
        let stored = defaults.array(forKey: mode.storageKey + "_kit_\(level)") as? [Int] ?? []
        return stored.count == 3 ? stored : [0, 0, Int(arcadeRules.lives)]
    }

    private func storeKit(for level: Int) {
        let previous = kit(for: level)
        let bestParts = max(previous[0], parts)
        let bestLives = defaults.object(forKey: mode.storageKey + "_kit_\(level)") == nil ? lives : max(previous[2], lives)
        defaults.set([bestParts, max(previous[1], weapon), min(Int(ppf_arcade_max_lives(Int32(bestParts))), bestLives)],
                     forKey: mode.storageKey + "_kit_\(level)")
    }

    private func destroy(_ piece: PrimeArcadePiece) {
        piece.removeFromParent()
        if piece.isPrime {
            missedPrimes += 1
            flightOutcome("Primo \(piece.number) atingido por engano", .systemPink)
            playEffect("ppf_pm_composite")
            return
        }
        let points = ppf_arcade_points(Int32(piece.number), false, false)
        score = ppf_arcade_add_score(score, points)
        flightOutcome("Composto \(piece.number) destruído  +\(points)", .systemCyan)
        playEffect("ppf_pm_combo")
        particleBurst(at: piece.position, prime: false)
        destroyed += 1
        let kind = ppf_arcade_flight_loot(Int32(stage), Int32(clamping: destroyed))
        guard kind != 0 else { return }
        spawnLoot(kind, at: piece.position, speed: 82)
    }

    private func spawnLoot(_ kind: Int32, at point: CGPoint, speed: CGFloat) {
        let pickup = PrimeArcadePiece(number: 0, prime: false, travelSpeed: speed, role: 0)
        pickup.markLoot(kind)
        pickup.position = point
        pieces.append(pickup)
        field.addChild(pickup)
    }

    private func dropBossLoot(afterHitFrom before: Int32) {
        let drops = ppf_arcade_boss_drops(before, bossHealth, bossData.health)
        for mark in 0..<3 where (drops & (1 << mark)) != 0 {
            let kind = mark == 1 ? Int32(PPF_ARCADE_LOOT_LIFE) : Int32(PPF_ARCADE_LOOT_SHIELD)
            let x = bossNode.position.x + CGFloat(mark - 1) * 32
            let point = CGPoint(x: max(22, min(size.width - 22, x)), y: bossNode.position.y - 52 * bossScale)
            spawnLoot(kind, at: point, speed: 112)
        }
    }

    private func collect(_ kind: Int32) {
        if kind == Int32(PPF_ARCADE_LOOT_SHIELD) {
            shieldTime = max(shieldTime, Double(PPF_ARCADE_PICKUP_SHIELD_MS) / 1000)
            shieldRing.isHidden = false
            flightOutcome("Bônus recolhido · Escudo reforçado", .systemMint)
        } else if kind == Int32(PPF_ARCADE_LOOT_LIFE) {
            lives = min(Int(ppf_arcade_max_lives(Int32(parts))), lives + 1)
            flightOutcome("Bônus recolhido · Vidas \(lives)", .systemMint)
        } else if kind == Int32(PPF_ARCADE_LOOT_PART) {
            parts = min(12, parts + 1)
            vehicleSprite.setScale(1 + CGFloat(parts) * 0.012)
            flightOutcome("Bônus recolhido · Peças \(parts)", .systemMint)
        } else {
            weapon = min(12, weapon + 1)
            flightOutcome("Bônus recolhido · Arma nível \(weapon)", .systemMint)
        }
        playEffect("ppf_pm_power")
        saveProgress()
    }

    private func near(_ a: CGPoint, _ b: CGPoint, x: CGFloat, y: CGFloat) -> Bool {
        abs(a.x - b.x) < x && abs(a.y - b.y) < y
    }

    private func advance(_ shot: PrimeArcadeBolt, delta: TimeInterval) -> Bool {
        shot.position.x += CGFloat(delta) * shot.velocity.dx
        shot.position.y += CGFloat(delta) * shot.velocity.dy
        if shot.position.x < -36 || shot.position.x > size.width + 36 ||
            shot.position.y < -36 || shot.position.y > size.height * 1.32 + 36 {
            shot.removeFromParent()
            return false
        }
        return true
    }

    private func takeFlightHit() {
        switch ppf_arcade_flight_contact(false, shieldTime > 0, hitGrace > 0) {
        case Int32(PPF_ARCADE_CONTACT_SHIELD):
            showPulse("Escudo ativo")
            playEffect("ppf_pm_power")
        case Int32(PPF_ARCADE_CONTACT_DAMAGE):
            lives -= 1
            hitGrace = Double(arcadeRules.hit_grace_ms) / 1000
            flightOutcome("Nave atingida · Vidas \(lives)", .systemPink)
            playEffect("ppf_pm_composite")
            if lives <= 0 { _ = completePhaseIfNeeded(crashed: true) }
        default: break
        }
    }

    private func positionBoss() {
        guard bossHealth > 0 else { return }
        bossNode.isHidden = false
        bossNode.setScale(bossScale)
        let edge = min(size.width / 2, 57 * bossScale)
        let x = bossNode.position.x > 0 ? bossNode.position.x : size.width / 2
        bossNode.position = CGPoint(x: min(size.width - edge, max(edge, x)),
                                    y: size.height - min(size.height * 0.30, 145))
        bossBar.xScale = CGFloat(bossHealth) / CGFloat(bossData.health)
        let guarded = bossGuarded
        bossCore.isHidden = guarded
        bossBar.color = guarded ? .cyan : .systemOrange
        bossAura.strokeColor = guarded ? .cyan : .systemOrange
        bossAura.fillColor = (guarded ? SKColor.cyan : SKColor.systemRed).withAlphaComponent(0.24)
        bossAura.alpha = guarded || nextBossWave - combatClock < 0.32 ? 1 : 0.45
    }

    private func startBoss() {
        bossHealth = bossData.health
        bossStarted = combatClock
        nextBossWave = combatClock + 1.45
        pieces.forEach { $0.removeFromParent() }
        shots.forEach { $0.removeFromParent() }
        pieces.removeAll()
        shots.removeAll()
        bossNode.position.x = size.width / 2
        positionBoss()
        movePlayer(to: player.position)
        showPulse(bossName)
        saveProgress()
    }

    private func enemyPlan(at position: CGPoint, seed: Int32, commander: Bool, speed: CGFloat) -> PPFFlightPlan {
        let width = max(1, Double(size.width))
        var threat = Double.nan, soonest = 0.73
        for shot in shots where !shot.hostile && shot.parent != nil && shot.velocity.dy > 0 {
            let arrival = Double((position.y - shot.position.y) / shot.velocity.dy)
            guard arrival >= 0, arrival < soonest else { continue }
            let gap = (Double(shot.position.x - position.x) + Double(shot.velocity.dx) * arrival) / width
            if abs(gap) < (commander ? 0.105 : 0.069) {
                threat = gap
                soonest = arrival
            }
        }
        let travel = Double(abs(player.position.y - position.y) / max(1, speed))
        return ppf_flight_plan(Int32(stage), seed, commander, combatClock, Double(position.x) / width,
                               Double(player.position.x) / width, pilotVelocity, travel, threat)
    }

    private func enemyShot(at position: CGPoint, speed: CGFloat, lead: Double) -> CGFloat {
        let travel = max(0.22, abs(player.position.y - position.y) / max(1, speed))
        return max(-168, min(168, (CGFloat(lead) * size.width - position.x) / travel))
    }

    private func updateBoss(_ delta: TimeInterval) {
        positionBoss()
        let speed = CGFloat(230 + min(stage, 45) * 2)
        let plan = enemyPlan(at: bossNode.position, seed: Int32(stage * 173 + 72), commander: true, speed: speed)
        bossNode.position.x += CGFloat(plan.lateral * delta) * size.width
        positionBoss()
        if !escortPrepared {
            escortPrepared = true
            let count = Int(ppf_arcade_boss_escorts(Int32(stage)))
            for i in 0..<count {
                let escort = PrimeArcadePiece(number: 4 + i * 2, prime: false,
                                             travelSpeed: 0, role: Int32(PPF_ARCADE_ARMED))
                escort.escortOffset = CGFloat(i) - CGFloat(count - 1) / 2
                escort.tactics = Int32(stage * 61 + i * 33 + 17)
                showEnemyPilot(on: escort)
                escort.setScale(0.78)
                escort.zPosition = 2
                escort.nextAttack = combatClock + 1.6 + Double(i) * 0.38
                pieces.append(escort)
                field.addChild(escort)
            }
        }
        for escort in pieces where escort.parent != nil {
            guard let offset = escort.escortOffset else { continue }
            escort.position.y = bossNode.position.y - 52 * bossScale - 15 - abs(offset) * 8
            if escort.position.x == 0 { escort.position.x = bossNode.position.x }
            let route = enemyPlan(at: escort.position, seed: escort.tactics, commander: false, speed: 245)
            let desired = bossNode.position.x + offset * 54 + CGFloat(route.lateral) * size.width * 0.24
            escort.position.x = max(19, min(size.width - 19, escort.position.x + (desired - escort.position.x) * CGFloat(min(1, delta * 4.5))))
            if combatClock >= escort.nextAttack {
                let aim = enemyShot(at: escort.position, speed: 245, lead: route.lead)
                launch(at: escort.position, velocity: CGVector(dx: aim, dy: -245), hostile: true, number: escort.number)
                escort.nextAttack = combatClock + route.interval
            }
        }
        guard combatClock >= nextBossWave else { return }
        let compound = [4, 6, 8, 9, 10, 12][wave % 6]
        if bossData.pattern == 1 {
            let openLane = (Int(plan.lead * 4) + 2 + wave % 2) % 4
            for lane in 0..<4 where lane != openLane {
                launch(at: CGPoint(x: size.width * (CGFloat(lane) + 0.5) / 4, y: bossNode.position.y),
                       velocity: CGVector(dx: 0, dy: -speed), hostile: true, number: compound)
            }
        } else {
            let aim = enemyShot(at: bossNode.position, speed: speed, lead: plan.lead)
            for tile in -1...1 {
                launch(at: CGPoint(x: bossNode.position.x, y: bossNode.position.y - 22),
                       velocity: CGVector(dx: aim + CGFloat(tile) * 88, dy: -speed), hostile: true, number: compound)
            }
        }
        wave += 1
        nextBossWave = combatClock + plan.interval
    }

    private func spaceBox(for piece: PrimeArcadePiece) -> Int32 {
        Int32(piece.isPrime ? PPF_ARCADE_SPACE_PRIME : PPF_ARCADE_SPACE_COMPOSITE)
    }

    private func collides(_ firstKind: Int32, _ a: CGPoint, with secondKind: Int32, _ b: CGPoint) -> Bool {
        ppf_arcade_collides(firstKind, Double(a.x), Double(a.y), secondKind, Double(b.x), Double(b.y))
    }

    private func showEnemyPilot(on piece: PrimeArcadePiece) {
        guard let texture = enemyFighter else { return }
        let sprite = SKSpriteNode(texture: texture)
        let image = texture.size()
        sprite.size = CGSize(width: 104, height: min(67, 104 * image.height / image.width))
        sprite.zPosition = 0
        piece.fillColor = .clear
        piece.strokeColor = .clear
        piece.glowWidth = 0
        if let badge = piece.children.first as? SKLabelNode {
            badge.fontSize = 12
            badge.fontColor = .systemOrange
            badge.position.y = -34
            badge.zPosition = 1
        }
        piece.addChild(sprite)
    }

    private func spawn() {
        let draw = ppf_arcade_spawn(true, pace,
            UInt32.random(in: UInt32.min...UInt32.max), previousNumber)
        previousNumber = draw.number
        let role = ppf_arcade_enemy_role(draw.prime, true, Int32(stage), UInt32.random(in: UInt32.min...UInt32.max))
        let approach = min(0.24, 0.16 + CGFloat(stage) * 0.0016) * size.height
        let piece = PrimeArcadePiece(number: Int(draw.number), prime: draw.prime, travelSpeed: approach, role: role)
        piece.tactics = Int32.random(in: Int32.min...Int32.max)
        if role == Int32(PPF_ARCADE_ARMED) { showEnemyPilot(on: piece) }
        piece.nextAttack = combatClock + 1.2
        let margin = min(size.width / 2, CGFloat(arcadeRules.ship_margin))
        let x = margin + (size.width - 2 * margin) * CGFloat(draw.lane) / CGFloat(PPF_ARCADE_LANE_MAX)
        piece.position = CGPoint(x: x, y: size.height * 1.32)
        spawnIn = Double(max(1450, 2100 - 13 * stage) + Int(draw.delay_ms % 300)) / 1000
        pieces.append(piece)
        field.addChild(piece)
    }

    private func refreshHUD() {
        let shield = shieldTime > 0 ? " · Escudo" : ""
        hud.text = "Pontos \(phasePoints)   •   Vidas \(lives)   •   Setor \(stage + 1)"
        let zone = Int(ppf_arcade_flight_zone(Int32(stage), zoneBlend >= 0.5))
        let objective = bossHealth >= 0 ? bossName + (bossGuarded ? " · Blindado" : "") : Self.zoneNames[zone]
        goalHUD.text = "\(objective) · Carga \(charge)% · Arma \(weapon)\(shield)"
        flightTally.isHidden = size.width <= size.height
        flightTally.text = "Resgatados \(rescuedPrimes)   ·   Perdidos \(missedPrimes)"
    }

    private func saveProgress() {
        sinceSave = 0
        highScore = max(highScore, Int(score))
        defaults.set(highScore, forKey: mode.storageKey + "_best_score")
        if mode == .shooter {
            defaults.set(ended ? 0 : Int(score), forKey: mode.storageKey + "_last_score")
            defaults.set(ended ? Int(arcadeRules.lives) : lives, forKey: mode.storageKey + "_remaining_lives")
            defaults.set(ended ? 0 : Int((shieldTime * 1000).rounded(.down)),
                         forKey: mode.storageKey + "_remaining_shield_ms")
            defaults.set(stage, forKey: mode.storageKey + "_timed_phase_index")
            defaults.set(Int(phaseBaseScore), forKey: mode.storageKey + "_timed_phase_base")
            defaults.set(Int((phaseElapsed * 1000).rounded()), forKey: mode.storageKey + "_timed_elapsed")
            defaults.set(Int(charge), forKey: mode.storageKey + "_campaign_charge")
            defaults.set(Int(bossHealth), forKey: mode.storageKey + "_campaign_boss_hp")
            defaults.set(parts, forKey: mode.storageKey + "_parts")
            defaults.set(weapon, forKey: mode.storageKey + "_weapon")
            defaults.set(destroyed, forKey: mode.storageKey + "_destroyed")
            defaults.set(rescuedPrimes, forKey: mode.storageKey + "_rescued_primes")
            defaults.set(missedPrimes, forKey: mode.storageKey + "_missed_primes")
        }
    }
}
