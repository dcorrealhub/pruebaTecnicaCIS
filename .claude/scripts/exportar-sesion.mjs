/**
 * Convierte una sesión exportada de Claude Code en transcripciones Markdown sin datos internos.
 *
 * Uso: node .claude/scripts/exportar-sesion.mjs <carpeta de la exportación> <carpeta de salida>
 *
 * Conserva los mensajes y el nombre de cada acción. Omite las salidas de las herramientas y las
 * instrucciones internas, que es donde aparecen rutas, configuración y contenido de archivos.
 */
import { mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { userInfo } from 'node:os';
import { basename, join } from 'node:path';

import { buscarSecreto } from '../hooks/detector.mjs';

// Nombre de configuración: activa la detección más estricta, con valores sin comillas.
const ARCHIVO_ESTRICTO = 'sesion.yml';
const BLOQUES_INTERNOS = /<(system-reminder|task-notification|command-[a-z-]+|local-command-[a-z-]+)>[\s\S]*?<\/\1>/g;
const MENSAJES_INTERNOS = /^\s*(\[SYSTEM NOTIFICATION|Base directory for this skill:|Codebase and user instructions)/;
const CORREO = /[\w.+-]+@[\w-]+(\.[\w-]+)+/g;
const CARPETA_PERSONAL = /([a-z]:)?[\\/]+(?:[a-z][\\/]+)?Users[\\/]+[^\\/\s"'`)]+/gi;

/**
 * Quita correos, usuario del equipo, carpetas personales y posibles credenciales.
 * @param {string} texto
 * @param {string} usuario nombre de usuario del equipo
 * @returns {string}
 */
export function limpiar(texto, usuario) {
  const usuarioLiteral = new RegExp(usuario.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'gi');
  return texto
    .replace(BLOQUES_INTERNOS, '')
    .replace(CORREO, '[correo]')
    .replace(CARPETA_PERSONAL, '[carpeta-personal]')
    .replace(usuarioLiteral, '[usuario]')
    .split('\n')
    .map((linea) => (buscarSecreto(ARCHIVO_ESTRICTO, linea) ? '[línea omitida: posible credencial]' : linea))
    .join('\n')
    .trim();
}

function describirBloque(bloque) {
  if (bloque.type === 'text') return MENSAJES_INTERNOS.test(bloque.text) ? '' : bloque.text;
  if (bloque.type === 'image') return '_[imagen adjunta]_';
  if (bloque.type === 'tool_use') {
    const detalle = bloque.input?.description ?? bloque.input?.file_path ?? '';
    return `> Acción: \`${bloque.name}\` ${detalle}`;
  }
  return bloque.type === 'tool_result' && bloque.is_error ? '> Resultado: error o permiso denegado' : '';
}

/**
 * Convierte las líneas JSONL de una sesión en Markdown.
 * @param {string} jsonl
 * @param {string} usuario
 * @returns {string}
 */
export function aMarkdown(jsonl, usuario) {
  const secciones = [];
  let autorAnterior;
  for (const linea of jsonl.split('\n').filter((l) => l.trim())) {
    const { type: tipo, isMeta: esInterno, message: mensaje } = JSON.parse(linea);
    if (!['user', 'assistant'].includes(tipo) || esInterno || !mensaje?.content) continue;

    const { content } = mensaje;
    const bloques = typeof content === 'string' ? [{ type: 'text', text: content }] : content;
    const texto = limpiar(bloques.map(describirBloque).filter(Boolean).join('\n\n'), usuario);
    if (!texto) continue;

    const esResultado = bloques.every((bloque) => bloque.type === 'tool_result');
    const autor = tipo === 'assistant' || esResultado ? 'Claude' : 'Usuario';
    secciones.push(autor === autorAnterior ? texto : `## ${autor}\n\n${texto}`);
    autorAnterior = autor;
  }
  return `${secciones.join('\n\n')}\n`;
}

function convertirCarpeta(origen, destino) {
  const archivos = readdirSync(origen, { recursive: true }).filter((ruta) => ruta.endsWith('.jsonl'));
  if (archivos.length === 0) throw new Error('la carpeta no contiene archivos .jsonl');
  mkdirSync(destino, { recursive: true });
  archivos.forEach((archivo, indice) => {
    const nombre = `sesion-${String(indice + 1).padStart(2, '0')}.md`;
    const contenido = aMarkdown(readFileSync(join(origen, archivo), 'utf8'), userInfo().username);
    writeFileSync(join(destino, nombre), `# Transcripción ${indice + 1}\n\n${contenido}`);
    console.log(`${nombre}: ${contenido.length} caracteres`);
  });
}

if (basename(process.argv[1] ?? '') === 'exportar-sesion.mjs') {
  const [origen, destino] = process.argv.slice(2);
  if (!origen || !destino) {
    console.error('Uso: node .claude/scripts/exportar-sesion.mjs <carpeta de la exportación> <carpeta de salida>');
    process.exitCode = 1;
  } else {
    convertirCarpeta(origen, destino);
  }
}
