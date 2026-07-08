import { serviceUrls } from "../config";
import { apiFetch } from "../http";

export interface NotificationView {
  id: number;
  accountNumber: string;
  channel: "EMAIL" | "SMS" | "PUSH";
  type: "FRAUD_ALERT" | "TRANSACTION_ALERT";
  subject: string;
  body: string;
  createdAt: string;
}

export function notificationsByAccount(token: string, accountNumber: string): Promise<NotificationView[]> {
  return apiFetch(serviceUrls.notification, `/api/v1/notifications/account/${accountNumber}`, { token });
}
