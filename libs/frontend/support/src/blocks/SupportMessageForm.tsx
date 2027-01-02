import { useState, type FormEvent, type ReactNode } from 'react';
import { Button, Textarea } from '@yashdahat/foundation-ui';
import { SupportAttachmentInput } from './SupportAttachmentInput.js';

interface SupportMessageFormProps {
  /** Sends the message. Call `clear` once it was accepted, so a failed message is not lost. */
  onSend: (message: { body: string; attachments: string[] }, clear: () => void) => void;
  sending: boolean;
  placeholder?: string;
  sendLabel?: string;
  sendingLabel?: string;
  /** False keeps the button off, for example while another field is empty. */
  ready?: boolean;
  rows?: number;
  /** Fields above the message box. */
  before?: ReactNode;
  /** Controls next to the send button. */
  actions?: ReactNode;
}

export function SupportMessageForm({
  onSend, sending, placeholder = 'Write a reply…', sendLabel = 'Send reply', sendingLabel = 'Sending…',
  ready = true, rows = 3, before, actions,
}: SupportMessageFormProps) {
  const [body, setBody] = useState('');
  const [attachments, setAttachments] = useState<string[]>([]);
  const canSend = ready && !sending && body.trim() !== '';

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!canSend) return;
    onSend({ body: body.trim(), attachments }, () => {
      setBody('');
      setAttachments([]);
    });
  };

  return (
    <form onSubmit={submit} className="space-y-3">
      {before}
      <Textarea placeholder={placeholder} rows={rows} value={body} onChange={(e) => setBody(e.target.value)} />
      <SupportAttachmentInput value={attachments} onChange={setAttachments} />
      <div className="flex items-center gap-3">
        {actions}
        <Button type="submit" disabled={!canSend}>{sending ? sendingLabel : sendLabel}</Button>
      </div>
    </form>
  );
}
