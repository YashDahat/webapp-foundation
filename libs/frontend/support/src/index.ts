import { lazy } from 'react';
import { LifeBuoy } from 'lucide-react';
import { defineModule } from '@yashdahat/foundation-web-core';

/** Add this to the site's `src/modules.ts`. Needs the backend library `foundation-support`. */
export const supportModule = defineModule({
  id: 'support',
  pages: [{ id: 'support', path: '/support', component: lazy(() => import('./SupportPage.js')), access: 'user' }],
  adminPages: [{ id: 'admin-support', path: 'support', component: lazy(() => import('./AdminSupportPage.js')) }],
  links: [{ id: 'support-link', label: 'Support', href: '/support' }],
  adminLinks: [{ id: 'admin-support-link', label: 'Support', href: '/admin/support', icon: LifeBuoy, order: 115 }],
});

// Building blocks for a site that writes its own support page.
export * from './supportHooks.js';
export { supportService } from './supportService.js';
export { SupportAttachmentInput, SupportAttachmentThumbs } from './SupportAttachmentInput.js';
export type * from './types.js';
