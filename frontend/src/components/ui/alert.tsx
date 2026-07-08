import { HTMLAttributes } from "react";
import { AlertTriangle, CheckCircle2, Info } from "lucide-react";
import { cn } from "@/lib/utils";

type Tone = "error" | "success" | "info";

const config: Record<Tone, { classes: string; Icon: typeof Info }> = {
  error: { classes: "border-red-500/30 bg-red-500/10 text-red-300", Icon: AlertTriangle },
  success: { classes: "border-emerald-500/30 bg-emerald-500/10 text-emerald-300", Icon: CheckCircle2 },
  info: { classes: "border-sky-500/30 bg-sky-500/10 text-sky-300", Icon: Info },
};

interface AlertProps extends HTMLAttributes<HTMLDivElement> {
  tone?: Tone;
}

export function Alert({ className, tone = "info", children, ...props }: AlertProps) {
  const { classes, Icon } = config[tone];
  return (
    <div className={cn("flex items-start gap-2 rounded-lg border px-4 py-3 text-sm", classes, className)} {...props}>
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <div>{children}</div>
    </div>
  );
}
