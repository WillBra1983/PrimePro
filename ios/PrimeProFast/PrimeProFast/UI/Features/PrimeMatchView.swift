import SwiftUI
import AVFoundation

struct PrimeMatchTile: Identifiable, Equatable {
    let id = UUID()
    var value: Int
    var colorIndex: Int
}

private struct PrimeMatchGroup {
    let mask: UInt64
    let cells: [(row: Int, col: Int)]
    let sum: Int
}

private enum PrimeMatchPower: String, CaseIterable {
    case hammer = "Martelo"
    case plus1 = "+1 na soma"
    case plus2 = "+2 na soma"
    case plus3 = "+3 na soma"
    case shuffle = "Reorganizar tabuleiro"
    case swap = "Troca livre"
    case copyColor = "Copiar cor"
    case polishUp = "Lapidar +1"
    case polishDown = "Lapidar −1"
    case rowRay = "Raio da linha"
    case columnRay = "Raio da coluna"
    case hint = "Dica prima"
    case multiplier = "Combo ×2"

    var usage: String {
        switch self {
        case .hammer: return "Escolha Martelo e toque em uma peça comum para quebrá-la."
        case .plus1, .plus2, .plus3: return "Ative e faça uma combinação: o ajuste será somado ao cálculo desse grupo."
        case .shuffle: return "Embaralha o tabuleiro imediatamente, preservando os valores e as gerações."
        case .swap: return "Toque na primeira peça e depois na segunda para trocar suas posições."
        case .copyColor: return "Toque na peça comum que será alterada e depois em outra peça comum para copiar a cor."
        case .polishUp, .polishDown: return "Toque em uma peça comum para alterar seu valor em uma unidade."
        case .rowRay: return "Toque em uma peça: o raio remove as peças comuns daquela linha."
        case .columnRay: return "Toque em uma peça: o raio remove as peças comuns daquela coluna."
        case .hint: return "Destaca duas peças cuja troca pode formar uma soma prima. Depois faça a troca."
        case .multiplier: return "Dobra a pontuação do próximo combo primo em cascata."
        }
    }

    var nativeMask: UInt32 {
        let id: Int32
        switch self {
        case .hammer: id = Int32(PPF_MATCH_HAMMER)
        case .plus1: id = Int32(PPF_MATCH_PLUS_1)
        case .plus2: id = Int32(PPF_MATCH_PLUS_2)
        case .plus3: id = Int32(PPF_MATCH_PLUS_3)
        case .shuffle: id = Int32(PPF_MATCH_SHUFFLE)
        case .swap: id = Int32(PPF_MATCH_SWAP)
        case .copyColor: id = Int32(PPF_MATCH_COPY_COLOR)
        case .polishUp: id = Int32(PPF_MATCH_POLISH_UP)
        case .polishDown: id = Int32(PPF_MATCH_POLISH_DOWN)
        case .rowRay: id = Int32(PPF_MATCH_ROW_RAY)
        case .columnRay: id = Int32(PPF_MATCH_COLUMN_RAY)
        case .hint: id = Int32(PPF_MATCH_HINT)
        case .multiplier: id = Int32(PPF_MATCH_MULTIPLIER)
        }
        return UInt32(1) << id
    }
}

final class PrimeMatchSoundPlayer: ObservableObject {
    private var players: [String: AVAudioPlayer] = [:]
    private var lastCheer = Date.distantPast
    private var lastVariants: [String: Int] = [:]
    func cheer(_ text: String, enabled: Bool) {
        guard enabled, Date().timeIntervalSince(lastCheer) >= 4 else { return }
        let name = text.hasPrefix("Sensacional") ? "ppf_voice_sensacional" : text.hasPrefix("Incrível") ? "ppf_voice_incrivel" : "ppf_voice_uau"
        guard let player = players[name], !players.filter({ $0.key.hasPrefix("ppf_voice_") }).values.contains(where: { $0.isPlaying }) else { return }
        lastCheer = Date(); player.currentTime = 0; player.volume = 0.85; player.play()
    }
    func stop() { players.values.forEach { $0.stop() } }
    func stopVoices() { players.filter { $0.key.hasPrefix("ppf_voice_") }.values.forEach { $0.stop() } }

    init() {
        [
            "ppf_pm_tap",
            "ppf_pm_prime",
            "ppf_pm_composite",
            "ppf_pm_combo",
            "ppf_pm_power",
            "ppf_pm_black",
            "ppf_pm_victory",
            "ppf_voice_uau", "ppf_voice_incrivel", "ppf_voice_sensacional"
        ].forEach { name in
            load(name)
            if name.hasPrefix("ppf_pm_") { (1...3).forEach { load("\(name)_v\($0)") } }
        }
    }

    func play(_ name: String, enabled: Bool) {
        guard enabled else { return }
        let choices = (1...3).filter { $0 != lastVariants[name] }
        let variant = choices.randomElement() ?? 1
        lastVariants[name] = variant
        guard let player = players["\(name)_v\(variant)"] ?? players[name] else { return }
        player.currentTime = 0
        player.volume = 0.48
        player.play()
    }

    private func load(_ name: String) {
        let url = Bundle.main.url(forResource: name, withExtension: "wav")
            ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "Sounds")
            ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "Resources/Sounds")
        guard let url else { return }
        do {
            let player = try AVAudioPlayer(contentsOf: url)
            player.prepareToPlay()
            players[name] = player
        } catch {
            players[name] = nil
        }
    }
}

struct PrimeMatchView: View {
    private let rows = Int(PPF_MATCH_SIDE)
    private let cols = Int(PPF_MATCH_SIDE)
    private let minChain = 3
    private let levelCount = Int(PPF_MATCH_MAX_LEVELS)
    private var target: Int { Int(ppf_match_level_target(Int32(level))) }
    private var unlockedLevel: Int {
        guard let index = levelStars.lastIndex(where: { $0 > 0 }) else { return 1 }
        return min(levelCount, index + 2)
    }
    private let blackColorIndex = Int(PPF_MATCH_BLACK)
    private let colors: [Color] = [
        Color(red: 0.05, green: 0.34, blue: 0.79),
        Color(red: 0.02, green: 0.52, blue: 0.29),
        Color(red: 0.73, green: 0.48, blue: 0.03),
        Color(red: 0.50, green: 0.22, blue: 0.77),
        Color(red: 0.79, green: 0.17, blue: 0.29)
    ]
    private let colorNames = ["Azul", "Verde", "Dourada", "Roxa", "Vermelha"]
    private let colorSymbols = ["circle.fill", "triangle.fill", "diamond.fill", "square.fill", "hexagon.fill"]

    @State private var board: [[PrimeMatchTile]] = []
    @State private var selection: [(row: Int, col: Int)] = []
    @State private var dragStart: (row: Int, col: Int)?
    @State private var dragOffset = CGSize.zero
    @State private var tapSource: (row: Int, col: Int)?
    @State private var showHistory = false
    @State private var showPowers = false
    @State private var goalAnnounced = false
    @State private var lightningCells: Set<Int> = []
    @State private var lightningSeed = 0
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @AppStorage("prime_match_level_records_v1") private var levelRecords = Data()
    @State private var showLevels = false
    @State private var level = 1
    @State private var score = 0
    @State private var moves = 20
    @State private var status = ""
    @State private var history: [String] = []
    @State private var historyCounter = 0
    @State private var active = true
    @State private var rewardGranted = false
    @State private var tilePower: PrimeMatchPower?
    @State private var pendingAddition: PrimeMatchPower?
    @State private var comboMultiplier = false
    @State private var resolving = false
    @State private var resolutionTask: Task<Void, Never>?
    @State private var effectCells: Set<Int> = []
    @State private var effectText: String?
    @StateObject private var soundPlayer = PrimeMatchSoundPlayer()
    @AppStorage("prime_match_sound_enabled") private var soundEnabled = true
    @AppStorage("prime_match_voice_enabled") private var voiceEnabled = true
    @AppStorage("prime_match_best_score") private var bestScore = 0
    @AppStorage("prime_match_wins") private var wins = 0
    @AppStorage("prime_match_level_stars") private var levelStars = Data()
    @AppStorage("prime_match_hammer") private var hammerCount = 0
    @AppStorage("prime_match_plus_1") private var plus1Count = 0
    @AppStorage("prime_match_plus_2") private var plus2Count = 0
    @AppStorage("prime_match_plus_3") private var plus3Count = 0
    @AppStorage("prime_match_reshuffle") private var reshuffleCount = 0
    @AppStorage("prime_match_free_swap") private var freeSwapCount = 0
    @AppStorage("prime_match_color_copy") private var colorCopyCount = 0
    @AppStorage("prime_match_polish_up") private var polishUpCount = 0
    @AppStorage("prime_match_polish_down") private var polishDownCount = 0
    @AppStorage("prime_match_row_ray") private var rowRayCount = 0
    @AppStorage("prime_match_col_ray") private var colRayCount = 0
    @AppStorage("prime_match_hint") private var hintCount = 0
    @AppStorage("prime_match_combo_mult") private var comboMultCount = 0

