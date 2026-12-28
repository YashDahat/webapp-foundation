import type { ComponentType } from 'react';

export interface ModulePage {
  /** Stable name a site uses to replace this page. */
  id: string;
  /** Public pages: absolute ("/support"). Admin pages: relative to "/admin" ("support"). */
  path: string;
  component: ComponentType;
  /** Public pages only: 'user' needs a signed-in user. Admin pages always need an admin. */
  access?: 'public' | 'user';
}

export interface ModuleLink {
  id: string;
  label: string;
  href: string;
  /** Lower comes first. The site's own links are numbered 10, 20, 30… */
  order?: number;
}

export interface ModuleAdminLink extends ModuleLink {
  icon: ComponentType<{ className?: string }>;
}

/** Everything one feature adds to a site. A site can also describe its own pages this way. */
export interface FoundationModule {
  id: string;
  pages?: ModulePage[];
  adminPages?: ModulePage[];
  links?: ModuleLink[];
  adminLinks?: ModuleAdminLink[];
  /** Small pieces of UI placed where the site renders <Slot name="…" />. */
  slots?: Record<string, ComponentType>;
}

export interface ModuleChanges {
  /** Page id → the site's own component, or false to remove the page. */
  pages?: Record<string, ComponentType | false>;
  /** Link id → new label or position, or false to hide the link. Covers public and admin links. */
  links?: Record<string, { label?: string; order?: number } | false>;
}

export const defineModule = (module: FoundationModule): FoundationModule => module;

/** Returns a changed copy of a module. A misspelt id is an error, so a change can never be silently ignored. */
export function customizeModule(module: FoundationModule, changes: ModuleChanges): FoundationModule {
  const pageChanges = changes.pages ?? {};
  const linkChanges = changes.links ?? {};
  assertKnown(module, 'page', Object.keys(pageChanges), [...(module.pages ?? []), ...(module.adminPages ?? [])]);
  assertKnown(module, 'link', Object.keys(linkChanges), [...(module.links ?? []), ...(module.adminLinks ?? [])]);

  const changePages = (pages: ModulePage[] = []) =>
    pages.flatMap((page) => {
      const change = pageChanges[page.id];
      if (change === false) return [];
      return change ? [{ ...page, component: change }] : [page];
    });
  const changeLinks = <L extends ModuleLink>(links: L[] = []): L[] =>
    links.flatMap((link) => {
      const change = linkChanges[link.id];
      return change === false ? [] : [{ ...link, ...change }];
    });

  return {
    ...module,
    pages: changePages(module.pages),
    adminPages: changePages(module.adminPages),
    links: changeLinks(module.links),
    adminLinks: changeLinks(module.adminLinks),
  };
}

function assertKnown(module: FoundationModule, kind: string, ids: string[], known: { id: string }[]) {
  for (const id of ids) {
    if (!known.some((k) => k.id === id)) {
      throw new Error(`Module "${module.id}" has no ${kind} "${id}". Available: ${known.map((k) => k.id).join(', ')}`);
    }
  }
}

/** Fails early when two modules clash, instead of one quietly hiding the other. */
export function checkModules(modules: FoundationModule[]): FoundationModule[] {
  assertUnique('module id', modules.map((m) => m.id));
  assertUnique('page path', modules.flatMap((m) => (m.pages ?? []).map((p) => p.path)));
  assertUnique('admin page path', modules.flatMap((m) => (m.adminPages ?? []).map((p) => p.path)));
  return modules;
}

function assertUnique(what: string, values: string[]) {
  const repeated = values.find((v, i) => values.indexOf(v) !== i);
  if (repeated !== undefined) throw new Error(`Two foundation modules use the same ${what}: "${repeated}"`);
}

/** Adds module links to the site's own. When both link to the same address, the site's link wins. */
export function mergeLinks<S extends object, M extends ModuleLink>(
  own: S[],
  added: M[],
  hrefOf: (item: S) => string,
): (S | M)[] {
  const taken = new Set(own.map(hrefOf));
  return [
    ...own.map((item, i) => ({ item: item as S | M, order: (i + 1) * 10 })),
    ...added.filter((l) => !taken.has(l.href)).map((l) => ({ item: l as S | M, order: l.order ?? Infinity })),
  ]
    .sort((a, b) => (a.order === b.order ? 0 : a.order - b.order))
    .map((entry) => entry.item);
}
