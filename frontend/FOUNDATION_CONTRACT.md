# Foundation Frontend Contract (FENCED — ground truth)

These modules already exist in the workspace and are **fenced** — never re-declare, re-implement,
or edit them. Import from the exact paths below and match every signature, field, param, and
`| null` vs optional `?` **exactly**. Guessing these shapes is the #1 source of build failures.

---

## Prebuilt pages & routes (foundation-owned — do NOT rebuild)

These pages already exist and are already wired into the router. Never re-create the page file,
re-add its `<Route>`, or build a duplicate (e.g. your own login form or header cart button). Link to
them and, where noted, add your business content on top.

| Route | Page file | Gate | Notes |
|---|---|---|---|
| `/login` | `pages/LoginPage.tsx` | public | Prebuilt auth form. Link via `/login`; header `showAuth` already does. |
| `/signup` | `pages/SignupPage.tsx` | public | Prebuilt register form (role `USER`, auto-login). Link via `/signup`. |
| `/cart` | `pages/CartPage.tsx` | public | Cart view; header cart button links here. Build add-to-cart controls on your product pages. |
| `/checkout` | `pages/CheckoutPage.tsx` | `RequireAuth` | Working final-step checkout (see Checkout section) — usable **as-is**. |
| `/gallery` | `pages/GalleryPage.tsx` | public | Public gallery view over the media library. |
| `/products` · `/products/:slug` | `pages/ProductsPage.tsx` · `ProductDetailPage.tsx` | public | Default catalog grid + detail (variants, special features, Similar/Frequently-bought widgets, product reviews). |
| `/events` · `/events/:slug` | `pages/EventsPage.tsx` · `EventDetailPage.tsx` | public | Events grid + poster/sign-up detail (guest count or ticket tiers → cart → checkout). See "Events". |
| `/branches` | `pages/BranchesPage.tsx` | public | Outlet picker (also the header branch picker). |
| `/orders` · `/orders/:id` | `pages/OrdersPage.tsx` · `OrderDetailPage.tsx` | `RequireAuth` | Order history + detail (cancel w/ refund preview, feedback form). |
| `/admin/media` | `pages/admin/AdminMediaPage.tsx` | `RequireAdmin` | Media library admin. |
| `/admin/products` · `/admin/recommendations` | — | `RequireAdmin` | Catalog + recommendation admin (grids + bulk upload). |
| `/admin/events` | `pages/admin/AdminEventsPage.tsx` | `RequireAdmin` | Events admin (grid + schedule/venue/capacity/tiers + bulk upload). |
| `/admin/orders` | `pages/admin/OrderBoardPage.tsx` | board shell + `RequireAdmin` | **Order board** — admin kanban over the order spine (replaces the old grid). STAFF-accessible. See "Order board". |
| `/admin/order-archive` | `pages/admin/AdminOrdersArchivePage.tsx` | `RequireAdmin` | **All orders** — flat cross-sprint / cross-workflow record (AdminDataGrid). ADMIN-only; reached via the board's "All orders" button (not the left nav), with "Back to board" to return. See "Order board". |
| `/admin/workflow` · `/admin/connectors` | — | `RequireAdmin` | The workflow builder (React Flow diagram) + connector toggles. |
| `/admin/branches` · `/admin/feedback` | — | `RequireAdmin` | Branch admin (+ bulk) · read-only feedback grid. |
| `/admin/reviews` | `pages/admin/AdminReviewsPage.tsx` | `RequireAdmin` | Product-review moderation grid (delete; no bulk). |
| `/admin/analytics` | `pages/admin/AdminAnalyticsPage.tsx` | `RequireAdmin` | Business-analytics dashboard (orders-derived KPIs, weekday-aware targets, projection, attention list) + end-of-day log (COGS/expenses/complaints). See "Analytics". |

`LoginPage`/`SignupPage`/`CartPage`/`GalleryPage`/`AdminMediaPage` are **fenced** — do not edit them.
`CheckoutPage` is foundation-provided but **replaceable**: keep it as-is for a simple flow, or replace
that one file with a richer checkout that still uses `useCart()`/`useCheckout()` (see Checkout section).

## Layout & spacing — `src/index.css` tokens + page classes (FENCED)

One layout system for every screen, from a 6" phone to a 50" TV. Header, footer, admin and every page share
the same left/right gutters and max width, so edges line up everywhere. **Never** hand-roll page frames with
`mx-auto max-w-* px-4 py-*`; use these classes (and change the tokens, not the pages, to retune):

| Class | Use for | Width |
|---|---|---|
| `site-container` | any full-width band's inner wrapper (hero, section bands, header/footer already use it) | up to `--page-max` (105rem) + gutters |
| `page` | the outer wrapper of a page (adds `--page-y` top/bottom padding) | same as `site-container` |
| `page page--narrow` | task flows: cart, checkout, orders, account, booking forms | `--page-narrow` (64rem) |
| `page page--text` | long reading: terms, policies, story text | `--page-text` (46rem) |
| `page page--form` | one small form: login, signup, reset | `--page-form` (28rem) |
| `section` | vertical rhythm between big home-page sections | `--section-y` padding |

Tokens (in `:root`): `--page-gutter` (clamp 1rem–4rem), `--page-max`, `--page-narrow`, `--page-text`, `--page-form`,
`--page-y`, `--section-y`. Tailwind exposes them as `max-w-page`, `max-w-page-narrow`, `max-w-page-text`,
`max-w-page-form`, `px-gutter`, `py-page-y`, `py-section-y`. Full-bleed bands: put the background on a
full-width element and a `site-container` inside it. Above 1600px wide the root font size scales from 16px to
20px, so rem-based UI grows on TVs; card grids add columns at `2xl` (e.g. `2xl:grid-cols-5`) rather than
growing cards. Never add horizontal page scroll.

## App shell — `src/App.tsx`, `src/AppRoutes.tsx`, `src/AppProviders.tsx` (FENCED — auto-derived)

