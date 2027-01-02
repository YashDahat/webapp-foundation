import { useState } from 'react';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@yashdahat/foundation-ui';
import { SupportConversation, SupportMessageForm, SupportStatusBadge } from '../blocks/index.js';
import { SUPPORT_STATUS_LABELS, useAdminReply, useAdminSupportThread, type SupportStatus } from '../logic/index.js';

const STATUSES = Object.keys(SUPPORT_STATUS_LABELS) as SupportStatus[];

/** Admin helpdesk detail: the thread, a status choice and a reply box (the customer is notified). */
export function SupportThreadPanel({ caseId }: { caseId: number }) {
  const { data: thread, isLoading } = useAdminSupportThread(caseId);
  const reply = useAdminReply(caseId);
  const [status, setStatus] = useState<SupportStatus | undefined>();

  if (isLoading || !thread) {
    return <div className="py-8 text-sm text-muted-foreground">Loading thread…</div>;
  }
  const { supportCase } = thread;

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <h2 className="truncate text-lg font-semibold">#{supportCase.id} · {supportCase.subject}</h2>
          <p className="text-sm text-muted-foreground">
            {supportCase.customerName || 'Unknown'} · {supportCase.customerEmail || 'no email'}
          </p>
        </div>
        <SupportStatusBadge status={supportCase.status} />
      </div>

      <SupportConversation
        messages={thread.messages}
        viewer="STAFF"
        names={{ STAFF: 'You (support)' }}
        className="rounded-md border p-3"
      />

      <SupportMessageForm
        placeholder="Reply to the customer…"
        sending={reply.isPending}
        onSend={(message, clear) =>
          reply.mutate({ ...message, status }, { onSuccess: () => { clear(); setStatus(undefined); } })}
        actions={
          <Select value={status ?? supportCase.status} onValueChange={(v) => setStatus(v as SupportStatus)}>
            <SelectTrigger className="w-44">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {STATUSES.map((s) => <SelectItem key={s} value={s}>{SUPPORT_STATUS_LABELS[s]}</SelectItem>)}
            </SelectContent>
          </Select>
        }
      />
    </div>
  );
}
