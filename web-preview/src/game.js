import { Flight } from './flight.js';

const $ = id => document.getElementById(id);
const canvas = $('screen');
const ctx = canvas.getContext('2d');
const saveKey = 'primeprofast.web.flight.v1';
let memory = { best: {}, kits: {}, unlocked: 0, sound: true };
try { memory = { ...memory, ...JSON.parse(localStorage.getItem(saveKey)) }; } catch {}
const save = () => { try { localStorage.setItem(saveKey, JSON.stringify(memory)); } catch {} };
const format = new Intl.NumberFormat('pt-BR');
const images = Object.fromEntries(['airplane', 'rocket', 'spaceship', 'earth'].map(name => {
  const image = new Image();
  image.src = './assets/' + name + '.png';
  return [name, image];
}));
const zoneNames = ['Órbita azul', 'Nebulosa', 'Cinturão rochoso', 'Gigante anelado', 'Terra'];
const zoneAnchors = [.78, .82, .16, .035, .50];
const zonePhotos = zoneNames.map((_, zone) => {
  const image = new Image();
  image.src = zone === 4 ? './assets/space.jpg' : './assets/flight-zone-' + zone + '.jpg';
  return image;
});
const AudioDriver = window.AudioContext || window.webkitAudioContext;
const clips = new Map();
let audio;
let volume;
function unlockAudio() {
  if (!AudioDriver || !memory.sound) return;
  if (!audio) {
    audio = new AudioDriver();
    volume = audio.createGain();
    volume.connect(audio.destination);
    for (const name of ['tap', 'prime', 'composite', 'combo', 'power', 'victory']) {
      fetch('./assets/' + name + '.wav').then(r => r.arrayBuffer())
        .then(bytes => audio.decodeAudioData(bytes)).then(clip => clips.set(name, clip)).catch(() => {});
    }
  }
  volume.gain.value = 1;
  audio.resume().catch(() => {});
}
const play = name => {
  const clip = clips.get(name);
  if (!memory.sound || !clip || audio.state !== 'running') return;
  const sample = audio.createBufferSource();
  const gain = audio.createGain();
  sample.buffer = clip;
  gain.gain.value = name === 'tap' ? 0.18 : 0.58;
  sample.connect(gain).connect(volume);
  sample.start();
};
const number = value => format.format(value || 0);
let mode = 'ready', flight, last = null, pulseUntil = 0, endAt = 0, lastSave = 0;
const keys = new Set();
const pointers = new Map();
let touchFire = false, pointerFire = false, pendingShot = false;
const now = () => performance.now();
const syncSound = () => {
  $('sound').setAttribute('aria-pressed', String(memory.sound));
  $('sound').setAttribute('aria-label', memory.sound ? 'Silenciar' : 'Ativar som');
};
syncSound();

function announce(event, label) {
  if (label) {
    $('pulse').textContent = label;
    pulseUntil = now() + (event === 'victory' ? 1450 : 950);
  }
  play(event);
  if (event === 'victory') play('composite');
  if (flight.result) {
    const stage = flight.stage;
    memory.best[stage] = Math.max(memory.best[stage] ?? 0, flight.score);
    const next = Math.min(stage + 1, flight.r.bosses.length - 1);
    if (flight.result.won) {
      memory.unlocked = Math.max(memory.unlocked, next);
      if (next > stage) {
        const previous = memory.kits[next] || {};
        memory.kits[next] = { parts: Math.max(previous.parts || 0, flight.parts),
          weapon: Math.max(previous.weapon || 0, flight.weapon), lives: Math.max(previous.lives || 0, flight.lives) };
      }
    }
    const checkpointStage = flight.result.won ? next : stage;
    memory.checkpoint = { stage: checkpointStage, ...memory.kits[checkpointStage] };
    save();
    endAt = now();
    setMode('ending');
  }
}

function persist() {
  if (!flight.result) {
    memory.checkpoint = flight.checkpoint();
    save();
  }
}

