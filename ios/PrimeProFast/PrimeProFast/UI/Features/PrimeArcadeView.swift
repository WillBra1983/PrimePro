import SwiftUI
import UIKit
import AVFAudio

// Original native arcade. Rules, collision and campaign simulation are shared with Android.
enum PrimeArcadeMode {
    case shooter
    var title: String { "Resgate Espacial" }
    var storageKey: String { "prime_shooter" }
}

struct PrimeArcadeView: View {
    let mode: PrimeArcadeMode
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        ResgateSurface(exit: { dismiss() })
            .background(Color(red: 0.025, green: 0.07, blue: 0.12))
            .toolbar(.hidden, for: .navigationBar)
            .statusBarHidden(true)
    }
}

private struct ResgateSurface: UIViewRepresentable {
    let exit: () -> Void
    func makeUIView(context: Context) -> ResgateCanvas { ResgateCanvas(exit: exit) }
    func updateUIView(_ uiView: ResgateCanvas, context: Context) {}
    static func dismantleUIView(_ uiView: ResgateCanvas, coordinator: ()) { uiView.stop() }
}

private final class ResgateDisplayTarget: NSObject {
    weak var canvas: ResgateCanvas?
    @objc func frame(_ link: CADisplayLink) { canvas?.frame(link) }
}

private final class ResgateCanvas: UIView {
    private let names = ["Costa Esmeralda", "Cidade sitiada", "Estação orbital"]
    private var game: OpaquePointer?
    private var data = [Float](repeating: 0, count: Int(PPF_SHOOTER_SNAPSHOT))
    private var clock: CADisplayLink?
    private let target = ResgateDisplayTarget()
    private var previous: CFTimeInterval = 0
    private var zoom: CGFloat = 1, origin = CGPoint.zero
    private var drag: UITouch?, touchStart = CGPoint.zero, shipStart = CGPoint.zero
    private var lastState = -1, lastEvent = -1
    private var buttons: [UIButton] = []
    private let exit: () -> Void
    private let defaults = UserDefaults.standard
    private var players: [Int: AVAudioPlayer] = [:]
    private var art: [String: UIImage] = [:]
    private var sound: Bool {
        get { defaults.object(forKey: "resgate_v1_sound") as? Bool ?? true }
        set { defaults.set(newValue, forKey: "resgate_v1_sound") }
    }

