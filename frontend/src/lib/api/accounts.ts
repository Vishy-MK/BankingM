import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export type AccountType = "CHECKING" | "SAVINGS";
export type AccountStatus = "ACTIVE" | "FROZEN" | "CLOSED";

export interface AccountView {
  id: number;
  accountNumber: string;
  routingNumber: string;
  accountType: AccountType;
  currency: string;
  availableBalanceMinor: number;
  currentBalanceMinor: number;
  interestRateBps: number;
  status: AccountStatus;
  dailyLimitMinor: number;
}

export function openAccount(
  token: string,
  input: { ownerEmail: string; accountType: AccountType; currency: string; initialDepositMinor: number },
): Promise<AccountView> {
  return apiFetch(serviceUrls.ledger, "/api/v1/accounts", { method: "POST", body: input, token });
}

export function accountsByOwner(token: string, ownerEmail: string): Promise<AccountView[]> {
  return apiFetch(serviceUrls.ledger, `/api/v1/accounts/owner/${encodeURIComponent(ownerEmail)}`, { token });
}

export function freezeAccount(token: string, accountNumber: string): Promise<void> {
  return apiFetch(serviceUrls.ledger, `/api/v1/accounts/${accountNumber}/freeze`, { method: "POST", token });
}

export function unfreezeAccount(token: string, accountNumber: string): Promise<void> {
  return apiFetch(serviceUrls.ledger, `/api/v1/accounts/${accountNumber}/unfreeze`, { method: "POST", token });
}
