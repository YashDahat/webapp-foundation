#!/usr/bin/env node
// Adds feature libraries to this site: node libs/add-library.mjs support
// Adding a library twice changes nothing. README.md says what it edits.
import { existsSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const site = process.env.SITE_ROOT ?? fileURLToPath(new URL('..', import.meta.url));
const folder = join(site, 'libs', 'frontend');
const available = new Map(readdirSync(folder)
  .filter((name) => existsSync(join(folder, name, 'foundation.json')))
  .map((name) => ({ folder: name, ...JSON.parse(readFileSync(join(folder, name, 'foundation.json'), 'utf8')) }))
  .map((library) => [library.id, library]));

const ids = process.argv.slice(2);
const unknown = ids.filter((id) => !available.has(id));
if (ids.length === 0 || unknown.length > 0) {
  console.error(`${unknown.length ? `Unknown library: ${unknown.join(', ')}. ` : ''}Available: ${[...available.keys()].join(', ')}`);
  process.exit(1);
}

/** Changes a file unless it already has `text`. Stops if the place to change is not there. */
function edit(path, text, change) {
  const file = join(site, path);
  const before = readFileSync(file, 'utf8');
  if (before.includes(text)) return;
  const after = change(before);
  if (after === before) throw new Error(`${path} has no place to add a library. Add it by hand, see libs/README.md.`);
  writeFileSync(file, after);
}

for (const { id, folder: name, backend, frontend } of ids.map((id) => available.get(id))) {
  edit('backend/pom.xml', `<artifactId>${backend.artifact}</artifactId>`, (pom) =>
    pom.replace('\t\t<!-- /foundation modules -->', (end) =>
      `\t\t<dependency>\n\t\t\t<groupId>io.github.yashdahat.foundation</groupId>\n\t\t\t<artifactId>${backend.artifact}</artifactId>\n` +
      `\t\t\t<version>\${foundation.version}</version>\n\t\t</dependency>\n${end}`));
  edit('frontend/package.json', `"${frontend.package}"`, (text) => {
    const json = JSON.parse(text);
    json.dependencies = Object.fromEntries(Object.entries({
      ...json.dependencies, [frontend.package]: `file:../libs/frontend/${name}`,
    }).sort(([a], [b]) => (a < b ? -1 : 1)));
    return `${JSON.stringify(json, null, 2)}\n`;
  });
  edit('frontend/src/modules.ts', `'${frontend.package}'`, (text) => text.replace(
    /\n(const modules: FoundationModule\[\] = \[)([^\]]*)\]/,
    (_, start, list) => {
      const modules = [...list.split(',').map((item) => item.trim()).filter(Boolean), frontend.module];
      return `import { ${frontend.module} } from '${frontend.package}';\n\n${start}${modules.join(', ')}]`;
    }));
  console.log(`added ${id}`);
}
// Keep the lock file in step, so the next `npm ci` works.
execFileSync('npm', ['install', '--package-lock-only', '--no-audit', '--no-fund'], { cwd: join(site, 'frontend'), stdio: 'inherit' });
