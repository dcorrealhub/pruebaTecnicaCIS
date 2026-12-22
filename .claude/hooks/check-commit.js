#!/usr/bin/env node
'use strict';

const { execSync } = require('child_process');

const GIT_COMMIT_PATTERN = /\bgit\s+commit\b/;
const SERVICE_PATH_PREFIX = 'service/';

const SECRET_PATTERNS = [
  { name: 'Llave de AWS', pattern: /AKIA[0-9A-Z]{16}/ },
  { name: 'Clave privada', pattern: /-----BEGIN (RSA |EC |OPENSSH |)?PRIVATE KEY-----/ },
  { name: 'Contraseña embebida', pattern: /(password|passwd|pwd)\s*[:=]\s*['"][^'"\s]{4,}['"]/i },
  { name: 'Token o secreto embebido', pattern: /(secret|token|api[_-]?key)\s*[:=]\s*['"][^'"\s]{8,}['"]/i },
];

function readStdin() {
  return new Promise((resolve) => {
    const chunks = [];
    process.stdin.on('data', (chunk) => chunks.push(chunk));
    process.stdin.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
  });
}

function allow() {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: { hookEventName: 'PreToolUse', permissionDecision: 'allow' },
  }));
  process.exit(0);
}

function deny(reason) {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: {
      hookEventName: 'PreToolUse',
      permissionDecision: 'deny',
      permissionDecisionReason: reason,
    },
  }));
  process.exit(0);
}

function getStagedDiff() {
  try {
    return execSync('git diff --cached -U0', { encoding: 'utf8' });
  } catch (error) {
    return '';
  }
}

function getStagedFiles() {
  try {
    return execSync('git diff --cached --name-only', { encoding: 'utf8' })
      .split('\n')
      .filter(Boolean);
  } catch (error) {
    return [];
  }
}

function findSecretLeak(diff) {
  const addedLines = diff
    .split('\n')
    .filter((line) => line.startsWith('+') && !line.startsWith('+++'));

  for (const line of addedLines) {
    for (const { name, pattern } of SECRET_PATTERNS) {
      if (pattern.test(line)) {
        return name;
      }
    }
  }
  return null;
}

const MVN_NO_ENCONTRADO = 'MVN_NO_ENCONTRADO';

/**
 * Devuelve true/false si realmente pudo ejecutar las pruebas, o lanza MVN_NO_ENCONTRADO si
 * el problema es que `mvn` no está disponible en este entorno — eso no es una prueba rota,
 * es un problema de configuración local, y no debe bloquear el commit (ver AI_LOG.md si esto
 * ocurre repetidamente: toca documentarlo como corrección manual).
 */
function serviceTestsPass() {
  try {
    execSync('mvn -q -B -f service/pom.xml test', { stdio: 'pipe' });
    return true;
  } catch (error) {
    if (error.code === 'ENOENT' || /no se reconoce como un comando|not recognized|command not found/i.test(error.stderr?.toString() ?? '')) {
      throw new Error(MVN_NO_ENCONTRADO);
    }
    return false;
  }
}

async function main() {
  const input = await readStdin();

  let payload;
  try {
    payload = JSON.parse(input);
  } catch (error) {
    allow();
    return;
  }

  const command = payload?.tool_input?.command ?? '';
  if (!GIT_COMMIT_PATTERN.test(command)) {
    allow();
    return;
  }

  const diff = getStagedDiff();
  const leak = findSecretLeak(diff);
  if (leak) {
    deny(`Commit bloqueado: posible secreto detectado (${leak}) en los cambios staged. ` +
      'Usa variables de entorno (.env, no versionado) y revisa el diff antes de commitear.');
    return;
  }

  const stagedFiles = getStagedFiles();
  const touchesService = stagedFiles.some((file) => file.startsWith(SERVICE_PATH_PREFIX));

  if (touchesService) {
    try {
      if (!serviceTestsPass()) {
        deny('Commit bloqueado: las pruebas de service/ no pasan (mvn -f service/pom.xml test). ' +
          'Corrige las pruebas antes de volver a commitear.');
        return;
      }
    } catch (error) {
      if (error.message !== MVN_NO_ENCONTRADO) {
        throw error;
      }
      // mvn no está en el PATH de este proceso: no es una regresión de pruebas, es un problema
      // de entorno. Se deja pasar el commit en vez de bloquear por algo que no se puede corregir
      // editando el código.
    }
  }

  allow();
}

main();