function setMode(next) {
  mode = next;
  const visible = next !== 'playing' && next !== 'ending';
  $('overlay').hidden = !visible;
  $('pause').disabled = next !== 'playing';
  if (next !== 'playing') clearInput();
  if (visible) last = null;
  if (visible && flight) {
    const { stage, result } = flight;
    $('chapter').textContent = 'MISSÃO M' + (stage + 1);
    if (next === 'result') {
      $('overlay-title').textContent = result.won
        ? (stage === 50 ? 'Terra protegida' : 'Missão concluída') : 'Missão interrompida';
      $('detail').textContent = number(result.score) + ' pontos · Recorde ' + number(memory.best[stage]);
      $('launch').textContent = !result.won || stage === 51 ? 'Rejogar missão' : stage === 50 ? 'Missão bônus' : 'Próxima missão';
    } else {
      $('overlay-title').textContent = next === 'paused' ? 'Missão em pausa' : stage === 50 ? 'Defesa final da Terra' :
        stage === 51 ? 'Missão bônus' : stage === 0 ? 'Defesa da Terra' : 'Patrulha orbital';
      $('detail').textContent = next === 'paused' ? 'Seu progresso está salvo neste navegador.' :
        stage === 50 ? 'A última batalha da campanha acontece na órbita da Terra.' :
          'Resgate primos, fortaleça sua nave e derrote o chefe.';
      $('launch').textContent = next === 'paused' ? 'Continuar missão' : 'Iniciar missão';
    }
  }
}

function pause() {
  if (mode !== 'playing') return;
  persist();
  setMode('paused');
}

function clearInput() {
  keys.clear();
  pointers.clear();
  touchFire = pointerFire = pendingShot = false;
}

function objective() {
  const b = flight.boss;
  $('field').dataset.boss = String(!!b);
  $('stage').textContent = 'M' + (flight.stage + 1);
  $('score').textContent = number(flight.score);
  $('lives').textContent = flight.lives;
  $('charge').textContent = flight.charge + '%';
  $('objective').textContent = b ? flight.bossLabel : zoneNames[flight.zone];
  $('status').textContent = b ? (flight.bossGuarded ? 'Blindado · ' : '') + b.hp + ' / ' + b.max : '';
  $('progress').hidden = !b;
  $('progress').value = b ? b.hp / b.max : 0;
  $('progress').setAttribute('aria-label', 'Energia do chefe');
  $('footer-status').textContent = flight.clock < flight.shield ? 'ESCUDO ATIVO' : 'PEÇAS ' + flight.parts + ' · ARMA ' + flight.weapon;
}

function sprite(image, x, y, w, h, rotation = 0, alpha = 1) {
  if (!image.complete || !image.naturalWidth) return false;
  const scale = Math.min(w / image.naturalWidth, h / image.naturalHeight);
  const sw = image.naturalWidth * scale, sh = image.naturalHeight * scale;
  ctx.save();
  ctx.translate(x, y);
  ctx.rotate(rotation);
  ctx.globalAlpha = alpha;
  ctx.drawImage(image, -sw / 2, -sh / 2, sw, sh);
  ctx.restore();
  return true;
}

function circle(x, y, r, fill, outline, width = 2) {
  ctx.beginPath();
  ctx.arc(x, y, r, 0, Math.PI * 2);
  if (fill) { ctx.fillStyle = fill; ctx.fill(); }
  if (outline) { ctx.lineWidth = width; ctx.strokeStyle = outline; ctx.stroke(); }
}