**Never write, edit, or plan `App.tsx`, `AppRoutes.tsx`, or `AppProviders.tsx`.** `App.tsx` is a frozen
shell that mounts the provider tree (`QueryClientProvider` → `AuthProvider` → `CartProvider` →
`BrowserRouter`) around `<AppRoutes/>`. The **route table lives in `AppRoutes.tsx`, which the pipeline
DERIVES from your page plan at build time** — every page you plan with a route is added automatically,
public pages are wrapped in `SiteLayout`, admin pages in `AdminLayout`, and `/login` `/signup` `/cart`
`/checkout` `/gallery` `/admin/media` are always present. Providers you discover are injected into the
derived `AppProviders.tsx`. Just build your page components and give each a route in the plan — do NOT
hand-write routing, `<BrowserRouter>`, or the provider tree anywhere. The global `<Toaster/>` is already
mounted in this shell (see "Toasts & API feedback") — do not mount another.

## Auth — `@/hooks/useAuth`, `@/context/AuthContext`

```ts
useAuth(): {
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;                                     // NOT `loading`
  user: AuthUser | null;                                  // guard for null
  login: (username: string, password: string) => Promise<LoginResult>;  // TWO string args; username = email OR phone
  verifyTwoFactor: (challengeId: string, code: string) => Promise<void>;  // finishes 2FA login, persists JWT
  verifySignup: (challengeId: string, code: string) => Promise<void>;     // finishes signup email-verification, persists JWT
  enableTwoFactor: () => Promise<void>;                   // current user opts into email-OTP 2FA
  disableTwoFactor: () => Promise<void>;
  changePassword: (currentPassword: string, newPassword: string) => Promise<void>;  // authenticated
  register: (details: RegisterRequest) => Promise<LoginResult>;   // ONE object arg; creates an UNVERIFIED USER (returns a verification challenge)
  logout: () => void;
}

export interface AuthUser { username: string; role: string }  // role is "SUPER_ADMIN" | "ADMIN" | "STAFF" | "USER" (a string); import it from '@/context/AuthContext' — do NOT redeclare
export interface LoginResult { twoFactorRequired: boolean; verificationRequired: boolean; challengeId?: string }  // from '@/context/AuthContext'
// RegisterRequest is imported from '@/types/auth':
type RegisterRequest = { firstName: string; lastName: string; email: string; phone: string; password: string };
```

**Signup + 2FA + reset (already wired in the PREBUILT Login/Signup/Account pages):**
- `register()` creates an UNVERIFIED account and returns `{ verificationRequired: true, challengeId }` (a
  6-digit OTP is emailed). Collect the code and call `verifySignup(challengeId, code)` to activate + persist the JWT.
- `login()` returns `LoginResult`: `twoFactorRequired` → `verifyTwoFactor(challengeId, code)`;
  `verificationRequired` (unverified account) → `verifySignup(...)`; otherwise already logged in.
- Password: `changePassword(current, next)` (Account page); forgot/reset via `authService.forgotPassword(email)`
  and `authService.resetPassword({ token, newPassword })` — prebuilt pages `/forgot-password`, `/reset-password`.
- **Admin users** (SUPER_ADMIN/ADMIN): `import { userService } from '@/services/userService'` — `list()`,
  `changeRole(id, role)`, `remove(id)` (SUPER_ADMIN only), `bulkUpload(file)`; page `/admin/users`. `RequireAdmin`
  admits both ADMIN and SUPER_ADMIN.
