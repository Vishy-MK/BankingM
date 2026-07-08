// No API gateway exists yet (see backend README roadmap) — the frontend
// calls each service directly on its own port.
export const serviceUrls = {
  auth: process.env.NEXT_PUBLIC_AUTH_URL ?? "http://localhost:8080",
  ledger: process.env.NEXT_PUBLIC_LEDGER_URL ?? "http://localhost:8081",
  fraud: process.env.NEXT_PUBLIC_FRAUD_URL ?? "http://localhost:8082",
  audit: process.env.NEXT_PUBLIC_AUDIT_URL ?? "http://localhost:8083",
  notification: process.env.NEXT_PUBLIC_NOTIFICATION_URL ?? "http://localhost:8084",
  card: process.env.NEXT_PUBLIC_CARD_URL ?? "http://localhost:8085",
  loan: process.env.NEXT_PUBLIC_LOAN_URL ?? "http://localhost:8086",
} as const;
