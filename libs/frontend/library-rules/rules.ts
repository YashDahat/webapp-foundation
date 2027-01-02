import { readdirSync, readFileSync } from 'node:fs';
import { dirname, join, normalize, relative, sep } from 'node:path';

/** What each layer of a library may import from the same library. Pages are on top; logic knows nothing above it. */
const MAY_USE: Record<string, string[]> = { logic: ['logic'], blocks: ['blocks', 'logic'], pages: ['pages', 'blocks', 'logic'] };
const UI = '@yashdahat/foundation-ui';

/** Problems in the imports of one library folder (the one with package.json). */
export function importProblems(library: string): string[] {
  const pkg = JSON.parse(readFileSync(join(library, 'package.json'), 'utf8'));
  const allowed = Object.keys({ ...pkg.dependencies, ...pkg.peerDependencies });
  const src = join(library, 'src');
  const problems: string[] = [];

  for (const entry of readdirSync(src, { recursive: true }) as string[]) {
    if (!/\.tsx?$/.test(entry) || /\.test\.tsx?$/.test(entry)) continue;
    const layer = entry.includes(sep) ? entry.split(sep)[0] : 'root';
    for (const [, target] of readFileSync(join(src, entry), 'utf8').matchAll(/(?:from|import)\s*\(?\s*['"]([^'"]+)['"]/g)) {
      if (target.startsWith('.')) {
        const path = relative(src, normalize(join(src, dirname(entry), target)));
        if (path.startsWith('..')) problems.push(`${entry}: ${target} is outside the library`);
        else if (MAY_USE[layer] && !MAY_USE[layer].includes(path.split(sep)[0])) problems.push(`${entry}: ${layer} may not use ${path}`);
      } else if (!allowed.some((name) => target === name || target.startsWith(`${name}/`))) {
        problems.push(`${entry}: ${target} is not in package.json (site code, or an undeclared package)`);
      } else if (layer === 'logic' && (target === UI || target.startsWith(`${UI}/`))) {
        problems.push(`${entry}: logic may not use UI components`);
      }
    }
  }
  return problems;
}

/** Differences between a list in foundation.json and what the library really offers. */
export function descriptionProblems(part: string, described: string[], actual: string[]): string[] {
  return [
    ...actual.filter((a) => !described.includes(a)).map((a) => `${part}: ${a} is not described`),
    ...described.filter((d) => !actual.includes(d)).map((d) => `${part}: ${d} does not exist`),
  ];
}
