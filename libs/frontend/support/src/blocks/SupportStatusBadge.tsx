import { Badge } from '@yashdahat/foundation-ui';
import { SUPPORT_STATUS_LABELS, type SupportStatus } from '../logic/index.js';

export function SupportStatusBadge({ status, className }: { status: SupportStatus; className?: string }) {
  return <Badge variant="secondary" className={className}>{SUPPORT_STATUS_LABELS[status] ?? status}</Badge>;
}
