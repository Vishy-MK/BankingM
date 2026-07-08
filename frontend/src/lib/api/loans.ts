import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export type LoanType = "PERSONAL" | "EDUCATION" | "HOME" | "AUTO";
export type LoanStatus = "REJECTED" | "ACTIVE" | "CLOSED";

export interface LoanView {
  id: number;
  accountNumber: string;
  loanType: LoanType;
  principalMinor: number;
  annualRateBps: number;
  termMonths: number;
  status: LoanStatus;
  creditScore: number;
  riskReason: string;
  emiMinor: number | null;
}

export interface LoanPaymentView {
  installmentNumber: number;
  dueDate: string;
  principalMinor: number;
  interestMinor: number;
  totalMinor: number;
  status: "SCHEDULED" | "PAID" | "LATE";
}

export interface LoanApplicationRequest {
  accountNumber: string;
  loanType: LoanType;
  principalMinor: number;
  termMonths: number;
  monthlyIncomeMinor: number;
  monthlyDebtMinor: number;
  existingLoansCount: number;
  latePaymentsCount: number;
}

export function applyForLoan(token: string, input: LoanApplicationRequest): Promise<LoanView> {
  return apiFetch(serviceUrls.loan, "/api/v1/loans/apply", { method: "POST", body: input, token });
}

export function loansByAccount(token: string, accountNumber: string): Promise<LoanView[]> {
  return apiFetch(serviceUrls.loan, `/api/v1/loans/account/${accountNumber}`, { token });
}

export function loanSchedule(token: string, loanId: number): Promise<LoanPaymentView[]> {
  return apiFetch(serviceUrls.loan, `/api/v1/loans/${loanId}/schedule`, { token });
}

export function payInstallment(token: string, loanId: number, installmentNumber: number): Promise<void> {
  return apiFetch(serviceUrls.loan, `/api/v1/loans/${loanId}/payments/${installmentNumber}/pay`, {
    method: "POST",
    token,
  });
}
