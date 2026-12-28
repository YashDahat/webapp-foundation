import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, beforeAll, expect, test } from 'vitest';
import apiClient from '@/api/client';
import App from './App';

beforeAll(() => {
  apiClient.defaults.adapter = () => new Promise(() => {}); // no server here: requests stay pending
  // jsdom has no matchMedia; the theme provider asks for it.
  window.matchMedia = ((query: string) => ({ matches: false, media: query, addListener() {}, removeListener() {}, addEventListener() {}, removeEventListener() {} })) as never;
});
afterEach(cleanup);

const signInAsAdmin = () => localStorage.setItem('token', `x.${btoa(JSON.stringify({ sub: 'admin', role: 'ADMIN' }))}.x`);

test('with the support module the site has its pages and links, including the site’s own changes', async () => {
  signInAsAdmin();
  window.history.pushState({}, '', '/support');
  render(<App />);
  expect(await screen.findByRole('heading', { name: 'How can we help?' })).toBeTruthy(); // the site's page
  expect(screen.getByRole('link', { name: 'Help' }).getAttribute('href')).toBe('/support'); // the site's label
  cleanup();

  window.history.pushState({}, '', '/admin/support');
  render(<App />);
  expect(await screen.findByRole('heading', { name: 'Support' })).toBeTruthy(); // the library's page
  const labels = screen.getAllByTestId(/^admin-nav-/).map((l) => l.textContent);
  expect(labels.slice(labels.indexOf('Feedback'), labels.indexOf('Users') + 1)).toEqual(['Feedback', 'Support', 'Users']);
});

test('a guest is sent to log in first', async () => {
  localStorage.clear();
  window.history.pushState({}, '', '/support');
  render(<App />);
  await screen.findAllByRole('link', { name: 'Login' });
  expect(window.location.pathname + window.location.search).toBe('/login?redirect=%2Fsupport');
});
