import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export interface TransferRequest {
  idempotencyKey: string;
  fromAccountNumber: string;
  toAccountNumber: string;
  amountMinor: number;
  currency: string;
  beneficiaryId?: number | null;
}

export interface TransferResponse {
  transactionId: number;
  idempotencyKey: string;
  status: "COMPLETED" | "FAILED";
  replayed: boolean;
}

export function transfer(token: string, request: TransferRequest): Promise<TransferResponse> {
  return apiFetch(serviceUrls.ledger, "/api/v1/transfers", { method: "POST", body: request, token });
}
