import { useState } from 'react';
import { useMyCases, useOpenCase } from '@yashdahat/foundation-support/logic';
import { SupportStatusBadge } from '@yashdahat/foundation-support/blocks';
import { Button } from '@/components/ui/button';
import { Textarea } from '@/components/ui/textarea';

/** This site's own support page: one box instead of a form. Data and requests come from the library. */
export default function HelpPage() {
  const { data: cases = [] } = useMyCases();
  const open = useOpenCase();
  const [message, setMessage] = useState('');

  const send = (e: React.FormEvent) => {
    e.preventDefault();
    open.mutate({ subject: message.trim().slice(0, 60), message: message.trim() }, { onSuccess: () => setMessage('') });
  };

  return (
    <div className="page page--narrow space-y-6">
      <h1 className="text-2xl font-bold">How can we help?</h1>
      <form onSubmit={send} className="space-y-3">
        <Textarea aria-label="Your question" rows={4} value={message} onChange={(e) => setMessage(e.target.value)} />
        <Button type="submit" disabled={open.isPending || !message.trim()}>Ask</Button>
      </form>
      <ul className="space-y-2">
        {cases.map((c) => (
          <li key={c.id} className="flex items-center justify-between rounded-md border p-3 text-sm">
            #{c.id} · {c.subject} <SupportStatusBadge status={c.status} />
          </li>
        ))}
      </ul>
    </div>
  );
}
