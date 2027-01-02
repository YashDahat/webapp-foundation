// @vitest-environment node
// Proves that the checks really fail: each test builds a library or site that breaks a rule.
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { afterEach, beforeEach, expect, test } from 'vitest';
import { checkSite } from '../web-core/bin/foundation-check.mjs';
import { descriptionProblems, importProblems } from './rules.js';

let root: string;
beforeEach(() => { root = mkdtempSync(join(tmpdir(), 'foundation-')); });
afterEach(() => rmSync(root, { recursive: true }));

const write = (path: string, text: string) => {
  mkdirSync(dirname(join(root, path)), { recursive: true });
  writeFileSync(join(root, path), text);
};

test('a library may not import site code, leave its folder, or let logic use UI', () => {
  write('package.json', JSON.stringify({ peerDependencies: { react: '*', '@yashdahat/foundation-ui': '*' } }));
  write('src/logic/index.ts', "import { Button } from '@yashdahat/foundation-ui';\nexport * from '../pages/Page.js';");
  write('src/blocks/Card.tsx', "import api from '@/api/client';\nimport x from '../../../other/src/x.js';\nimport { useState } from 'react';");
  write('src/pages/Page.tsx', "import { Card } from '../blocks/Card.js';");
  expect(importProblems(root).sort()).toEqual([
    'blocks/Card.tsx: ../../../other/src/x.js is outside the library',
    'blocks/Card.tsx: @/api/client is not in package.json (site code, or an undeclared package)',
    'logic/index.ts: logic may not use UI components',
    'logic/index.ts: logic may not use pages/Page.js',
  ]);
});

test('a description must match', () => {
  expect(descriptionProblems('logic', ['useOld'], ['useNew'])).toEqual(['logic: useNew is not described', 'logic: useOld does not exist']);
});

const library = {
  id: 'demo',
  backend: { artifact: 'foundation-demo', endpoints: [{ path: '/api/v1/demo' }] },
  frontend: { package: '@yashdahat/foundation-demo', logic: [{ name: 'useDemo' }] },
};
const installDemo = () => write('frontend/node_modules/@yashdahat/foundation-demo/foundation.json', JSON.stringify(library));

test('a site that copies or bypasses a library fails', () => {
  installDemo();
  write('backend/pom.xml', '<project/>');
  write('frontend/src/demo.ts', "export function useDemo() {\n  return api.get(`/api/v1/demo/${id}`);\n}");
  write('backend/src/main/java/site/Mine.java', 'import io.github.yashdahat.foundation.demo.Inside;\n@RequestMapping("/api/v1/demo")\nclass Mine {}');
  expect(checkSite(join(root, 'frontend')).map((p) => p.replaceAll('\\', '/')).sort()).toEqual([
    'backend/pom.xml  @yashdahat/foundation-demo is installed but its backend library foundation-demo is not.',
    'backend/src/main/java/site/Mine.java:1  uses the inside of the demo library. Only its api package is for sites.',
    'backend/src/main/java/site/Mine.java:2  redefines /api/v1/demo, which belongs to the demo library. Use its extension points.',
    'frontend/src/demo.ts:1  rewrites useDemo. Import it from @yashdahat/foundation-demo/logic.',
    'frontend/src/demo.ts:2  calls /api/v1/demo itself. Use @yashdahat/foundation-demo/logic.',
  ]);
});

test('a site that uses the library properly passes, and so does one without libraries', () => {
  write('frontend/src/other.ts', "api.get('/api/v1/demo');");
  expect(checkSite(join(root, 'frontend'))).toEqual([]);
  installDemo();
  write('backend/pom.xml', '<artifactId>foundation-demo</artifactId>');
  write('backend/src/main/java/site/Mine.java', 'import io.github.yashdahat.foundation.demo.api.DemoPolicy;\nimport io.github.yashdahat.foundation.core.EmailSender;');
  write('frontend/src/other.ts', "import { useDemo } from '@yashdahat/foundation-demo/logic';\nconst demo = useDemo();\napi.get('/api/v1/demographics');");
  expect(checkSite(join(root, 'frontend'))).toEqual([]);
});
