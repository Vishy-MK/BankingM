import { Building2, ShieldCheck, Zap, GitBranch } from "lucide-react";

const highlights = [
  { icon: ShieldCheck, text: "Double-entry ledger with idempotent, optimistically-locked transfers" },
  { icon: Zap, text: "Event-driven fraud, audit, and notification pipelines over Kafka" },
  { icon: GitBranch, text: "Seven independently deployable services, each with its own schema" },
];

export function AuthShell({ children }: { children: React.ReactNode }) {
  return (
    <div className="flex min-h-screen bg-slate-950">
      <div className="relative hidden w-1/2 flex-col justify-between overflow-hidden bg-gradient-to-br from-slate-900 via-slate-950 to-emerald-950 p-12 lg:flex">
        <div
          className="pointer-events-none absolute inset-0 opacity-20"
          style={{
            backgroundImage:
              "radial-gradient(circle at 20% 20%, rgba(16,185,129,0.25), transparent 40%), radial-gradient(circle at 80% 70%, rgba(56,189,248,0.2), transparent 40%)",
          }}
        />
        <div className="relative flex items-center gap-2">
          <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-emerald-500/15 text-emerald-400">
            <Building2 className="h-5 w-5" />
          </div>
          <span className="text-lg font-semibold text-slate-100">Core Banking Platform</span>
        </div>

        <div className="relative">
          <h1 className="mb-4 max-w-md text-3xl font-semibold leading-tight text-slate-100">
            A modular digital banking backend, built like the real thing.
          </h1>
          <ul className="space-y-3">
            {highlights.map(({ icon: Icon, text }) => (
              <li key={text} className="flex items-start gap-3 text-sm text-slate-400">
                <Icon className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
                {text}
              </li>
            ))}
          </ul>
        </div>

        <p className="relative text-xs text-slate-600">
          Ledger · Auth · Fraud · Audit · Notifications · Cards · Loans
        </p>
      </div>

      <div className="flex w-full items-center justify-center px-6 py-12 lg:w-1/2">
        <div className="w-full max-w-sm">{children}</div>
      </div>
    </div>
  );
}
