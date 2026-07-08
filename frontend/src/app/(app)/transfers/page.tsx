"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { ArrowRight } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import { transfer, type TransferResponse } from "@/lib/api/transfers";
import { beneficiariesByOwner } from "@/lib/api/beneficiaries";
import { ApiError } from "@/lib/http";
import { formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Alert } from "@/components/ui/alert";

const schema = z.object({
  fromAccountNumber: z.string().min(1, "Choose a source account"),
  destination: z.string().min(1, "Choose where the money goes"),
  amount: z.coerce.number().positive("Amount must be greater than zero"),
});
type FormValues = z.infer<typeof schema>;

export default function TransfersPage() {
  const { user, accessToken } = useAuth();
  const queryClient = useQueryClient();
  const [result, setResult] = useState<TransferResponse | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors },
  } = useForm<z.input<typeof schema>, unknown, FormValues>({ resolver: zodResolver(schema) });

  const fromAccountNumber = watch("fromAccountNumber");

  const beneficiariesQuery = useQuery({
    queryKey: ["beneficiaries", fromAccountNumber],
    queryFn: () => beneficiariesByOwner(accessToken!, fromAccountNumber),
    enabled: !!accessToken && !!fromAccountNumber,
  });
  const activeBeneficiaries = (beneficiariesQuery.data ?? []).filter((b) => b.status === "ACTIVE");

  const fromAccount = accounts.find((a) => a.accountNumber === fromAccountNumber);

  const mutation = useMutation({
    mutationFn: (values: FormValues) => {
      const beneficiary = activeBeneficiaries.find((b) => b.beneficiaryAccountNumber === values.destination);
      return transfer(accessToken!, {
        idempotencyKey: crypto.randomUUID(),
        fromAccountNumber: values.fromAccountNumber,
        toAccountNumber: values.destination,
        amountMinor: Math.round(values.amount * 100),
        currency: fromAccount?.currency ?? "USD",
        beneficiaryId: beneficiary?.id ?? null,
      });
    },
    onSuccess: (data) => {
      setResult(data);
      setErrorMessage(null);
      queryClient.invalidateQueries({ queryKey: ["accounts", user?.email] });
      reset({ fromAccountNumber, destination: "", amount: undefined });
    },
    onError: (err) => {
      setResult(null);
      setErrorMessage(err instanceof ApiError ? err.message : "Transfer failed");
    },
  });

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-slate-100">Transfer money</h1>
        <p className="text-sm text-slate-500">
          Send to your own account by number, or to a verified, past-cooling-off beneficiary.
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>New transfer</CardTitle>
        </CardHeader>
        <CardContent>
          <form
            className="space-y-4"
            onSubmit={handleSubmit((values) => {
              setErrorMessage(null);
              mutation.mutate(values);
            })}
          >
            <div>
              <Label htmlFor="fromAccountNumber">From account</Label>
              <Select id="fromAccountNumber" {...register("fromAccountNumber")}>
                <option value="">Select an account</option>
                {accounts.map((a) => (
                  <option key={a.accountNumber} value={a.accountNumber}>
                    {a.accountType} · {a.accountNumber} · {formatMoney(a.currentBalanceMinor, a.currency)}
                  </option>
                ))}
              </Select>
              {errors.fromAccountNumber && (
                <p className="mt-1 text-xs text-red-400">{errors.fromAccountNumber.message}</p>
              )}
            </div>

            <div>
              <Label htmlFor="destination">To account number</Label>
              <Input
                id="destination"
                placeholder="10-digit account number"
                list="beneficiary-suggestions"
                {...register("destination")}
              />
              <datalist id="beneficiary-suggestions">
                {activeBeneficiaries.map((b) => (
                  <option key={b.id} value={b.beneficiaryAccountNumber}>
                    {b.nickname}
                  </option>
                ))}
              </datalist>
              <p className="mt-1 text-xs text-slate-500">
                {activeBeneficiaries.length > 0
                  ? "Verified beneficiaries appear as suggestions while typing."
                  : "No verified beneficiaries for this account yet — add one on the Beneficiaries page."}
              </p>
              {errors.destination && <p className="mt-1 text-xs text-red-400">{errors.destination.message}</p>}
            </div>

            <div>
              <Label htmlFor="amount">Amount</Label>
              <Input id="amount" type="number" step="0.01" min={0.01} {...register("amount")} />
              {errors.amount && <p className="mt-1 text-xs text-red-400">{errors.amount.message}</p>}
            </div>

            {errorMessage && <Alert tone="error">{errorMessage}</Alert>}
            {result && (
              <Alert tone="success">
                Transaction #{result.transactionId} {result.status.toLowerCase()}
                {result.replayed && " (idempotent replay of a prior request)"}.
              </Alert>
            )}

            <Button type="submit" className="w-full" isLoading={mutation.isPending}>
              <ArrowRight className="h-4 w-4" />
              Send transfer
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
