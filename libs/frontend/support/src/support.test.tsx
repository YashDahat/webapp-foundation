import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { configureHost, type HttpClient } from '@yashdahat/foundation-web-core';
import SupportPage from './pages/SupportPage.js';
import { SupportThreadPanel } from './pages/SupportThreadPanel.js';
import { supportModule } from './index.js';

const supportCase = { id: 5, userId: 7, customerName: 'Asha', customerEmail: 'a@shop.test', subject: 'Late order', status: 'OPEN', createdAt: '2026-01-01T00:00:00Z', updatedAt: '2026-01-01T00:00:00Z' };
const thread = { supportCase, messages: [{ id: 1, caseId: 5, author: 'CUSTOMER', body: 'Where is it?', attachments: [], createdAt: '2026-01-01T00:00:00Z' }] };

const get = vi.fn(async (url: string) => ({ data: url.endsWith('/5') ? thread : [] }));
const post = vi.fn(async (url: string) => ({ data: url.includes('/admin/') ? thread : supportCase }));
const notifySuccess = vi.fn();

beforeEach(() => {
  vi.clearAllMocks();
  configureHost({ http: { get, post } as unknown as HttpClient, notifySuccess });
});
afterEach(cleanup);

const show = (ui: React.ReactElement) => render(<QueryClientProvider client={new QueryClient()}>{ui}</QueryClientProvider>);

test('a customer opens a ticket and sees its conversation', async () => {
  show(<SupportPage />);
  await userEvent.type(screen.getByPlaceholderText('Subject'), 'Late order');
  await userEvent.type(screen.getByPlaceholderText('How can we help?'), 'Where is it?');
  await userEvent.click(screen.getByRole('button', { name: 'Submit request' }));

  expect(post).toHaveBeenCalledWith('/api/v1/support', { subject: 'Late order', message: 'Where is it?', attachments: [] });
  expect(await screen.findByText('Where is it?')).toBeTruthy();
  expect(notifySuccess).toHaveBeenCalledWith('Support request submitted');
});

test('staff reply to a ticket', async () => {
  show(<SupportThreadPanel caseId={5} />);
  await userEvent.type(await screen.findByPlaceholderText('Reply to the customer…'), 'On its way');
  await userEvent.click(screen.getByRole('button', { name: 'Send reply' }));
  await waitFor(() => expect(notifySuccess).toHaveBeenCalledWith('Reply sent'));
  expect(post).toHaveBeenCalledWith('/api/v1/admin/support/5/reply', { body: 'On its way', status: undefined, attachments: [] });
});

test('the module asks for a signed-in customer', () => {
  expect(supportModule.pages).toMatchObject([{ path: '/support', access: 'user' }]);
});