    private var boardIsReady: Bool {
        board.count == rows && board.allSatisfy { $0.count == cols }
    }

    var body: some View {
        GeometryReader { geometry in
            if !boardIsReady {
                ProgressView("Preparando o tabuleiro…")
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
            if geometry.size.width > geometry.size.height * 1.2 {
                let side = max(1, min(540, geometry.size.height - 16, geometry.size.width * 0.60))
                HStack(alignment: .top, spacing: 12) {
                    gameBoard(side: side)
                    ScrollView { VStack(spacing: 10) { matchHeader; matchControls; activePowerBanner; matchStatus } }
                        .frame(maxWidth: .infinity)
                }.padding(8)
            } else {
                let reserve: CGFloat = tilePower != nil || pendingAddition != nil || comboMultiplier ? 286 : 232
                let side = max(1, min(540, geometry.size.width - 16, geometry.size.height - reserve))
                ScrollView {
                    VStack(spacing: 8) {
                        matchHeader
                        activePowerBanner
                        gameBoard(side: side)
                        matchControls
                        matchStatus
                    }.frame(maxWidth: .infinity).padding(8)
                }
            }
            }
        }
        .sheet(isPresented: $showHistory) {
            NavigationStack {
                ScrollView {
                    Text(historyText()).frame(maxWidth: .infinity, alignment: .leading).padding()
                }
                .navigationTitle("Histórico")
                .toolbar { Button("Fechar") { showHistory = false } }
            }
        }
        .sheet(isPresented: $showLevels) { levelPicker }
        .sheet(isPresented: $showPowers) { powersPanel }
        .onAppear {
            if !boardIsReady {
                reset()
                showLevels = true
            }
        }
        .onDisappear { resolutionTask?.cancel(); soundPlayer.stop() }
        .onChange(of: scenePhase) { phase in if phase != .active { soundPlayer.stop() } }
        .navigationTitle("Prime Match · Fase \(level)")
        .navigationBarTitleDisplayMode(.inline)
    }

