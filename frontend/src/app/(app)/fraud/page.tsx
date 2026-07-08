"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { ShieldAlert } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import { fraudAlertsByAccount } from "@/lib/api/fraud";
import { formatDateTime } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Badge } from "@/components/ui/badge";
import { Table, THead, TBody, TR, TH, TD } from "@/components/ui/table";

export default function FraudPage() {
  const { user, accessToken } = useAuth();
  const [selectedAccount, setSelectedAccount] = useState("");

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const alertsQuery = useQuery({
    queryKey: ["fraud-alerts", selectedAccount],
    queryFn: () => fraudAlertsByAccount(accessToken!, selectedAccount),
    enabled: !!accessToken && !!selectedAccount,
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-semibold text-slate-100">Fraud alerts</h1>
        <p className="text-sm text-slate-500">
          Every transaction is evaluated by a deterministic rules engine — high amount, velocity, and night-hours
          activity — and every evaluation is recorded here, not just the flagged ones.
        </p>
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

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <ShieldAlert className="h-4 w-4 text-emerald-400" />
            {selectedAccount ? `Evaluations for ${selectedAccount}` : "Select an account above"}
          </CardTitle>
        </CardHeader>
        <CardContent>
          {selectedAccount && (alertsQuery.data ?? []).length === 0 && (
            <p className="text-sm text-slate-500">No transactions evaluated yet for this account.</p>
          )}
          {selectedAccount && (alertsQuery.data ?? []).length > 0 && (
            <Table>
              <THead>
                <TR>
                  <TH>Transaction</TH>
                  <TH>Risk score</TH>
                  <TH>Flagged</TH>
                  <TH>Reason</TH>
                  <TH>Evaluated at</TH>
                </TR>
              </THead>
              <TBody>
                {alertsQuery.data!.map((a) => (
                  <TR key={a.transactionId}>
                    <TD className="font-mono">#{a.transactionId}</TD>
                    <TD>{a.riskScore}</TD>
                    <TD>
                      <Badge tone={a.flagged ? "danger" : "success"}>{a.flagged ? "Flagged" : "Clear"}</Badge>
                    </TD>
                    <TD className="max-w-md text-xs text-slate-400">{a.reason}</TD>
                    <TD className="text-xs text-slate-500">{formatDateTime(a.createdAt)}</TD>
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
