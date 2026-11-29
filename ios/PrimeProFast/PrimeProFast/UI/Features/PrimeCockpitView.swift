import SwiftUI
import UIKit
import CoreMotion

private let cockpitTracks = ["Costa Azul", "Curva da Serra", "Vale do Cedro", "Mirante do Sol",
                             "Travessia da Costa", "Circuito da Montanha"]

struct PrimeCockpitView: View {
    @StateObject private var session = CockpitSession()
    @State private var showTracks = false
    @Environment(\.dismiss) private var dismiss
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        CockpitSurface(session: session)
            .clipped()
            .navigationTitle("Corrida Prima")
            .navigationBarTitleDisplayMode(.inline)
            .navigationBarBackButtonHidden(true)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button { dismiss() } label: { Image(systemName: "chevron.left") }
                        .accessibilityLabel("Voltar")
                }
                ToolbarItemGroup(placement: .navigationBarTrailing) {
                    Button {
                        session.pause()
                        showTracks = true
                    } label: { Image(systemName: "list.number") }
                    .accessibilityLabel("Pistas")
                    Button { session.reset(session.stage) } label: { Image(systemName: "arrow.counterclockwise") }
                        .accessibilityLabel("Reiniciar")
                }
            }
            .sheet(isPresented: $showTracks) {
                NavigationStack {
                    List(0...session.unlocked, id: \.self) { stage in
                        Button {
                            session.reset(stage)
                            showTracks = false
                        } label: {
                            LabeledContent(cockpitTracks[stage], value: session.best(for: stage))
                        }
                    }
                    .navigationTitle("Pistas")
                    .toolbar { Button("Fechar") { showTracks = false } }
                }
            }
            .alert(cockpitTracks[session.stage], isPresented: $session.finishPresented) {
                if session.stage + 1 < cockpitTracks.count {
                    Button("Próxima pista") { session.reset(session.stage + 1) }
                }
                Button("Rejogar") { session.reset(session.stage) }
            } message: { Text(session.finishText) }
            .onDisappear { session.pause() }
            .onChange(of: scenePhase) { phase in if phase != .active { session.pause() } }
    }
}

private final class CockpitSession: ObservableObject {
    private let defaults = UserDefaults.standard
    var race = ppf_drive_start(0)
    var racing = false
    var turboUntil: CFTimeInterval = 0
    weak var surface: CockpitTrackView?
    @Published var finishPresented = false
    private(set) var finishText = ""
    var stage: Int { Int(race.stage) }
    var unlocked: Int { min(cockpitTracks.count - 1, max(0, defaults.integer(forKey: "prime_cockpit_unlocked"))) }

    func best(for stage: Int) -> String {
        let seconds = defaults.double(forKey: "prime_cockpit_best_\(stage)")
        return seconds > 0 ? Self.time(seconds) : " "
    }

    static func time(_ seconds: Double) -> String {
        let tenths = Int(max(0, seconds) * 10)
        return String(format: "%d:%02d.%d", tenths / 600, (tenths / 10) % 60, tenths % 10)
    }

    func reset(_ stage: Int) {
        race = ppf_drive_start(Int32(stage))
        turboUntil = 0
        finishPresented = false
        pause()
    }

    func pause() {
        racing = false
        surface?.clearControls()
        surface?.setNeedsDisplay()
    }