    private var phaseRecord: Int {
        let values = (try? JSONDecoder().decode([Int].self, from: levelRecords)) ?? []
        return level <= values.count ? values[level - 1] : 0
    }
    private var matchHeader: some View {
        HStack(spacing: 6) {
            metric(title: score >= target ? "Meta atingida" : "Pontos / meta", value: "\(score) / \(target)")
            metric(title: "Jogadas", value: "\(max(0, moves))")
            metric(title: "Recorde da fase", value: "\(phaseRecord)")
        }
    }
    private var matchControls: some View {
        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 6) {
            powerMenu
            Button { showHistory = true } label: { Label("Histórico", systemImage: "clock.arrow.circlepath").frame(maxWidth: .infinity, minHeight: 44) }
            Button { cancelDrag(); showLevels = true } label: { Label("Fases", systemImage: "square.grid.2x2").frame(maxWidth: .infinity, minHeight: 44) }.disabled(resolving)
            Button { reset() } label: { Label("Rejogar", systemImage: "arrow.counterclockwise").frame(maxWidth: .infinity, minHeight: 44) }.disabled(resolving)
        }.buttonStyle(.bordered).font(.subheadline)
    }
    private var matchStatus: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(status).font(.footnote).fixedSize(horizontal: false, vertical: true)
            HStack {
                Button { soundEnabled.toggle(); if !soundEnabled { soundPlayer.stop() } } label: {
                    Label(soundEnabled ? "Efeitos ligados" : "Efeitos desligados", systemImage: soundEnabled ? "speaker.wave.2.fill" : "speaker.slash.fill")
                }.frame(minHeight: 44)
                Button { voiceEnabled.toggle(); if !voiceEnabled { soundPlayer.stopVoices() } } label: {
                    Label(voiceEnabled ? "Voz ligada" : "Voz desligada", systemImage: "waveform")
                }.frame(minHeight: 44)
            }.font(.caption)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
    @ViewBuilder private var activePowerBanner: some View {
        if tilePower != nil || pendingAddition != nil || comboMultiplier {
            HStack(alignment: .top) {
                Text(tilePower?.usage ?? pendingAddition?.usage ?? PrimeMatchPower.multiplier.usage).font(.footnote.weight(.semibold))
                Spacer(minLength: 4)
                Button("Cancelar") { clearPowers(); status = "Poder cancelado. Nenhum item consumido." }.frame(minHeight: 44)
            }.padding(8).background(Color.orange.opacity(0.16), in: RoundedRectangle(cornerRadius: 8))
        }
    }
    private var powerMenu: some View {
        Button { showPowers = true } label: {
            Label("Poderes", systemImage: "hammer.fill").frame(maxWidth: .infinity, minHeight: 44)
        }.disabled(resolving)
    }
    private var powersPanel: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("Escolha um item com estoque e siga a instrução no tabuleiro. Um alvo inválido não gasta o poder.").font(.subheadline)
                    ForEach(PrimeMatchPower.allCases.filter { ($0.nativeMask & ppf_match_level_powers(Int32(level))) != 0 }, id: \.self) { power in
                        VStack(alignment: .leading, spacing: 6) {
                            HStack { Text(power.rawValue).font(.headline); Spacer(); Text("×\(stock(for: power).wrappedValue)").monospacedDigit() }
                            Text(power.usage).font(.subheadline)
                            Button(stock(for: power).wrappedValue > 0 ? "Usar \(power.rawValue)" : "Sem estoque") { arm(power); showPowers = false }
                                .buttonStyle(.borderedProminent).frame(minHeight: 44)
                                .disabled(!active || resolving || stock(for: power).wrappedValue <= 0)
                        }.padding().background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 10))
                    }
                    Text("G1, G2 e superiores são protegidas. Receba mais ferramentas ao concluir fases. Quantidade zero significa que esse item ainda não está disponível.").font(.footnote)
                    if totalSavedPowers > 0 { Text(inventoryText()).font(.caption) }
                }.padding()
            }.navigationTitle("Como usar os poderes").navigationBarTitleDisplayMode(.inline)
                .toolbar { Button("Fechar") { showPowers = false } }
        }
    }

    private var availablePowers: [PrimeMatchPower] {
        let mask = ppf_match_level_powers(Int32(level))
        return PrimeMatchPower.allCases.filter { ($0.nativeMask & mask) != 0 && stock(for: $0).wrappedValue > 0 }
    }

    private func stock(for power: PrimeMatchPower) -> Binding<Int> {
        switch power {
        case .hammer: return $hammerCount
        case .plus1: return $plus1Count
        case .plus2: return $plus2Count
        case .plus3: return $plus3Count
        case .shuffle: return $reshuffleCount
        case .swap: return $freeSwapCount
        case .copyColor: return $colorCopyCount
        case .polishUp: return $polishUpCount
        case .polishDown: return $polishDownCount
        case .rowRay: return $rowRayCount
        case .columnRay: return $colRayCount
        case .hint: return $hintCount
        case .multiplier: return $comboMultCount
        }
    }

    private func clearPowers() {
        tilePower = nil
        pendingAddition = nil
        comboMultiplier = false
        cancelDrag()
    }

    private func arm(_ power: PrimeMatchPower) {
        guard active, !resolving, availablePowers.contains(power) else { return }
        cancelDrag()
        tilePower = nil
        switch power {
        case .plus1, .plus2, .plus3:
            pendingAddition = pendingAddition == power ? nil : power
            status = pendingAddition == nil ? "Ajuste cancelado." : "Ajuste armado para a próxima combinação."
        case .multiplier:
            comboMultiplier.toggle()
            status = comboMultiplier ? "O próximo combo primo em cascata vale o dobro." : "Multiplicador cancelado."
        case .shuffle:
            reshuffleCount -= 1
            rearrangeBoard()
        case .hint:
            if let (start, end) = playableSwap(primeOnly: true) {
                hintCount -= 1
                selection = [start, end]
                status = "Troque as duas peças destacadas."
            } else {
                status = "Nenhuma troca com soma prima foi encontrada."
            }
        default:
            tilePower = power
            status = power == .swap || power == .copyColor ? "Escolha a primeira peça." : "Escolha a peça para aplicar \(power.rawValue)."
        }
    }

    private var levelPicker: some View {
        NavigationStack {
            ScrollView {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 88), spacing: 8)], spacing: 8) {
                    ForEach(1...levelCount, id: \.self) { number in
                        let best = number <= levelStars.count ? Int(levelStars[number - 1]) : 0
                        Button {
                            level = number
                            reset()
                            showLevels = false
                        } label: {
                            VStack(spacing: 4) {
                                Text("\(number)").font(.headline)
                                if number > unlockedLevel {
                                    Image(systemName: "lock.fill")
                                } else {
                                    Text(starsText(for: best))
                                }
                            }
                            .frame(maxWidth: .infinity, minHeight: 48)
                        }
                        .buttonStyle(.bordered)
                        .disabled(number > unlockedLevel)
                        .accessibilityLabel("Fase \(number), \(best) de 3 estrelas")
                    }
                }
                .padding()
            }
            .navigationTitle("Fases")
            .toolbar { Button("Fechar") { showLevels = false } }
        }
    }

    private func gameBoard(side: CGFloat) -> some View {
        let inset: CGFloat = 4
        let pitch = max(1, (side - 2 * inset) / CGFloat(cols))
        return ZStack(alignment: .topLeading) {
            ForEach(0..<(rows * cols), id: \.self) { idx in
                let row = idx / cols
                let col = idx % cols
                let moving = dragStart?.row == row && dragStart?.col == col
                tileView(row: row, col: col, size: max(1, pitch - 4))
                    .position(x: inset + (CGFloat(col) + 0.5) * pitch,
                              y: inset + (CGFloat(row) + 0.5) * pitch)
                    .offset(moving ? dragOffset : .zero)
                    .zIndex(moving ? 1 : 0)
            }
        }
        .frame(width: side, height: side)
        .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 8))
        .overlay(alignment: .bottom) {
            if let effectText {
                Text(effectText)
                    .font(.caption.bold().monospacedDigit())
                    .multilineTextAlignment(.center)
                    .padding(8)
                    .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 8))
                    .padding(4)
                    .allowsHitTesting(false)
            }
        }
        .overlay {
            if !active && score >= target {
                ZStack {
                    ForEach(0..<12) { ray in
                        Capsule()
                            .fill(.yellow.opacity(0.45))
                            .frame(width: side * 0.025, height: side * 0.25)
                            .offset(y: -side * 0.35)
                            .rotationEffect(.degrees(Double(ray) * 30))
                    }
                    VStack(spacing: 4) {
                        Text(starsText(for: 3))
                            .font(.title.bold())
                            .foregroundStyle(.yellow)
                        Text("Fase concluída")
                            .font(.headline)
                    }
                    .padding(14)
                    .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 8))
                }
                .frame(width: side, height: side)
                .transition(.scale.combined(with: .opacity))
                .allowsHitTesting(false)
            }
        }
        .overlay {
            if !lightningCells.isEmpty { PrimeMatchLightning(cells: lightningCells, rows: rows, cols: cols, seed: lightningSeed, reduceMotion: reduceMotion).id(lightningSeed).allowsHitTesting(false) }
        }
        .task(id: lightningSeed) {
            guard !lightningCells.isEmpty else { return }
            try? await Task.sleep(nanoseconds: 500_000_000)
            if !Task.isCancelled { lightningCells = [] }
        }
        .contentShape(Rectangle())
        .highPriorityGesture(
            DragGesture(minimumDistance: 7)
                .onChanged { value in
                    guard active, let start = cell(at: value.startLocation, inset: inset, pitch: pitch) else { return }
                    updateDrag(row: start.row, col: start.col, translation: value.translation, pitch: pitch)
                }
                .onEnded { value in
                    guard let start = cell(at: value.startLocation, inset: inset, pitch: pitch) else {
                        cancelDrag()
                        return
                    }
                    finishDrag(row: start.row, col: start.col, translation: value.translation, pitch: pitch)
                }
        )
    }

    private func cell(at location: CGPoint, inset: CGFloat, pitch: CGFloat) -> (row: Int, col: Int)? {
        let row = Int(floor((location.y - inset) / pitch))
        let col = Int(floor((location.x - inset) / pitch))
        guard (0..<rows).contains(row), (0..<cols).contains(col) else { return nil }
        return (row, col)
    }

    private func metric(title: String, value: String) -> some View {
        VStack(spacing: 3) {
            Text(title).font(.caption).foregroundStyle(.secondary)
            Text(value).font(.headline).lineLimit(1).minimumScaleFactor(0.55)
        }
        .frame(maxWidth: .infinity)
        .padding(8)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    private func historyText() -> String {
        guard !history.isEmpty else {
            return "Histórico da fase\nAinda sem cálculos."
        }
        return history.joined(separator: "\n\n")
    }

    private var totalSavedPowers: Int {
        [
            hammerCount,
            plus1Count,
            plus2Count,
            plus3Count,
            reshuffleCount,
            freeSwapCount,
            colorCopyCount,
            polishUpCount,
            polishDownCount,
            rowRayCount,
            colRayCount,
            hintCount,
            comboMultCount
        ].reduce(0, +)
    }

    private func inventoryText() -> String {
        var items: [String] = []
        appendInventory(&items, "Martelo", hammerCount)
        appendInventory(&items, "+1", plus1Count)
        appendInventory(&items, "+2", plus2Count)
        appendInventory(&items, "+3", plus3Count)
        appendInventory(&items, "Reorganizar", reshuffleCount)
        appendInventory(&items, "Troca livre", freeSwapCount)
        appendInventory(&items, "Coringa", colorCopyCount)
        appendInventory(&items, "Lapidar +1", polishUpCount)
        appendInventory(&items, "Lapidar -1", polishDownCount)
        appendInventory(&items, "Raio linha", rowRayCount)
        appendInventory(&items, "Raio coluna", colRayCount)
        appendInventory(&items, "Dica", hintCount)
        appendInventory(&items, "Combo x2", comboMultCount)
        return "Carteira permanente: " + items.joined(separator: " • ")
    }

    private func appendInventory(_ items: inout [String], _ name: String, _ quantity: Int) {
        guard quantity > 0 else { return }
        items.append("\(name) x\(quantity)")
    }

    private func isBlack(_ colorIndex: Int) -> Bool {
        colorIndex >= blackColorIndex
    }

    private func generation(_ color: Int) -> Int { isBlack(color) ? color - blackColorIndex + 1 : 0 }
    private func generationColor(_ color: Int) -> Color {
        let g = generation(color)
        if g == 0 { return colors[max(0, color) % colors.count] }
        if g == 1 { return Color(red: 0.04, green: 0.05, blue: 0.07) }
        let palette: [Color] = [Color(red: 0, green: 0.49, blue: 0.53), Color(red: 0.71, green: 0.30, blue: 0), Color(red: 0.35, green: 0.43, blue: 0.53), Color(red: 0.65, green: 0.08, blue: 0.55), Color(red: 0.33, green: 0.48, blue: 0)]
        if g <= 6 { return palette[g - 2] }
        return Color(hue: (Double(g) * 137.508).truncatingRemainder(dividingBy: 360) / 360, saturation: 0.78, brightness: 0.64)
    }
    private func checkedTotal(_ values: [Int]) -> Int? {
        var total = 0
        for value in values { let next = total.addingReportingOverflow(value); if next.overflow { return nil }; total = next.partialValue }
        return total
    }

    private func colorsConnect(_ first: Int, _ second: Int) -> Bool {
        first == second
    }

    private func tileView(row: Int, col: Int, size: CGFloat) -> some View {
        let tile = board[row][col]
        let selected = selection.contains { $0.row == row && $0.col == col }
        let black = isBlack(tile.colorIndex)
        let exploding = effectCells.contains(row * cols + col)
        let index = max(0, tile.colorIndex) % colors.count
        let color = generationColor(tile.colorIndex)
        return VStack(spacing: 0) {
            if black {
                Text("G\(generation(tile.colorIndex))").font(.system(size: max(5, size * 0.17), weight: .bold))
            } else {
                Image(systemName: colorSymbols[index]).font(.system(size: max(4, size * 0.16), weight: .bold))
            }
            Text(tile.value == 0 ? "" : "\(tile.value)")
                .font(.system(size: max(6, size * 0.36), weight: .heavy, design: .rounded))
                .lineLimit(1)
                .minimumScaleFactor(0.48)
                .padding(.horizontal, 3)
        }
            .foregroundStyle(black ? Color(red: 0.97, green: 0.86, blue: 0.57) : .white)
            .shadow(color: .black.opacity(0.62), radius: 1.5, x: 0, y: 1)
            .frame(width: size, height: size)
            .background(glassMarble(color: color, selected: selected))
            .overlay {
                if exploding {
                    ZStack(alignment: .topTrailing) {
                        Circle().strokeBorder(.yellow, lineWidth: 4)
                        Image(systemName: "bolt.circle.fill")
                            .foregroundStyle(.yellow, .black)
                            .font(.system(size: max(10, size * 0.29)))
                    }
                }
            }
            .scaleEffect(selected ? 1.05 : 1)
            .contentShape(Rectangle())
            .onTapGesture { tapTile(row: row, col: col) }
            .accessibilityLabel("\(tile.value), \(black ? "geração \(generation(tile.colorIndex))" : colorNames[index])")
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { tapTile(row: row, col: col) }
    }

    private func glassMarble(color: Color, selected: Bool) -> some View {
        GeometryReader { proxy in
            let size = min(proxy.size.width, proxy.size.height)
            ZStack(alignment: .topLeading) {
                Circle()
                    .fill(.black.opacity(0.20))
                    .offset(y: size * 0.07)
                    .blur(radius: 2)

                Circle()
                    .fill(
                        RadialGradient(
                            colors: [
                                color,
                                color,
                                color,
                                .black.opacity(0.45)
                            ],
                            center: UnitPoint(x: 0.34, y: 0.24),
                            startRadius: 1,
                            endRadius: size * 0.72
                        )
                    )
                    .overlay(
                        Circle()
                            .stroke(selected ? .white : .white.opacity(0.36), lineWidth: selected ? 3 : 1)
                    )
                    .shadow(color: .black.opacity(selected ? 0.32 : 0.22), radius: selected ? 8 : 4, x: 0, y: selected ? 5 : 3)

                Circle()
                    .fill(
                        RadialGradient(
                            colors: [.white.opacity(0.86), .white.opacity(0.16), .clear],
                            center: .center,
                            startRadius: 1,
                            endRadius: size * 0.24
                        )
                    )
                    .frame(width: size * 0.42, height: size * 0.32)
                    .offset(x: size * 0.14, y: size * 0.10)

                Capsule()
                    .fill(
                        LinearGradient(
                            colors: [.white.opacity(0.60), .white.opacity(0.04)],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .frame(width: size * 0.20, height: size * 0.08)
                    .rotationEffect(.degrees(-13))
                    .offset(x: size * 0.56, y: size * 0.12)
            }
        }
        .aspectRatio(1, contentMode: .fit)
    }

    private func reset() {
        guard !resolving else { return }
        clearPowers()
        board = (0..<rows).map { _ in
            (0..<cols).map { _ in PrimeMatchTile(value: 0, colorIndex: 0) }
        }
        for row in 0..<rows {
            for col in 0..<cols {
                _ = randomTileAvoidingMatch(row: row, col: col)
            }
        }
        selection.removeAll()
        history.removeAll()
        historyCounter = 0
        cancelDrag()
        score = 0
        moves = Int(ppf_match_level_moves(Int32(level)))
        active = true
        rewardGranted = false
        goalAnnounced = false; lightningCells = []; soundPlayer.stop()
        status = "Meta: \(target) pontos. G1 preta só combina com G1; soma prima avança a geração, composta mantém a cor e o total."
        ensurePlayableBoard()
    }

    private func randomTile() -> PrimeMatchTile {
        let ticket = Int32.random(in: 0..<Int32(PPF_MATCH_VALUE_TICKETS))
        return PrimeMatchTile(value: Int(ppf_match_draw_value(ticket)), colorIndex: Int.random(in: 0..<colors.count))
    }

    private func randomTileAvoidingMatch(row: Int, col: Int) -> PrimeMatchTile {
        var chosen = randomTile()
        for _ in 0..<40 {
            let candidate = randomTile()
            board[row][col] = candidate
            chosen = candidate
            if !formsMatch(row: row, col: col) && !createsLocalPattern(row: row, col: col, tile: candidate) {
                return candidate
            }
        }
        board[row][col] = chosen
        return chosen
    }

    private func createsLocalPattern(row: Int, col: Int, tile: PrimeMatchTile) -> Bool {
        let tiles = board.flatMap { $0 }
        let values = tiles.map { Int32(clamping: $0.value) }
        let indices = tiles.map { Int32(clamping: $0.colorIndex) }
        return values.withUnsafeBufferPointer { valueBuffer in
            indices.withUnsafeBufferPointer { colorBuffer in
                ppf_match_local_pattern(valueBuffer.baseAddress, colorBuffer.baseAddress,
                    Int32(row * cols + col), Int32(clamping: tile.value), Int32(tile.colorIndex))
            }
        }
    }

    private func formsMatch(row: Int, col: Int) -> Bool {
        guard row >= 0, row < rows, col >= 0, col < cols else { return false }
        let tile = board[row][col]
        guard tile.value != 0 else { return false }
        let horizontal = 1
            + countColor(row: row, col: col, dr: 0, dc: -1, colorIndex: tile.colorIndex)
            + countColor(row: row, col: col, dr: 0, dc: 1, colorIndex: tile.colorIndex)
        let vertical = 1
            + countColor(row: row, col: col, dr: -1, dc: 0, colorIndex: tile.colorIndex)
            + countColor(row: row, col: col, dr: 1, dc: 0, colorIndex: tile.colorIndex)
        return horizontal >= minChain || vertical >= minChain
    }

    private func countColor(row: Int, col: Int, dr: Int, dc: Int, colorIndex: Int) -> Int {
        var total = 0
        var r = row + dr
        var c = col + dc
        while r >= 0,
              r < rows,
              c >= 0,
              c < cols,
              board[r][c].value != 0,
              board[r][c].colorIndex == colorIndex {
            total += 1
            r += dr
            c += dc
        }
        return total
    }

    private func updateDrag(row: Int, col: Int, translation: CGSize, pitch: CGFloat) {
        guard active, !resolving, tilePower == nil else { return }
        if dragStart == nil {
            dragStart = (row, col)
            tapSource = nil
            selection = [(row, col)]
            soundPlayer.play("ppf_pm_tap", enabled: soundEnabled)
            status = "Arraste para uma bolinha vizinha."
        }
        guard let start = dragStart else { return }
        let target = targetForDrag(row: start.row, col: start.col, translation: translation, threshold: pitch * 0.30)
        selection = [start] + (target.map { [$0] } ?? [])
        if abs(translation.width) > abs(translation.height) {
            dragOffset = CGSize(width: max(-pitch, min(pitch, translation.width)), height: 0)
        } else {
            dragOffset = CGSize(width: 0, height: max(-pitch, min(pitch, translation.height)))
        }
    }

    private func finishDrag(row: Int, col: Int, translation: CGSize, pitch: CGFloat) {
        guard !resolving, tilePower == nil else { return }
        cancelDrag()
        guard active, let target = targetForDrag(row: row, col: col, translation: translation,
                                                  threshold: pitch * 0.30) else { return }
        playSwap((row, col), target)
    }

    private func tapTile(row: Int, col: Int) {
        guard active, !resolving, dragStart == nil else { return }
        let tile = (row: row, col: col)
        if let tilePower {
            apply(tilePower, to: tile)
            return
        }
        if let start = tapSource, isNeighbor(start, tile) {
            cancelDrag()
            playSwap(start, tile)
        } else if tapSource?.row == row && tapSource?.col == col {
            cancelDrag()
        } else {
            tapSource = tile
            selection = [tile]
        }
    }

    private func apply(_ power: PrimeMatchPower, to tile: (row: Int, col: Int)) {
        let count = stock(for: power)
        guard count.wrappedValue > 0 else { return }
        var removed: Set<Int> = []
        switch power {
        case .hammer:
            guard !isBlack(board[tile.row][tile.col].colorIndex) else { status = "Peças de geração só combinam com a mesma geração."; return }
            removed.insert(tile.row * cols + tile.col)
        case .rowRay:
            removed = Set((0..<cols).map { tile.row * cols + $0 })
        case .columnRay:
            removed = Set((0..<rows).map { $0 * cols + tile.col })
        case .polishUp, .polishDown:
            let selected = board[tile.row][tile.col]
            let newValue = ppf_match_polished_value(Int32(clamping: selected.value),
                Int32(selected.colorIndex), power == .polishUp ? 1 : -1)
            guard newValue > 0 else {
                status = "Escolha uma peça colorida cujo valor possa ficar entre 1 e \(PPF_MATCH_TILE_VALUE_MAX)."
                return
            }
            board[tile.row][tile.col].value = Int(newValue)
        case .swap, .copyColor:
            if power == .copyColor && isBlack(board[tile.row][tile.col].colorIndex) {
                status = "Peças de geração não podem copiar nem emprestar a cor."
                return
            }
            guard let first = tapSource else {
                tapSource = tile
                selection = [tile]
                status = "Escolha a segunda peça."
                return
            }
            guard first.row != tile.row || first.col != tile.col else { return }
            if power == .swap {
                swapTiles(first, tile)
            } else {
                guard board[first.row][first.col].colorIndex != board[tile.row][tile.col].colorIndex else {
                    status = "Escolha uma cor diferente."
                    return
                }
                board[first.row][first.col].colorIndex = board[tile.row][tile.col].colorIndex
            }
        default:
            return
        }
        removed = Set(removed.filter { !isBlack(board[$0 / cols][$0 % cols].colorIndex) })
        if (power == .rowRay || power == .columnRay) && removed.isEmpty { status = "Nenhuma peça comum nesta linha."; return }
        count.wrappedValue -= 1
        let first = tapSource
        tilePower = nil
        cancelDrag()
        soundPlayer.play("ppf_pm_power", enabled: soundEnabled)
        animateResolution(anchor: tile, fallback: first, startingRemoval: removed)
    }

    private func playSwap(_ start: (row: Int, col: Int), _ target: (row: Int, col: Int)) {
        swapTiles(start, target)

        if findMatchGroups().isEmpty {
            swapTiles(start, target)
            soundPlayer.play("ppf_pm_composite", enabled: soundEnabled)
            status = "Essa troca não formou trio. Tente outra combinação."
            ensurePlayableBoard()
        } else {
            moves -= 1
            animateResolution(anchor: target, fallback: start)
        }
    }

    private func cancelDrag() {
        dragStart = nil
        dragOffset = .zero
        tapSource = nil
        selection.removeAll()
    }

    private func targetForDrag(row: Int, col: Int, translation: CGSize, threshold: CGFloat) -> (row: Int, col: Int)? {
        let dx = translation.width
        let dy = translation.height
        guard max(abs(dx), abs(dy)) >= threshold else { return nil }

        var target = (row: row, col: col)
        if abs(dx) > abs(dy) {
            target.col += dx > 0 ? 1 : -1
        } else {
            target.row += dy > 0 ? 1 : -1
        }

        guard target.row >= 0, target.row < rows, target.col >= 0, target.col < cols else {
            return nil
        }
        return target
    }

    private func isNeighbor(_ first: (row: Int, col: Int), _ second: (row: Int, col: Int)) -> Bool {
        abs(first.row - second.row) + abs(first.col - second.col) == 1
    }

    private func swapTiles(_ first: (row: Int, col: Int), _ second: (row: Int, col: Int)) {
        let tile = board[first.row][first.col]
        board[first.row][first.col] = board[second.row][second.col]
        board[second.row][second.col] = tile
    }

    private func hasPlayableSwap() -> Bool {
        playableSwap(primeOnly: false) != nil
    }

    private func playableSwap(primeOnly: Bool) -> ((row: Int, col: Int), (row: Int, col: Int))? {
        for row in 0..<rows {
            for col in 0..<cols {
                let start = (row: row, col: col)
                for end in [(row: row + 1, col: col), (row: row, col: col + 1)]
                    where end.row < rows && end.col < cols {
                    let first = board[start.row][start.col].colorIndex
                    let second = board[end.row][end.col].colorIndex
                    guard first != second else { continue }
                    swapTiles(start, end)
                    let matched = findMatchGroups().contains { group in
                        (!primeOnly || PPFMath.isPrime(group.sum)) && group.cells.contains { cell in
                            (cell.row == start.row && cell.col == start.col) ||
                            (cell.row == end.row && cell.col == end.col)
                        }
                    }
                    swapTiles(start, end)
                    if matched { return (start, end) }
                }
            }
        }
        return nil
    }

    private func ensurePlayableBoard() {
        if !findMatchGroups().isEmpty || !hasPlayableSwap() { rearrangeBoard() }
    }

    private func rearrangeBoard() {
            let pieces = board.flatMap { $0 }
            for _ in 0..<60 {
                let shuffled = pieces.shuffled()
                board = (0..<rows).map { row in
                    Array(shuffled[(row * cols)..<((row + 1) * cols)])
                }
                if findMatchGroups().isEmpty, hasPlayableSwap() {
                    status = "Tabuleiro embaralhado. Nenhuma jogada foi descontada."
                    return
                }
            }
            // Never replace accumulated generations with a fresh board.
            if pieces.contains(where: { isBlack($0.colorIndex) }) {
                status = "Gerações preservadas. Reorganize para buscar uma combinação da mesma geração."
                return
            }
            let palette = colors.indices.shuffled()
            board = (0..<rows).map { row in
                (0..<cols).map { col in
                    let pattern = (row == 0 && col == 2) || (row == 1 && col == 1) ? 0 : (row + col) % palette.count
                    return PrimeMatchTile(value: Int.random(in: 1...19), colorIndex: palette[pattern])
                }
            }
            status = "Tabuleiro renovado. Nenhuma jogada foi descontada."
    }

    private func animateResolution(anchor: (row: Int, col: Int)?,
                                   fallback: (row: Int, col: Int)?,
                                   startingRemoval: Set<Int> = []) {
        resolving = true
        resolutionTask = Task { @MainActor in
            defer {
                resolving = false
                effectText = nil
                effectCells = []
                resolutionTask = nil
            }
            if !startingRemoval.isEmpty {
                effectCells = startingRemoval
                effectText = "Poder aplicado"
                if startingRemoval.count > 1 { lightningCells = startingRemoval; lightningSeed += 1 }
                try? await Task.sleep(nanoseconds: 450_000_000)
                guard !Task.isCancelled else { return }
                remove(startingRemoval)
                compactBoard(fixed: emptyMask())
            }
            let initialScore = score
            for chain in 0..<12 {
                let groups = findMatchGroups()
                guard !groups.isEmpty else { break }
                var removed: UInt64 = 0
                let tiles = board.flatMap { $0 }
                let indices = tiles.map { Int32(clamping: $0.colorIndex) }
                var creations: [Int: PrimeMatchTile] = [:]
                var delta = 0
                var previews: [(text: String, cells: Set<Int>, prime: Bool)] = []
                let adjustmentGroup = groups.firstIndex { group in
                    [anchor, fallback].compactMap { $0 }.contains { position in
                        group.cells.contains { $0.row == position.row && $0.col == position.col }
                    }
                } ?? 0

                for (index, group) in groups.enumerated() {
                    var adjustment = 0
                    if chain == 0, index == adjustmentGroup, let power = pendingAddition {
                        adjustment = power == .plus1 ? 1 : (power == .plus2 ? 2 : 3)
                        stock(for: power).wrappedValue -= 1
                        pendingAddition = nil
                    }
                    guard let sum = checkedTotal([group.sum, adjustment]) else { continue }
                    let event = indices.withUnsafeBufferPointer {
                        ppf_match_resolve_generation($0.baseAddress, group.mask, Int64(sum))
                    }
                    let prime = event.points > 0
                    var points = Int(min(event.points, Int64(Int32.max)))
                    var doubled = false
                    removed |= event.blast_mask
                    if prime, chain > 0, comboMultiplier, comboMultCount > 0 {
                        points = min(Int(Int32.max), points * 2)
                        doubled = true; comboMultCount -= 1; comboMultiplier = false
                    }
                    if event.black_value > 0 {
                        let position = anchorFor(group: group, preferred: chain == 0 ? anchor : nil,
                                                 fallback: chain == 0 ? fallback : nil)
                        let key = position.row * cols + position.col
                        let piece = PrimeMatchTile(value: Int(event.black_value), colorIndex: Int(event.output_color))
                        if let previous = creations[key] {
                            if piece.colorIndex > previous.colorIndex || (piece.colorIndex == previous.colorIndex && piece.value > previous.value) { creations[key] = piece }
                        } else { creations[key] = piece }
                    }
                    let numbers = group.cells.map { String(board[$0.row][$0.col].value) }.joined(separator: " + ")
                    let equation = numbers + (adjustment > 0 ? " + \(adjustment)" : "") + " = \(sum)"
                    let retained = event.black_value > 0 ? " · G\(generation(Int(event.output_color))): \(event.black_value)" : ""
                    let detail = equation + (prime ? " · primo" : " · composto") + retained
                        + " · +\(points) pontos" + (doubled ? " (×2)" : "")
                    historyCounter += 1
                    history.insert("\(historyCounter). \(detail)", at: 0)
                    if history.count > Int(PPF_MATCH_HISTORY_MAX) { history.removeLast() }
                    previews.append((detail, Set(cellIndices(in: event.blast_mask)), prime))
                    delta += points
                }
                if removed == 0 { status = "A soma excede o limite numérico. As peças foram preservadas."; break }
                for (index, preview) in previews.enumerated() {
                    effectCells = preview.cells
                    effectText = previews.count > 1
                        ? "\(index + 1)/\(previews.count) · \(preview.text)" : preview.text
                    if preview.prime { soundPlayer.cheer(chain > 0 ? "Incrível!" : "Uau!", enabled: voiceEnabled) }
                    soundPlayer.play(preview.prime ? (chain > 0 ? "ppf_pm_combo" : "ppf_pm_prime") : "ppf_pm_composite", enabled: soundEnabled)
                    try? await Task.sleep(nanoseconds: UInt64(PPF_MATCH_PREVIEW_MS) * 1_000_000)
                    guard !Task.isCancelled else { return }
                }
                if chain > 0 && delta > 0 { lightningCells = Set(cellIndices(in: removed)); lightningSeed += 1 }
                var fixed = emptyMask()
                withAnimation(.easeInOut(duration: 0.22)) {
                    remove(Set(cellIndices(in: removed)))
                    for (key, piece) in creations {
                        board[key / cols][key % cols] = piece
                        fixed[key / cols][key % cols] = true
                    }
                    compactBoard(fixed: fixed)
                    score = min(Int(Int32.max), score + delta)
                    effectCells = []
                }
                try? await Task.sleep(nanoseconds: 220_000_000)
                guard !Task.isCancelled else { return }
            }
            status = score > initialScore ? "+\(score - initialScore) pontos." : "Jogada concluída."
            checkEnd()
            if active { ensurePlayableBoard() }
        }
    }

    private func emptyMask() -> [[Bool]] {
        Array(repeating: Array(repeating: false, count: cols), count: rows)
    }

    private func remove(_ cells: Set<Int>) {
        for cell in cells { board[cell / cols][cell % cols].value = 0 }
    }

    private func findMatchGroups() -> [PrimeMatchGroup] {
        let tiles = board.flatMap { $0 }
        guard tiles.count == Int(PPF_MATCH_CELLS) else { return [] }
        let colors = tiles.map { Int32(clamping: $0.colorIndex) }
        var occupied: UInt64 = 0
        for (index, tile) in tiles.enumerated() where tile.value > 0 {
            occupied |= UInt64(1) << index
        }
        var masks = Array(repeating: UInt64(0), count: Int(PPF_MATCH_MAX_GROUPS))
        let count = colors.withUnsafeBufferPointer { colorBuffer in
            masks.withUnsafeMutableBufferPointer { maskBuffer in
                ppf_match_groups(colorBuffer.baseAddress, occupied, maskBuffer.baseAddress)
            }
        }
        return masks.prefix(Int(count)).compactMap { mask -> PrimeMatchGroup? in
            let ids = cellIndices(in: mask)
            let cells = ids.map { (row: $0 / cols, col: $0 % cols) }
            guard let sum = checkedTotal(ids.map { tiles[$0].value }) else { return nil }
            return PrimeMatchGroup(mask: mask, cells: cells, sum: sum)
        }
    }

    private func cellIndices(in mask: UInt64) -> [Int] {
        var remaining = mask
        var result: [Int] = []
        while remaining != 0 {
            result.append(remaining.trailingZeroBitCount)
            remaining &= remaining - 1
        }
        return result
    }

    private func anchorFor(
        group: PrimeMatchGroup,
        preferred: (row: Int, col: Int)?,
        fallback: (row: Int, col: Int)?
    ) -> (row: Int, col: Int) {
        if let preferred, group.cells.contains(where: { $0.row == preferred.row && $0.col == preferred.col }) {
            return preferred
        }
        if let fallback, group.cells.contains(where: { $0.row == fallback.row && $0.col == fallback.col }) {
            return fallback
        }
        return group.cells.max { first, second in
            if first.row == second.row {
                return first.col > second.col
            }
            return first.row < second.row
        } ?? group.cells[0]
    }

    private func compactBoard(fixed: [[Bool]]? = nil) {
        for col in 0..<cols {
            var bottom = rows - 1
            while bottom >= 0 {
                while bottom >= 0, fixed?[bottom][col] == true {
                    bottom -= 1
                }
                guard bottom >= 0 else { break }

                var top = bottom
                while top >= 0, fixed?[top][col] != true {
                    top -= 1
                }

                compactSegment(col: col, top: top + 1, bottom: bottom)
                bottom = top - 1
            }
        }
    }

    private func compactSegment(col: Int, top: Int, bottom: Int) {
        guard top <= bottom else { return }
        var stack: [PrimeMatchTile] = []
        for row in stride(from: bottom, through: top, by: -1) where board[row][col].value != 0 {
            stack.append(board[row][col])
        }

        for row in stride(from: bottom, through: top, by: -1) {
            if !stack.isEmpty {
                board[row][col] = stack.removeFirst()
            } else {
                board[row][col] = PrimeMatchTile(value: 0, colorIndex: 0)
            }
        }

        for row in top...bottom where board[row][col].value == 0 {
            _ = randomTileAvoidingMatch(row: row, col: col)
        }
    }

    private func checkEnd() {
        guard active else { return }
        bestScore = max(bestScore, score)
        var records = (try? JSONDecoder().decode([Int].self, from: levelRecords)) ?? []
        records += Array(repeating: 0, count: max(0, levelCount - records.count))
        if score > records[level - 1] { records[level - 1] = score; levelRecords = (try? JSONEncoder().encode(records)) ?? levelRecords }
        let state = Int(ppf_match_phase_state(Int64(score), Int64(target), Int32(clamping: moves)))
        if state == Int(PPF_MATCH_PLAYING) || state == Int(PPF_MATCH_BONUS_PLAY) {
            if state == Int(PPF_MATCH_BONUS_PLAY) && !goalAnnounced {
                goalAnnounced = true
                recordLevelStars(3); let rewards = grantVictoryRewards()
                status = "Meta atingida! Você ainda tem \(moves) jogadas para superar o recorde."
                if !rewards.isEmpty { status += "\n\(rewards)." }
                soundPlayer.cheer("Sensacional!", enabled: voiceEnabled)
            }
            return
        }
        withAnimation(.easeOut(duration: 0.35)) { active = false }
        let earned = stars(for: score); recordLevelStars(earned)
        let rewards = state == Int(PPF_MATCH_FINISHED_SUCCESS) ? grantVictoryRewards() : ""
        status = "Jogadas encerradas: \(starsText(for: earned)) \(score) pontos. Recorde da fase: \(phaseRecord). Recorde geral: \(bestScore)."
        if !rewards.isEmpty { status += "\n\(rewards)." }
        if state == Int(PPF_MATCH_FINISHED_SUCCESS) {
            soundPlayer.play("ppf_pm_victory", enabled: soundEnabled)
            soundPlayer.cheer("Sensacional!", enabled: voiceEnabled)
        }
    }

    private func recordLevelStars(_ earned: Int) {
        var stored = Array(levelStars.prefix(levelCount))
        stored += Array(repeating: 0, count: levelCount - stored.count)
        stored[level - 1] = max(stored[level - 1], UInt8(earned))
        levelStars = Data(stored)
    }

    private func grantVictoryRewards() -> String {
        guard !rewardGranted else { return "" }
        rewardGranted = true
        wins += 1
        let rewards = ppf_match_victory_rewards(Int32(clamping: wins))
        let granted = PrimeMatchPower.allCases.filter { ($0.nativeMask & rewards) != 0 }
        for power in granted {
            stock(for: power).wrappedValue += 1
        }
        return granted.isEmpty ? "" : "Recompensas: " + granted.map { "\($0.rawValue) +1" }.joined(separator: ", ")
    }

    private func progressPercent(for value: Int) -> Int {
        Int(ppf_match_percent(Int32(clamping: value), Int32(target)))
    }

    private func stars(for value: Int) -> Int {
        Int(ppf_match_stars(Int32(clamping: value), Int32(target)))
    }

    private func starsText(for stars: Int) -> String {
        (0..<3).map { $0 < stars ? "★" : "☆" }.joined()
    }
}


private struct PrimeMatchLightning: View {
    let cells: Set<Int>
    let rows: Int
    let cols: Int
    let seed: Int
    let reduceMotion: Bool
    @State private var born = Date()
    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: reduceMotion)) { timeline in
            Canvas { context, size in
                let age = max(0, min(1, timeline.date.timeIntervalSince(born) / 0.46))
                let alpha = 1 - age
                let ids = Array(cells.sorted().prefix(12))
                if let first = ids.first {
                    func point(_ index: Int) -> CGPoint {
                        CGPoint(x: (CGFloat(index % cols) + 0.5) * size.width / CGFloat(cols), y: (CGFloat(index / cols) + 0.5) * size.height / CGFloat(rows))
                    }
                    let start = point(first)
                    for (index, cell) in ids.dropFirst().enumerated() {
                        let end = point(cell)
                        var path = Path(); path.move(to: start)
                        for step in 1...10 {
                            let t = CGFloat(step) / 10
                            let jitter = step == 10 ? 0 : CGFloat(sin(Double(step * 37 + index * 13 + seed * 7))) * 9
                            let p = CGPoint(x: start.x + (end.x - start.x) * t + jitter, y: start.y + (end.y - start.y) * t - jitter * 0.6)
                            path.addLine(to: p)
                            if step == 4 || step == 7 {
                                path.move(to: p); path.addLine(to: CGPoint(x: p.x + jitter * 1.9 + 8, y: p.y - 13)); path.move(to: p)
                            }
                        }
                        context.drawLayer { glow in
                            glow.addFilter(.blur(radius: 7))
                            glow.stroke(path, with: .color(.blue.opacity(alpha * 0.65)), style: StrokeStyle(lineWidth: 17, lineCap: .round))
                        }
                        context.stroke(path, with: .color(.cyan.opacity(alpha * 0.85)), style: StrokeStyle(lineWidth: 6, lineCap: .round))
                        context.stroke(path, with: .color(.white.opacity(alpha)), style: StrokeStyle(lineWidth: 1.7, lineCap: .round))
                    }
                }
            }
        }
        .blendMode(.plusLighter)
    }
}


