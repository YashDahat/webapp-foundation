import { cn } from '@yashdahat/foundation-ui';
import type { SupportAuthor, SupportMessageDto } from '../logic/index.js';
import { SupportAttachmentThumbs } from './SupportAttachmentInput.js';

interface SupportConversationProps {
  messages: SupportMessageDto[];
  /** Whose screen this is: their own messages are on the right. */
  viewer: SupportAuthor;
  /** Names shown above the messages. */
  names?: Partial<Record<SupportAuthor, string>>;
  className?: string;
}

export function SupportConversation({ messages, viewer, names, className }: SupportConversationProps) {
  const nameOf = (author: SupportAuthor) =>
    names?.[author] ?? (author === viewer ? 'You' : author === 'STAFF' ? 'Support' : 'Customer');

  if (messages.length === 0) return <p className="text-sm text-muted-foreground">No messages yet.</p>;
  return (
    <div className={cn('max-h-[420px] space-y-3 overflow-y-auto pr-1', className)}>
      {messages.map((m) => {
        const own = m.author === viewer;
        return (
          <div key={m.id} className={`flex ${own ? 'justify-end' : 'justify-start'}`}>
            <div className={`max-w-[80%] rounded-lg px-3 py-2 text-sm ${own ? 'bg-primary text-primary-foreground' : 'bg-muted'}`}>
              <div className="mb-0.5 text-xs opacity-70">{nameOf(m.author)} · {new Date(m.createdAt).toLocaleString()}</div>
              <div className="whitespace-pre-wrap">{m.body}</div>
              <SupportAttachmentThumbs attachments={m.attachments} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
