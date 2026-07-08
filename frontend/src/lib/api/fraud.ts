import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export interface FraudAlertView {
  transactionId: number;
  accountNumber: string;
  flagged: boolean;
  riskScore: number;
  reason: string;
  createdAt: string;
}

export function fraudAlertsByAccount(token: string, accountNumber: string): Promise<FraudAlertView[]> {
  return apiFetch(serviceUrls.fraud, `/api/v1/fraud-alerts/account/${accountNumber}`, { token });
}
