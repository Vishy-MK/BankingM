# Core Banking Platform — Frontend

Next.js 16 (App Router) + TypeScript + Tailwind v4 dashboard for the
[backend services](../README.md) in this repo. No API gateway exists yet,
so this app calls each service directly on its own port (see
`src/lib/config.ts`) — the browser, not this app's Node server, is what
actually makes those cross-origin requests, which is why each backend
service has CORS configured for `http://localhost:3000`.

## What's here

- **Auth**: JWT stored in `localStorage`, decoded client-side for display
  (not verified — see the backend README's "known gaps"). `AuthGuard`
  redirects unauthenticated visitors to `/login`.
- **Dashboard**: open an account, view balance/type/interest
  rate/routing number, freeze/unfreeze.
- **Transfers**: send to your own accounts or to a verified beneficiary
  (past its cooling-off period); generates a fresh idempotency key per
  submission.
- **Beneficiaries**: add → OTP-verify → wait out the cooling-off period.
  The backend runs in `demo-mode` locally (no real SMS/email provider is
  wired up), so the OTP is surfaced directly in the UI with a label saying
  so — never expect that in a production deployment.
- **Cards**: issue, freeze/unfreeze, change PIN, set daily limit, report
  lost (auto-issues a replacement).
- **Loans**: apply with income/debt/history factors, see the synchronous
  credit decision and reason, view and pay down the repayment schedule.
- **Fraud alerts / Notifications**: read-only views into what those
  backend services recorded.

## Running locally

```bash
npm install
cp .env.local.example .env.local   # defaults already match docker-compose ports
npm run dev
```

Requires the backend services running (`docker compose up` from the repo
root, or each service individually via Maven).

## Stack notes

- Data fetching/caching: TanStack Query
- Forms: React Hook Form + Zod (via `@hookform/resolvers`) — see the
  `useForm<Input, Context, Output>` triple-generic pattern used on every
  form with `z.coerce.number()` fields; this is required for TypeScript to
  reconcile RHF's pre-coercion input types with Zod's post-coercion output
  types, not a workaround for a bug.
- No component library dependency (no shadcn CLI) — `src/components/ui/*`
  are small hand-rolled primitives in the same visual language, to avoid
  an extra build-time dependency for a handful of components.