    init(exit: @escaping () -> Void) {
        self.exit = exit
        super.init(frame: .zero)
        isMultipleTouchEnabled = true; backgroundColor = UIColor(hex: 0x07131F)
        game = ppf_shooter_create(Int32(min(2, max(0, defaults.integer(forKey: "resgate_v1_stage")))), 53197)
        for name in ["player","scout","interceptor","gunship","boss_core","boss_wing","coast","city","orbit","cloud"] {
            if let url=Bundle.main.url(forResource:name,withExtension:"png",subdirectory:"arcade/shooter"), let image=UIImage(contentsOfFile:url.path) { art[name]=image }
        }
        target.canvas = self
        let labels = ["‹ SAIR", "PAUSA", "SOM", "LEQUE", "LASER", "MÍSSEIS", "PULSO", "INICIAR", "PRÓXIMA MISSÃO", "ESCOLHER MISSÃO"]
        for (index, label) in labels.enumerated() {
            let button = UIButton(type: .system); button.tag = index
            button.setTitle(label, for: .normal); button.setTitleColor(.white, for: .normal)
            button.backgroundColor = UIColor(hex: 0x173346); button.layer.cornerRadius = 7
            button.addTarget(self, action: #selector(pressed(_:)), for: .touchUpInside)
            addSubview(button); buttons.append(button)
        }
        buttons[6].accessibilityHint = "Limpa os tiros inimigos e atinge todos os inimigos. Três usos por missão."
        [1:"ppf_pm_power",2:"ppf_pm_prime",3:"ppf_pm_power",4:"ppf_pm_black",5:"ppf_pm_power",6:"ppf_pm_victory",7:"ppf_pm_composite",8:"ppf_pm_tap",9:"ppf_pm_tap"].forEach { code, name in
            let url = Bundle.main.url(forResource: name, withExtension: "wav")
                ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "Sounds")
                ?? Bundle.main.url(forResource: name, withExtension: "wav", subdirectory: "Resources/Sounds")
            if let url, let player = try? AVAudioPlayer(contentsOf: url) { player.volume = 0.35; player.prepareToPlay(); players[code] = player }
        }
        NotificationCenter.default.addObserver(self, selector: #selector(pause), name: UIApplication.willResignActiveNotification, object: nil)
        refresh()
    }
    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }
    deinit { NotificationCenter.default.removeObserver(self); clock?.invalidate(); ppf_shooter_destroy(game) }
    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window == nil { stop() }
        else if clock == nil {
            let link = CADisplayLink(target: target, selector: #selector(ResgateDisplayTarget.frame(_:)))
            link.preferredFramesPerSecond = 60; link.add(to: .main, forMode: .common); clock = link
        }
    }
    func stop() { pause(); clock?.invalidate(); clock = nil; players.values.forEach { $0.stop() } }
    @objc private func pause() { ppf_shooter_action(game, 1); previous = 0; drag = nil; refresh(); clock?.isPaused = true; players.values.forEach { $0.stop() } }
    fileprivate func frame(_ link: CADisplayLink) {
        let elapsed = previous == 0 ? 0 : min(0.1, link.timestamp - previous)
        previous = link.timestamp; ppf_shooter_step(game, elapsed); refresh()
        if Int(data[0]) != 1 { clock?.isPaused = true }
    }
    private func refresh() {
        data.withUnsafeMutableBufferPointer { ppf_shooter_snapshot(game, $0.baseAddress, Int32($0.count)) }
        let state = Int(data[0]), stage = Int(data[1])
        if Int(data[22]) != lastEvent {
            lastEvent = Int(data[22])
            if sound, let player = players[Int(data[21])] { player.currentTime = 0; player.play() }
        }
        if state != lastState {
            lastState = state
            if state == 3 || state == 4 {
                defaults.set(max(defaults.integer(forKey: "resgate_v1_best_\(stage)"), Int(data[5])), forKey: "resgate_v1_best_\(stage)")
                if state == 3 { defaults.set(max(defaults.integer(forKey: "resgate_v1_unlocked"), min(2,stage+1)), forKey: "resgate_v1_unlocked") }
            }
        }
        buttons[2].setTitle(sound ? "SOM" : "MUDO", for: .normal)
        buttons[6].setTitle("PULSO \(Int(data[11]))", for: .normal)
        buttons[6].isEnabled = data[11] > 0
        for i in 3...5 { buttons[i].backgroundColor = UIColor(hex: Int(data[9]) == i-3 ? 0x287E8B : 0x173346) }
        buttons[7].isHidden = state == 1
        buttons[7].setTitle(state == 0 ? "INICIAR MISSÃO" : state == 2 ? "CONTINUAR" : "REJOGAR", for: .normal)
        buttons[8].isHidden = state != 3 || stage >= 2
        buttons[9].isHidden = state < 3
        for i in 3...6 { buttons[i].isEnabled = state == 1 && (i != 6 || data[11] > 0) }
        setNeedsLayout(); setNeedsDisplay()
    }
    override func layoutSubviews() {
        super.layoutSubviews()
        zoom = min(bounds.width / 360, bounds.height / 640)
        origin = CGPoint(x: (bounds.width - 360*zoom)/2, y: (bounds.height-640*zoom)/2)
        let frames = [CGRect(x:5,y:1,width:68,height:44),CGRect(x:292,y:1,width:63,height:44),CGRect(x:283,y:46,width:67,height:44),CGRect(x:5,y:594,width:79,height:42),CGRect(x:88,y:594,width:79,height:42),CGRect(x:171,y:594,width:79,height:42),CGRect(x:257,y:594,width:98,height:42),CGRect(x:30,y:data[0] <= 2 ? 482 : 383,width:300,height:44),CGRect(x:30,y:435,width:300,height:44),CGRect(x:30,y:497,width:300,height:44)]
        for (i,button) in buttons.enumerated() { let r=frames[i]; button.frame=CGRect(x:origin.x+r.minX*zoom,y:origin.y+r.minY*zoom,width:r.width*zoom,height:r.height*zoom);button.titleLabel?.font = .systemFont(ofSize: max(11,12*zoom), weight:.semibold) }
    }
    @objc private func pressed(_ button: UIButton) {
        let index = button.tag, state = Int(data[0])
        if index == 0 { stop(); exit(); return }
        if index == 1 { pause(); return }
        if index == 2 { sound.toggle(); if !sound { players.values.forEach { $0.stop() } }; refresh(); return }
        if index == 9 { chooseStage(); return }
        let code = index == 7 ? (state <= 2 ? 0 : 6) : index == 8 ? 7 : index == 6 ? 2 : index
        ppf_shooter_action(game, Int32(code))
        if index == 8 { defaults.set(Int(data[1])+1, forKey:"resgate_v1_stage") }
        previous=0;refresh();clock?.isPaused = Int(data[0]) != 1
    }
    private func chooseStage() {
        let alert=UIAlertController(title:"Missões desbloqueadas",message:nil,preferredStyle:.alert)
        for index in 0...min(2,defaults.integer(forKey:"resgate_v1_unlocked")) {
            alert.addAction(UIAlertAction(title:names[index],style:.default) { [weak self] _ in
                guard let self else { return }; ppf_shooter_destroy(self.game);self.game=ppf_shooter_create(Int32(index),53197)
                self.defaults.set(index,forKey:"resgate_v1_stage");self.previous=0;self.lastState = -1;self.refresh()
            })
        }
        alert.addAction(UIAlertAction(title:"Voltar",style:.cancel))
        var responder: UIResponder? = self
        while let current=responder { if let controller=current as? UIViewController { controller.present(alert,animated:true);break };responder=current.next }
    }
    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard Int(data[0]) == 1, drag == nil, let touch=touches.first else { return }
        drag=touch;touchStart=touch.location(in:self);shipStart=CGPoint(x:CGFloat(data[3]),y:CGFloat(data[4]))
    }
    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent?) {
        guard let drag, touches.contains(drag) else { return };let location=drag.location(in:self)
        ppf_shooter_move(game,Float(shipStart.x+(location.x-touchStart.x)/zoom),Float(shipStart.y+(location.y-touchStart.y)/zoom))
    }
    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) { if let drag, touches.contains(drag) { self.drag=nil } }
    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) { drag=nil }

    private func color(_ hex:Int, _ alpha:CGFloat=1)->UIColor { UIColor(hex:hex).withAlphaComponent(alpha) }
    private func box(_ ctx:CGContext,_ x:CGFloat,_ y:CGFloat,_ w:CGFloat,_ h:CGFloat,_ hex:Int,_ radius:CGFloat=0,_ alpha:CGFloat=1) {
        ctx.setFillColor(color(hex,alpha).cgColor);ctx.addPath(UIBezierPath(roundedRect:CGRect(x:x,y:y,width:max(0,w),height:max(0,h)),cornerRadius:radius).cgPath);ctx.fillPath()
    }
    private func text(_ value:String,_ x:CGFloat,_ y:CGFloat,_ size:CGFloat=12,_ hex:Int=0xFFFFFF) {
        (value as NSString).draw(at:CGPoint(x:x,y:y-size),withAttributes:[.font:UIFont.systemFont(ofSize:size,weight:.medium),.foregroundColor:color(hex)])
    }
    private func line(_ ctx:CGContext,_ x:CGFloat,_ y:CGFloat,_ x2:CGFloat,_ y2:CGFloat,_ hex:Int,_ width:CGFloat=1,_ alpha:CGFloat=1) {
        ctx.setStrokeColor(color(hex,alpha).cgColor);ctx.setLineWidth(width);ctx.move(to:CGPoint(x:x,y:y));ctx.addLine(to:CGPoint(x:x2,y:y2));ctx.strokePath()
    }
    private func circle(_ ctx:CGContext,_ x:CGFloat,_ y:CGFloat,_ radius:CGFloat,_ hex:Int,_ alpha:CGFloat=1) {
        ctx.setFillColor(color(hex,alpha).cgColor);ctx.fillEllipse(in:CGRect(x:x-radius,y:y-radius,width:radius*2,height:radius*2))
    }
    private func polygon(_ ctx:CGContext,_ points:[CGFloat],_ hex:Int) {
        ctx.beginPath();ctx.move(to:CGPoint(x:points[0],y:points[1]));for i in stride(from:2,to:points.count,by:2){ctx.addLine(to:CGPoint(x:points[i],y:points[i+1]))};ctx.closePath();ctx.setFillColor(color(hex).cgColor);ctx.fillPath()
    }
    override func draw(_ rect:CGRect) {
        guard let ctx=UIGraphicsGetCurrentContext() else { return }
        ctx.saveGState();ctx.translateBy(x:origin.x,y:origin.y);ctx.scaleBy(x:zoom,y:zoom)
        let stage=Int(data[1]),time=CGFloat(data[2]);terrain(ctx,stage,time)
        ctx.saveGState();ctx.clip(to:CGRect(x:0,y:72,width:360,height:518))
        for i in 0..<Int(data[20]) { entity(ctx,64+i*8) }
        if data[18]<=0 || Int(data[2]*10)%2 == 0 { ship(ctx,CGFloat(data[3]),CGFloat(data[4]),19,false) }
        if data[7]>0 { ctx.setStrokeColor(color(0x5EEAFF,0.4).cgColor);ctx.setLineWidth(1.5);ctx.strokeEllipse(in:CGRect(x:CGFloat(data[3])-24,y:CGFloat(data[4])-28,width:48,height:53)) }
        if data[19]>0 {let r=(1-CGFloat(data[19])/0.65)*500;ctx.setStrokeColor(color(0x59E9FF,0.5).cgColor);ctx.setLineWidth(5);ctx.strokeEllipse(in:CGRect(x:CGFloat(data[3])-r,y:CGFloat(data[4])-r,width:r*2,height:r*2))}
        ctx.restoreGState();hud(ctx,stage)
        if Int(data[0]) != 1 { panel(ctx,Int(data[0]),stage) };ctx.restoreGState()
    }
    private func terrain(_ ctx:CGContext,_ stage:Int,_ time:CGFloat) {
        box(ctx,0,0,360,640,stage == 0 ? 0x164C65 : stage == 1 ? 0x233C43 : 0x0C1732)
        if let tile=art[["coast","city","orbit"][stage]] {
            let y=(time*(stage == 2 ? 24 : 34)).truncatingRemainder(dividingBy:640)
            tile.draw(in:CGRect(x:0,y:y,width:360,height:640));tile.draw(in:CGRect(x:0,y:y-640,width:360,height:640))
            if stage<2, let cloud=art["cloud"] {for i in 0..<3 {let cy=(time*19+CGFloat(i)*247).truncatingRemainder(dividingBy:820)-120;cloud.draw(in:CGRect(x:80+CGFloat(i)*44,y:cy,width:190,height:116))}}
            if stage == 2 {circle(ctx,30,180+time*1.8,90,0x245C82);circle(ctx,12,165+time*1.8,64,0x367F88)}
            return
        }
        let scroll=time*(stage == 2 ? 24 : 34)
        for i in -1..<14 {
            let y=(CGFloat(i)*67+scroll).truncatingRemainder(dividingBy:870)-90
            if stage == 0 {
                polygon(ctx,[0,y-50,75,y-25,115,y+20,60,y+65,0,y+80],i%2 == 0 ? 0x34775A : 0x285F51)
                line(ctx,135,y,175,y+10,0x6DCFE5,2,0.3);line(ctx,260,y+30,310,y+30,0x6DCFE5,2,0.3)
            } else if stage == 1 {
                for j in 0..<4 {let x=CGFloat(j)*100-15;box(ctx,x,y,68,48,0x162D35,2);box(ctx,x-3,y-4,64,42,i%2 == 0 ? 0x42606A : 0x344E59,2);for k in 0..<4 {box(ctx,x+8+CGFloat(k)*13,y+7,5,5,0x9CB7A5)}}
                line(ctx,87,y,87,y+20,0x75A4A4,2,0.5)
            } else {
                for j in 0..<5 {let x=CGFloat((i*71+j*83+1070)%360);circle(ctx,x,y+CGFloat(j)*7,CGFloat(1+abs(i+j)%2),0x92B8D0)}
                if i%4 == 0 {box(ctx,270,y,80,32,0x293E5C,2);line(ctx,270,y+10,350,y+10,0x547590,2)}
            }
        }
        if stage == 2 {circle(ctx,30,180+time*1.8,90,0x245C82);circle(ctx,12,165+time*1.8,64,0x367F88)}
    }
    private func ship(_ ctx:CGContext,_ x:CGFloat,_ y:CGFloat,_ r:CGFloat,_ enemy:Bool) {
        if let sprite=art[enemy ? "scout" : "player"] {
            let flame=1+0.15*sin(CGFloat(data[2])*30),direction:CGFloat=enemy ? -1 : 1
            polygon(ctx,[x-r*0.2,y+direction*r,x,y+direction*r*2*flame,x+r*0.2,y+direction*r],enemy ? 0xFFBB7A : 0x6EF0FF)
            sprite.draw(in:CGRect(x:x-r*1.2,y:y-r*1.5,width:r*2.4,height:r*3));return
        }
        ctx.saveGState();ctx.translateBy(x:x,y:y);if enemy {ctx.rotate(by:.pi)}
        circle(ctx,0,r*0.85,r*0.38,0x54CFFF,0.6)
        polygon(ctx,[-r*0.26,r*0.7,0,r*(1.5+0.2*sin(CGFloat(data[2])*30)),r*0.26,r*0.7],0x6EF0FF)
        polygon(ctx,[0,-r*1.5,-r*0.35,-r*0.35,-r,r*0.7,-r*0.9,r,-r*0.2,r*0.6,0,r*0.9,r*0.2,r*0.6,r*0.9,r,r,r*0.7,r*0.35,-r*0.35],enemy ? 0xE08059 : 0xB7DDE4)
        polygon(ctx,[0,-r*1.35,-r*0.23,r*0.5,0,r*0.75,r*0.23,r*0.5],enemy ? 0x6C3345 : 0x285778)
        box(ctx,-r*0.2,-r*0.6,r*0.4,r*0.55,enemy ? 0xFFE6AB : 0x70F1FF,3)
        line(ctx,-r*0.8,r*0.6,-r*0.4,r*0.2,0xF7C65F,2);line(ctx,r*0.8,r*0.6,r*0.4,r*0.2,0xF7C65F,2);ctx.restoreGState()
    }
    private func entity(_ ctx:CGContext,_ o:Int) {
        let kind=Int(data[o]),variant=Int(data[o+6]),x=CGFloat(data[o+1]),y=CGFloat(data[o+2]),r=CGFloat(data[o+3])
        switch kind {
        case 1:
            if let sprite=art[["scout","interceptor","gunship"][min(2,variant)]] {
                polygon(ctx,[x-r*0.2,y-r,x,y-r*(1.7+0.2*sin(CGFloat(data[2])*30)),x+r*0.2,y-r],0xFFBB7A)
                sprite.draw(in:CGRect(x:x-r*1.2,y:y-r*1.5,width:r*2.4,height:r*3))
            } else {ship(ctx,x,y,r,true)}
        case 7:
            if let sprite=art[variant == 1 ? "boss_core" : "boss_wing"] {sprite.draw(in:CGRect(x:x-r*1.3,y:y-r*1.3,width:r*2.6,height:r*2.6))}
            else {box(ctx,x-r,y-r,r*2,r*2,0x547084,5)}
            box(ctx,x-r,y-r-12,r*2*CGFloat(data[o+4]/data[o+5]),3,0xFFBD69,1)
        case 2: line(ctx,x,y+12,x,y-9,0x59F0FF,8,0.3);line(ctx,x,y+8,x,y-7,variant == 2 ? 0xFFD17B : 0xB2FBFF,variant == 1 ? 4 : 2)
        case 3: circle(ctx,x,y,r+2,0xFF7E84,0.4);circle(ctx,x,y,r,0xFFB27A);circle(ctx,x-1,y-1,r*0.45,0xFFF2B3)
        case 4: box(ctx,x-r,y-r,r*2,r*2,0xE9EAD3,8);text("\(Int(data[o+7]))",x-11,y+8,18,0x173849);line(ctx,x-8,y+25,x+8,y+25,0x71F5DB,2)
        case 5: circle(ctx,x,y,15,0x56DCCA);text(["↑","S","+"][variant],x-6,y+7,18,0x0F3442)
        case 6:
            let age=1-CGFloat(data[o+4]/data[o+5]);circle(ctx,x,y,r*(0.3+age),0xFF9441,0.7*(1-age));circle(ctx,x,y,r*(1-age)*0.5,0xFFF1B7)
            for i in 0..<7 {let a=CGFloat(i)*CGFloat.pi*2/7;line(ctx,x+cos(a)*r*age,y+sin(a)*r*age,x+cos(a)*r*(age+0.25),y+sin(a)*r*(age+0.25),0xEDC07D)}
        default: break
        }
    }
    private func hud(_ ctx:CGContext,_ stage:Int) {
        box(ctx,0,0,360,72,0x112537);text(names[stage],83,24,13)
        text("VIDAS \(Int(data[6]))   \(Int(data[5])) pts",10,44,12,0xF7D17C);text("ARMA \(Int(data[10]))",260,44)
        text("ESCUDO",10,63,9,0x8FCAD6);box(ctx,57,54,82,5,0x173E52,2);box(ctx,57,54,82*CGFloat(data[7])/100,5,0x66DADC,2)
        text("CASCO",157,63,9,0xD6B78F);box(ctx,197,54,65,5,0x3D3541,2);box(ctx,197,54,65*CGFloat(data[8])/100,5,0xE7BB72,2)
        if data[15]>0 {box(ctx,20,96,320,7,0x403349,2);box(ctx,20,96,320*CGFloat(data[16]/max(1,data[17])),7,0xF39885,2);text("CHEFE • destrua os três módulos",60,90)}
        else {box(ctx,0,72,360*min(1,CGFloat(data[2])/150),2,0x77DCD1);if data[2]<6 {text("ARRASTE A NAVE • TIRO AUTOMÁTICO",44,111)} else if data[2]>=14 && (data[2]-14).truncatingRemainder(dividingBy:18)<5 {text("BÔNUS: colete primos; evite compostos",47,121)}}
        if data[25]>0 {
            let notices=["","\(Int(data[26])) é primo! + bônus e escudo","\(Int(data[26])) é composto • sem bônus","Arma melhorada!","Escudo recuperado!","Casco reparado!"]
            box(ctx,28,136,304,28,0x112537,6,0.9);text(notices[Int(data[24])],38,157,12,0xA6E6D1)
        }
        box(ctx,0,590,360,50,0x112537)
    }
    private func panel(_ ctx:CGContext,_ state:Int,_ stage:Int) {
        box(ctx,14,150,332,412,0x0B1D2D,15,0.96)
        text(state == 0 ? "RESGATE ESPACIAL" : state == 2 ? "PAUSA" : state == 3 ? "MISSÃO CONCLUÍDA" : "VAMOS TENTAR DE NOVO",30,190,19,0xF4D28D)
        if state <= 2 {
            text("MISSÃO \(stage+1) · \(names[stage])",30,221,14)
            let help=["1. Arraste para mover a nave.","2. O tiro é automático. Desvie dos tiros.","3. Troque de arma nos botões abaixo.","4. Pulso limpa tiros e atinge inimigos.","5. Colete cápsulas com números primos.","↑ melhora arma · S escudo · + reparo","Atravesse o percurso e vença o chefe.","Percurso: 2 min 30 s + batalha final."]
            for (i,value) in help.enumerated() {text(value,30,252+CGFloat(i)*25,12,i == 4 ? 0x7FE5CF : 0xFFFFFF)}
        } else {
            text("\(Int(data[5])) pontos · \(Int(data[12])) inimigos",30,230,17)
            text("Primos resgatados: \(Int(data[13]))",30,263,14,0x7FE5CF);text("Compostos coletados: \(Int(data[14]))",30,290,14,0xF1BE91)
            let hits=(0..<min(12,Int(data[23]))).compactMap { data[32+$0]>0 ? String(Int(data[32+$0])) : nil }.joined(separator:"  ")
            text("Acertos: \(hits.isEmpty ? "—" : hits)",30,322)
            text("Recorde: \(defaults.integer(forKey:"resgate_v1_best_\(stage)"))",30,352,14)
            if state == 3 && stage == 2 {text("Campanha vencida! Supere seu recorde.",30,463,12,0xF4D28D)}
        }
    }
}

private extension UIColor {
    convenience init(hex: Int) { self.init(red:CGFloat((hex>>16)&255)/255,green:CGFloat((hex>>8)&255)/255,blue:CGFloat(hex&255)/255,alpha:1) }
}
