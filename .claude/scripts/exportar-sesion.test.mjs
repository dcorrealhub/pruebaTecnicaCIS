import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

import { aMarkdown, limpiar } from './exportar-sesion.mjs';

const USUARIO = 'USUARIOPRUEBA';
const jsonl = (...registros) => registros.map((registro) => JSON.stringify(registro)).join('\n');
const texto = (text) => ({ type: 'text', text });

test('quita correo, usuario, carpetas personales y credenciales', () => {
  const clave = ['Valor', 'Ficticio'].join('');
  const entrada = [
    'escribe a usuario.prueba@test.local',
    'ruta C:\\Users\\USUARIOPRUEBA\\proyecto y /c/Users/usuarioprueba/otro',
    `password: ${clave}`,
    'dominio+usuarioprueba',
  ].join('\n');

  const salida = limpiar(entrada, USUARIO);

  assert.doesNotMatch(salida, /usuarioprueba|test\.local|ValorFicticio/i);
  assert.match(salida, /\[carpeta-personal\]\\proyecto y \[carpeta-personal\]\/otro/);
});

test('conserva mensajes y acciones, y omite salidas e instrucciones internas', () => {
  const sesion = jsonl(
    { type: 'user', message: { content: 'Empezar <system-reminder>interno</system-reminder>' } },
    { type: 'user', isMeta: true, message: { content: 'instrucción oculta' } },
    { type: 'assistant', message: { content: [
      { type: 'thinking', thinking: 'razonamiento' }, texto('Reviso.'),
      { type: 'tool_use', name: 'Bash', input: { command: 'cat x', description: 'Leer x' } }] } },
    { type: 'user', message: { content: [{ type: 'tool_result', content: 'contenido del archivo' }] } },
    { type: 'user', message: { content: [{ type: 'tool_result', is_error: true, content: 'detalle' }] } },
    { type: 'summary', summary: 'resumen' },
  );

  const salida = aMarkdown(sesion, USUARIO);

  assert.equal(salida, '## Usuario\n\nEmpezar\n\n## Claude\n\nReviso.\n\n> Acción: `Bash` Leer x\n\n'
    + '> Resultado: error o permiso denegado\n');
});

test('convierte una carpeta desde la línea de comandos', () => {
  const carpeta = mkdtempSync(join(tmpdir(), 'exportar-sesion-'));
  mkdirSync(join(carpeta, 'entrada', 'agentes'), { recursive: true });
  writeFileSync(join(carpeta, 'entrada', 'agentes', 'a.jsonl'), jsonl({ type: 'user', message: { content: 'Hola' } }));
  const script = fileURLToPath(new URL('./exportar-sesion.mjs', import.meta.url));

  const { status } = spawnSync('node', [script, join(carpeta, 'entrada'), join(carpeta, 'salida')]);

  assert.equal(status, 0);
  assert.match(readFileSync(join(carpeta, 'salida', 'sesion-01.md'), 'utf8'), /## Usuario\n\nHola/);
  rmSync(carpeta, { recursive: true });
});
