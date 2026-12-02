const clamp = (v, low, high) => Math.max(low, Math.min(v, high));
const near = (a, b, x, y) => Math.abs(a.x - b.x) < x && Math.abs(a.y - b.y) < y;
const shipBox = [-27, 27, -30, 24], shotBox = [-7, 7, -32, 12];
const primeBox = [-22, 22, -22, 22], compositeBox = [-20, 20, -20, 20];
const overlaps = (a, ab, b, bb) => a.x + ab[0] < b.x + bb[1] && b.x + bb[0] < a.x + ab[1]
  && a.y + ab[2] < b.y + bb[3] && b.y + bb[2] < a.y + ab[3];
const itemBox = item => item.prime ? primeBox : compositeBox;
const compounds = [4, 6, 8, 9, 10, 12];

export class Flight {
  constructor(rules, notify = () => {}, random = Math.random) {
    this.r = rules;
    this.notify = notify;
    this.random = random;
    this.w = 360;
    this.h = 540;
    this.reset(0);
  }

  reset(stage, saved = null) {
    this.stage = clamp(stage, 0, this.r.bosses.length - 1);
    [this.duration, this.bossScale, this.escortCount, this.guardCycle, this.guardWindow,
      this.departureZone, this.approachZone] = this.r.missions[this.stage];
    this.bossScale /= 100;
    this.clock = 0;
    this.elapsed = clamp(saved?.elapsed || 0, 0, this.duration);
    this.score = saved?.score || 0;
    this.lives = saved?.lives ?? this.r.lives;
    this.parts = saved?.parts || 0;
    this.weapon = saved?.weapon || 0;
    this.destroyed = saved?.destroyed || 0;
    this.charge = saved?.charge || 0;
    this.shield = saved?.shield || 0;
    this.shieldFlash = 0;
    this.grace = 0;
    this.nextSpawn = this.r.firstSpawn;
    this.nextShot = 0;
    this.lastNumber = 0;
    this.items = [];
    this.shots = [];
    this.boss = null;
    this.result = null;
    this.ship = { x: this.w / 2, y: this.h - this.r.shipY };
    if (saved?.bossHp > 0) this.startBoss(saved.bossHp, false);
    this.move(0, 0);
  }

  checkpoint() {
    return { stage: this.stage, elapsed: this.elapsed, score: this.score, lives: this.lives,
      charge: this.charge, shield: Math.max(0, this.shield - this.clock), bossHp: this.boss?.hp ?? -1,
      parts: this.parts, weapon: this.weapon, destroyed: this.destroyed };
  }

  size(w, h) {
    const sx = w / this.w, sy = h / this.h;
    for (const actor of [this.ship, this.boss, ...this.items, ...this.shots]) {
      if (actor) { actor.x *= sx; actor.y *= sy; }
    }
    this.w = w;
    this.h = h;
    this.move(0, 0);
  }

  move(dx, dy) {
    const margin = Math.min(this.w / 2, this.r.margin);
    const top = Math.min(this.h / 2, 92);
    const limit = this.boss ? Math.max(top, Math.min(this.h * 0.58, this.boss.y + 55)) : top;
    this.ship.x = clamp(this.ship.x + dx, margin, this.w - margin);
    this.ship.y = clamp(this.ship.y + dy, limit, Math.max(limit, this.h - this.r.controls - 36));
  }

  startBoss(hp, announce = true) {
    const [prefix, max, pattern] = this.r.bosses[this.stage];
    this.items = [];
    this.shots = [];
    this.boss = { x: this.w / 2, y: Math.min(this.h * 0.30, 145), hp: hp ?? max, max, pattern, prefix,
      started: this.clock, next: this.clock + 1450, wave: 0 };
    for (let i = 0; i < this.escortCount; i++) {
      this.items.push({ x: this.boss.x, y: this.boss.y, offset: i - (this.escortCount - 1) / 2,
        value: 4 + i * 2, role: 1, next: this.clock + 1600 + i * 380 });
    }
    this.move(0, 0);
    if (announce) this.notify('boss', this.bossLabel);
  }

  get bossLabel() {
    return 'M' + (this.stage + 1) + ' · ' + this.boss.prefix + (this.stage >= 4 ? '∞' : '');
  }

  get bossGuarded() {
    return this.boss?.hp > 0 && (this.items.some(item => item.offset !== undefined)
      || (this.clock - this.boss.started) % this.guardCycle < this.guardWindow);
  }