- **STAFF** is a restricted role below ADMIN: it may use **only the order board** (`/admin/orders`) — advance a
  ticket's stage, block/resume, nothing else. `RequireAdmin` bounces STAFF to `/admin/orders`; the board shell is
  gated by `@/components/RequireBoardAccess` (admits ADMIN/SUPER_ADMIN/**STAFF**), and `AdminLayout` collapses its
  nav to just the board for STAFF. See the Order board section under "Orders & checkout".

Gotchas (each was a real failure this run):
- Use `isLoading`, **never** `loading`.
- `user.role` is a **single string**, **not** `user.roles` (no array).
- There is **no** `user.email` and **no** `user.name`; the only fields are `username` and `role`.
- `login` takes `(username, password)` — the first arg is the login identifier, **email OR phone**. Label the login field "Email or phone".
- `register` takes a **single object** `{ firstName, lastName, email, phone, password }` — NOT positional args. `phone` is REQUIRED (India-first primary contact) and must be unique; email + phone are both unique. Signup always yields role `USER` and auto-logs in; do not build your own `/register` call.
- **Login and Signup pages are PREBUILT** at `/login` and `/signup` (foundation-owned `pages/LoginPage.tsx` + `pages/SignupPage.tsx`, auto-routed by the route registry). Do NOT build your own — link to them (`ROUTES.LOGIN` / `ROUTES.SIGNUP`, or `/login` / `/signup`). The site header's `showAuth` already links to `/login`.
- **Guest checkout = login-first, cart preserved.** Wrap any page that requires a logged-in user in the foundation `RequireAuth` component (`@/components/RequireAuth`): `<Route path="/checkout" element={<RequireAuth><CheckoutPage/></RequireAuth>} />`. A guest is sent to `/login?redirect=<path>` and returns to that page after logging in/signing up. The cart persists to localStorage, so nothing is lost across the round-trip — do not try to stash the cart yourself.
- **Identity is server-derived — never send a user id/email from the client.** For "the current user's" data, the frontend sends only the payload (e.g. the cart); the backend resolves the user from the JWT and links rows by `Integer userId`. Don't put `userId`/`userEmail` in request bodies or paths, and don't read the user from `localStorage`/token — use `useAuth()`.
- `<AuthProvider>` is already mounted at the app root — do not add another.
- Sessions persist: the JWT lives in `localStorage` and is valid for 7 days (`JWT_EXPIRATION_MS`), so a user stays logged in across tabs and browser restarts. Do not shorten it or add your own session storage.

## Cart — `@/cart` (also re-exported from `@/context/CartContext`)

```ts
useCart(): {
  cartItems: CartItem[];
  addItem: (item: Omit<CartItem, 'quantity'>, quantity?: number) => void;
  removeItem: (id: CartItem['id'], variantKey?: string) => void;
  setItemQuantity: (id: CartItem['id'], quantity: number, variantKey?: string) => void;
  clearCart: () => void;
  totals: CartTotals;
  cartCount: number;
}

interface CartItem   { id: string | number; name: string; unitPrice: number; quantity: number;
                       imageUrl?: string | null; variantKey?: string; metadata?: Record<string, unknown> }
interface CartTotals { subtotal: number; adjustments: { id: string; label: string; amount: number }[]; total: number }
```
The cart is **headless** for product/add-to-cart UI — build add-to-cart buttons on your pages with `useCart()`.
But the **cart entry point is PREBUILT and global**: the site header shows a cart button (icon + item-count
badge, `SiteHeaderProps.showCart`, default true) that links to the prebuilt **`/cart`** page (`pages/CartPage.tsx`,
public — a guest can view it). "Proceed to checkout" there goes to `/checkout` (RequireAuth-gated). Do NOT add
your own header cart button or `/cart` page; do build the add-to-cart controls on product/menu pages.

## Checkout — `@/cart/useCheckout` (also re-exported from `@/context/CheckoutContext`)

```ts
useCheckout(steps: CheckoutStep[]): CheckoutController     // REQUIRES a steps[] argument

interface CheckoutStep       { id: string; label: string; validate?: () => boolean | string }
interface CheckoutController  { steps: CheckoutStep[]; current: CheckoutStep | undefined; index: number;
                                isFirst: boolean; isLast: boolean; error: string | null; progress: number;
                                next: () => boolean; back: () => void; goTo: (id: string) => void }
```
Gotcha: `useCheckout()` with no argument is a type error — always pass the ordered `steps` array.

**A working checkout page is PREBUILT** at `/checkout` (`pages/CheckoutPage.tsx`, `RequireAuth`-gated,
auto-routed). It renders the cart line items, the total, and a "Place order" button (clears the cart),
and shows the logged-in user from `useAuth()`. Use it **as-is** as the final step of a simple flow —
"Proceed to checkout" on `/cart` already links here. Only if the business needs a richer flow (address,
delivery slot, payment) do you replace that one page file with your own, still driving it via
`useCheckout(steps)` and sending **only the cart** to the server (the user is derived from the JWT —
never send a user id/email; orders link by `Integer userId`).

## API client — `@/api/client`

```ts
import apiClient from '@/api/client';   // default export; an axios instance
// apiClient.get / .post / .put / .delete — baseURL is ''; the JWT Bearer token is attached automatically.
// A response interceptor auto-toasts (toast.error) on ANY failed request — see "Toasts & API feedback".
```
Do not create another axios instance and do not manually set the Authorization header.

## Toasts & API feedback

Toasts are **global** and mounted once at the app root (`<Toaster/>` in the fenced `App.tsx`) — never
mount another `<Toaster/>`. `import { toast } from 'sonner'` for ad-hoc toasts.

```ts
import { withToast } from '@/lib/apiToast';
// Success feedback on a mutation — wraps the call, shows ONE toast.success on resolve:
await withToast(fooService.save(payload), 'Saved');   // errors already toasted by the interceptor
```

**Rule — every API call surfaces a toast.**
- **Failures auto-toast.** The `apiClient` response interceptor shows a single `toast.error` for any
  failed request. Do **NOT** add manual `toast.error` after a caught request error — it double-toasts.
- **Successes on mutations** use `withToast(promise, 'message')`. Reads (list/detail queries) don't toast.

## Feature libraries — `src/modules.ts`, `@yashdahat/foundation-*`

`src/modules.ts` lists the feature libraries this site uses. It is the site's own file: **edit it freely**. Pages,
menu links and admin links of a listed module appear automatically; an empty list means none.
`libs/README.md` says how to add one. **Support is a library and is OFF by default.**

```ts
import { customizeModule, defineModule, type FoundationModule } from '@yashdahat/foundation-web-core';
import { supportModule } from '@yashdahat/foundation-support';

defineModule({ id, pages?, adminPages?, links?, adminLinks?, slots? })     // a site can add its own pages and links this way too
customizeModule(module, {
  pages?: Record<pageId, Component | false>,                               // replace or remove a page
  links?: Record<linkId, { label?: string; order?: number } | false>,      // rename, move or hide a link
})
interface ModulePage { id: string; path: string; component: ComponentType; access?: 'public' | 'user' }  // adminPages: path relative to /admin, always ADMIN
interface ModuleLink { id: string; label: string; href: string; order?: number }   // adminLinks also need `icon`
// slots filled by the header: 'header.actions' (desktop buttons), 'header.menu' (mobile menu)
```

Every feature library has three layers, and a `foundation.json` that lists them in full:

| Import from | Contains | Rule |
|---|---|---|
| `…/logic` | hooks, requests, types | **Always use it.** Never call the library's endpoints or rewrite its hooks |
| `…/blocks` | components in the site's colours | Use them to design your own pages |
| the package itself | the module with ready-made pages | Keep, replace or remove its customer pages freely; keep its admin pages |

`supportModule` ids — pages: `support` (`/support`), `admin-support` (`/admin/support`); links: `support-link`,
`admin-support-link`. `@yashdahat/foundation-support/logic`: `useMyCases`, `useSupportThread`, `useOpenCase`,
`usePostMessage`, `useAllSupportCases`, `useAdminSupportThread`, `useAdminReply`, `supportService`,
`SUPPORT_STATUS_LABELS`, the DTO types. `@yashdahat/foundation-support/blocks`:

```tsx
<SupportStatusBadge status={c.status} />
<SupportConversation messages={thread.messages} viewer="CUSTOMER" names={{ STAFF: 'Anand' }} />
<SupportMessageForm sending={post.isPending} onSend={({ body, attachments }, clear) => post.mutate({ body, attachments }, { onSuccess: clear })} />
<SupportAttachmentInput value={urls} onChange={setUrls} /> <SupportAttachmentThumbs attachments={urls} />
```

`npm run build` starts with `foundation-check`, which fails if the site copies or bypasses an installed library. If a
library cannot be extended the way the site needs, report the missing extension point; do not copy the library.

`src/host.ts` gives libraries this site's API client and success toast. Do not call `configureHost` again.
`@/components/ui/{badge,button,card,dialog,dropdown-menu,input,select,textarea}`, `@/lib/utils`,
`@/components/admin/AdminDataGrid` and `RowActionsCell` re-export `@yashdahat/foundation-ui`; keep using the `@/…` paths.

## Admin logs — `@/services/auditService` (ADMIN ONLY, read-only)

User-activity audit logging ships PREBUILT. Admins view it at `/admin/logs` (an `AdminDataGrid` over the
`audit_log` table). The backend auto-records auth + admin actions; do NOT rebuild the service/page.

```ts
import { auditService } from '@/services/auditService';
import type { AuditEventDto } from '@/types/audit';
auditService.list({ action?, actorEmail?, limit? }): Promise<AuditEventDto[]>   // GET /api/v1/admin/audit
interface AuditEventDto { id: number; createdAt: string; userId: number | null; actorEmail: string | null;
  actorRole: string | null; action: string; outcome: string | null; targetType: string | null;
  targetId: string | null; ipAddress: string | null; requestId: string | null; detail: string | null }
```

Operational dashboards live in **Grafana** (`http://localhost:3000`, Loki datasource) — not in the app.

## Bulk upload — `@/components/admin/BulkUploadDialog` (ADMIN ONLY, COMPULSORY)

**Every admin entity list page MUST include a `BulkUploadDialog`** (paired with the backend
`POST /api/v1/admin/<resource>/bulk-upload`). The dialog downloads a CSV template, accepts a
`.csv`/`.xlsx` file, calls the injected `onUpload` fn, and renders the `BulkUploadResult` summary.

```tsx
import { BulkUploadDialog } from '@/components/admin/BulkUploadDialog';
import type { BulkUploadResult } from '@/types/bulkUpload';

<BulkUploadDialog
  title="Bulk upload products"
  columns={['name', 'price', 'stock']}         // template headers (match backend expected keys)
  sampleRow={['Widget', '199', '10']}          // optional example row in the template
  templateName="products-template.csv"
  onUpload={(file) => productService.bulkUpload(file)}   // returns Promise<BulkUploadResult>
/>

interface BulkUploadResult { created: number; skipped: number; failed: number;
                             errors: { row: number; message: string }[] }
```

Failed uploads auto-toast via the apiClient interceptor; the dialog toasts the success/partial summary
(don't add your own `toast.error`). Send the file as multipart `file` (`FormData`) in your service call.

## Admin data grid — `@/components/admin/AdminDataGrid` (ADMIN ONLY)

**All admin tables use `AdminDataGrid` (ag-grid).** ag-grid is **admin-only** — do NOT use it on public
pages (keep shadcn `Table` / native there). Pass columns as ag-grid `ColDef[]`; row actions collapse
into a right-pinned kebab (⋮) menu. Floating text filters, sorting, and pagination (`[10,20,50]`) are on
by default.

```tsx
import { AdminDataGrid } from '@/components/admin/AdminDataGrid';
import { type RowAction } from '@/components/admin/RowActionsCell';
import type { ColDef } from 'ag-grid-community';   // column defs
// import type { CustomCellRendererProps } from 'ag-grid-react';   // for custom cellRenderer components

<AdminDataGrid<Foo>
  rowData={foos}
  columnDefs={[{ field: 'name', headerName: 'Name' }, { field: 'price' }] as ColDef<Foo>[]}
  actions={[
    { label: 'Edit', icon: Pencil, onClick: (row) => openEdit(row) },
    { label: 'Delete', icon: Trash2, danger: true, onClick: (row) => remove(row), hidden: (row) => row.locked },
  ] as RowAction<Foo>[]}
  pagination pageSize={10} emptyMessage="No records found."
/>

// icon is an optional lucide icon component shown before the action label in the (⋮) menu.
interface RowAction<T> { label: string; onClick: (row: T) => void; icon?: LucideIcon; danger?: boolean; hidden?: (row: T) => boolean }
// Props: rowData: T[]; columnDefs: ColDef<T>[]; actions?; pagination?=true; pageSize?=10;
//        rowHeight?; height?='calc(100vh - 220px)'; emptyMessage?; testId?
```

## Admin form panel — `@/components/admin/StepperSheet` (ADMIN ONLY)

**Admin create/edit forms render in a right-side `StepperSheet`, not a `Dialog`.** Split the form into
logical steps; a vertical `Stepper` on the left navigates them (free navigation — any step is clickable).
Keep your own form state (`useState`) and `canSave`/`onSave` as before — `StepperSheet` only owns the
panel chrome + active-step switching. Build the step content from the same fields you'd put in a dialog.
(Trivial single-field actions can use a plain `Sheet` instead of a stepper.)

```tsx
import { StepperSheet, type WizardStep } from '@/components/admin/StepperSheet';
import { Stepper, type Step } from '@/components/admin/Stepper';   // the left rail, reusable on its own

const steps: WizardStep[] = form ? [
  { id: 'details', title: 'Details', description: 'Name & price',
    error: form.name.trim() === '', complete: form.name.trim() !== '',
    content: (<>/* fields for this step */</>) },
  { id: 'media', title: 'Media', content: (<>/* … */</>) },
] : [];