    func update(steer: Double, throttle: Double, delta: Double, now: CFTimeInterval) {
        guard racing else { return }
        let collected = race.collected
        ppf_drive_step(&race, steer, throttle, delta)
        if race.collected > collected { turboUntil = now + 1.1 }
        guard race.finished != 0 else { return }
        let place = ppf_drive_place(&race)
        let key = "prime_cockpit_best_\(stage)"
        let last = defaults.double(forKey: key)
        if last == 0 || race.elapsed < last { defaults.set(race.elapsed, forKey: key) }
        defaults.set(max(unlocked, min(cockpitTracks.count - 1, stage + 1)), forKey: "prime_cockpit_unlocked")
        finishText = "Posição: \(place) de 4\nTempo: \(Self.time(race.elapsed))\nPrimos coletados: \(race.collected)"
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
    private let driver = CockpitTick()
    private var link: CADisplayLink?
    private var lastFrame: CFTimeInterval = 0
    private var steeringTouch: UITouch?
    private var powerTouch: UITouch?
    private var anchor: CGFloat = 0
    private var steering = 0.0
    private var power = 0.0
    private var neutral: Double?
    private var lastOrientation: UIInterfaceOrientation?
    private let motion = CMMotionManager()
    private var useTilt = true
    private weak var raceWindow: UIWindow?
    private let scenery = CockpitTrackView.backdrops()
    private let tree = CockpitTrackView.asset("road-tree", "png")
    private let dashboard = CockpitTrackView.asset("cockpit", "png")
    private static let terrain = [0x615D42, 0x4D5D43, 0x576646, 0x74694D, 0x666047, 0x53574D].map { color($0) }
    private static let sand = color(0xAB9777)
    private static let shallows = color(0x69898B)
    private static let water = color(0x537982)
    private static let deepWater = color(0x456873)
    private static let foam = color(0xE6E3D4).withAlphaComponent(0.64)
    private static let powerColors = [0x24805B, 0x2A9A67, 0x43B873, 0x66D587, 0x9CEFA3].map { color($0) }
    private let rivals = [UIColor(red: 0.87, green: 0.31, blue: 0.23, alpha: 1),
                          UIColor(red: 0.25, green: 0.55, blue: 0.80, alpha: 1),
                          UIColor(red: 0.89, green: 0.67, blue: 0.24, alpha: 1)]

    init(session: CockpitSession) {
        self.session = session
        super.init(frame: .zero)
        session.surface = self
        driver.view = self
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
            let displayLink = CADisplayLink(target: driver, selector: #selector(CockpitTick.tick(_:)))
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
    }

    func tick(_ link: CADisplayLink) {
        guard session.racing else { lastFrame = 0; return }
        let delta = lastFrame > 0 ? link.timestamp - lastFrame : 0
        lastFrame = link.timestamp
        var direction = useTilt ? 0.0 : steering
        if useTilt, let horizontal = horizontalGravity() {
            if neutral == nil { neutral = horizontal }
            direction = ppf_drive_tilt(horizontal, neutral ?? horizontal)
        }
        session.update(steer: direction, throttle: power, delta: delta, now: link.timestamp)
        setNeedsDisplay()
    }

    func clearControls() {
        steeringTouch = nil
        powerTouch = nil
        steering = 0
        power = 0
        neutral = nil
        lastFrame = 0
    }

    private var powerBox: CGRect {
        let width = min(70, bounds.width * 0.22), height = min(172, bounds.height * 0.58)
        return CGRect(x: bounds.width - width - 12, y: bounds.height - height - 12, width: width, height: height)
    }
    private var modeBox: CGRect { CGRect(x: 12, y: bounds.height - 57, width: 84, height: 45) }
    private var centerBox: CGRect { CGRect(x: 12, y: bounds.height - 108, width: 84, height: 45) }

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

    private func setPower(_ y: CGFloat) {
        let top = powerBox.minY + 36, bottom = powerBox.maxY - 14
        let fraction = min(1, max(0, Double((bottom - y) / max(1, bottom - top))))
        power = (fraction * 100).rounded() / 100
        if power > 0 && !session.racing {
            recenter()
            lastFrame = 0
            session.racing = true
        }
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard !session.finishPresented, bounds.width > bounds.height else { return }
        for touch in touches {
            let point = touch.location(in: self)
            if powerBox.contains(point), powerTouch == nil {
                if session.race.finished != 0 { session.reset(session.stage) }
                powerTouch = touch
                setPower(point.y)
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
        if let slider = powerTouch, touches.contains(slider) { setPower(slider.location(in: self).y) }
        if let pilot = steeringTouch, touches.contains(pilot) {
            steering = Double(min(1, max(-1, (pilot.location(in: self).x - anchor) / max(42, bounds.width * 0.16))))
        }
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let pilot = steeringTouch, touches.contains(pilot) { steeringTouch = nil; steering = 0 }
        if let slider = powerTouch, touches.contains(slider) { powerTouch = nil }
        setNeedsDisplay()
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) {
        if let slider = powerTouch, touches.contains(slider) { power = 0 }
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
            let width = max(w * 1.12, height * sky.size.width / sky.size.height)
            let shoreNear = coastal ? max(0, 1 - shoreHere / 10) : 0
            let framing = min(0.94, max(0.08, 0.38 + 0.44 * shoreNear + 0.45 * (far.x - 0.5)))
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
            if coastal {
                let s1 = ax + ar * aShore, s2 = bx + br * bShore
                let limit = max(w + 2, max(s1 + ar, s2 + br))
                bank(c, s1 - ar * 0.37, s2 - br * 0.37, limit, ay, by, Self.sand)
                bank(c, s1, s2, limit, ay, by, Self.shallows)
                bank(c, s1 + ar * 0.55, s2 + br * 0.55, limit, ay, by, Self.water)
                bank(c, s1 + ar * 1.20, s2 + br * 1.20, limit + max(ar, br), ay, by, Self.deepWater)
                if (band + row) % 7 < 5 {
                    let tide = CGFloat(0.06 + 0.05 * sin(race.elapsed * 1.5 + Double(band + row) * 0.47))
                    strip(c, s1 + ar * tide, ay, ar * 0.015, s2 + br * tide, by, br * 0.015, Self.foam)
                }
            }
            strip(c, ax, ay, ar * 1.05, bx, by, br * 1.05, UIColor(red: 0.68, green: 0.59, blue: 0.46, alpha: 1))
            strip(c, ax, ay, ar, bx, by, br, UIColor(white: alternate ? 0.22 : 0.24, alpha: 1))
            for sign in [CGFloat(-1), CGFloat(1)] {
                strip(c, ax + sign * ar * 0.98, ay, ar * 0.016, bx + sign * br * 0.98, by, br * 0.016, .systemGray5)
                if alternate { strip(c, ax + sign * ar / 3, ay, ar * 0.012, bx + sign * br / 3, by, br * 0.012, .systemGray4) }
            }
            let side: CGFloat = (band + row) % 2 == 0 ? -1 : 1
            if let tree, (band + row) % 11 == 0, row > 0, !coastal || side < 0 || bShore > 2.25 {
                let scale = br * 1.24
                let x = bx + side * br * 1.58
                tree.draw(in: CGRect(x: x - scale * 0.43, y: by - scale * 0.95, width: scale, height: scale))
            }
        }
        var actors: [Actor] = []
        for index in 0..<Int(PPF_DRIVE_RIVALS) {
            actors.append(Actor(marker: ppf_drive_rival(&race, Int32(index)), kind: 3, value: index))
        }
        for bonus in [false, true] {
            let first = bonus ? Int(race.nextPickup) : max(0, Int((race.distance - 92) / 194))
            for index in first..<(first + 5) {
                let marker = ppf_drive_marker(race.stage, Int32(index), bonus)
                if marker.prime != 0 { actors.append(Actor(marker: marker, kind: bonus ? 2 : 1, value: Int(marker.prime))) }
            }
        }
        actors.append(Actor(marker: PPFDriveMarker(distance: ppf_drive_length(race.stage), lateral: 0, prime: 0), kind: 4, value: 0))
        for actor in actors.sorted(by: { $0.marker.distance > $1.marker.distance }) {
            let ahead = actor.marker.distance - race.distance
            if ahead < 3 || ahead >= 320 { continue }
            let p = ppf_drive_project(&race, ahead, actor.marker.lateral)
            let x = w / 2 + (CGFloat(p.x) - 0.5) * viewSpan
            drawActor(c, actor, x, CGFloat(p.y) * h, CGFloat(p.scale) * viewSpan)
        }
        drawDashboard(c, &race, w, h)
    }

    private func drawActor(_ c: CGContext, _ actor: Actor, _ x: CGFloat, _ y: CGFloat, _ span: CGFloat) {
        switch actor.kind {
        case 1:
            c.saveGState()
            c.translateBy(x: x, y: y)
            c.scaleBy(x: 1, y: 0.49)
            label(String(actor.value), 0, 0, max(6, span * 0.16), .init(white: 0.88, alpha: 1))
            c.restoreGState()
        case 2:
            let r = max(2, span * 0.077)
            let cy = y - r * (2.45 + CGFloat(sin(CACurrentMediaTime() * 3.8)) * 0.2)
            oval(c, CGRect(x: x-r, y: y-r*0.22, width: r*2, height: r*0.44), .black.withAlphaComponent(0.3))
            oval(c, CGRect(x: x-r*1.19, y: cy-r*1.19, width: r*2.38, height: r*2.38), .systemMint.withAlphaComponent(0.78))
            oval(c, CGRect(x: x-r, y: cy-r, width: r*2, height: r*2), .systemTeal.withAlphaComponent(0.96))
            label(String(actor.value), x, cy, r, .white)
        case 3:
            let r = span * 0.23, height = span * 0.22
            oval(c, CGRect(x: x-r*1.07, y: y-height*0.19, width: r*2.14, height: height*0.31), .black.withAlphaComponent(0.48))
            strip(c, x, y-height, r*0.56, x, y-height*0.45, r*0.94, rivals[actor.value])
            strip(c, x, y-height*0.89, r*0.48, x, y-height*0.58, r*0.70, UIColor(white: 0.16, alpha: 1))
            fill(c, CGRect(x: x-r, y: y-height*0.57, width: r*2, height: height*0.47), rivals[actor.value], radius: r*0.10)
            for offset in [CGFloat(-0.88), CGFloat(0.54)] {
                fill(c, CGRect(x: x+r*offset, y: y-height*0.49, width: r*0.34, height: height*0.15), .systemRed)
            }
            for offset in [CGFloat(-0.93), CGFloat(0.72)] {
                fill(c, CGRect(x: x+r*offset, y: y-height*0.21, width: r*0.21, height: height*0.21), .black)
            }
        default:
            let width = span * 1.35, cell = width / 12, height = span * 0.055
            for index in 0..<12 {
                fill(c, CGRect(x: x-width/2+CGFloat(index)*cell, y: y-height, width: cell, height: height),
                     index.isMultiple(of: 2) ? .systemGray6 : .black)
            }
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
        drawPower(c)
        if motion.isDeviceMotionAvailable {
            fill(c, modeBox, Self.color(useTilt ? 0x227B6D : 0x263338), radius: 6)
            label(useTilt ? "Inclinar" : "Toque", modeBox.midX, modeBox.midY, 12, .white)
            if useTilt {
                fill(c, centerBox, Self.color(0x263338), radius: 6)
                label("Centrar", centerBox.midX, centerBox.midY, 12, .white)
            }
        }
        label("\(Int((race.speed * 3.6).rounded())) km/h", w / 2, h - 22, 16, race.boost > 0 ? .systemMint : .white)
        fill(c, CGRect(x: 10, y: 9, width: w-20, height: 55), UIColor(white: 0.09, alpha: 0.90), radius: 6)
        label(cockpitTracks[session.stage], w/2, 22, 14, .systemMint)
        let remaining = Int(max(0, ppf_drive_length(race.stage) - race.distance).rounded())
        label("\(ppf_drive_place(&race))/4   ·   \(CockpitSession.time(race.elapsed))   ·   \(remaining) m", w/2, 47, 15, .white)
        if session.racing && CACurrentMediaTime() < session.turboUntil { label("\(race.lastPrime)  ·  Turbo", w/2, 84, 16, .systemMint) }
        if session.racing && race.impact > 0.55 { label("Contato", w/2, 108, 14, .systemOrange) }
        if !session.racing && race.finished == 0 {
            fill(c, CGRect(x: w/2-87, y: h/2-24, width: 174, height: 48), UIColor(white: 0.12, alpha: 0.95), radius: 6)
            label(race.elapsed == 0 ? "Largada" : "Pausado", w/2, h/2, 16, .white)
        }
    }

    private func drawPower(_ c: CGContext) {
        let box = powerBox
        fill(c, box, Self.color(0x192A2D).withAlphaComponent(0.93), radius: 7)
        let left = box.minX + 14, width = box.width - 28
        let top = box.minY + 36, bottom = box.maxY - 14
        let fillTop = bottom - CGFloat(power) * (bottom - top)
        let segment = (bottom - top) / CGFloat(Self.powerColors.count)
        for (index, color) in Self.powerColors.enumerated() {
            let end = bottom - CGFloat(index) * segment
            let start = end - segment + 2
            fill(c, CGRect(x: left, y: start, width: width, height: end - start), Self.color(0x31433D))
            if fillTop < end {
                let y = max(start, fillTop)
                fill(c, CGRect(x: left, y: y, width: width, height: end - y), color)
            }
        }
        fill(c, CGRect(x: left - 4, y: fillTop - 2, width: width + 8, height: 4), Self.color(0xE6F4E8), radius: 2)
        label("\(Int((power * 100).rounded()))%", box.midX, box.minY + 18, 14, .white)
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
