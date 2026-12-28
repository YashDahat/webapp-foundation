import { createContext, Suspense, useContext, useMemo, type ReactElement, type ReactNode } from 'react';
import { Route } from 'react-router-dom';
import { checkModules, type FoundationModule, type ModulePage } from './modules.js';

const ModulesContext = createContext<FoundationModule[]>([]);

/** Makes the site's modules available to menus and slots. */
export function ModulesProvider({ modules, children }: { modules: FoundationModule[]; children: ReactNode }) {
  const checked = useMemo(() => checkModules(modules), [modules]);
  return <ModulesContext.Provider value={checked}>{children}</ModulesContext.Provider>;
}

export const useModules = (): FoundationModule[] => useContext(ModulesContext);

/** Shows whatever the site's modules put in this place; nothing when there is none. */
export function Slot({ name }: { name: string }) {
  return (
    <>
      {useModules().map((m) => {
        const Content = m.slots?.[name];
        return Content ? <Content key={m.id} /> : null;
      })}
    </>
  );
}

/**
 * Turns module pages into <Route> elements. Call it as a function inside <Routes>, after the site's own
 * routes: for the same path the first route wins. `guard` wraps each page in the site's access check.
 */
export function modulePageRoutes(pages: ModulePage[], guard: (page: ModulePage, content: ReactElement) => ReactElement) {
  return pages.map((page) => {
    const Page = page.component;
    return (
      <Route
        key={page.path}
        path={page.path}
        element={guard(page, <Suspense fallback={null}><Page /></Suspense>)}
      />
    );
  });
}
