import { cp, mkdir, writeFile } from 'node:fs/promises';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';

const here = fileURLToPath(new URL('.', import.meta.url));
const root = join(here, '..');
const cpp = join(root, 'app', 'src', 'main', 'cpp');
const dist = join(here, 'dist');
const local = join(here, '.local');
await mkdir(dist, { recursive: true });
await mkdir(local, { recursive: true });
const program = join(local, process.platform === 'win32' ? 'dump-rules.exe' : 'dump-rules');
const compiler = process.env.CXX || (process.platform === 'win32' ? 'C:/msys64/mingw64/bin/g++.exe' : 'c++');
const build = spawnSync(compiler, ['-std=c++17', '-O2', '-I', cpp, join(here, 'dump-rules.cpp'),
  join(cpp, 'ppf_arcade.cpp'), join(cpp, 'ppf_prime_cards.cpp'), '-o', program], { stdio: 'inherit' });
if (build.status !== 0) throw build.error || new Error('Falha ao compilar as regras do jogo.');
const env = { ...process.env };
if (process.platform === 'win32' && compiler.includes('/')) {
  const key = Object.keys(env).find(name => name.toLowerCase() === 'path') || 'Path';
  env[key] = compiler.slice(0, compiler.lastIndexOf('/')) + ';' + (env[key] || '');
}
const data = spawnSync(program, { encoding: 'utf8', env });
if (data.status !== 0) throw data.error || new Error('Falha ao exportar as regras do jogo.');
JSON.parse(data.stdout);
await cp(join(here, 'src'), dist, { recursive: true });
const art = join(dist, 'assets');
await mkdir(art, { recursive: true });
const zones = Array.from({ length: 4 }, (_, zone) => 'flight-zone-' + zone + '.jpg');
for (const file of ['space.jpg', 'earth.png', 'airplane.png', 'rocket.png', 'spaceship.png', ...zones]) {
  await cp(join(root, 'shared', 'arcade', file), join(art, file));
}
for (const file of ['tap', 'prime', 'composite', 'combo', 'power', 'victory']) {
  await cp(join(root, 'app', 'src', 'main', 'res', 'raw', 'ppf_pm_' + file + '.wav'), join(art, file + '.wav'));
}
const icon = join(root, 'app', 'src', 'main', 'res', 'mipmap-xxxhdpi', 'ic_launcher.png');
await cp(icon, join(art, 'icon.png'));
await cp(join(root, 'ios', 'PrimeProFast', 'PrimeProFast', 'Assets.xcassets', 'AppIcon.appiconset', 'AppIcon-1024.png'),
  join(art, 'icon-large.png'));
await writeFile(join(dist, 'rules.json'), data.stdout);
console.log('Previa web pronta em web-preview/dist');