// The original match game above is preserved. This is a separate study activity.
private final class PrimeChainSession: ObservableObject {
    @Published var s = [Int64](repeating: 0, count: 64)
    @Published var message = "Sem cronômetro. Acumule os 4 vizinhos e depois tente formar um primo."
    @Published var selected: Int?
    @Published var hinted: Int?
    @Published var history: [String] = []
    @Published var record: Int64 = 0
    private let game = ppf_chain_create(73917)
    private let defaults = UserDefaults.standard
    init() {
        if let saved=defaults.data(forKey:"prime_chain_v1_board"), let values=try? JSONDecoder().decode([Int64].self,from:saved), values.count == 64 {
            values.withUnsafeBufferPointer { _ = ppf_chain_restore(game,$0.baseAddress,64) }
        }
        refresh()
    }
    deinit { ppf_chain_destroy(game) }
    func occupied(_ i:Int)->Bool { i>=0 && i<20 && (s[1] & (Int64(1)<<i)) != 0 }
    func number(_ n:Int64)->String { String(n).replacingOccurrences(of:"-",with:"−") }
    func operand(_ n:Int64)->String { n<0 ? "(\(number(n)))" : number(n) }
    private func refresh() {
        var values=[Int64](repeating:0,count:64)
        values.withUnsafeMutableBufferPointer { ppf_chain_snapshot(game,$0.baseAddress,64) }
        s=values;record=max((defaults.object(forKey:"prime_chain_v1_record") as? NSNumber)?.int64Value ?? 0,s[2])
        defaults.set(record,forKey:"prime_chain_v1_record")
        if let saved=try? JSONEncoder().encode(s) { defaults.set(saved,forKey:"prime_chain_v1_board") }
    }
    private func explain(_ sum:Int64)->String {
        if sum<2 { return "Primos são inteiros maiores que 1." }
        var d:Int64=2
        while d<=1000 && d*d<=sum { if sum%d == 0 { return "\(number(sum)) = \(d) × \(sum/d)." };d+=1 }
        return "O resultado não é primo."
    }
    private func remember(_ line:String) { history.insert(line,at:0);history=Array(history.prefix(8)) }
    func tap(_ index:Int)->Int {
        guard occupied(index) else {return 0}
        hinted=nil
        guard let first=selected else {selected=index;message="\(number(s[16+index])) selecionado. Toque em outra peça. Se não der primo, as duas serão perdidas.";return 0}
        if first == index {selected=nil;message="Seleção cancelada.";return 0}
        let a=s[16+first],b=s[16+index],code=Int(ppf_chain_pair(game,Int32(first),Int32(index)))
        selected=nil
        guard code>0 else {message="Valor grande demais para esta versão. As peças foram mantidas.";return code}
        let equation="\(number(a)) + \(operand(b)) = \(number(a+b))"
        remember(equation+(code == 2 ? " • primo" : " • não primo"))
        message=equation+(code == 2 ? ". Primo! +\(a+b) pontos." : ". Sem pontos: as duas peças desapareceram. \(explain(a+b))")
        refresh();return code
    }
    func accumulate(_ path:[Int])->Int {
        guard let first=path.first,path.count>=2 else {return 0}
        let value=s[16+first],indices=path.map(Int32.init)
        let code=indices.withUnsafeBufferPointer { ppf_chain_drag(game,$0.baseAddress,Int32($0.count)) }
        selected=nil;hinted=nil
        guard code>0 else {message="Sequência inválida ou valor grande demais. Nada foi perdido.";return Int(code)}
        let equation="\(number(value)) × \(path.count) = \(number(value*Int64(path.count)))"
        remember(equation+" • acumulado");message=equation+". Agora selecione duas peças para tentar um primo."
        refresh();return Int(code)
    }
    func utility(_ code:Int32) {
        if ppf_chain_action(game,code) {if code == 0 && !history.isEmpty {history.removeFirst()};if code == 1 {remember("Peças reorganizadas")};selected=nil;hinted=nil;refresh();message=code == 0 ? "Última jogada desfeita." : code == 1 ? "Peças reorganizadas. Os valores e seus pontos foram mantidos." : "Novo quadro. Seu recorde foi preservado.";if code == 2 {history=[]}}
    }
    func hint() {
        if s[44]>=0 {selected=Int(s[44]);hinted=Int(s[45]);message="Experimente \(number(s[16+Int(s[44])])) + \(operand(s[16+Int(s[45])])). Par com ímpar pode formar primo, mas não é garantido."}
        else {message="Não há uma soma prima entre duas peças agora. Acumule iguais vizinhos ou misture para aproximá-los."}
    }
}

