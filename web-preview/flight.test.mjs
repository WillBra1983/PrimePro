import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { Flight } from './src/flight.js';

const rules = JSON.parse(readFileSync(new URL('./dist/rules.json', import.meta.url)));

test('native data includes the campaign and valid spawns', () => {
  assert.equal(rules.bosses.length, 52);
  assert.deepEqual(rules.bosses[0], [3, 175, 0]);
  assert.equal(rules.bosses[50][0], 148);
  assert.equal(rules.bosses[51][0], 881);
  assert.equal(rules.duration, 50000);
  assert.equal(rules.damage[100], 16);
  for (const pool of rules.spawns) {
    assert.ok(pool.some(item => item[5] === 1));
    assert.ok(pool.every(item => item[5] !== 2));
    assert.ok(pool.every(([value, prime, , , lane, role]) => value >= 2 && value <= 150 &&
      lane >= 0 && lane <= rules.laneMax && (!prime || role === 0)));
  }
});

test('prime rescue shields and charges, repair is capped, and hostile shots can defeat', () => {
  const game = new Flight(rules);
  const add = (value, prime, loot) => game.items.push({ ...game.ship, value, prime, loot, speed: 0 });
  add(23, true, 0);
  game.step(10);
  assert.equal(game.score, 23);
  assert.equal(game.charge, rules.charge[23]);
  for (let i = 0; i < 6; i++) {
    add(0, false, 1);
    game.step(10);
  }
  assert.equal(game.lives, 5);
  game.incoming(game.ship.x, game.ship.y, 0, 0, 4);
  game.step(10);
  assert.equal(game.lives, 5);
  game.lives = 1;
  game.shield = 0;
  game.incoming(game.ship.x, game.ship.y, 0, 0, 4);
  game.step(10);
  assert.equal(game.result.won, false);
});

test('time brings the boss, and boss victory does not require points', () => {
  const game = new Flight(rules);
  game.elapsed = rules.duration - 5;
  game.step(10);
  assert.equal(game.result, null);
  assert.equal(game.boss.hp, 175);
  const saved = game.checkpoint();
  game.reset(0, { ...saved, bossHp: 8 });
  game.shots.push({ ...game.boss, vx: 0, vy: 0 });
  game.step(0);
  assert.equal(game.boss.hp, 8);
  assert.equal(game.result, null);
  game.clock = game.boss.started + game.guardWindow;
  game.bossStep();
  game.shots.push({ ...game.boss, x: game.boss.x + 30, vx: 0, vy: 0 });
  game.step(0);
  assert.equal(game.boss.hp, 8);
  game.shots.push({ ...game.boss, vx: 0, vy: 0 });
  game.step(0);
  assert.deepEqual(game.result, { won: true, score: 0, lives: rules.lives });
});

test('steering is bounded and holding fire respects native cooldown', () => {
  const game = new Flight(rules);
  game.size(320, 440);
  game.move(10000, -10000);
  assert.equal(game.ship.x, 320 - rules.margin);
  assert.equal(game.ship.y, 92);
  game.step(12, true);
  game.step(12, true);
  assert.equal(game.shots.length, 1);
  assert.equal(game.nextShot, 12 + rules.cooldown);
});

test('gear drops on defeat, and a later mission restores the equipment and sends escorts', () => {
  const game = new Flight(rules);
  game.destroyed = 3;
  game.items.push({ ...game.ship, value: 12, prime: false });
  game.destroy(0);
  assert.equal(game.items[0].loot, 2);
  game.step(0);
  assert.equal(game.parts, 1);
  game.items.push({ ...game.ship, value: 6, prime: false });
  game.destroy(0);
  game.step(0);
  assert.equal(game.weapon, 1);
  game.reset(21, { parts: game.parts, weapon: game.weapon, lives: 2 });
  assert.equal(game.parts, 1);
  assert.equal(game.weapon, 1);
  assert.equal(game.lives, 2);
  assert.ok(game.duration > rules.duration);
  assert.ok(game.bossScale > 1);
  game.elapsed = game.duration;
  game.step(0);
  assert.equal(game.items.filter(item => item.offset !== undefined).length, 3);
  game.clock = game.boss.started + game.guardWindow;
  assert.equal(game.bossGuarded, true);
  game.items.length = 0;
  assert.equal(game.bossGuarded, false);
});

test('the route moves between zones and leaves the Earth finale intact', () => {
  const game = new Flight(rules);
  assert.equal(game.zone, game.departureZone);
  game.elapsed = game.duration * .6;
  assert.equal(game.zone, game.approachZone);
  assert.notEqual(game.departureZone, game.approachZone);
  game.reset(50);
  assert.equal(game.departureZone, 4);
  assert.equal(game.approachZone, 4);
});

test('a simultaneous prime rescue intercepts bullets before the hull loses a life', () => {
  const messages = [];
  const game = new Flight(rules, (_event, label) => messages.push(label));
  game.items.push({ ...game.ship, value: 23, prime: true, speed: 0 });
  game.incoming(game.ship.x + 45, game.ship.y, 0, 0, 4);
  game.incoming(game.ship.x, game.ship.y, 0, 0, 6);
  game.step(0);
  assert.equal(game.lives, rules.lives);
  assert.equal(game.shots.length, 0);
  assert.equal(messages.at(-1), 'Tiro bloqueado');
  game.clock = game.shield;
  game.incoming(game.ship.x, game.ship.y, 0, 0, 4);
  game.step(0);
  assert.equal(game.lives, rules.lives - 1);
});

test('boss damage drops two shields and one life, once each; shields block boss bullets', () => {
  const game = new Flight(rules);
  game.startBoss();
  game.clock = game.guardWindow;
  game.bossStep();
  for (let i = 0; i < 18; i++) {
    game.shots.push({ ...game.boss, vx: 0, vy: 0 });
    game.step(0);
  }
  assert.deepEqual(game.items.map(item => item.loot), [4, 1, 4]);
  assert.equal(game.result, null);
  game.ship = { x: game.items[0].x - 25, y: game.items[0].y };
  game.incoming(game.ship.x, game.ship.y, 0, 0, 8);
  game.step(0);
  assert.equal(game.shots.length, 0);
  assert.equal(game.shield - game.clock, rules.pickupShield);
  assert.equal(game.lives, rules.lives);
  game.items.push({ ...game.ship, value: 7, prime: true, speed: 0 });
  game.step(0);
  assert.equal(game.shield - game.clock, rules.pickupShield);
  const life = game.items.find(item => item.loot === 1);
  game.ship = { x: life.x, y: life.y };
  game.step(0);
  assert.equal(game.lives, rules.lives + 1);
});

test('dragging beyond either side clamps only the ship', () => {
  const game = new Flight(rules);
  game.size(320, 480);
  game.move(-10000, 0);
  assert.equal(game.ship.x, rules.margin);
  game.move(10000, 0);
  assert.equal(game.ship.x, game.w - rules.margin);
  assert.equal(game.w, 320);
});
