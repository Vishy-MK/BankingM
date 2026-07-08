"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CreditCard, Lock, Unlock, KeyRound, AlertOctagon, Plus } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import {
  cardsByAccount,
  changeCardPin,
  freezeCard,
  issueCard,
  reportCardLost,
  setCardDailyLimit,
  unfreezeCard,
  type CardView,
} from "@/lib/api/cards";
import { ApiError } from "@/lib/http";
import { formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Badge } from "@/components/ui/badge";
import { Alert } from "@/components/ui/alert";

const issueSchema = z.object({
  accountNumber: z.string().min(1, "Choose an account"),
  cardType: z.enum(["DEBIT", "CREDIT"]),
  dailyLimitMinor: z.coerce.number().positive("Limit must be greater than zero"),
  initialPin: z.string().regex(/^\d{4}$/, "PIN must be exactly 4 digits"),
});
type IssueFormValues = z.infer<typeof issueSchema>;

function statusTone(status: CardView["status"]) {
  if (status === "ACTIVE") return "success" as const;
  if (status === "FROZEN") return "warning" as const;
  if (status === "BLOCKED") return "danger" as const;
  return "neutral" as const;
}

function CardTile({ card, accessToken }: { card: CardView; accessToken: string }) {
  const queryClient = useQueryClient();
  const [expanded, setExpanded] = useState(false);
  const [oldPin, setOldPin] = useState("");
  const [newPin, setNewPin] = useState("");
  const [lostNewPin, setLostNewPin] = useState("");
  const [limitDraft, setLimitDraft] = useState("");
  const [message, setMessage] = useState<string | null>(null);

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ["cards", card.accountNumber] });

  const freezeMutation = useMutation({
    mutationFn: () => (card.status === "ACTIVE" ? freezeCard(accessToken, card.id) : unfreezeCard(accessToken, card.id)),
    onSuccess: invalidate,
    onError: (err) => setMessage(err instanceof ApiError ? err.message : "Action failed"),
  });

  const limitMutation = useMutation({
    mutationFn: () => setCardDailyLimit(accessToken, card.id, Math.round(Number(limitDraft) * 100)),
    onSuccess: () => {
      invalidate();
      setMessage("Daily limit updated.");
      setLimitDraft("");
    },
    onError: (err) => setMessage(err instanceof ApiError ? err.message : "Could not update daily limit"),
  });

  const pinMutation = useMutation({
    mutationFn: () => changeCardPin(accessToken, card.id, oldPin, newPin),
    onSuccess: () => {
      setMessage("PIN changed.");
      setOldPin("");
      setNewPin("");
    },
    onError: (err) => setMessage(err instanceof ApiError ? err.message : "Could not change PIN"),
  });

  const lostMutation = useMutation({
    mutationFn: () => reportCardLost(accessToken, card.id, lostNewPin),
    onSuccess: () => {
      invalidate();
      setMessage("Card blocked and replacement issued.");
    },
    onError: (err) => setMessage(err instanceof ApiError ? err.message : "Could not report card lost"),
  });

  return (
    <Card>
      <CardContent className="pt-6">
        <div
          className="mb-4 rounded-xl bg-gradient-to-br from-slate-800 via-slate-900 to-emerald-950 p-5 shadow-inner"
          style={{ aspectRatio: "1.586" }}
        >
          <div className="flex h-full flex-col justify-between text-slate-100">
            <div className="flex items-center justify-between">
              <CreditCard className="h-6 w-6 text-emerald-400" />
              <Badge tone={statusTone(card.status)}>{card.status}</Badge>
            </div>
            <div>
              <p className="font-mono text-lg tracking-widest">{card.cardNumberMask}</p>
              <p className="mt-1 text-xs uppercase text-slate-400">{card.cardType}</p>
            </div>
          </div>
        </div>

        <p className="mb-3 text-xs text-slate-500">Daily limit: {formatMoney(card.dailyLimitMinor)}</p>

        <div className="flex flex-wrap gap-2">
          {card.status !== "BLOCKED" && card.status !== "REPLACED" && (
            <Button size="sm" variant="secondary" isLoading={freezeMutation.isPending} onClick={() => freezeMutation.mutate()}>
              {card.status === "ACTIVE" ? <Lock className="h-3.5 w-3.5" /> : <Unlock className="h-3.5 w-3.5" />}
              {card.status === "ACTIVE" ? "Freeze" : "Unfreeze"}
            </Button>
          )}
          {card.status !== "BLOCKED" && card.status !== "REPLACED" && (
            <Button size="sm" variant="ghost" onClick={() => setExpanded((e) => !e)}>
              <KeyRound className="h-3.5 w-3.5" />
              Manage
            </Button>
          )}
        </div>

        {message && <p className="mt-3 text-xs text-slate-400">{message}</p>}

        {expanded && card.status !== "BLOCKED" && card.status !== "REPLACED" && (
          <div className="mt-4 space-y-4 border-t border-slate-800 pt-4">
            <div>
              <p className="mb-2 text-xs font-medium text-slate-400">Set daily limit</p>
              <div className="flex gap-2">
                <Input
                  type="number"
                  step="0.01"
                  min={0.01}
                  placeholder="New daily limit"
                  value={limitDraft}
                  onChange={(e) => setLimitDraft(e.target.value)}
                />
                <Button size="sm" isLoading={limitMutation.isPending} onClick={() => limitMutation.mutate()}>
                  Save
                </Button>
              </div>
            </div>
            <div>
              <p className="mb-2 text-xs font-medium text-slate-400">Change PIN</p>
              <div className="flex gap-2">
                <Input placeholder="Current PIN" value={oldPin} onChange={(e) => setOldPin(e.target.value)} />
                <Input placeholder="New PIN" value={newPin} onChange={(e) => setNewPin(e.target.value)} />
                <Button size="sm" isLoading={pinMutation.isPending} onClick={() => pinMutation.mutate()}>
                  Save
                </Button>
              </div>
            </div>
            <div>
              <p className="mb-2 text-xs font-medium text-slate-400">Report lost / stolen</p>
              <div className="flex gap-2">
                <Input
                  placeholder="New PIN for replacement"
                  value={lostNewPin}
                  onChange={(e) => setLostNewPin(e.target.value)}
                />
                <Button
                  size="sm"
                  variant="danger"
                  isLoading={lostMutation.isPending}
                  onClick={() => lostMutation.mutate()}
                >
                  <AlertOctagon className="h-3.5 w-3.5" />
                  Report lost
                </Button>
              </div>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}

export default function CardsPage() {
  const { user, accessToken } = useAuth();
  const queryClient = useQueryClient();
  const [selectedAccount, setSelectedAccount] = useState("");
  const [showIssue, setShowIssue] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const cardsQuery = useQuery({
    queryKey: ["cards", selectedAccount],
    queryFn: () => cardsByAccount(accessToken!, selectedAccount),
    enabled: !!accessToken && !!selectedAccount,
  });

  const { register, handleSubmit, reset, formState: { errors } } = useForm<
    z.input<typeof issueSchema>,
    unknown,
    IssueFormValues
  >({
    resolver: zodResolver(issueSchema),
    defaultValues: { cardType: "DEBIT" },
  });

  const issueMutation = useMutation({
    mutationFn: (values: IssueFormValues) => issueCard(accessToken!, values),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["cards", selectedAccount] });
      reset({ accountNumber: selectedAccount, cardType: "DEBIT", dailyLimitMinor: undefined, initialPin: "" });
      setShowIssue(false);
      setErrorMessage(null);
    },
    onError: (err) => setErrorMessage(err instanceof ApiError ? err.message : "Could not issue card"),
  });

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-slate-100">Cards</h1>
          <p className="text-sm text-slate-500">The full card number is never stored — only a mask and a hash.</p>
        </div>
        <Button onClick={() => setShowIssue((s) => !s)}>
          <Plus className="h-4 w-4" />
          Issue card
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

      {showIssue && (
        <Card>
          <CardHeader>
            <CardTitle>Issue a new card</CardTitle>
          </CardHeader>
          <CardContent>
            <form
              className="grid grid-cols-1 gap-4 sm:grid-cols-4"
              onSubmit={handleSubmit((values) => {
                setErrorMessage(null);
                issueMutation.mutate(values);
              })}
            >
              <div>
                <Label htmlFor="issueAccountNumber">Account</Label>
                <Select id="issueAccountNumber" defaultValue={selectedAccount} {...register("accountNumber")}>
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
                <Label htmlFor="cardType">Type</Label>
                <Select id="cardType" {...register("cardType")}>
                  <option value="DEBIT">Debit</option>
                  <option value="CREDIT">Credit</option>
                </Select>
              </div>
              <div>
                <Label htmlFor="dailyLimitMinor">Daily limit</Label>
                <Input id="dailyLimitMinor" type="number" step="0.01" min={0.01} {...register("dailyLimitMinor")} />
                {errors.dailyLimitMinor && (
                  <p className="mt-1 text-xs text-red-400">{errors.dailyLimitMinor.message}</p>
                )}
              </div>
              <div>
                <Label htmlFor="initialPin">Initial PIN</Label>
                <Input id="initialPin" maxLength={4} {...register("initialPin")} />
                {errors.initialPin && <p className="mt-1 text-xs text-red-400">{errors.initialPin.message}</p>}
              </div>
              <div className="sm:col-span-4">
                {errorMessage && <Alert tone="error" className="mb-3">{errorMessage}</Alert>}
                <Button type="submit" isLoading={issueMutation.isPending}>
                  Issue card
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
        {!selectedAccount && <p className="text-sm text-slate-500">Select an account to see its cards.</p>}
        {selectedAccount && cardsQuery.isSuccess && cardsQuery.data.length === 0 && (
          <p className="text-sm text-slate-500">No cards for this account yet.</p>
        )}
        {(cardsQuery.data ?? []).map((card) => (
          <CardTile key={card.id} card={card} accessToken={accessToken!} />
        ))}
      </div>
    </div>
  );
}
