/**
 * Bloquea commits con secretos, archivos .env o cambios en golden/.
 *
 * Dos usos:
 * - Hook PreToolUse de Claude Code: recibe la llamada por stdin y solo actúa si es un `git commit`.
 * - Hook pre-commit de Git: `validar-commit.mjs --staged`.
 */
import { spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

import { esCommit, lineasAgregadas, revisar } from './detector.mjs';

const CODIGO_BLOQUEO = 2;
const MAX_SALIDA_GIT = 64 * 1024 * 1024;

function git(raiz, ...argumentos) {
  const { status, stdout, error } = spawnSync('git', ['-c', 'core.quotepath=off', ...argumentos], {
    cwd: raiz, encoding: 'utf8', maxBuffer: MAX_SALIDA_GIT,
  });
  if (error || status !== 0) throw new Error(`falló git ${argumentos[0]}`);
  return stdout;
}

const separarRutas = (salida) => salida.split('\0').filter(Boolean);

function leerCambios(raiz, alcance) {
  return {
    rutas: separarRutas(git(raiz, 'diff', alcance, '--name-only', '-z')),
    lineas: lineasAgregadas(git(raiz, 'diff', alcance, '-U0', '--no-color', '--no-ext-diff')),
  };
}

function leerNoVersionados(raiz) {
  const rutas = separarRutas(git(raiz, 'ls-files', '--others', '--exclude-standard', '-z'));
  const lineas = rutas.flatMap((ruta) =>
    readFileSync(join(raiz, ruta), 'utf8').split(/\r?\n/)
      .map((texto, indice) => ({ ruta, numero: indice + 1, texto })));
  return { rutas, lineas };
}

function problemasEnGit() {
  const { rutas, lineas } = leerCambios(process.cwd(), '--cached');
  return revisar(rutas, lineas);
}

function problemasEnClaude() {
  const { tool_input: entrada } = JSON.parse(readFileSync(0, 'utf8'));
  if (!esCommit(entrada?.command ?? '')) return [];

  // Se revisa todo el árbol y no solo lo preparado: `git add` y `git commit` pueden venir juntos.
  const raiz = process.env.CLAUDE_PROJECT_DIR ?? process.cwd();
  const cambios = leerCambios(raiz, 'HEAD');
  const nuevos = leerNoVersionados(raiz);
  return revisar([...cambios.rutas, ...nuevos.rutas], [...cambios.lineas, ...nuevos.lineas]);
}

try {
  const problemas = process.argv.includes('--staged') ? problemasEnGit() : problemasEnClaude();
  if (problemas.length > 0) {
    console.error(`Commit bloqueado:\n- ${problemas.join('\n- ')}\nUsa variables de entorno para las credenciales.`);
    process.exitCode = CODIGO_BLOQUEO;
  }
} catch (error) {
  // Si no se puede revisar, se bloquea: un control de seguridad no debe fallar en silencio.
  console.error(`Commit bloqueado: no se pudo revisar (${error.message}).`);
  process.exitCode = CODIGO_BLOQUEO;
}
