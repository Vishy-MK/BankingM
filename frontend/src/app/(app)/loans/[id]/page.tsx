"use client";

import { use } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, CheckCircle2 } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { loanSchedule, payInstallment } from "@/lib/api/loans";
import { formatDate, formatMoney } from "@/lib/format";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Table, THead, TBody, TR, TH, TD } from "@/components/ui/table";

export default function LoanSchedulePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const loanId = Number(id);
  const { accessToken } = useAuth();
  const queryClient = useQueryClient();

  const scheduleQuery = useQuery({
    queryKey: ["loan-schedule", loanId],
    queryFn: () => loanSchedule(accessToken!, loanId),
    enabled: !!accessToken,
  });

  const payMutation = useMutation({
    mutationFn: (installmentNumber: number) => payInstallment(accessToken!, loanId, installmentNumber),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["loan-schedule", loanId] }),
  });

  const schedule = scheduleQuery.data ?? [];
  const totalPrincipal = schedule.reduce((sum, p) => sum + p.principalMinor, 0);
  const totalInterest = schedule.reduce((sum, p) => sum + p.interestMinor, 0);

  return (
    <div className="max-w-3xl space-y-6">
      <Link href="/loans" className="inline-flex items-center gap-1 text-sm text-slate-400 hover:text-slate-200">
        <ArrowLeft className="h-4 w-4" />
        Back to loans
      </Link>

      <div>
        <h1 className="text-2xl font-semibold text-slate-100">Repayment schedule</h1>
        <p className="text-sm text-slate-500">Loan #{loanId}</p>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
        <Card>
          <CardHeader>
            <CardTitle>Installments</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-semibold text-slate-100">{schedule.length}</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Total principal</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-semibold text-slate-100">{formatMoney(totalPrincipal)}</p>
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Total interest</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-2xl font-semibold text-slate-100">{formatMoney(totalInterest)}</p>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Installments</CardTitle>
        </CardHeader>
        <CardContent>
          <Table>
            <THead>
              <TR>
                <TH>#</TH>
                <TH>Due date</TH>
                <TH>Principal</TH>
                <TH>Interest</TH>
                <TH>Total</TH>
                <TH>Status</TH>
                <TH></TH>
              </TR>
            </THead>
            <TBody>
              {schedule.map((p) => (
                <TR key={p.installmentNumber}>
                  <TD>{p.installmentNumber}</TD>
                  <TD>{formatDate(p.dueDate)}</TD>
                  <TD>{formatMoney(p.principalMinor)}</TD>
                  <TD>{formatMoney(p.interestMinor)}</TD>
                  <TD>{formatMoney(p.totalMinor)}</TD>
                  <TD>
                    <Badge tone={p.status === "PAID" ? "success" : p.status === "LATE" ? "danger" : "neutral"}>
                      {p.status}
                    </Badge>
                  </TD>
                  <TD>
                    {p.status !== "PAID" && (
                      <Button
                        size="sm"
                        variant="secondary"
                        isLoading={payMutation.isPending}
                        onClick={() => payMutation.mutate(p.installmentNumber)}
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        Mark paid
                      </Button>
                    )}
                  </TD>
                </TR>
              ))}
            </TBody>
          </Table>
        </CardContent>
      </Card>
    </div>
  );
}
