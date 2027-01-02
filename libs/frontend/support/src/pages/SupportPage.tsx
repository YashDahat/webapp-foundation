import { useState } from 'react';
import { Card, CardContent, CardHeader, CardTitle, Input } from '@yashdahat/foundation-ui';
import { SupportConversation, SupportMessageForm, SupportStatusBadge } from '../blocks/index.js';
import { useMyCases, useOpenCase, usePostMessage, useSupportThread, type SupportCaseDto } from '../logic/index.js';

/** Ready-made customer page: open a ticket, list your own tickets, and exchange messages in a thread. */
export default function SupportPage() {
  const { data: cases, isLoading } = useMyCases();
  const [selectedId, setSelectedId] = useState<number | null>(null);

  return (
    <div className="page">
      <h1 className="mb-6 text-2xl font-bold">Support</h1>
      <div className="grid gap-6 md:grid-cols-[minmax(0,1fr)_minmax(0,1.4fr)]">
        <div className="space-y-6">
          <NewCase onCreated={setSelectedId} />
          <Card>
            <CardHeader>
              <CardTitle className="text-base">Your requests</CardTitle>
            </CardHeader>
            <CardContent className="space-y-2">
              {isLoading ? (
                <p className="text-sm text-muted-foreground">Loading…</p>
              ) : cases && cases.length > 0 ? (
                cases.map((c) => <CaseRow key={c.id} c={c} active={c.id === selectedId} onClick={() => setSelectedId(c.id)} />)
              ) : (
                <p className="text-sm text-muted-foreground">No requests yet.</p>
              )}
            </CardContent>
          </Card>
        </div>
        <div>{selectedId != null ? <Thread key={selectedId} caseId={selectedId} /> : <EmptyThread />}</div>
      </div>
    </div>
  );
}

function CaseRow({ c, active, onClick }: { c: SupportCaseDto; active: boolean; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex w-full items-center justify-between rounded-md border px-3 py-2 text-left text-sm hover:bg-muted ${active ? 'border-primary bg-muted' : ''}`}
    >
      <span className="truncate pr-2">#{c.id} · {c.subject}</span>
      <SupportStatusBadge status={c.status} />
    </button>
  );
}

function NewCase({ onCreated }: { onCreated: (id: number) => void }) {
  const [subject, setSubject] = useState('');
  const open = useOpenCase();

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">New request</CardTitle>
      </CardHeader>
      <CardContent>
        <SupportMessageForm
          before={<Input placeholder="Subject" value={subject} onChange={(e) => setSubject(e.target.value)} />}
          placeholder="How can we help?"
          rows={4}
          sendLabel="Submit request"
          sendingLabel="Submitting…"
          ready={subject.trim() !== ''}
          sending={open.isPending}
          onSend={({ body, attachments }, clear) =>
            open.mutate({ subject: subject.trim(), message: body, attachments }, {
              onSuccess: (created) => {
                clear();
                setSubject('');
                onCreated(created.id);
              },
            })}
        />
      </CardContent>
    </Card>
  );
}

function Thread({ caseId }: { caseId: number }) {
  const { data: thread, isLoading } = useSupportThread(caseId);
  const post = usePostMessage(caseId);

  if (isLoading || !thread) {
    return (
      <Card>
        <CardContent className="py-8 text-sm text-muted-foreground">Loading thread…</CardContent>
      </Card>
    );
  }
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-base">
          #{thread.supportCase.id} · {thread.supportCase.subject}
          <SupportStatusBadge status={thread.supportCase.status} className="ml-2" />
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-4">
        <SupportConversation messages={thread.messages} viewer="CUSTOMER" />
        <SupportMessageForm sending={post.isPending} onSend={(message, clear) => post.mutate(message, { onSuccess: clear })} />
      </CardContent>
    </Card>
  );
}

function EmptyThread() {
  return (
    <Card>
      <CardContent className="py-12 text-center text-sm text-muted-foreground">
        Select a request to view the conversation, or submit a new one.
      </CardContent>
    </Card>
  );
}
