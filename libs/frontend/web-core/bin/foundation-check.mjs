#!/usr/bin/env node
// Checks that a site uses its foundation libraries instead of copying or bypassing them.
// Runs in the site's frontend folder, before every build. Prints each problem with what to do instead.
import { existsSync, readdirSync, readFileSync, realpathSync } from 'node:fs';
import { join, relative } from 'node:path';
import { pathToFileURL } from 'node:url';

const SKIPPED = new Set(['node_modules', 'dist', 'target']);

function filesIn(folder, pattern) {
  if (!existsSync(folder)) return [];
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) return SKIPPED.has(entry.name) ? [] : filesIn(path, pattern);
    return pattern.test(entry.name) ? [path] : [];
  });
}

const escape = (text) => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/** Every problem found in the site whose frontend is in `frontend`. Empty means the site is fine. */
export function checkSite(frontend) {
  const scope = join(frontend, 'node_modules', '@yashdahat');
  const libraries = (existsSync(scope) ? readdirSync(scope) : [])
    .map((name) => join(scope, name, 'foundation.json'))
    .filter(existsSync)
    .map((file) => JSON.parse(readFileSync(file, 'utf8')));
  const backend = join(frontend, '..', 'backend');
  const problems = [];
  const report = (file, text, index, message) =>
    problems.push(`${relative(join(frontend, '..'), file)}:${text.slice(0, index).split('\n').length}  ${message}`);
  const each = (text, pattern, found) => { for (const match of text.matchAll(pattern)) found(match); };

  for (const file of filesIn(join(frontend, 'src'), /\.(ts|tsx)$/)) {
    if (/\.test\.tsx?$/.test(file)) continue;
    const text = readFileSync(file, 'utf8');
    for (const { frontend: lib, backend: { endpoints } } of libraries) {
      for (const { path } of endpoints) {
        each(text, new RegExp(`['"\`]${escape(path)}(?=[/?'"\`$])`, 'g'), (m) =>
          report(file, text, m.index, `calls ${path} itself. Use ${lib.package}/logic.`));
      }
      for (const { name } of lib.logic) {
        each(text, new RegExp(`\\b(?:function|const|let|var)\\s+${escape(name)}\\b`, 'g'), (m) =>
          report(file, text, m.index, `rewrites ${name}. Import it from ${lib.package}/logic.`));
      }
    }
  }

  for (const file of filesIn(join(backend, 'src', 'main', 'java'), /\.java$/)) {
    const text = readFileSync(file, 'utf8');
    each(text, /^import\s+(?:static\s+)?io\.github\.yashdahat\.foundation\.(?!core\.)(\w+)\.(?!api\.)[\w.]+/gm, (m) =>
      report(file, text, m.index, `uses the inside of the ${m[1]} library. Only its api package is for sites.`));
    for (const { id, backend: { endpoints } } of libraries) {
      for (const { path } of endpoints) {
        each(text, new RegExp(`Mapping\\([^)]*"${escape(path)}(?=[/"])`, 'g'), (m) =>
          report(file, text, m.index, `redefines ${path}, which belongs to the ${id} library. Use its extension points.`));
      }
    }
  }

  const pom = join(backend, 'pom.xml');
  if (existsSync(pom)) {
    const text = readFileSync(pom, 'utf8');
    for (const { frontend: lib, backend: { artifact } } of libraries) {
      if (!text.includes(`<artifactId>${artifact}</artifactId>`)) {
        problems.push(`backend/pom.xml  ${lib.package} is installed but its backend library ${artifact} is not.`);
      }
    }
  }
  return problems;
}

if (process.argv[1] && import.meta.url === pathToFileURL(realpathSync(process.argv[1])).href) {
  const problems = checkSite(process.cwd());
  if (problems.length > 0) {
    console.error(`foundation-check: ${problems.length} problem(s)\n${problems.map((p) => `  ${p}`).join('\n')}`);
    console.error('If a library cannot be extended the way this site needs, ask for an extension point. Do not copy it.');
    process.exit(1);
  }
  console.log('foundation-check: ok');
}