  get zoneBlend() { return clamp((this.elapsed / this.duration - .44) / .17, 0, 1); }
  get zone() { return this.zoneBlend >= .5 ? this.approachZone : this.departureZone; }

  shoot() {
    if (this.clock < this.nextShot) return false;
    this.shots.push({ x: this.ship.x, y: this.ship.y - this.r.shotOffset, vx: 0, vy: -this.r.shotSpeed });
    this.nextShot = this.clock + Math.max(105, this.r.cooldown - this.weapon * 6);
    this.notify('tap');
    return true;
  }

  incoming(x, y, vx, vy, value) {
    this.shots.push({ x, y, vx, vy, value, hostile: true });
  }

  danger() {
    if (this.clock < this.shield) this.notify('power', 'Escudo ativo');
    else if (this.clock >= this.grace) {
      this.grace = this.clock + this.r.grace;
      this.lives--;
      this.notify('composite', 'Dano');
      if (this.lives <= 0) this.finish(false);
    }
  }

  collectBeforeShots(dt) {
    for (let i = this.items.length - 1; i >= 0; i--) {
      const item = this.items[i];
      if (!item.prime && !item.loot) continue;
      const next = { x: item.x, y: item.y + item.speed * dt };
      if (!overlaps(this.ship, shipBox, next, itemBox(item))) continue;
      this.items.splice(i, 1);
      if (item.loot === 4) {
        this.shield = Math.max(this.shield, this.clock + this.r.pickupShield);
        this.notify('power', 'Escudo reforçado');
      } else if (item.loot === 1) {
        this.lives = Math.min(5 + Math.floor(this.parts / 3), this.lives + 1);
        this.notify('power', 'Vidas: ' + this.lives);
      } else if (item.loot === 2) {
        this.parts = Math.min(12, this.parts + 1);
        this.notify('power', 'Peças: ' + this.parts);
      } else if (item.loot === 3) {
        this.weapon = Math.min(12, this.weapon + 1);
        this.notify('power', 'Arma: nível ' + this.weapon);
      } else {
        this.score += item.value;
        this.charge = Math.min(100, this.charge + this.r.charge[item.value]);
        this.shield = Math.max(this.shield, this.clock + this.r.shield);
        this.notify('prime', 'Resgate ' + item.value + '  +' + item.value);
      }
    }
  }

  dropBossLoot(before) {
    const boss = this.boss;
    if (boss.hp <= 0) return;
    for (const [index, [percent, loot]] of this.r.bossDrops.entries()) {
      const threshold = boss.max * percent;
      if (before * 100 > threshold && boss.hp * 100 <= threshold) {
        this.items.push({ x: clamp(boss.x + (index - 1) * 32, 22, this.w - 22),
          y: boss.y + 52 * this.bossScale, speed: 112, loot });
      }
    }
  }

  finish(won) {
    this.result = { won, score: this.score, lives: this.lives };
    this.notify(won ? 'victory' : 'defeat', won ? 'Setor protegido' : 'Missão interrompida');
  }

