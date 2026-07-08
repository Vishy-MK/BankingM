"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Plus, ShieldCheck } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import { addBeneficiary, beneficiariesByOwner, verifyBeneficiary, type BeneficiaryView } from "@/lib/api/beneficiaries";
import { ApiError } from "@/lib/http";
import { formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Badge } from "@/components/ui/badge";
import { Alert } from "@/components/ui/alert";
import { Table, THead, TBody, TR, TH, TD } from "@/components/ui/table";

const addSchema = z.object({
  ownerAccountNumber: z.string().min(1, "Choose an account"),
  beneficiaryAccountNumber: z.string().min(1, "Enter the beneficiary's account number"),
  nickname: z.string().min(1, "Give this beneficiary a nickname"),
  dailyLimitMinor: z.coerce.number().positive("Limit must be greater than zero"),
});
type AddFormValues = z.infer<typeof addSchema>;

function statusTone(status: BeneficiaryView["status"]) {
  if (status === "ACTIVE") return "success" as const;
  if (status === "PENDING_VERIFICATION") return "warning" as const;
  return "neutral" as const;
}

export default function BeneficiariesPage() {
  const { user, accessToken } = useAuth();
  const queryClient = useQueryClient();
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [otpDrafts, setOtpDrafts] = useState<Record<number, string>>({});

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const { register, handleSubmit, watch, reset, formState: { errors } } = useForm<
    z.input<typeof addSchema>,
    unknown,
    AddFormValues
  >({
    resolver: zodResolver(addSchema),
  });
  const ownerAccountNumber = watch("ownerAccountNumber");

  const beneficiariesQuery = useQuery({
    queryKey: ["beneficiaries", ownerAccountNumber],
    queryFn: () => beneficiariesByOwner(accessToken!, ownerAccountNumber),
    enabled: !!accessToken && !!ownerAccountNumber,
  });

  const addMutation = useMutation({
    mutationFn: (values: AddFormValues) => addBeneficiary(accessToken!, values),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["beneficiaries", ownerAccountNumber] });
      reset({ ownerAccountNumber, beneficiaryAccountNumber: "", nickname: "", dailyLimitMinor: undefined });
      setErrorMessage(null);
    },
    onError: (err) => setErrorMessage(err instanceof ApiError ? err.message : "Could not add beneficiary"),
  });

  const verifyMutation = useMutation({
    mutationFn: ({ id, otp }: { id: number; otp: string }) => verifyBeneficiary(accessToken!, id, otp),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: ["beneficiaries", ownerAccountNumber] });
      setOtpDrafts((prev) => ({ ...prev, [variables.id]: "" }));
      setErrorMessage(null);
    },
    onError: (err) => setErrorMessage(err instanceof ApiError ? err.message : "Verification failed"),
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-semibold text-slate-100">Beneficiaries</h1>
        <p className="text-sm text-slate-500">
          Add, OTP-verify, and manage payees. New beneficiaries can&apos;t receive money until they&apos;re
          verified and their 24h cooling-off period has elapsed.
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Add a beneficiary</CardTitle>
        </CardHeader>
        <CardContent>
          <form
            className="grid grid-cols-1 gap-4 sm:grid-cols-2"
            onSubmit={handleSubmit((values) => {
              setErrorMessage(null);
              addMutation.mutate(values);
            })}
          >
            <div>
              <Label htmlFor="ownerAccountNumber">Your account</Label>
              <Select id="ownerAccountNumber" {...register("ownerAccountNumber")}>
                <option value="">Select an account</option>
                {accounts.map((a) => (
                  <option key={a.accountNumber} value={a.accountNumber}>
                    {a.accountType} · {a.accountNumber}
                  </option>
                ))}
              </Select>
              {errors.ownerAccountNumber && (
                <p className="mt-1 text-xs text-red-400">{errors.ownerAccountNumber.message}</p>
              )}
            </div>
            <div>
              <Label htmlFor="beneficiaryAccountNumber">Beneficiary account number</Label>
              <Input id="beneficiaryAccountNumber" {...register("beneficiaryAccountNumber")} />
              {errors.beneficiaryAccountNumber && (
                <p className="mt-1 text-xs text-red-400">{errors.beneficiaryAccountNumber.message}</p>
              )}
            </div>
            <div>
              <Label htmlFor="nickname">Nickname</Label>
              <Input id="nickname" placeholder="e.g. Landlord" {...register("nickname")} />
              {errors.nickname && <p className="mt-1 text-xs text-red-400">{errors.nickname.message}</p>}
            </div>
            <div>
              <Label htmlFor="dailyLimitMinor">Per-transfer limit</Label>
              <Input id="dailyLimitMinor" type="number" step="0.01" min={0.01} {...register("dailyLimitMinor")} />
              {errors.dailyLimitMinor && (
                <p className="mt-1 text-xs text-red-400">{errors.dailyLimitMinor.message}</p>
              )}
            </div>
            <div className="sm:col-span-2">
              {errorMessage && <Alert tone="error" className="mb-3">{errorMessage}</Alert>}
              <Button type="submit" isLoading={addMutation.isPending}>
                <Plus className="h-4 w-4" />
                Add beneficiary
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      {addMutation.data?.devOtp && (
        <Alert tone="info">
          Demo mode: OTP for <strong>{addMutation.data.nickname}</strong> is{" "}
          <span className="font-mono">{addMutation.data.devOtp}</span>. In production this would only ever be sent
          via SMS/email, never returned by the API.
        </Alert>
      )}

      <Card>
        <CardHeader>
          <CardTitle>{ownerAccountNumber ? `Beneficiaries for ${ownerAccountNumber}` : "Select an account above"}</CardTitle>
        </CardHeader>
        <CardContent>
          {!ownerAccountNumber && <p className="text-sm text-slate-500">Choose an account to see its beneficiaries.</p>}
          {ownerAccountNumber && (beneficiariesQuery.data ?? []).length === 0 && (
            <p className="text-sm text-slate-500">No beneficiaries added yet.</p>
          )}
          {ownerAccountNumber && (beneficiariesQuery.data ?? []).length > 0 && (
            <Table>
              <THead>
                <TR>
                  <TH>Nickname</TH>
                  <TH>Account</TH>
                  <TH>Status</TH>
                  <TH>Limit</TH>
                  <TH>Active at</TH>
                  <TH>Verify</TH>
                </TR>
              </THead>
              <TBody>
                {beneficiariesQuery.data!.map((b) => (
                  <TR key={b.id}>
                    <TD>{b.nickname}</TD>
                    <TD className="font-mono">{b.beneficiaryAccountNumber}</TD>
                    <TD>
                      <Badge tone={statusTone(b.status)}>{b.status.replace("_", " ")}</Badge>
                    </TD>
                    <TD>{formatMoney(b.dailyLimitMinor)}</TD>
                    <TD className="text-xs text-slate-400">
                      {b.activeAt ? new Date(b.activeAt).toLocaleString() : "—"}
                    </TD>
                    <TD>
                      {b.status === "PENDING_VERIFICATION" ? (
                        <div className="flex items-center gap-2">
                          <Input
                            className="h-8 w-24"
                            placeholder="OTP"
                            value={otpDrafts[b.id] ?? ""}
                            onChange={(e) => setOtpDrafts((prev) => ({ ...prev, [b.id]: e.target.value }))}
                          />
                          <Button
                            size="sm"
                            variant="secondary"
                            isLoading={verifyMutation.isPending}
                            onClick={() => verifyMutation.mutate({ id: b.id, otp: otpDrafts[b.id] ?? "" })}
                          >
                            <ShieldCheck className="h-3.5 w-3.5" />
                            Verify
                          </Button>
                        </div>
                      ) : (
                        <span className="text-xs text-slate-500">—</span>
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
