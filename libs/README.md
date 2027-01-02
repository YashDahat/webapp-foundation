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
- **How staff or customers are told about messages:** add a `SupportStaffNotifier` or `SupportCustomerNotifier` bean. Each has one method.
- **Where staff emails go:** set `foundation.support.staff-email` (otherwise `admin.email` is used).
- **A page or menu link:** `customizeModule(supportModule, { pages: { support: MyPage }, links: { 'support-link': { label: 'Help' } } })`.
- **Your own page design:** build it from `@yashdahat/foundation-support/blocks`, with data from `@yashdahat/foundation-support/logic`.

`samples/site-with-support` does the rule, the page and the link. Everything a library offers is listed in its
`foundation.json`, for example `libs/frontend/support/foundation.json`. That file is written for Claude.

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

After changing a frontend library, build it and install it again by name. A plain `npm install` keeps the old copy:

```bash
cd frontend && npm install @yashdahat/foundation-web-core@file:../libs/frontend/web-core @yashdahat/foundation-ui@file:../libs/frontend/ui
```

Java 17 and Node 20 or newer are needed.

To try the sample site:

```bash
samples/site-with-support/assemble.sh /tmp/sample-site
```

## Rules for a new library

These are checked by the tests. Breaking one fails the build.

| Rule | Where it is checked |
|---|---|
| One feature: it uses `core-api` / `web-core` / `ui` and other libraries' `api`, never site code | `LibraryRules`, `library-rules/` |
| Only the `api` package is public, and it does not expose the inside | `LibraryRules` |
| Small interfaces: an `@ExtensionPoint` has at most one method the site must write | `LibraryRules` |
| Everything behind a public interface can be replaced (`@ConditionalOnMissingBean`) | `LibraryRules` |
| Frontend layers: `logic` has no UI, `blocks` do not use `pages` | `library-rules/` |
| `foundation.json` names match the code exactly | both |
| A site does not copy or bypass a library | `foundation-check`, at the start of every site's `npm run build` |

Frontend libraries are found automatically. A backend library needs one test like `SupportLibraryTest`.

Not checked automatically:

- Database scripts come through `ModuleMigration`. Released scripts are never edited, only added to.
- Admin endpoints are protected through `AccessRules`. Test this as `SupportModuleTest` does.
- Each extension point gets a test with a site that implements only that one, as in `SupportExtensionTest`.
- Add an extension point when a real site needs it, not in advance.
