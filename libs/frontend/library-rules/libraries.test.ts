// @vitest-environment node
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, test } from 'vitest';
import type { FoundationModule } from '../web-core/src/index.js';
import { descriptionProblems, importProblems } from './rules.js';

const root = join(import.meta.dirname, '..');
const libraries = readdirSync(root).filter((name) => name !== 'node_modules' && existsSync(join(root, name, 'package.json')));
const features = libraries.filter((name) => !['web-core', 'ui'].includes(name));

test.each(libraries)('%s imports only what it may', (name) => {
  expect(importProblems(join(root, name))).toEqual([]);
});

// Every feature library is found by itself: a new one cannot forget to describe itself.
describe.each(features)('%s', (name) => {
  test('its description matches what it offers', async () => {
    const { frontend } = JSON.parse(readFileSync(join(root, name, 'foundation.json'), 'utf8'));
    const load = (entry: string) => import(join(root, name, 'src', entry)) as Promise<Record<string, unknown>>;
    const module = (await load('index.ts'))[frontend.module] as FoundationModule;
    const ids = (items: { id: string }[] = []) => items.map((i) => i.id);
    const names = (items: { name: string }[]) => items.map((i) => i.name);

    expect([
      ...descriptionProblems('pages', frontend.pages, [...ids(module.pages), ...ids(module.adminPages)]),
      ...descriptionProblems('links', frontend.links, [...ids(module.links), ...ids(module.adminLinks)]),
      ...descriptionProblems('logic', names(frontend.logic), Object.keys(await load('logic/index.ts'))),
      ...descriptionProblems('blocks', names(frontend.blocks), Object.keys(await load('blocks/index.ts'))),
    ]).toEqual([]);
  });
});