function drawZone(w, h, clock, zone, opacity) {
  const image = zonePhotos[zone];
  if (!image?.complete || !image.naturalWidth || opacity <= 0) return;
  const scale = 1.12 * Math.max(w / image.naturalWidth, h / image.naturalHeight);
  const width = image.naturalWidth * scale, height = image.naturalHeight * scale;
  const anchor = zoneAnchors[zone];
  const drift = .42 * Math.min(anchor, 1 - anchor);
  const x = (w - width) * anchor + Math.sin(clock / 18000) * (width - w) * drift;
  const y = (h - height) * .5 + Math.sin(clock / 23000) * (height - h) * .24;
  ctx.globalAlpha = opacity;
  ctx.drawImage(image, x, y, width, height);
  ctx.globalAlpha = 1;
}

function text(value, x, y, color, size) {
  ctx.font = 'bold ' + size + 'px system-ui';
  ctx.fillStyle = color;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(value, x, y);
}

function draw(time) {
  const { w, h, clock, ship, boss, stage } = flight;
  ctx.clearRect(0, 0, w, h);
  drawZone(w, h, clock, flight.departureZone, 1);
  if (flight.approachZone !== flight.departureZone) drawZone(w, h, clock, flight.approachZone, flight.zoneBlend);
  if (stage === 50) sprite(images.earth, w * 0.68, h * 0.60, w * 1.08, w * 1.08, 0, 0.9);
  for (let i = 0; i < 45; i++) {
    const y = (i * 127 + clock / (6 + i % 13)) % h;
    circle((i * 73 + 11) % w, y, 0.7 + i % 3 * 0.38, i % 3 === 0 ? '#cff4faaa' : '#ffffff66');
  }
  for (const actor of flight.items) {
    const radius = actor.offset !== undefined ? 16 : actor.prime ? 22 : 20;
    if (actor.offset !== undefined) sprite(images.spaceship, actor.x, actor.y, 54, 46, Math.PI);
    if (actor.role === 1) circle(actor.x, actor.y, radius + 5, '#ff802d44', '#ffaf60', 2);
    const color = actor.loot === 4 ? '#147c9e' : actor.loot === 1 ? '#17664e' :
      actor.loot ? '#3079b4' : actor.prime ? '#17664e' : '#842f46';
    const rim = actor.loot ? '#b0ddff' : actor.prime ? '#81edbf' : '#f6a4ae';
    circle(actor.x, actor.y, radius, color, rim);
    text(actor.loot ? ['', '+1', 'PEÇA', 'ARMA', 'ESCUDO'][actor.loot] : actor.value,
      actor.x, actor.y, '#fff', actor.loot === 4 ? 9 : actor.loot ? 12 : 16);
  }
  for (const bolt of flight.shots) {
    if (bolt.hostile) {
      circle(bolt.x, bolt.y, 10, '#ff9867', '#ffd1a0');
      text(bolt.value, bolt.x, bolt.y, '#211519', bolt.value > 99 ? 9 : 11);
    } else {
      ctx.fillStyle = '#76dcf5';
      ctx.fillRect(bolt.x - 4, bolt.y - 20, 8, 29);
      ctx.fillStyle = '#e9ffff';
      ctx.fillRect(bolt.x - 1.5, bolt.y - 17, 3, 23);
    }
  }
  if (boss?.hp > 0) {
    ctx.beginPath();
    ctx.ellipse(boss.x, boss.y, 55 * flight.bossScale, 39 * flight.bossScale, 0, 0, Math.PI * 2);
    ctx.fillStyle = flight.bossGuarded ? '#66dbff50' : boss.next - clock < 320 ? '#ff775ab5' : '#fa765948';
    ctx.fill();
    if (flight.bossGuarded) {
      ctx.strokeStyle = '#78dfff';
      ctx.lineWidth = 2;
      ctx.stroke();
    }
    sprite(images.spaceship, boss.x, boss.y, 90 * flight.bossScale, 81 * flight.bossScale, Math.PI);
    if (!flight.bossGuarded) {
      circle(boss.x, boss.y, 19 * flight.bossScale, '#ffb15e5c');
      circle(boss.x, boss.y, 6 * flight.bossScale, '#ffd384');
    }
  } else if (boss && mode === 'ending') {
    const p = Math.min(1, (time - endAt) / 1080);
    circle(boss.x, boss.y, 12 + p * 125, null, 'rgba(255,173,100,' + (1 - p) + ')', 4);
    for (let i = 0; i < 30; i++) {
      const a = i * Math.PI / 15, len = (48 + i % 7 * 17) * p;
      circle(boss.x + Math.cos(a) * len, boss.y + Math.sin(a) * len, 2 + (1 - p) * 5,
        'rgba(255,221,166,' + (1 - p) + ')');
    }
  }
  const departure = mode === 'ending' && flight.result?.won ? Math.min(1, (time - endAt) / 850) ** 2 : 0;
  const y = ship.y - departure * (ship.y + 85);
  for (let i = 0; i < 6; i++) {
    const p = (clock / 360 + i / 6) % 1;
    circle(ship.x + (i % 3 - 1) * p * 10, y + 27 + p * 38, 2 + p * 7, 'rgba(119,225,255,' + ((1 - p) * .55) + ')');
  }
  const scale = 1 + flight.parts * .012;
  sprite(images[['airplane', 'rocket', 'spaceship'][Math.min(stage, 2)]], ship.x, y, 76 * scale, 77 * scale);
  if (clock < flight.shield) {
    const flash = clock < flight.shieldFlash;
    circle(ship.x, y, 44, flash ? '#92edff50' : '#51ddfa28', flash ? '#e5fbff' : '#81eaff', flash ? 4 : 2);
  }
  ctx.fillStyle = '#101b27aa';
  ctx.fillRect(0, h - flight.r.controls, w, flight.r.controls);
  ctx.fillStyle = '#a3c4cc';
  ctx.fillRect(w / 2 - 20, h - 22, 40, 3);
}