  step(ms, firing = false) {
    if (this.result) return;
    ms = clamp(ms, 0, this.r.frame);
    if (!this.boss) ms = Math.min(ms, this.duration - this.elapsed);
    const dt = ms / 1000;
    this.clock += ms;
    if (firing) this.shoot();
    if (this.boss) this.bossStep();
    else {
      this.elapsed += ms;
      if (this.clock >= this.nextSpawn) this.spawn();
    }
    this.collectBeforeShots(dt);
    for (let i = this.shots.length - 1; i >= 0; i--) {
      const b = this.shots[i];
      b.x += b.vx * dt;
      b.y += b.vy * dt;
      if (b.x < -36 || b.y < -36 || b.x > this.w + 36 || b.y > this.h + 36) this.shots.splice(i, 1);
      else if (b.hostile) {
        const dist = (b.x - this.ship.x) ** 2 + (b.y - this.ship.y) ** 2;
        if (this.clock < this.shield && dist <= this.r.shieldIntercept ** 2) {
          this.shots.splice(i, 1);
          this.shieldFlash = this.clock + 200;
          this.notify('power', 'Tiro bloqueado');
        } else if (near(b, this.ship, 24, 26)) {
          this.shots.splice(i, 1);
          this.danger();
          if (this.result) return;
        }
      } else {
        const escort = this.items.findIndex(item => item.offset !== undefined && near(b, item, 25, 25));
        if (escort >= 0) {
          this.shots.splice(i, 1);
          this.destroy(escort);
          continue;
        }
        if (this.boss && near(b, this.boss, 53 * this.bossScale, 34 * this.bossScale)) {
          this.shots.splice(i, 1);
          if (this.bossGuarded || Math.abs(b.x - this.boss.x) >= 22 * this.bossScale) continue;
          const before = this.boss.hp;
          this.boss.hp = Math.max(0, this.boss.hp - this.r.damage[this.charge] - this.weapon * 2);
          this.dropBossLoot(before);
          if (!this.boss.hp) { this.finish(true); return; }
          continue;
        }
        const found = this.items.findIndex(item => !item.loot && item.offset === undefined && overlaps(b, shotBox, item, itemBox(item)));
        if (found >= 0) {
          this.shots.splice(i, 1);
          this.destroy(found);
        }
      }
    }
    for (let i = this.items.length - 1; i >= 0; i--) {
      const item = this.items[i];
      if (item.offset !== undefined) continue;
      item.y += item.speed * dt;
      if (item.role === 1 && this.clock >= item.next && item.y > 55 && item.y < this.ship.y - 84) {
        this.incoming(item.x, item.y + 21, 0, 260, item.value);
        item.next = this.clock + 1600;
      }
      if (item.y > this.h + this.r.spawnMargin) this.items.splice(i, 1);
      else if (!item.prime && !item.loot && overlaps(this.ship, shipBox, item, itemBox(item))) {
        this.items.splice(i, 1);
        this.danger();
        if (this.result) return;
      }
    }
    if (!this.boss && this.elapsed >= this.duration) this.startBoss();
  }

  destroy(index) {
    const [item] = this.items.splice(index, 1);
    if (item.prime) { this.notify('composite', 'Primo perdido'); return; }
    this.score += item.value;
    this.notify('combo', 'Composto ' + item.value + '  +' + item.value);
    const choices = this.r.loot[this.stage >= 12 ? 1 : 0];
    const loot = choices[++this.destroyed % choices.length];
    if (loot) this.items.push({ x: item.x, y: item.y, speed: 82, loot });
  }

  spawn() {
    const pool = this.r.spawns[Math.min(this.r.spawns.length - 1, this.stage)];
    let index = Math.floor(this.random() * pool.length);
    while (pool[index][0] === this.lastNumber) index = (index + 1) % pool.length;
    const [value, prime, speed, delay, lane, role] = pool[index];
    const margin = Math.min(this.w / 2, this.r.margin);
    this.items.push({ value, prime, speed, role, x: margin + (this.w - 2 * margin) * lane / this.r.laneMax,
      y: -this.r.spawnMargin, next: this.clock + 1200 });
    this.lastNumber = value;
    this.nextSpawn = this.clock + delay;
  }

  bossStep() {
    const b = this.boss;
    const edge = Math.min(this.w / 2, 57 * this.bossScale);
    b.x = clamp(this.w * (0.50 + 0.27 * Math.sin(this.clock / 1320)), edge, this.w - edge);
    b.y = Math.min(this.h * 0.30, 145);
    for (const escort of this.items) {
      if (escort.offset === undefined) continue;
      escort.x = clamp(b.x + escort.offset * 54 + Math.sin(this.clock / 435 + escort.offset) * 22, 19, this.w - 19);
      escort.y = b.y + 52 * this.bossScale + 15 + Math.abs(escort.offset) * 8;
      if (this.clock >= escort.next) {
        const aim = clamp((this.ship.x - escort.x) * .7, -110, 110);
        this.incoming(escort.x, escort.y, aim, 245, escort.value);
        escort.next = this.clock + Math.max(1150, 2250 - this.stage * 18);
      }
    }
    if (this.clock < b.next) return;
    const speed = 230 + Math.min(this.stage, 45) * 2;
    const value = compounds[b.wave % compounds.length];
    if (b.pattern === 1) {
      for (let lane = 0; lane < 4; lane++) {
        if (lane !== b.wave % 4) this.incoming(this.w * (lane + 0.5) / 4, b.y, 0, speed, value);
      }
    } else {
      const aim = b.pattern === 2 || b.wave % 2 === 1 ? clamp((this.ship.x - b.x) * 1.2, -135, 135) : 0;
      for (let i = -1; i <= 1; i++) this.incoming(b.x, b.y + 22, aim + 88 * i, speed, value);
    }
    b.wave++;
    b.next = this.clock + Math.max(800, 1550 - this.stage * 13);
  }
}
