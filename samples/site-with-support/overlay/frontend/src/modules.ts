// The feature libraries this site uses. This one adds support, with its own page and menu label.
import { customizeModule, type FoundationModule } from '@yashdahat/foundation-web-core';
import { supportModule } from '@yashdahat/foundation-support';
import HelpPage from '@/site/HelpPage';

const modules: FoundationModule[] = [
  customizeModule(supportModule, {
    pages: { support: HelpPage },
    links: { 'support-link': { label: 'Help' } },
  }),
];

export default modules;