function frame(time) {
  const delta = last === null ? 0 : Math.min(flight.r.frame, time - last);
  last = time;
  if (mode === 'playing') {
    const speed = delta * .39;
    flight.move(speed * (Number(keys.has('d') || keys.has('arrowright')) - Number(keys.has('a') || keys.has('arrowleft'))),
      speed * (Number(keys.has('s') || keys.has('arrowdown')) - Number(keys.has('w') || keys.has('arrowup'))));
    const before = flight.nextShot;
    flight.step(delta, touchFire || pendingShot || pointerFire || keys.has(' '));
    if (before !== flight.nextShot) pendingShot = false;
    if (time - lastSave > 1800) { persist(); lastSave = time; }
  } else if (mode === 'ending' && time - endAt > 1460) {
    if (flight.result.won && flight.stage < 50) {
      const next = flight.stage + 1;
      flight.reset(next, memory.kits[next]);
      setMode('playing');
    } else setMode('result');
  }
  if (time > pulseUntil && $('pulse').textContent) $('pulse').textContent = '';
  objective();
  if (flight.w > 0 && flight.h > 0) draw(time);
  requestAnimationFrame(frame);
}

const pilot = () => pointers.values().next().value;

canvas.addEventListener('pointerdown', e => {
  if (mode !== 'playing') return;
  canvas.setPointerCapture(e.pointerId);
  pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
  if (e.pointerType === 'mouse') pointerFire = e.button === 0;
  touchFire = e.pointerType === 'touch' && pointers.size === 2;
  if (touchFire) pendingShot = !flight.shoot();
});
canvas.addEventListener('pointermove', e => {
  if (!pointers.has(e.pointerId) || mode !== 'playing') return;
  const before = pilot();
  pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
  const after = pilot();
  flight.move(after.x - before.x, after.y - before.y);
});
for (const event of ['pointerup', 'pointercancel', 'lostpointercapture']) {
  canvas.addEventListener(event, e => {
    if (!pointers.delete(e.pointerId)) return;
    if (e.pointerType === 'mouse') pointerFire = false;
    touchFire = pointers.size === 2;
    if (event === 'pointercancel') pendingShot = false;
  });
}
window.addEventListener('keydown', e => {
  if (mode !== 'playing' || $('dialog').open || e.metaKey || e.ctrlKey || e.altKey) return;
  const key = e.key.toLowerCase();
  if (key === 'escape') { pause(); return; }
  if (['w','a','s','d','arrowup','arrowleft','arrowdown','arrowright',' '].includes(key)) {
    if (key === ' ' && e.target instanceof HTMLButtonElement) return;
    e.preventDefault();
    keys.add(key);
  }
});
window.addEventListener('keyup', e => keys.delete(e.key.toLowerCase()));
window.addEventListener('blur', pause);
document.addEventListener('visibilitychange', () => { if (document.hidden) pause(); });
window.addEventListener('pagehide', () => { if (flight) persist(); });
$('launch').addEventListener('click', () => {
  if (!flight) return;
  if (flight.result) {
    const next = flight.stage + (flight.result.won && flight.stage < 51 ? 1 : 0);
    flight.reset(next, memory.kits[next]);
  }
  $('launch').blur();
  unlockAudio();
  play('tap');
  setMode('playing');
});
$('pause').addEventListener('click', pause);
$('sound').addEventListener('click', () => {
  memory.sound = !memory.sound; syncSound(); save();
  if (memory.sound) { unlockAudio(); play('tap'); }
  else if (volume) volume.gain.value = 0;
});

