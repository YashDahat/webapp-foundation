// FOUNDATION-owned support SDK (backend: foundation-support).
// Customer endpoints require a logged-in user; admin endpoints are ADMIN-gated.
import { http } from '@yashdahat/foundation-web-core';
import type {
  AdminReplyRequest,
  CreateSupportCaseRequest,
  PostMessageRequest,
  SupportCaseDto,
  SupportThreadDto,
  UploadedImage,
} from './types.js';

export const supportService = {
  /**
   * POST /api/v1/support/attachments — upload an image attachment (any logged-in user, customers
   * included). Returns the stored media asset; use its `url` in the message's `attachments`.
   */
  uploadAttachment: async (file: File): Promise<UploadedImage> => {
    const form = new FormData();
    form.append('file', file);
    const { data } = await http().post<UploadedImage>('/api/v1/support/attachments', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  // ── Customer ──
  /** POST /api/v1/support — open a new case (subject + first message). */
  open: async (request: CreateSupportCaseRequest): Promise<SupportCaseDto> => {
    const { data } = await http().post<SupportCaseDto>('/api/v1/support', request);
    return data;
  },
  /** GET /api/v1/support — the current customer's cases. */
  myCases: async (): Promise<SupportCaseDto[]> => {
    const { data } = await http().get<SupportCaseDto[]>('/api/v1/support');
    return data;
  },
  /** GET /api/v1/support/{id} — the current customer's own case thread. */
  thread: async (id: number): Promise<SupportThreadDto> => {
    const { data } = await http().get<SupportThreadDto>(`/api/v1/support/${id}`);
    return data;
  },
  /** POST /api/v1/support/{id}/messages — customer adds a message. */
  reply: async (id: number, request: PostMessageRequest): Promise<SupportCaseDto> => {
    const { data } = await http().post<SupportCaseDto>(`/api/v1/support/${id}/messages`, request);
    return data;
  },

  // ── Admin helpdesk ──
  /** GET /api/v1/admin/support — all cases. */
  all: async (): Promise<SupportCaseDto[]> => {
    const { data } = await http().get<SupportCaseDto[]>('/api/v1/admin/support');
    return data;
  },
  /** GET /api/v1/admin/support/{id} — any case's thread. */
  adminThread: async (id: number): Promise<SupportThreadDto> => {
    const { data } = await http().get<SupportThreadDto>(`/api/v1/admin/support/${id}`);
    return data;
  },
  /** POST /api/v1/admin/support/{id}/reply — staff reply (+ optional status change); emails the customer. */
  adminReply: async (id: number, request: AdminReplyRequest): Promise<SupportThreadDto> => {
    const { data } = await http().post<SupportThreadDto>(`/api/v1/admin/support/${id}/reply`, request);
    return data;
  },
};