struct PrimeChainView: View {
    @StateObject private var model=PrimeChainSession()
    @StateObject private var audio=PrimeMatchSoundPlayer()
    @AppStorage("prime_chain_v1_sound") private var sound=true
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var path:[Int]=[]
    @State private var lastPoint=CGPoint.zero
    @State private var effects:Set<Int>=[]
    @State private var effectSeed=0
    @State private var primeEffect=false
    @State private var resultEquation:String?
    @State private var resultLabel=""
    @State private var resultPrime=false
    @State private var resultSerial=0
    @State private var showHistory=false
    @Environment(\.dismiss) private var dismiss
    @State private var showRestart=false
    private let columns=4,rows=5
    private let instructions = "ARRASTAR IGUAIS\nComece numa peça e passe por iguais vizinhas pela lateral, acima ou abaixo. Ao atravessar quatro peças de 4, a soma cresce 4 → 8 → 12 → 16. As próximas peças ainda precisam valer 4. Não pode pular espaços, usar diagonais ou contar uma peça duas vezes. Voltar uma casa desfaz o último trecho. Ao soltar, fica a soma.\n\nTENTAR UM PRIMO\nToque em uma peça e em outra, mesmo distante. Se a soma for prima, as duas explodem e você ganha o valor do primo em pontos. Caso contrário, as duas desaparecem sem pontuar. Exemplo: 24 + 7 = 31 e 6 + (−1) = 5.\n\nPRATICAR SEM PRESSA\nNovas peças caem para manter o quadro ativo. Não há cronômetro nem encerramento ao atingir pontos. Cada cinco primos abrem uma faixa de valores maiores. Desfazer recupera a última jogada; Misturar conserva os valores."
    var body: some View {
        GeometryReader { geometry in
            VStack(spacing:6) {
                HStack(spacing:8) {
                    Text("\(model.s[2].formatted()) pontos").font(.headline.monospacedDigit()).lineLimit(1).minimumScaleFactor(0.5).accessibilityLabel("Pontuação: \(model.s[2])")
                    Spacer(minLength:0)
                    Button {sound.toggle();if !sound{audio.stop()}} label:{Image(systemName:sound ? "speaker.wave.2.fill" : "speaker.slash.fill").frame(width:44,height:44)}.accessibilityLabel(sound ? "Som ligado. Desligar som" : "Som desligado. Ligar som")
                    Button {path=[];showHistory=true} label:{Image(systemName:"ellipsis.circle").frame(width:44,height:44)}.accessibilityLabel("Detalhes da partida")
                }
                gameBoard.frame(maxWidth:.infinity,maxHeight:.infinity)
                    .overlay(alignment:.top) {
                        if let resultEquation {
                            VStack(spacing:5) {
                                Text(resultEquation).font(.headline.monospacedDigit()).lineLimit(1).minimumScaleFactor(0.35).foregroundStyle(.white)
                                Text(resultLabel).font(.subheadline.bold()).foregroundStyle(resultPrime ? Color.mint : Color.orange)
                            }.padding(12).frame(maxWidth:.infinity).background(Color(red:0.05,green:0.12,blue:0.17).opacity(0.94),in:RoundedRectangle(cornerRadius:12)).padding(10)
                                .allowsHitTesting(false).accessibilityElement(children:.combine)
                        }
                    }
            }.padding(.horizontal,8).padding(.vertical,4)
                .frame(width:geometry.size.width,height:geometry.size.height)
        }
        .background(Color(.systemBackground))
        .toolbar(.hidden,for:.navigationBar)
        .sheet(isPresented:$showHistory) {
            NavigationStack {
                ScrollView {
                    VStack(alignment:.leading,spacing:16) {
                        HStack {metric("Pontos",model.s[2]);metric("Recorde",model.record);metric("Primos",model.s[3])}
                        Text("Faixa \(model.s[4]) • faltam \(model.s[12]) primos para a próxima faixa").font(.subheadline)
                        Text("Próximas peças: \(model.number(model.s[40]))   \(model.number(model.s[41]))   \(model.number(model.s[42]))").font(.body.monospacedDigit())
                        Text(model.message).font(.subheadline)
                        HStack {
                            Button {path=[];model.utility(0);showHistory=false} label:{Label("Desfazer",systemImage:"arrow.uturn.backward")}.disabled(model.s[11] == 0)
                            Spacer()
                            Button {path=[];model.hint();showHistory=false} label:{Label("Dica",systemImage:"lightbulb")}
                            Spacer()
                            Button("Misturar"){path=[];model.utility(1);showHistory=false}
                        }.buttonStyle(.bordered).font(.caption).frame(minHeight:44)
                        Divider()
                        Text("Últimos cálculos").font(.headline)
                        if model.history.isEmpty{Text("Seus cálculos aparecerão aqui.").foregroundStyle(.secondary)}
                        ForEach(Array(model.history.enumerated()),id:\.offset){_,line in Text(line).font(.body.monospacedDigit())}
                        Divider()
                        DisclosureGroup("Como jogar"){Text(instructions).font(.subheadline).fixedSize(horizontal:false,vertical:true)}
                        Button("Novo quadro"){showRestart=true}.frame(minHeight:44)
                            .confirmationDialog("Começar um novo quadro? A pontuação desta sessão será zerada; seu recorde será preservado.",isPresented:$showRestart,titleVisibility:.visible){Button("Novo quadro",role:.destructive){path=[];model.utility(2);showHistory=false};Button("Continuar",role:.cancel){}}
                        Button("Voltar ao menu"){showHistory=false;dismiss()}.frame(minHeight:44)
                    }.padding().frame(maxWidth:.infinity,alignment:.leading)
                }.navigationTitle("Detalhes da partida").navigationBarTitleDisplayMode(.inline)
                    .toolbar{Button("Continuar"){showHistory=false}}
            }
        }
        .task(id:resultSerial){
            guard resultEquation != nil else{return}
            do{try await Task.sleep(nanoseconds:2_200_000_000)}catch{return}
            resultEquation=nil
        }
        .task(id:effectSeed){guard effectSeed>0 else{return};do{try await Task.sleep(nanoseconds:500_000_000)}catch{return};effects=[]}
        .onDisappear{audio.stop();path=[]}
        .onChange(of:scenePhase){phase in if phase != .active {audio.stop();path=[]}}
    }
    private func metric(_ title:String,_ value:Int64)->some View {VStack(alignment:.leading){Text(title).font(.caption).foregroundStyle(.secondary);Text(value.formatted()).font(.title3.bold().monospacedDigit()).lineLimit(1).minimumScaleFactor(0.5)}.frame(maxWidth:.infinity,alignment:.leading)}
    private func tileColor(_ index:Int)->Color {
        if !model.occupied(index) {return Color(red:0.10,green:0.23,blue:0.29)}
        let value=model.s[16+index]
        if value<0{return Color(red:0.47,green:0.36,blue:0.65)}
        return [Color(red:0.19,green:0.44,blue:0.53),Color(red:0.18,green:0.52,blue:0.48),Color(red:0.29,green:0.44,blue:0.60),Color(red:0.55,green:0.44,blue:0.27)][Int(abs(value)%4)]
    }
    private var gameBoard:some View {
        GeometryReader {geometry in
            let cellWidth=geometry.size.width/4
            let cellHeight=geometry.size.height/5
            let unit=min(cellWidth,cellHeight)
            ZStack {
                RoundedRectangle(cornerRadius:14).fill(Color(red:0.06,green:0.17,blue:0.23))
                VStack(spacing:0){ForEach(0..<5,id:\.self){row in HStack(spacing:0){ForEach(0..<4,id:\.self){col in
                    let index=row*4+col
                    ZStack {
                        RoundedRectangle(cornerRadius:11).fill(tileColor(index))
                        if model.occupied(index){Text(model.number(model.s[16+index])).font(.system(size:max(14,min(36,unit*0.42)),weight:.bold,design:.rounded).monospacedDigit()).foregroundStyle(.white).lineLimit(1).minimumScaleFactor(0.23).padding(4)}
                        if model.selected == index || model.hinted == index || path.contains(index){RoundedRectangle(cornerRadius:11).stroke(Color(red:1,green:0.83,blue:0.49),lineWidth:3)}
                    }.padding(4).frame(width:cellWidth,height:cellHeight)
                    .accessibilityElement(children:.ignore).accessibilityLabel(model.occupied(index) ? "\(model.number(model.s[16+index])), linha \(row+1), coluna \(col+1)" : "Espaço vazio")
                    .accessibilityAddTraits(.isButton).accessibilityAction {attempt(index)}
                }}}}
                Canvas{context,_ in
                    if path.count>1 {var trail=Path();trail.move(to:center(path[0],cellWidth,cellHeight));for i in path.dropFirst(){trail.addLine(to:center(i,cellWidth,cellHeight))};context.stroke(trail,with:.color(.yellow.opacity(0.5)),style:StrokeStyle(lineWidth:5,lineCap:.round))}
                }.allowsHitTesting(false)
                if !effects.isEmpty {
                    if primeEffect {PrimeMatchLightning(cells:effects,rows:5,cols:4,seed:effectSeed,reduceMotion:reduceMotion).id(effectSeed).allowsHitTesting(false)}
                    else {ForEach(Array(effects),id:\.self){i in Circle().stroke(.orange.opacity(0.8),lineWidth:3).frame(width:unit*0.8,height:unit*0.8).position(center(i,cellWidth,cellHeight)).transition(.scale.combined(with:.opacity))}.allowsHitTesting(false)}
                }
            }.contentShape(Rectangle())
            .highPriorityGesture(DragGesture(minimumDistance:0).onChanged{value in
                if path.isEmpty {
                    let i=index(value.startLocation,cellWidth,cellHeight)
                    guard model.occupied(i) else{return};path=[i];lastPoint=value.startLocation;model.hinted=nil
                    if let first=model.selected, first != i {model.message="\(model.number(model.s[16+first])) + \(model.operand(model.s[16+i])) = \(model.number(model.s[16+first]+model.s[16+i])) • solte para tentar"}
                }
                let distance=hypot(value.location.x-lastPoint.x,value.location.y-lastPoint.y),steps=max(1,Int(distance/(unit/8)))
                for step in 1...steps {let t=CGFloat(step)/CGFloat(steps);extend(index(CGPoint(x:lastPoint.x+(value.location.x-lastPoint.x)*t,y:lastPoint.y+(value.location.y-lastPoint.y)*t),cellWidth,cellHeight))}
                lastPoint=value.location
                if path.count>1 {let base=model.s[16+path[0]];model.message=(max(1,path.count-5)...path.count).map {model.number(base*Int64($0))}.joined(separator:" → ")+" • solte para acumular iguais de \(model.number(base))"}
            }.onEnded{value in
                let original=path
                if original.count>=2 {let result=model.accumulate(original);if result>0{showCalculation(false,accumulated:true);showEffect(original,false);audio.play("ppf_pm_combo",enabled:sound)}}
                else if let first=original.first,first == index(value.location,cellWidth,cellHeight){attempt(first)}
                path=[]
            })
        }
    }
    private func center(_ i:Int,_ width:CGFloat,_ height:CGFloat)->CGPoint {CGPoint(x:(CGFloat(i%4)+0.5)*width,y:(CGFloat(i/4)+0.5)*height)}
    private func index(_ point:CGPoint,_ width:CGFloat,_ height:CGFloat)->Int {guard width>0,height>0,point.x>=0,point.y>=0,point.x<width*4,point.y<height*5 else{return -1};return Int(point.y/height)*4+Int(point.x/width)}
    private func extend(_ i:Int){
        guard model.occupied(i),let first=path.first,let last=path.last else{return}
        if path.count>1 && path[path.count-2] == i {path.removeLast();return}
        guard !path.contains(i),model.s[16+i] == model.s[16+first],abs(i/4-last/4)+abs(i%4-last%4) == 1 else{return}
        path.append(i);model.selected=nil;audio.play("ppf_pm_tap",enabled:sound)
    }
    private func attempt(_ index:Int){let first=model.selected;let result=model.tap(index);if result>0,let first {showCalculation(result == 2);showEffect([first,index],result == 2);audio.play(result == 2 ? "ppf_pm_prime" : "ppf_pm_composite",enabled:sound)}}
    private func showCalculation(_ prime:Bool,accumulated:Bool=false){
        resultPrime=prime
        resultEquation=accumulated ? "\(model.number(model.s[7])) × \(model.s[8]) = \(model.number(model.s[9]))" : "\(model.number(model.s[7])) + \(model.operand(model.s[8])) = \(model.number(model.s[9]))"
        resultLabel=accumulated ? "Acumulado" : prime ? "Primo · +\(model.s[9]) pontos" : model.s[9]>=2 ? "Composto · sem pontos" : "Não é primo · sem pontos"
        resultSerial+=1
    }
    private func showEffect(_ indices:[Int],_ prime:Bool){effects=Set(indices);primeEffect=prime;effectSeed+=1}
}
