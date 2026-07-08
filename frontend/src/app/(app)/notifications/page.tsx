"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Bell, Mail } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { accountsByOwner } from "@/lib/api/accounts";
import { notificationsByAccount } from "@/lib/api/notifications";
import { formatDateTime } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Badge } from "@/components/ui/badge";

export default function NotificationsPage() {
  const { user, accessToken } = useAuth();
  const [selectedAccount, setSelectedAccount] = useState("");

  const accountsQuery = useQuery({
    queryKey: ["accounts", user?.email],
    queryFn: () => accountsByOwner(accessToken!, user!.email),
    enabled: !!user && !!accessToken,
  });
  const accounts = accountsQuery.data ?? [];

  const notificationsQuery = useQuery({
    queryKey: ["notifications", selectedAccount],
    queryFn: () => notificationsByAccount(accessToken!, selectedAccount),
    enabled: !!accessToken && !!selectedAccount,
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-semibold text-slate-100">Notifications</h1>
        <p className="text-sm text-slate-500">
          No real email/SMS provider is wired up — these are simulated deliveries, logged and shown here instead.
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

      <div className="space-y-3">
        {selectedAccount && (notificationsQuery.data ?? []).length === 0 && (
          <p className="text-sm text-slate-500">No notifications for this account yet.</p>
        )}
        {(notificationsQuery.data ?? []).map((n) => (
          <Card key={n.id}>
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-slate-200">
                <Mail className="h-4 w-4 text-emerald-400" />
                {n.subject}
              </CardTitle>
              <div className="flex items-center gap-2">
                <Badge tone={n.type === "FRAUD_ALERT" ? "danger" : "info"}>{n.type.replace("_", " ")}</Badge>
                <Badge tone="neutral">{n.channel}</Badge>
              </div>
            </CardHeader>
            <CardContent>
              <p className="text-sm text-slate-300">{n.body}</p>
              <p className="mt-2 flex items-center gap-1 text-xs text-slate-500">
                <Bell className="h-3 w-3" />
                {formatDateTime(n.createdAt)}
              </p>
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
