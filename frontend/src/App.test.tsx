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

test('without the support module the site has no support page or links', async () => {
  signInAsAdmin();
  window.history.pushState({}, '', '/support');
  render(<App />);
  expect(await screen.findByText('My Business', { selector: 'header *' })).toBeTruthy();
  expect(screen.queryByRole('link', { name: 'Support' })).toBeNull();
  expect(screen.queryByText('Your requests')).toBeNull();
  cleanup();

  window.history.pushState({}, '', '/admin/logs');
  render(<App />);
  expect(await screen.findByTestId('admin-nav-logs')).toBeTruthy();
  expect(screen.queryByTestId('admin-nav-support')).toBeNull();
});
