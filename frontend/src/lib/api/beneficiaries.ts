import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export type BeneficiaryStatus = "PENDING_VERIFICATION" | "ACTIVE" | "REMOVED";

export interface BeneficiaryView {
  id: number;
  ownerAccountNumber: string;
  beneficiaryAccountNumber: string;
  nickname: string | null;
  status: BeneficiaryStatus;
  dailyLimitMinor: number;
  activeAt: string | null;
  /** Only present when the backend runs with bankingm.beneficiary.demo-mode=true (no real SMS/email provider is wired up). */
  devOtp: string | null;
}

export function beneficiariesByOwner(token: string, ownerAccountNumber: string): Promise<BeneficiaryView[]> {
  return apiFetch(serviceUrls.ledger, `/api/v1/beneficiaries/owner/${ownerAccountNumber}`, { token });
}

export function addBeneficiary(
  token: string,
  input: { ownerAccountNumber: string; beneficiaryAccountNumber: string; nickname: string; dailyLimitMinor: number },
): Promise<BeneficiaryView> {
  return apiFetch(serviceUrls.ledger, "/api/v1/beneficiaries", { method: "POST", body: input, token });
}

export function verifyBeneficiary(token: string, id: number, otp: string): Promise<BeneficiaryView> {
  return apiFetch(serviceUrls.ledger, `/api/v1/beneficiaries/${id}/verify`, {
    method: "POST",
    body: { otp },
    token,
  });
}