<StepperSheet
  open={form != null} onOpenChange={(next) => !next && setForm(null)}
  title={form?.id == null ? 'New product' : `Edit — ${form?.name}`}
  steps={steps} canSave={canSave} saving={saving} onSave={save}
/>

interface Step       { id: string; title: string; description?: string; complete?: boolean; error?: boolean }
interface WizardStep extends Step { content: ReactNode }
// StepperSheet props: open; onOpenChange; title; description?; steps: WizardStep[];
//                     canSave; saving?; saveLabel?='Save'; onSave
// Stepper props:      steps: Step[]; active: number; onStepClick: (i:number)=>void
```

## Site shell — `@/shell`

```ts
import { SiteLayout, SiteHeader, SiteFooter } from '@/shell';
import type { SiteConfig, SiteHeaderProps, SiteFooterProps, NavLink, SocialLink } from '@/shell';

// SiteLayout wraps PUBLIC pages; admin pages use <AdminLayout> (never nest the two).
<SiteLayout config={siteConfig}> ...page content... </SiteLayout>

interface SiteConfig      { header: SiteHeaderProps; footer: SiteFooterProps }
interface NavLink         { label: string; href: string; external?: boolean }
interface SocialLink      { platform: 'facebook'|'instagram'|'twitter'|'youtube'|'whatsapp'|'linkedin'; url: string }
interface SiteHeaderProps { brandName: string; logoUrl?: string | null; navLinks: NavLink[];
                            ctaButton?: { label: string; href: string } | null; showAuth?: boolean;
                            showCart?: boolean;  // cart icon + item-count badge, links to /cart; default true
                            bgClass?: string; textClass?: string; hoverClass?: string; ctaClass?: string }
