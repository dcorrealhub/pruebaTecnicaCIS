/**
 * Reglas puras de revisión de un commit. No accede a Git ni al disco, para poder probarlas aisladas.
 */

const EXTENSIONES_CODIGO = /\.(java|js|mjs|ts|tsx|jsx|md|sql|rpgle|dds)$/i;
const NOMBRE_SENSIBLE = '(?:password|passwd|pwd|contrase[nñ]a|clave|secret|token|api[_-]?key)';
const ASIGNACION_CON_COMILLAS = new RegExp(`${NOMBRE_SENSIBLE}["']?\\s*[:=]\\s*(["'])(.{4,}?)\\1`, 'i');
const ASIGNACION_SIN_COMILLAS = new RegExp(`${NOMBRE_SENSIBLE}["']?\\s*[:=]\\s*["']?([^\\s"']{4,})`, 'i');
const VALOR_PERMITIDO = /^(\$\{|\$[A-Z_]|<|cambia-|changeme)/i;

const PATRONES_DIRECTOS = [
  { nombre: 'llave privada', patron: /-----BEGIN [A-Z ]*PRIVATE KEY-----/ },
  { nombre: 'llave de AWS', patron: /\bAKIA[0-9A-Z]{16}\b/ },
  { nombre: 'token de GitHub', patron: /\b(gh[pousr]_|github_pat_)\w{20,}/ },
  { nombre: 'credencial en una URL', patron: /:\/\/[^\s:/@$]+:[^\s/@$]+@/ },
  { nombre: 'contraseña en XML', patron: /<password>[^<$]{4,}<\/password>/i },
];

const RUTAS_PROHIBIDAS = [
  {
    motivo: 'archivo de credenciales locales',
    aplica: (ruta) => /(^|\/)\.env(\.|$)/.test(ruta) && !ruta.endsWith('.env.example'),
  },
  {
    motivo: 'los casos dorados son la referencia de paridad y no se modifican',
    aplica: (ruta) => ruta.startsWith('golden/'),
  },
];

/**
 * Indica si un comando de consola ejecuta `git commit`.
 * @param {string} comando
 * @returns {boolean}
 */
export function esCommit(comando) {
  return /\bgit(?:\.exe)?(?:\s+-{1,2}\S+(?:\s+[^-\s]\S*)?)*\s+commit\b/.test(comando);
}

/**
 * Busca un secreto en una línea agregada.
 * @param {string} ruta archivo al que pertenece la línea
 * @param {string} texto contenido de la línea
 * @returns {string | undefined} nombre de la regla incumplida, nunca el valor encontrado
 */
export function buscarSecreto(ruta, texto) {
  const directo = PATRONES_DIRECTOS.find(({ patron }) => patron.test(texto));
  if (directo) return directo.nombre;

  // En código y documentos solo cuentan los literales entre comillas: `token = leer()` es legítimo.
  const valor = EXTENSIONES_CODIGO.test(ruta)
    ? ASIGNACION_CON_COMILLAS.exec(texto)?.[2]
    : ASIGNACION_SIN_COMILLAS.exec(texto)?.[1];
  return valor && !VALOR_PERMITIDO.test(valor) ? 'credencial escrita en el archivo' : undefined;
}

/**
 * Extrae las líneas agregadas de un diff unificado.
 * @param {string} diff
 * @returns {{ ruta: string, numero: number, texto: string }[]}
 */
export function lineasAgregadas(diff) {
  const lineas = [];
  let ruta = '';
  let numero = 0;
  let enCabecera = true;
  for (const linea of diff.split(/\r?\n/)) {
    if (linea.startsWith('diff --git ')) enCabecera = true;
    else if (enCabecera && linea.startsWith('+++ ')) ruta = linea.slice(4).replace(/^b\//, '').trim();
    else if (linea.startsWith('@@ ')) {
      enCabecera = false;
      numero = Number(/\+(\d+)/.exec(linea)[1]);
    } else if (!enCabecera && linea.startsWith('+')) lineas.push({ ruta, numero: numero++, texto: linea.slice(1) });
  }
  return lineas;
}

/**
 * Revisa rutas y líneas, y describe cada problema sin mostrar el secreto.
 * @param {string[]} rutas
 * @param {{ ruta: string, numero: number, texto: string }[]} lineas
 * @returns {string[]}
 */
export function revisar(rutas, lineas) {
  const porRuta = rutas.flatMap((ruta) =>
    RUTAS_PROHIBIDAS.filter(({ aplica }) => aplica(ruta)).map(({ motivo }) => `${ruta}: ${motivo}`));
  const porLinea = lineas.flatMap(({ ruta, numero, texto }) => {
    const regla = buscarSecreto(ruta, texto);
    return regla ? [`${ruta}:${numero}: ${regla}`] : [];
  });
  return [...porRuta, ...porLinea];
}