function dialog(title, contents) {
  if (mode === 'ending') return;
  pause();
  $('dialog-title').textContent = title;
  $('dialog-body').replaceChildren(...contents);
  $('dialog').showModal();
}
const p = value => Object.assign(document.createElement('p'), { textContent: value });
$('help').addEventListener('click', () => dialog('Controles', [
  p('Celular: arraste com um dedo para manobrar. Toque com o segundo dedo para disparar.'),
  p('Computador: setas ou WASD para manobrar. Espaço para disparar. Também dá para clicar e arrastar com o mouse.'),
  p('Colete primos e bônus. Compostos com halo laranja disparam. Derrube as escoltas e mire no núcleo dourado quando a blindagem baixar.')
]));
$('phases').addEventListener('click', () => {
  if (!flight) return;
  const stages = Array.from({ length: Math.min(flight.r.bosses.length, memory.unlocked + 1) }, (_, i) => {
    const button = document.createElement('button');
    button.textContent = (i === 50 ? 'M51 · Defesa da Terra' : i === 51 ? 'M52 · Missão bônus' : 'M' + (i + 1)) +
      (memory.best[i] === undefined ? '' : '  ·  Recorde ' + number(memory.best[i]));
    button.addEventListener('click', () => {
      $('dialog').close();
      flight.reset(i, memory.kits[i]);
      persist();
      setMode('ready');
    });
    return button;
  });
  dialog('Fases', stages);
});

try {
  const response = await fetch('./rules.json');
  if (!response.ok) throw new Error('Regras indisponíveis');
  flight = new Flight(await response.json(), announce);
  const saved = memory.checkpoint;
  if (saved && Number.isInteger(saved.stage)) flight.reset(saved.stage, saved);
  const resize = () => {
    const { width, height } = canvas.getBoundingClientRect();
    if (!width || !height) return;
    const ratio = Math.min(2, devicePixelRatio || 1);
    flight.size(width, height);
    canvas.width = Math.round(width * ratio);
    canvas.height = Math.round(height * ratio);
    ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
  };
  resize();
  new ResizeObserver(resize).observe(canvas);
  $('launch').disabled = false;
  setMode(saved?.elapsed > 0 ? 'paused' : 'ready');
  requestAnimationFrame(frame);
  if ('serviceWorker' in navigator && window.isSecureContext) navigator.serviceWorker.register('./sw.js').catch(console.warn);
} catch (error) {
  $('detail').textContent = 'Não foi possível carregar a missão. Recarregue a página.';
  console.error(error);
}