interface SiteFooterProps { brandName: string; tagline?: string | null; address?: string | null;
                            phone?: string | null; email?: string | null; openingHours?: string | null;
                            quickLinks?: NavLink[]; socialLinks?: SocialLink[];
                            bgClass?: string; textClass?: string; accentClass?: string }
```
You must generate `src/config/siteConfig.ts` with `export const siteConfig: SiteConfig = { header, footer }`
(named export — import it as `import { siteConfig } from '@/config/siteConfig'`).

`SiteHeader` shows a back-office button automatically (no prop, no config): signed-in **ADMIN / SUPER_ADMIN** get
"Admin dashboard" → `/admin`; **STAFF** get "Order board" → `/admin/orders`; customers and guests see nothing. Do
not add your own admin link to `navLinks`.

The header/footer colour props (`bgClass`/`textClass`/`hoverClass`/`accentClass`/`ctaClass`) default to
semantic theme tokens (`bg-background` / `text-foreground` / `bg-card` / primary accent), so when omitted
the shell follows the app-wide light/dark theme (see "Theming"). Set them to fixed colours
(e.g. `'bg-gray-900'`, `'text-white'`) ONLY for a branded bar that must NOT flip with the theme.

## Theming — light / dark (`@/components/theme/ThemeProvider`, `@/components/theme/ThemeToggle`)

```ts
import { ThemeProvider, useTheme } from '@/components/theme/ThemeProvider'; // ThemeProvider is mounted in App.tsx — do NOT mount again
import { ThemeToggle } from '@/components/theme/ThemeToggle';               // Light/Dark/System switcher (already in SiteHeader + AdminLayout)

const { theme, setTheme, resolvedTheme } = useTheme(); // theme: 'light'|'dark'|'system'; resolvedTheme: 'light'|'dark'
```

The whole app (public **and** admin) is light/dark themeable. `ThemeProvider` (next-themes) toggles the
`dark` class on `<html>`, which drives the CSS-variable palettes in `src/index.css` (`:root` = light,
`.dark` = dark); the choice persists in `localStorage` (`storageKey="theme"`, default `system`). **Build UI
with semantic tokens** (`bg-background`, `text-foreground`, `bg-card`, `text-muted-foreground`,
`bg-primary`, `border-border`, …) so it themes automatically. For unavoidable fixed colours (status
badges, warning banners), add a `dark:` variant. Read/change the theme with `useTheme()`; drop
`<ThemeToggle/>` anywhere you want a switcher. Admin is no longer forced-dark — it follows the toggle.

## Utils — `@/lib/utils`

```ts
import { cn } from '@/lib/utils';     // cn(...inputs: ClassValue[]): string — className merge helper
```

## Media library + gallery — `@/hooks/useMedia`, `@/components/gallery/GallerySection`

ONE media library ships PREBUILT. Admins manage ALL images at `/admin/media` (upload, edit, delete, and
tick "Show in public gallery"). The public gallery is a VIEW over it — there is NO separate admin gallery
page. Do NOT rebuild any of this, re-declare its types, or build your own upload UI/endpoint.

**Show gallery images on the site** (public, read-only):
```ts
import GallerySection from '@/components/gallery/GallerySection';
import { useGallery } from '@/hooks/useGallery';
import type { GalleryItemDto } from '@/types/gallery';

<GallerySection section="WEBSITE" title="Gallery" />   // main site gallery grid
<GallerySection section="EVENT" title="Events" />       // event photos, grouped by eventName
useGallery(section?): { data: GalleryItemDto[] | undefined; isLoading; isError }
type GalleryItemDto = { id: number; url: string; caption: string | null; section: 'WEBSITE'|'EVENT';
                        eventName: string | null; eventDate: string | null; sortOrder: number };
```

**Entity images** (a trainer's photo, a product image): give the entity a plain `photoUrl`/`imageUrl`
string. The admin uploads in the media library, copies the `/api/v1/media/<key>` link, and it's stored
on the entity; render `<img src={entity.photoUrl}>`.
```ts
import { uploadMedia } from '@/services/mediaService';   // { file, label?, showInGallery?, section?, ... } -> MediaAssetDto
type MediaAssetDto = { id: number; url: string; filename: string | null; contentType: string;
                       sizeBytes: number | null; label: string | null; showInGallery: boolean;
                       section: 'WEBSITE'|'EVENT'|null; eventName: string | null; eventDate: string | null;
                       sortOrder: number | null; uploadedAt: string };   // url ready for <img src>
```

**Admin image-picker components** (ADMIN forms only — never on public pages): don't hand-roll a file
input; use these. They upload via the media library and hand back URL(s) for the form field.
```tsx
import ImagePicker from '@/components/admin/ImagePicker';           // single URL — replaces an "image URL" text field
  <ImagePicker value={imageUrl} onChange={(url) => setImageUrl(url)} />   // value: string|null; onChange('' clears)
import MultiImagePicker from '@/components/admin/MultiImagePicker';  // ordered string[] — multiple images per entity
  <MultiImagePicker value={images} onChange={(next) => setImages(next)} />  // upload / pick from library / reorder / remove
