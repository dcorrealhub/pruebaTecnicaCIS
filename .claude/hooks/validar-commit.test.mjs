import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { after, before, beforeEach, test } from 'node:test';
import { fileURLToPath } from 'node:url';

import { buscarSecreto, esCommit, lineasAgregadas } from './detector.mjs';

const HOOK = fileURLToPath(new URL('./validar-commit.mjs', import.meta.url));
// Se arma por partes para que este archivo no active el propio hook.
const CLAVE_FICTICIA = ['Valor', 'Ficticio', '2026*'].join('');
const PERMITIDO = 0;
const BLOQUEADO = 2;

let repo;

const git = (...argumentos) => {
  const resultado = spawnSync('git', argumentos, { cwd: repo, encoding: 'utf8' });
  assert.equal(resultado.status, 0, resultado.stderr);
};

const escribir = (ruta, contenido) => {
  mkdirSync(dirname(join(repo, ruta)), { recursive: true });
  writeFileSync(join(repo, ruta), contenido);
};

const ejecutarHook = (comando) => spawnSync('node', [HOOK], {
  cwd: repo,
  encoding: 'utf8',
  input: JSON.stringify({ tool_name: 'Bash', tool_input: { command: comando } }),
  env: { ...process.env, CLAUDE_PROJECT_DIR: repo },
});

before(() => {
  repo = mkdtempSync(join(tmpdir(), 'hook-commit-'));
  git('init', '-q');
  git('config', 'user.name', 'Usuario Prueba');
  git('config', 'user.email', 'usuario.prueba@test.local');
  escribir('golden/casos.csv', 'caso\nC001\n');
  git('add', '.');
  git('commit', '-q', '-m', 'inicial');
});

beforeEach(() => {
  git('reset', '-q', '--hard');
  git('clean', '-fdq');
});

after(() => rmSync(repo, { recursive: true, force: true }));

test('reconoce las formas de git commit y no otros comandos', () => {
  const commits = ['git commit -m x', 'git add . && git commit', 'git -C servicio commit', 'git -c a=b commit'];
  const otros = ['git log --grep commit', 'git status', 'npm test'];

  assert.deepEqual(commits.filter((comando) => !esCommit(comando)), []);
  assert.deepEqual(otros.filter(esCommit), []);
});

test('detecta credenciales y acepta variables, vacíos y código sin literales', () => {
  assert.ok(buscarSecreto('application-dev.yml', `    password: ${CLAVE_FICTICIA}`));
  assert.ok(buscarSecreto('Config.java', `String password = "${CLAVE_FICTICIA}";`));
  assert.equal(buscarSecreto('application.yml', 'password: ${DB_PASSWORD}'), undefined);
  assert.equal(buscarSecreto('application-test.yml', 'password: ""'), undefined);
  assert.equal(buscarSecreto('Filtro.java', 'String token = lector.leer();'), undefined);
});

test('calcula el número de línea de lo agregado', () => {
  const diff = 'diff --git a/x.yml b/x.yml\n--- a/x.yml\n+++ b/x.yml\n@@ -3,0 +4,2 @@\n+uno\n+dos\n';

  const lineas = lineasAgregadas(diff);

  assert.deepEqual(lineas.map(({ ruta, numero }) => [ruta, numero]), [['x.yml', 4], ['x.yml', 5]]);
});

test('bloquea un secreto sin preparar y no lo muestra', () => {
  escribir('application-dev.yml', `password: ${CLAVE_FICTICIA}\n`);

  const { status, stderr } = ejecutarHook('git add . && git commit -m x');

  assert.equal(status, BLOQUEADO);
  assert.match(stderr, /application-dev\.yml:1/);
  assert.ok(!stderr.includes(CLAVE_FICTICIA));
});

test('bloquea cambios en los casos dorados', () => {
  escribir('golden/casos.csv', 'caso\nC001\nC002\n');

  assert.equal(ejecutarHook('git commit -am x').status, BLOQUEADO);
});

test('permite un commit limpio y no interviene en otros comandos', () => {
  escribir('nota.md', 'texto\n');
  assert.equal(ejecutarHook('git commit -m x').status, PERMITIDO);

  escribir('application-dev.yml', `password: ${CLAVE_FICTICIA}\n`);
  assert.equal(ejecutarHook('git status').status, PERMITIDO);
});

test('como hook de Git revisa solo lo preparado', () => {
  escribir('application-dev.yml', `password: ${CLAVE_FICTICIA}\n`);
  const revisarPreparado = () => spawnSync('node', [HOOK, '--staged'], { cwd: repo }).status;

  assert.equal(revisarPreparado(), PERMITIDO);
  git('add', '.');
  assert.equal(revisarPreparado(), BLOQUEADO);
});
