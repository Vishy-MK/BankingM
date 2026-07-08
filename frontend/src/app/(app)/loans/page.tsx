"use client";

import { useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Landmark, Plus } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import { applyForLoan, loansByAccount, type LoanView } from "@/lib/api/loans";
import { ApiError } from "@/lib/http";
import { formatBps, formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Badge } from "@/components/ui/badge";
import { Alert } from "@/components/ui/alert";
import { Table, THead, TBody, TR, TH, TD } from "@/components/ui/table";

const schema = z.object({
  accountNumber: z.string().min(1, "Choose an account"),
  loanType: z.enum(["PERSONAL", "EDUCATION", "HOME", "AUTO"]),
  principalMinor: z.coerce.number().positive("Enter an amount"),
  termMonths: z.coerce.number().int().min(1).max(360),
  monthlyIncomeMinor: z.coerce.number().min(0),
  monthlyDebtMinor: z.coerce.number().min(0),
  existingLoansCount: z.coerce.number().int().min(0),
  latePaymentsCount: z.coerce.number().int().min(0),
});
type FormValues = z.infer<typeof schema>;

function statusTone(status: LoanView["status"]) {
  if (status === "ACTIVE") return "success" as const;
  if (status === "REJECTED") return "danger" as const;
  return "neutral" as const;
}

