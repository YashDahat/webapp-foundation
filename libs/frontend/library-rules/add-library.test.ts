// @vitest-environment node
// Adds Support to a copy of the real base files, the way the site builder does.
import { cpSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, expect, test } from 'vitest';

const repo = join(import.meta.dirname, '../../..');
const files = ['backend/pom.xml', 'frontend/package.json', 'frontend/src/modules.ts'];
let site: string;
const read = () => files.map((file) => readFileSync(join(site, file), 'utf8'));

// npm is replaced: the lock file needs the network, and building the sample site covers it.
const add = (...ids: string[]) => spawnSync(process.execPath, [join(repo, 'libs/add-library.mjs'), ...ids], {
  env: { ...process.env, SITE_ROOT: site, PATH: `${join(site, 'bin')}:${process.env.PATH}` }, encoding: 'utf8',
});

beforeEach(() => {
  site = mkdtempSync(join(tmpdir(), 'site-'));
  for (const file of [...files, 'libs/frontend/support/foundation.json']) cpSync(join(repo, file), join(site, file));
  mkdirSync(join(site, 'bin'));
  writeFileSync(join(site, 'bin/npm'), '#!/bin/sh\n', { mode: 0o755 });
});
afterEach(() => rmSync(site, { recursive: true }));

test('adds a library once', () => {
  expect(add('support').status).toBe(0);
  const [pom, pkg, modules] = read();
  expect(pom).toContain('<artifactId>foundation-support</artifactId>');
  expect(JSON.parse(pkg).dependencies['@yashdahat/foundation-support']).toBe('file:../libs/frontend/support');
  expect(modules).toContain("import { supportModule } from '@yashdahat/foundation-support';");
  expect(modules).toContain('= [supportModule];');
  expect(add('support').status).toBe(0);
  expect(read()).toEqual([pom, pkg, modules]);
});

test('an unknown library changes nothing and says what exists', () => {
  const before = read();
  const result = add('support', 'imagined');
  expect(result.status).toBe(1);
  expect(result.stderr).toContain('Unknown library: imagined. Available: support');
  expect(read()).toEqual(before);
});
