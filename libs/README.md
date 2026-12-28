# Foundation libraries

Each feature is one library for the backend and one for the frontend. A site installs only what it needs.

| Feature | Backend (`io.github.yashdahat.foundation`) | Frontend (`@yashdahat/…`) |
|---|---|---|
| Shared base, always present | `foundation-core-api` | `foundation-web-core`, `foundation-ui` |
| Support tickets | `foundation-support` | `foundation-support` |

Nothing is published yet: sites use the copies in this folder.

## Add Support to a site

1. `backend/pom.xml`, between the `foundation modules` comments:

   ```xml
   <dependency>
   	<groupId>io.github.yashdahat.foundation</groupId>
   	<artifactId>foundation-support</artifactId>
   	<version>${foundation.version}</version>
   </dependency>
   ```

2. `frontend/package.json`, then `npm install`:

   ```json
   "@yashdahat/foundation-support": "file:../libs/frontend/support"
   ```

3. `frontend/src/modules.ts`:

   ```ts
   import { supportModule } from '@yashdahat/foundation-support';

   const modules: FoundationModule[] = [supportModule];
   ```

The pages, menu links, endpoints and tables appear on the next start. Tickets from the old built-in Support are kept.
To remove the feature, undo the three edits. Its tables stay in the database.

## Change it without editing the library

- **A business rule:** add a bean that implements `SupportPolicy` and override one method.
- **Notifications:** add a bean that implements `SupportNotifications`.
- **Where staff emails go:** set `foundation.support.staff-email` (otherwise `admin.email` is used).
- **A page or menu link:** `customizeModule(supportModule, { pages: { support: MyPage }, links: { 'support-link': { label: 'Help' } } })`.

`samples/site-with-support` does the rule, the page and the link.

## Build and test

The base project needs the libraries built first. The `Dockerfile` does this by itself.

```bash
cd libs/backend && mvn install
```

```bash
cd libs/frontend && npm ci && npm run build && npm test
```

```bash
cd frontend && npm ci && npm run build && npm test
```

After changing a frontend library, rebuild it and refresh the installed copy with
`cd frontend && rm -rf node_modules/@yashdahat && npm install`. Java 17 and Node 20 or newer are needed.

To try the sample site:

```bash
samples/site-with-support/assemble.sh /tmp/sample-site
```

## Rules for a new library

- One feature. It uses `core-api` / `web-core` / `ui` and other features' public interfaces, never site code.
- Backend parts are beans in an auto-configuration, marked `@ConditionalOnMissingBean` so a site can replace them.
- It brings its own database scripts through `ModuleMigration`. Released scripts are never edited, only added to.
- It declares who may call its admin endpoints through `AccessRules`.