export default function LoansPage() {
  const { user, accessToken } = useAuth();
  const queryClient = useQueryClient();
  const [selectedAccount, setSelectedAccount] = useState("");
  const [showApply, setShowApply] = useState(false);
  const [lastDecision, setLastDecision] = useState<LoanView | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const loansQuery = useQuery({
    queryKey: ["loans", selectedAccount],
    queryFn: () => loansByAccount(accessToken!, selectedAccount),
    enabled: !!accessToken && !!selectedAccount,
  });

  const { register, handleSubmit, formState: { errors } } = useForm<
    z.input<typeof schema>,
    unknown,
    FormValues
  >({
    resolver: zodResolver(schema),
    defaultValues: { loanType: "PERSONAL", existingLoansCount: 0, latePaymentsCount: 0 },
  });

  const applyMutation = useMutation({
    mutationFn: (values: FormValues) =>
      applyForLoan(accessToken!, {
        ...values,
        principalMinor: Math.round(values.principalMinor * 100),
        monthlyIncomeMinor: Math.round(values.monthlyIncomeMinor * 100),
        monthlyDebtMinor: Math.round(values.monthlyDebtMinor * 100),
      }),
    onSuccess: (loan) => {
      setLastDecision(loan);
      queryClient.invalidateQueries({ queryKey: ["loans", selectedAccount] });
      setErrorMessage(null);
    },
    onError: (err) => setErrorMessage(err instanceof ApiError ? err.message : "Application failed"),
  });

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-slate-100">Loans</h1>
          <p className="text-sm text-slate-500">
            Decisions are synchronous and deterministic — a credit-score rules engine, not a black box.
          </p>
        </div>
        <Button onClick={() => setShowApply((s) => !s)}>
          <Plus className="h-4 w-4" />
          Apply for a loan
        </Button>
      </div>

      <div className="max-w-xs">
        <Label htmlFor="account-select">Account</Label>
        <Select id="account-select" value={selectedAccount} onChange={(e) => setSelectedAccount(e.target.value)}>
          <option value="">Select an account</option>
          {accounts.map((a) => (
            <option key={a.accountNumber} value={a.accountNumber}>
              {a.accountType} · {a.accountNumber}
            </option>
          ))}
        </Select>
      </div>

      {showApply && (
        <Card>
          <CardHeader>
            <CardTitle>Loan application</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              className="grid grid-cols-1 gap-4 sm:grid-cols-3"
              onSubmit={handleSubmit((values) => {
                setErrorMessage(null);
                setLastDecision(null);
                applyMutation.mutate(values);
              })}
            >
              <div>
                <Label htmlFor="loanAccountNumber">Account</Label>
                <Select id="loanAccountNumber" defaultValue={selectedAccount} {...register("accountNumber")}>
                  <option value="">Select</option>
                  {accounts.map((a) => (
                    <option key={a.accountNumber} value={a.accountNumber}>
                      {a.accountNumber}
                    </option>
                  ))}
                </Select>
                {errors.accountNumber && <p className="mt-1 text-xs text-red-400">{errors.accountNumber.message}</p>}
              </div>
              <div>
                <Label htmlFor="loanType">Loan type</Label>
                <Select id="loanType" {...register("loanType")}>
                  <option value="PERSONAL">Personal</option>
                  <option value="EDUCATION">Education</option>
                  <option value="HOME">Home</option>
                  <option value="AUTO">Auto</option>
                </Select>
              </div>
              <div>
                <Label htmlFor="termMonths">Term (months)</Label>
                <Input id="termMonths" type="number" min={1} max={360} {...register("termMonths")} />
                {errors.termMonths && <p className="mt-1 text-xs text-red-400">{errors.termMonths.message}</p>}
              </div>
              <div>
                <Label htmlFor="principalMinor">Amount requested</Label>
                <Input id="principalMinor" type="number" step="0.01" min={0.01} {...register("principalMinor")} />
                {errors.principalMinor && (
                  <p className="mt-1 text-xs text-red-400">{errors.principalMinor.message}</p>
                )}
              </div>
              <div>
                <Label htmlFor="monthlyIncomeMinor">Monthly income</Label>
                <Input id="monthlyIncomeMinor" type="number" step="0.01" min={0} {...register("monthlyIncomeMinor")} />
              </div>
              <div>
                <Label htmlFor="monthlyDebtMinor">Monthly debt payments</Label>
                <Input id="monthlyDebtMinor" type="number" step="0.01" min={0} {...register("monthlyDebtMinor")} />
              </div>
              <div>
                <Label htmlFor="existingLoansCount">Existing loans</Label>
                <Input id="existingLoansCount" type="number" min={0} {...register("existingLoansCount")} />
              </div>
              <div>
                <Label htmlFor="latePaymentsCount">Late payments on record</Label>
                <Input id="latePaymentsCount" type="number" min={0} {...register("latePaymentsCount")} />
              </div>

              <div className="sm:col-span-3">
                {errorMessage && <Alert tone="error" className="mb-3">{errorMessage}</Alert>}
                <Button type="submit" isLoading={applyMutation.isPending}>
                  Submit application
                </Button>
              </div>
            </form>

            {lastDecision && (
              <div className="mt-4">
                <Alert tone={lastDecision.status === "ACTIVE" ? "success" : "error"}>
                  <p className="font-medium">
                    {lastDecision.status === "ACTIVE" ? "Approved" : "Rejected"} — credit score{" "}
                    {lastDecision.creditScore}
                  </p>
                  <p className="mt-1 text-xs opacity-90">{lastDecision.riskReason}</p>
                  {lastDecision.emiMinor && (
                    <p className="mt-1 text-xs opacity-90">Monthly EMI: {formatMoney(lastDecision.emiMinor)}</p>
                  )}
                </Alert>
              </div>
            )}
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader>
          <CardTitle>{selectedAccount ? `Loans for ${selectedAccount}` : "Select an account above"}</CardTitle>
        </CardHeader>
        <CardContent>
          {selectedAccount && (loansQuery.data ?? []).length === 0 && (
            <p className="text-sm text-slate-500">No loans for this account yet.</p>
          )}
          {selectedAccount && (loansQuery.data ?? []).length > 0 && (
            <Table>
              <THead>
                <TR>
                  <TH>Type</TH>
                  <TH>Principal</TH>
                  <TH>Rate</TH>
                  <TH>Term</TH>
                  <TH>Status</TH>
                  <TH>EMI</TH>
                  <TH></TH>
                </TR>
              </THead>
              <TBody>
                {loansQuery.data!.map((loan) => (
                  <TR key={loan.id}>
                    <TD>{loan.loanType}</TD>
                    <TD>{formatMoney(loan.principalMinor)}</TD>
                    <TD>{formatBps(loan.annualRateBps)}</TD>
                    <TD>{loan.termMonths} mo</TD>
                    <TD>
                      <Badge tone={statusTone(loan.status)}>{loan.status}</Badge>
                    </TD>
                    <TD>{loan.emiMinor ? formatMoney(loan.emiMinor) : "—"}</TD>
                    <TD>
                      {loan.status === "ACTIVE" && (
                        <Link href={`/loans/${loan.id}`} className="text-emerald-400 hover:text-emerald-300">
                          <span className="inline-flex items-center gap-1 text-xs font-medium">
                            <Landmark className="h-3.5 w-3.5" />
                            Schedule
                          </span>
                        </Link>
                      )}
                    </TD>
                  </TR>
                ))}
              </TBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
