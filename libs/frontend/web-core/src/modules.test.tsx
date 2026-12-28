import { cleanup, render, screen } from '@testing-library/react';
import { MemoryRouter, Routes } from 'react-router-dom';
import { afterEach, expect, test } from 'vitest';
import { checkModules, customizeModule, defineModule, mergeLinks, modulePageRoutes, ModulesProvider, Slot } from './index.js';

afterEach(cleanup);

const demo = defineModule({
  id: 'demo',
  pages: [{ id: 'main', path: '/demo', component: () => <p>library page</p>, access: 'user' }],
  links: [{ id: 'link', label: 'Demo', href: '/demo' }],
  slots: { 'header.actions': () => <button>From module</button> },
});

function show(module: typeof demo) {
  render(
    <MemoryRouter initialEntries={['/demo']}>
      <Routes>{modulePageRoutes(module.pages ?? [], (p, page) => (p.access === 'user' ? <section aria-label="guarded">{page}</section> : page))}</Routes>
    </MemoryRouter>,
  );
}

test('a page is shown inside the site’s access check', () => {
  show(demo);
  expect(screen.getByLabelText('guarded').textContent).toBe('library page');
});

test('a site replaces a page and keeps its path and access; the original module is untouched', () => {
  show(customizeModule(demo, { pages: { main: () => <p>site page</p> } }));
  expect(screen.getByLabelText('guarded').textContent).toBe('site page');
  expect(demo.pages?.[0].component).not.toBe(undefined);
  cleanup();
  show(demo);
  expect(screen.getByText('library page')).toBeTruthy();
});

test('a site renames, hides and removes', () => {
  expect(customizeModule(demo, { links: { link: { label: 'Help' } } }).links?.[0]).toMatchObject({ label: 'Help', href: '/demo' });
  expect(customizeModule(demo, { links: { link: false }, pages: { main: false } })).toMatchObject({ links: [], pages: [] });
});

test('mistakes are reported', () => {
  expect(() => customizeModule(demo, { pages: { mian: false } })).toThrow(/no page "mian".*main/);
  expect(() => checkModules([demo, demo])).toThrow(/same module id/);
  expect(() => checkModules([demo, { ...demo, id: 'other' }])).toThrow(/same page path: "\/demo"/);
});

test('module links are placed by order and never repeat a link the site already has', () => {
  const own = [{ href: '/a' }, { href: '/b' }];
  const link = (href: string, order?: number) => ({ id: href, label: href, href, order });
  const merged = mergeLinks(own, [link('/last'), link('/middle', 15), link('/a', 1)], (l) => l.href);
  expect(merged.map((l) => l.href)).toEqual(['/a', '/middle', '/b', '/last']);
});

test('slots show module content, and nothing without modules', () => {
  const { container } = render(<ModulesProvider modules={[]}><Slot name="header.actions" /></ModulesProvider>);
  expect(container.innerHTML).toBe('');
  render(<ModulesProvider modules={[demo]}><Slot name="header.actions" /></ModulesProvider>);
  expect(screen.getByRole('button').textContent).toBe('From module');
});
