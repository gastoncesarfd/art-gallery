// Publica (o actualiza) un comentario con la cobertura en el PR. Sin dependencias.
// Uso: node coverage-comment.mjs --format lcov|jacoco --file <ruta> --title "<título>" [--min 80]
import { readFileSync, appendFileSync } from 'node:fs';

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, cur, i, arr) => {
    if (cur.startsWith('--')) acc.push([cur.slice(2), arr[i + 1]]);
    return acc;
  }, [])
);
const { format, file, title } = args;
const min = args.min ? Number(args.min) : null;
if (!format || !file || !title) {
  console.error('Faltan argumentos: --format, --file, --title');
  process.exit(2);
}

const pct = (covered, total) => (total === 0 ? 100 : (covered * 100) / total);
const fmt = (n) => `${n.toFixed(2)}%`;

function parseLcov(text) {
  const t = { LF: 0, LH: 0, BRF: 0, BRH: 0, FNF: 0, FNH: 0 };
  const files = [];
  let cur = null;
  for (const raw of text.split(/\r?\n/)) {
    const [k, ...rest] = raw.split(':');
    const v = rest.join(':');
    if (k === 'SF') cur = { name: v, LF: 0, LH: 0 };
    else if (k in t) {
      t[k] += Number(v);
      if (cur && (k === 'LF' || k === 'LH')) cur[k] = Number(v);
    } else if (k === 'end_of_record' && cur) {
      files.push(cur);
      cur = null;
    }
  }
  return {
    rows: [
      ['Líneas', t.LH, t.LF],
      ['Ramas', t.BRH, t.BRF],
      ['Funciones', t.FNH, t.FNF]
    ],
    files,
    lines: pct(t.LH, t.LF)
  };
}

function parseJacoco(text) {
  // Los contadores del reporte completo son los últimos de cada tipo en el XML.
  const last = {};
  for (const m of text.matchAll(/<counter type="(\w+)" missed="(\d+)" covered="(\d+)"\s*\/>/g)) {
    last[m[1]] = { covered: Number(m[3]), total: Number(m[2]) + Number(m[3]) };
  }
  const row = (label, key) => [label, last[key]?.covered ?? 0, last[key]?.total ?? 0];
  return {
    rows: [row('Líneas', 'LINE'), row('Ramas', 'BRANCH'), row('Métodos', 'METHOD'), row('Clases', 'CLASS')],
    files: [],
    lines: pct(last.LINE?.covered ?? 0, last.LINE?.total ?? 0)
  };
}

const text = readFileSync(file, 'utf8');
const report = format === 'lcov' ? parseLcov(text) : parseJacoco(text);

const marker = `<!-- coverage-report:${title} -->`;
let body = `${marker}\n### ${title}\n\n| Métrica | Cubierto | Total | % |\n|---|---:|---:|---:|\n`;
for (const [label, c, t] of report.rows) body += `| ${label} | ${c} | ${t} | ${fmt(pct(c, t))} |\n`;
if (report.files.length) {
  body += `\n<details><summary>Detalle por archivo</summary>\n\n| Archivo | Líneas |\n|---|---:|\n`;
  for (const f of report.files) body += `| \`${f.name}\` | ${fmt(pct(f.LH, f.LF))} (${f.LH}/${f.LF}) |\n`;
  body += `\n</details>\n`;
}
const ok = min === null || report.lines >= min;
body += `\n${ok ? '✅' : '❌'} Cobertura de líneas **${fmt(report.lines)}**` + (min !== null ? ` (mínimo exigido: ${min}%)` : '') + '\n';

console.log(body);
if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, body + '\n');

async function postComment() {
  const token = process.env.GITHUB_TOKEN;
  const repo = process.env.GITHUB_REPOSITORY;
  if (process.env.GITHUB_EVENT_NAME !== 'pull_request' || !token || !repo) return;
  const event = JSON.parse(readFileSync(process.env.GITHUB_EVENT_PATH, 'utf8'));
  const api = `https://api.github.com/repos/${repo}/issues/${event.pull_request.number}/comments`;
  const headers = {
    Authorization: `Bearer ${token}`,
    Accept: 'application/vnd.github+json',
    'Content-Type': 'application/json',
    'User-Agent': 'coverage-comment-script'
  };
  const list = await fetch(`${api}?per_page=100`, { headers });
  if (!list.ok) throw new Error(`No se pudieron listar comentarios: ${list.status}`);
  const existing = (await list.json()).find((c) => c.body?.includes(marker));
  const res = existing
    ? await fetch(existing.url, { method: 'PATCH', headers, body: JSON.stringify({ body }) })
    : await fetch(api, { method: 'POST', headers, body: JSON.stringify({ body }) });
  if (!res.ok) throw new Error(`No se pudo publicar el comentario: ${res.status} ${await res.text()}`);
}

try {
  await postComment();
} catch (e) {
  // Un fallo al comentar (p. ej. permisos) no debe tumbar el CI: la cobertura igual queda en el resumen del job.
  console.warn(`::warning::${e.message}`);
}

if (!ok) {
  console.error(`Cobertura de líneas ${fmt(report.lines)} por debajo del mínimo ${min}%`);
  process.exit(1);
}
