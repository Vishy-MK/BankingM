import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export type CardType = "DEBIT" | "CREDIT";
export type CardStatus = "ACTIVE" | "FROZEN" | "BLOCKED" | "REPLACED";

export interface CardView {
  id: number;
  accountNumber: string;
  cardNumberMask: string;
  cardType: CardType;
  status: CardStatus;
  dailyLimitMinor: number;
}

export function issueCard(
  token: string,
  input: { accountNumber: string; cardType: CardType; dailyLimitMinor: number; initialPin: string },
): Promise<CardView> {
  return apiFetch(serviceUrls.card, "/api/v1/cards", { method: "POST", body: input, token });
}

export function cardsByAccount(token: string, accountNumber: string): Promise<CardView[]> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/account/${accountNumber}`, { token });
}

export function freezeCard(token: string, id: number): Promise<void> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/${id}/freeze`, { method: "POST", token });
}

export function unfreezeCard(token: string, id: number): Promise<void> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/${id}/unfreeze`, { method: "POST", token });
}

export function setCardDailyLimit(token: string, id: number, dailyLimitMinor: number): Promise<void> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/${id}/daily-limit`, {
    method: "PUT",
    body: { dailyLimitMinor },
    token,
  });
}

export function changeCardPin(token: string, id: number, oldPin: string, newPin: string): Promise<void> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/${id}/change-pin`, {
    method: "POST",
    body: { oldPin, newPin },
    token,
  });
}

export function reportCardLost(token: string, id: number, newPin: string): Promise<CardView> {
  return apiFetch(serviceUrls.card, `/api/v1/cards/${id}/report-lost?newPin=${encodeURIComponent(newPin)}`, {
    method: "POST",
    token,
  });
}
