"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Landmark, Lock, Unlock, Plus } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner, freezeAccount, openAccount, unfreezeAccount, type AccountView } from "@/lib/api/accounts";
import { ApiError } from "@/lib/http";
import { formatBps, formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Alert } from "@/components/ui/alert";

const openAccountSchema = z.object({
  accountType: z.enum(["CHECKING", "SAVINGS"]),
  currency: z.string().min(3).max(3),
  initialDepositMinor: z.coerce.number().min(0),
});
type OpenAccountValues = z.infer<typeof openAccountSchema>;

function statusTone(status: AccountView["status"]) {
  if (status === "ACTIVE") return "success" as const;
  if (status === "FROZEN") return "warning" as const;
  return "danger" as const;
}

export default function DashboardPage() {
  const { user, accessToken } = useAuth();
  const queryClient = useQueryClient();
  const [showOpenAccount, setShowOpenAccount] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });

  const { register, handleSubmit, reset } = useForm<z.input<typeof openAccountSchema>, unknown, OpenAccountValues>({
    resolver: zodResolver(openAccountSchema),
    defaultValues: { accountType: "CHECKING", currency: "USD", initialDepositMinor: 0 },
  });

  const openMutation = useMutation({
    mutationFn: (values: OpenAccountValues) =>
      openAccount(accessToken!, {
        ownerEmail: user!.email,
        accountType: values.accountType,
        currency: values.currency,
        initialDepositMinor: Math.round(values.initialDepositMinor * 100),
      }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["accounts", user?.email] });
      reset();
      setShowOpenAccount(false);
    },
    onError: (err) => setErrorMessage(err instanceof ApiError ? err.message : "Could not open account"),
  });

  const toggleFreezeMutation = useMutation({
    mutationFn: ({ accountNumber, freeze }: { accountNumber: string; freeze: boolean }) =>
      freeze ? freezeAccount(accessToken!, accountNumber) : unfreezeAccount(accessToken!, accountNumber),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["accounts", user?.email] }),
  });

  const accounts = accountsQuery.data ?? [];
  const totalBalance = accounts.reduce((sum, a) => sum + a.currentBalanceMinor, 0);

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-slate-100">Overview</h1>
          <p className="text-sm text-slate-500">Your accounts at a glance.</p>
        </div>
        <Button onClick={() => setShowOpenAccount((s) => !s)}>
          <Plus className="h-4 w-4" />
          Open account
        </Button>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Total available balance</CardTitle>
        </CardHeader>
        <CardContent>
          <p className="text-4xl font-semibold text-slate-100">
            {accounts.length > 0 ? formatMoney(totalBalance, accounts[0].currency) : formatMoney(0)}
          </p>
          <p className="mt-1 text-sm text-slate-500">Across {accounts.length} account(s)</p>
        </CardContent>
      </Card>

      {showOpenAccount && (
        <Card>
          <CardHeader>
            <CardTitle>Open a new account</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              className="grid grid-cols-1 gap-4 sm:grid-cols-3"
              onSubmit={handleSubmit((values) => {
                setErrorMessage(null);
                openMutation.mutate(values);
              })}
            >
              <div>
                <Label htmlFor="accountType">Account type</Label>
                <Select id="accountType" {...register("accountType")}>
                  <option value="CHECKING">Checking</option>
                  <option value="SAVINGS">Savings (1.50% APY)</option>
                </Select>
              </div>
              <div>
                <Label htmlFor="currency">Currency</Label>
                <Input id="currency" maxLength={3} {...register("currency")} />
              </div>
              <div>
                <Label htmlFor="initialDeposit">Initial deposit</Label>
                <Input id="initialDeposit" type="number" step="0.01" min={0} {...register("initialDepositMinor")} />
              </div>
              <div className="sm:col-span-3">
                {errorMessage && <Alert tone="error" className="mb-3">{errorMessage}</Alert>}
                <Button type="submit" isLoading={openMutation.isPending}>
                  Open account
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
        {accountsQuery.isLoading && <p className="text-sm text-slate-500">Loading accounts…</p>}
        {accountsQuery.isSuccess && accounts.length === 0 && (
          <p className="text-sm text-slate-500">No accounts yet — open one above to get started.</p>
        )}
        {accounts.map((account) => (
          <Card key={account.id}>
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-slate-300">
                <Landmark className="h-4 w-4 text-emerald-400" />
                {account.accountType === "SAVINGS" ? "Savings" : "Checking"}
              </CardTitle>
              <Badge tone={statusTone(account.status)}>{account.status}</Badge>
            </CardHeader>
            <CardContent className="space-y-3">
              <p className="text-2xl font-semibold text-slate-100">
                {formatMoney(account.currentBalanceMinor, account.currency)}
              </p>
              <dl className="space-y-1 text-xs text-slate-500">
                <div className="flex justify-between">
                  <dt>Account number</dt>
                  <dd className="font-mono text-slate-300">{account.accountNumber}</dd>
                </div>
                <div className="flex justify-between">
                  <dt>Routing number</dt>
                  <dd className="font-mono text-slate-300">{account.routingNumber}</dd>
                </div>
                <div className="flex justify-between">
                  <dt>Interest rate</dt>
                  <dd className="text-slate-300">{formatBps(account.interestRateBps)}</dd>
                </div>
                <div className="flex justify-between">
                  <dt>Daily limit</dt>
                  <dd className="text-slate-300">{formatMoney(account.dailyLimitMinor, account.currency)}</dd>
                </div>
              </dl>
              {account.status !== "CLOSED" && (
                <Button
                  variant="secondary"
                  size="sm"
                  className="w-full"
                  isLoading={toggleFreezeMutation.isPending}
                  onClick={() =>
                    toggleFreezeMutation.mutate({
                      accountNumber: account.accountNumber,
                      freeze: account.status === "ACTIVE",
                    })
                  }
                >
                  {account.status === "ACTIVE" ? (
                    <>
                      <Lock className="h-3.5 w-3.5" /> Freeze
                    </>
                  ) : (
                    <>
                      <Unlock className="h-3.5 w-3.5" /> Unfreeze
                    </>
                  )}
                </Button>
              )}
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