```
Entity storing MANY images: keep an ordered `List<String> images` on the backend entity —
`@ElementCollection @CollectionTable(name = "<entity>_images", joinColumns = @JoinColumn(name = "<entity>_id"))`
`@OrderColumn(name = "image_order") @Column(name = "image_url")` — plus an optional `imageUrl` primary/thumbnail.

## Catalog, recommendations & cart binding — `@/types/catalog`, `@/services/productService`, `@/hooks/productHooks`

The commerce spine ships PREBUILT (default `Product` catalog, polymorphic recommendations). Do NOT rebuild the
services/hooks/types or re-declare endpoints. Everything sellable is a `CatalogItemDto` referenced by
`(itemType, itemId)`; a cart line's id is the **composite `${itemType}:${itemId}`** (variants split by `variantKey`).

```ts
import { productService } from '@/services/productService';
import { useProducts, useProduct, useProductBySlug, useAdminProducts,
         useCreateProduct, useUpdateProduct, useDeleteProduct } from '@/hooks/productHooks';
import type { ProductDto, ProductVariantDto, UpsertProductRequest, ProductFilter } from '@/types/product';
// ProductDto/UpsertProductRequest carry `features?: string[]` — highlight bullets shown on the detail page.
import type { CatalogItemDto } from '@/types/catalog';   // { itemType; itemId; name; price; imageUrl?; slug?; detailPath?; category?; active; cartable; workflowCode?; attributes? }

import { recommendationService } from '@/services/recommendationService';
import { useRecommendations, useAdminRecommendations,
         useCreateRecommendation, useUpdateRecommendation, useDeleteRecommendation } from '@/hooks/recommendationHooks';
import type { RecommendationType, RecommendationDto, UpsertRecommendationRequest } from '@/types/recommendation';

