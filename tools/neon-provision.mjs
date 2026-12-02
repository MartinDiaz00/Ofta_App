#!/usr/bin/env node
// Ofta App · Neon Postgres provisioning ADITIVO (no borra).
// Secreto: NEON_DATABASE_URL desde env o local.properties EXCLUIDO. NUNCA se imprime.
// App Android NO recibe esta cadena (no se incrusta en BuildConfig/APK).
// Requiere: npm install postgres   (Node 18+). No imprime passwords/tokens.

import { readFileSync, existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const HERE = dirname(fileURLToPath(import.meta.url));

function fromLocalProps(key) {
    const p = resolve(HERE, '..', 'OftaAppKotlin', 'local.properties');
    if (!existsSync(p)) return '';
    for (const line of readFileSync(p, 'utf8').split(/\r?\n/)) {
        const m = line.match(/^\s*([A-Za-z0-9_.-]+)\s*=\s*(.*)$/);
        if (m && m[1] === key) return m[2].trim();
    }
    return '';
}

const url = (process.env.NEON_DATABASE_URL || fromLocalProps('NEON_DATABASE_URL') || '').trim();
if (!url) {
    console.error('FALTA NEON_DATABASE_URL (entorno o local.properties excluido). No se imprime el secreto.');
    process.exit(1);
}

let postgres;
try {
    ({ default: postgres } = await import('postgres'));
} catch {
    console.error("Instala dependencia: npm install postgres   (no se sube el secreto).");
    process.exit(1);
}

const sql = postgres(url, { ssl: 'require', max: 1, idle_timeout: 5, connect_timeout: 15 });
const sqlFile = readFileSync(resolve(HERE, '..', 'docs', 'neon_additive.sql'), 'utf8');

function assertAdditiveOnly(sqlText) {
    const forbidden = /\b(drop|delete|truncate|alter\s+table\s+\w+\s+drop|grant|revoke)\b/i;
    // Permitir comentarios y "ON CONFLICT DO NOTHING"; bloquear operaciones destructivas reales.
    const stripped = sqlText.replace(/--[^\n]*/g, '');
    if (/\bdrop\s+(table|schema|index|column)\b/i.test(stripped)) throw new Error('DROP no permitido');
    if (/\btruncate\b/i.test(stripped)) throw new Error('TRUNCATE no permitido');
    if (/\bdelete\s+from\b/i.test(stripped)) throw new Error('DELETE no permitido');
    void forbidden;
}

try {
    assertAdditiveOnly(sqlFile);
    await sql.unsafe(sqlFile);                 // aplica esquema + insert sintético (aditivo)
    const [{ count }] = await sql`select count(*)::int as count from ofta_app.pacientes`;
    const [{ ex }] = await sql`select count(*)::int as ex from ofta_app.examenes`;
    // NUNCA imprimir host/password; solo recuentos agregados sintéticos.
    console.log(`OK aditivo. ofta_app.pacientes=${count} examenes=${ex}. Nada borrado. Secreto no impreso.`);
} catch (e) {
    // No volcar la cadena de conexión ni secretos en el error.
    const msg = String(e && e.message ? e.message : e).replace(/postgres(?:ql)?:\/\/[^\s'"]+/gi, '<CONN_HIDDEN>');
    console.error('ERROR Neon (sin secretos):', msg);
    process.exitCode = 1;
} finally {
    await sql.end({ timeout: 5 });
}