// useProducts(filter?: { category?; q?; branchId? }) · useRecommendations(itemType, itemId, type, branchId?) (enabled when itemId != null)
// The "Frequently bought together" (CROSS_SELL) / "Similar products" (UPSELL) widget (works on ANY sellable type):
import RecommendationWidget from '@/components/recommendations/RecommendationWidget';
<RecommendationWidget itemType="PRODUCT" itemId={product.id} type="CROSS_SELL" branchId={selectedBranchId ?? undefined} />
```
Cart add (composite id + metadata so lines merge across grid/detail/widget):
`addItem({ id: \`${itemType}:${itemId}\`, name, unitPrice: price, imageUrl, variantKey, metadata: { itemType, itemId } })`.

## Events — `@/types/event`, `@/services/eventService`, `@/hooks/eventHooks`

The `Event` sellable (`itemType="EVENT"`) ships PREBUILT — a dated, finite-capacity item. Do NOT rebuild the
service/hooks/types. The detail page is an editorial split (brand-colour poster + "Reserve your seat" panel):
a tier-less event picks a guest count, a tiered event picks per-tier quantities; "Sign up" / "Get tickets"
adds EVENT lines to the cart and continues to `/checkout` (the ₹0 path confirms free sign-ups directly).

```ts
import { eventService } from '@/services/eventService';
import { useEvents, useEvent, useEventBySlug, useAdminEvents,
         useCreateEvent, useUpdateEvent, useDeleteEvent } from '@/hooks/eventHooks';
import type { EventDto, EventTierDto, UpsertEventRequest, EventFilter } from '@/types/event';
// EventDto: { id; name; slug; price; startsAt; endsAt?; salesCloseAt?; venueBranchId?; venueName?;
//   capacity?; reserved?; available?; seatsLeft?; onSale; soldOut; tiers: EventTierDto[]; imageUrl?; images?;
//   features?; category?; active; workflowCode? }  — seats-as-stock; tiered = pick a tier on the detail page.
// useEvents(filter?: { category?; q?; branchId? }) — active events, soonest first.
```
Cart add (same composite-id contract as any sellable; a tier is the `variantKey`):
`addItem({ id: \`EVENT:${event.id}\`, name, unitPrice, imageUrl, variantKey: String(tierId), metadata: { itemType: 'EVENT', itemId: event.id } }, qty)`.

## Orders & checkout — `@/services/orderService`, `@/hooks/orderHooks`, `@/types/order`

The order spine ships PREBUILT. **`CheckoutPage` is now the real connector-aware flow** (fulfilment selector,
delivery quote via `POST /checkout/quote`, saved-address picker, Razorpay client flow); still replaceable, still
driven by `useCart()`. Send **only** the cart + selections — identity is server-derived.

```ts
import { orderService } from '@/services/orderService';
import { useMyOrders, useOrder, useCancelOrder,
         useAdminOrders, useAdvanceStage, useAdminCancelOrder, useMarkPaid } from '@/hooks/orderHooks';
import type { OrderDto, PlaceOrderRequest, CartLineInput, QuoteRequest, QuoteResponse,
              FulfillmentType, PaymentMode, PaymentState } from '@/types/order';
// PlaceOrderRequest { items: CartLineInput[]; branchId?; fulfillmentType; paymentMode; addressId?; connectorSelections? }
// CartLineInput { itemType; itemId; variantKey?; quantity }  — NO prices (re-priced server-side)
// OrderDto { ...; cancellable; refundPreview?; feedbackSubmitted; payment? /* Razorpay order when online+awaiting */ }
import { loadRazorpay, openRazorpay } from '@/lib/razorpay';              // client checkout for an online order
import { registerCheckoutConnector } from '@/connectors/registry';        // optional custom checkout-step UI per connector
```
Admin workflow/connectors: `import { workflowService, connectorService } from '@/services/workflowService'` +
`useWorkflows/useReplaceWorkflow/useConnectors/useUpdateConnector` from `@/hooks/workflowHooks`
(`WorkflowDto` boolean `isDefault` serializes as **`default`**; `WorkflowDto.staffRole?`, `WorkflowStageDto.targetMinutes?`,
and optional `stageMapping` for in-flight order migration). The workflow builder diagram uses `@xyflow/react`.

## Order board & sprints — `pages/admin/OrderBoardPage.tsx`, `@/services/sprintService`, `@/hooks/sprintHooks`

The admin **Order board** (`/admin/orders`) is a kanban over the fenced order spine — it **replaces** the old
`AdminOrdersPage` grid (an intentional exception to the AdminDataGrid rule; tabular admin lists still use the grid).
Columns are the selected workflow's stages (by ordinal) plus a synthetic **Blocked** and **Cancelled** column. Drag a
card to advance (**next-stage only**, enforced in the UI), block, resume or cancel; click to open the detail sheet.
Scoped by **workflow + sprint + branch** and live via **SSE** (polling fallback). Built with `@dnd-kit/core`.
Do NOT rebuild the board, its hooks/services, or re-add a route — extend it.

```ts
import { orderService } from '@/services/orderService';
// Board SDK (admin): board(workflowCode, sprintId?, branchId?) → OrderBoardDto; adminGet(id) → OrderBoardDetailDto;
//   history(id); block(id, reason, note?); resume(id); assign(id, userId|null); sendPaymentLink(id); refund(id, amount?, reason?);
//   archive({workflowCode?, sprintId?, branchId?}) → OrderArchiveRowDto[]  (flat cross-sprint record; backs the "All orders" page)
import {
  useOrderBoard, useOrderBoardDetail, useOrderHistory, useOrderBoardStream, useStaffUsers, useOrderArchive,
  useBlockOrder, useResumeOrder, useAssignOrder, useSendPaymentLink, useRefundOrder,
  useAdvanceStage, useAdminCancelOrder, useMarkPaid,
} from '@/hooks/orderHooks';
import type {
  OrderBoardDto, BoardColumnDto, OrderCardDto, BoardFlagCounts, BoardBranchCount,
  OrderBoardDetailDto, OrderStageEventDto, BlockReason, TriggerType, OrderArchiveRowDto,
  BlockOrderRequest, AssignOrderRequest, RefundOrderRequest,
} from '@/types/order';
// useOrderBoardStream(workflowCode, onPush): SSE via fetch (EventSource can't send the JWT header); nudges a
//   board refetch on each push. useOrderBoard polls (refetchInterval) as the fallback. All board writes go
//   through withToast (errors auto-toast via the interceptor — no manual toast.error).

import { sprintService } from '@/services/sprintService';
import { useSprints, useCreateSprint, useUpdateSprint, useCompleteSprint } from '@/hooks/sprintHooks';
import type { SprintDto, SprintStatus, UpsertSprintRequest, CompleteSprintRequest } from '@/types/sprint';
// Sprints are per-workflow time-boxed batches (exactly one ACTIVE). complete() closes the active sprint, opens
//   the next, and carries forward the ticked open orders. Closed sprints render the board read-only.

// Board components (do NOT rebuild): @/components/admin/board/{OrderCard,BoardColumn,OrderDetailSheet,
//   BlockDialog,CollectPaymentDialog,CompleteSprintDialog,EditSprintDialog}; helpers in board/boardUtils.ts.
// Branch scope reuses @/context/BranchContext (useBranch) with an "All branches" (null) option; assignees are
//   STAFF users (useStaffUsers). STAFF see a constrained board (advance/block/resume only — no secondary actions).
```

## Branches & address book — `@/context/BranchContext`, `@/services/branchService`, `@/services/addressService`

```ts
import { useBranch } from '@/context/BranchContext';   // { branches; selectedBranch; selectedBranchId; selectBranch; loading }
// <BranchProvider> is mounted at the app root (persists to localStorage; geolocation nearest auto-select).
// Pass selectedBranchId to catalog/recommendation reads and PlaceOrderRequest.branchId.
import { branchService } from '@/services/branchService';
import { useBranches, useAdminBranches, useCreateBranch, useUpdateBranch, useDeleteBranch } from '@/hooks/branchHooks';
import type { BranchDto, UpsertBranchRequest } from '@/types/branch';     // BranchDto has googleMapsUrl + distanceKm?
import BranchPicker from '@/components/BranchPicker';                      // header outlet dropdown

import { addressService } from '@/services/addressService';
import { useAddresses, useAddAddress, useUpdateAddress, useDeleteAddress, useSetDefaultAddress } from '@/hooks/addressHooks';
import type { UserAddressDto, UpsertAddressRequest } from '@/types/address';
import AddressBook from '@/components/AddressBook';                        // account page saved-address manager
```

## Feedback — `@/services/feedbackService`, `@/hooks/feedbackHooks`

```ts
import { feedbackService } from '@/services/feedbackService';
import { useSubmitFeedback, useAdminFeedback } from '@/hooks/feedbackHooks';
import type { OrderFeedbackDto, CreateFeedbackRequest } from '@/types/feedback';
import FeedbackForm from '@/components/FeedbackForm';                      // props { orderId }; big "How did we do?" takeover dialog: 1–5 rating cards + optional comment. Render while !order.feedbackSubmitted — auto-opens and is NON-dismissible (no close/Esc/backdrop); only a successful submit closes it.
```

## Product reviews — `@/services/reviewService`, `@/hooks/reviewHooks`

Product-level reviews (1–5 stars + comment) ship PREBUILT. Any signed-in user leaves ONE review per product
(submit is an upsert), deletes their own, and reads the public summary; admins moderate at `/admin/reviews`.
Distinct from post-checkout `FeedbackForm` (order-level). `ProductReviews` is already mounted at the bottom of
the foundation `ProductDetailPage`.

```ts
import { reviewService } from '@/services/reviewService';
import { useProductReviews, useSubmitReview, useDeleteMyReview,
         useAdminReviews, useAdminDeleteReview } from '@/hooks/reviewHooks';
import type { ProductReviewDto, ProductReviewSummaryDto, CreateProductReviewRequest } from '@/types/review';
// ProductReviewSummaryDto { average; count; distribution: Record<number,number>; reviews: ProductReviewDto[]; myReview? }
import ProductReviews from '@/components/reviews/ProductReviews';          // <ProductReviews productId={product.id} /> — summary + write/edit form + list
```

## Analytics — `@/services/analyticsService`, `@/hooks/analyticsHooks` (ADMIN ONLY)

An admin business-analytics dashboard ships PREBUILT at `/admin/analytics` (nav: "Analytics"). Sales / bills /
customers / average-bill are derived from paid orders; profit, margins and complaints come from the owner's
end-of-day log (COGS / operating expenses / complaints). Targets are weekday-aware (a day is judged against its
own past weekdays). Charts use `recharts`. Do NOT rebuild — add business-specific analytics as a new page if
needed, don't fork this.

```ts
import { analyticsService } from '@/services/analyticsService';
import { useAnalyticsSummary, useDailyLogs, useUpsertDailyLog, useDeleteDailyLog } from '@/hooks/analyticsHooks';
import type { AnalyticsSummary, AnalyticsPeriod, DailyBusinessLogDto, UpsertDailyBusinessLogRequest } from '@/types/analytics';
// useAnalyticsSummary(period, branchId) — period = 'TODAY'|'WEEK'|'MONTH'|'YEAR'; branchId null = all outlets.
// AnalyticsSummary { banner; kpis[]; targetProgress; projection; dayByDay; attention[]; weekdays[]; yearly[]; branches[] }.
// Percentage fields are FRACTIONS (0.19 = +19%); KpiCard.display is pre-formatted ₹ L/Cr.
import { AnalyticsDashboard } from '@/components/admin/analytics/AnalyticsDashboard';   // <AnalyticsDashboard summary={...} /> — the 6 sections
import { DailyLogManager } from '@/components/admin/analytics/DailyLogManager';         // grid + entry form + BulkUploadDialog
import AdminAnalyticsPage from '@/pages/admin/AdminAnalyticsPage';                      // the full page (Dashboard + Daily log tabs)
```

---

## Discount & Loyalty — `@/services/loyaltyService`, `@/hooks/loyaltyHooks`

The admin control panel for the Discount & Loyalty engine ships PREBUILT as a tabbed section at `/admin/loyalty`
(one admin nav entry → Overview / Customers / Codes / Triggers / Tiers / Scoring / Settings). The Settings tab
carries the client-controllable **master kill switch** (`discountsEnabled`): off = scoring + tiers keep running
but no codes/offers/coin-redemption. Generated sites reuse these hooks/services; they do NOT rebuild the section.

```ts
import { loyaltyService } from '@/services/loyaltyService';
import {
  useLoyaltySettings, useUpdateLoyaltySettings,
  useLoyaltyTiers, useUpdateLoyaltyTier,
  useLoyaltyEventRules, useUpdateLoyaltyEventRule,
  useLoyaltyTriggers, useUpdateLoyaltyTrigger,
  useDiscountBudgets, useUpsertDiscountBudget,
  useLoyaltyCustomers,
  useLoyaltyOffers, useCreateOffer, useRevokeOffer,
} from '@/hooks/loyaltyHooks';
import type {
  Tier, LoyaltyEventType, OfferTrigger, OfferType, OfferStatus,
  LoyaltySettingsDto, LoyaltyTierDto, LoyaltyEventRuleDto, LoyaltyTriggerConfigDto,
  DiscountBudgetDto, OfferDto, CreateOfferRequest, LoyaltyProfileDto,
} from '@/types/loyalty';
// LoyaltySettingsDto.discountsEnabled is the master kill switch. Offers bulk-upload: loyaltyService.bulkUploadOffers(file).
import LoyaltyAdminLayout from '@/components/admin/LoyaltyAdminLayout';   // the /admin/loyalty tabbed shell (foundation-owned)
```

Customer-facing (my loyalty) ships PREBUILT: `<LoyaltyCard/>` is mounted on the account page (tier, score,
progress-to-next-tier, coin balance, DPDP consent toggle). Behavioural beacons are fire-and-forget and only
count with consent — `PRODUCT_VIEW` (10s dwell) + `ADD_TO_CART` are already wired on the product page.

```ts
import { useLoyaltyMe, useSetTrackingConsent, useCoinHistory } from '@/hooks/loyaltyHooks';
import type { LoyaltyMeDto, CoinLedgerDto, ActivityType, RecordActivityRequest } from '@/types/loyalty';
// LoyaltyEventType includes 'FEEDBACK' and 'SUGGESTION'. Reviews, order feedback, suggestions and referral purchases
// earn reward coins (spendable at checkout) as well as score points — all recorded server-side, never via the beacon.
import { loyaltyService } from '@/services/loyaltyService';
loyaltyService.recordActivity({ type: 'ADD_TO_CART', itemType: 'PRODUCT', itemId });   // silent beacon (bypasses apiClient toasts)
import LoyaltyCard from '@/components/loyalty/LoyaltyCard';                              // account-page rewards panel + coin history (foundation-owned)
// Coins at checkout: the fenced CheckoutPage surfaces the "loyalty.coins" quote option as a "use coins" toggle and
// sends connectorSelections["loyalty.coins"] = <coins>. LoyaltyMeDto.coinBalance / discountsEnabled drive the UI.
// Discount codes at checkout: CheckoutPage has a "have a code?" input → loyaltyService.validateOffer(code, subtotal)
// → on valid, sends connectorSelections["loyalty.discount"] = <code> (re-validated + committed server-side).
import type { OfferValidationResult } from '@/types/loyalty';
loyaltyService.validateOffer(code, subtotal);   // → OfferValidationResult { valid; code; amount; message }
```

Admin metrics dashboard (Phase 4) ships PREBUILT at `/admin/loyalty` (Overview tab, charts via **recharts**): discount % of
gross vs budget, members-vs-holdout repeat rate + incremental revenue, tier mix, codes by trigger, coin liability. Compliance:
a public `/loyalty-terms` page (coins are a discount, not cash; real expiry only) is linked from the account rewards card.

```ts
import { useLoyaltyMetrics } from '@/hooks/loyaltyHooks';
import type { LoyaltyMetricsDto } from '@/types/loyalty';   // members/holdout, budget, coinLiability, tierMix, redemptionByTrigger, holdoutComparison
import LoyaltyTermsPage from '@/pages/LoyaltyTermsPage';     // public route /loyalty-terms (foundation-owned)
```

---

## Pinned-library gotchas

- **`react-day-picker` is v10** (used by the shadcn `<Calendar>` at `@/components/ui/calendar`).
  The legacy **`initialFocus` prop was removed** — do not pass it. Use `autoFocus` if you need it.
- Toasts use **`sonner`**: `import { toast } from 'sonner'`.
- **`@xyflow/react` (React Flow v12)** ships for the admin workflow diagram; import its CSS once where used
  (`import '@xyflow/react/dist/style.css'`). Don't add a second graph library.
