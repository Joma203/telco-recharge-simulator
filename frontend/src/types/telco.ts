export type SearchMode = "msisdn" | "documentNumber" | "id";

export type RechargeType = "BALANCE_USD" | "DATA_MB" | "DATA_GB";

export type TransactionType = "CALL_MIN" | "SMS" | "NAVIGATION_MB";

export type TransactionStatus = "COMPLETED" | "REJECTED";

export interface LineBalanceDto {
  balanceUsd: number | string;
  dataMb: number;
  updatedAt?: string;
}

export interface CustomerLineDto {
  msisdn: string;
  lineStatus: string;
  primary: boolean;
  balance: LineBalanceDto | null;
}

export interface CustomerResponse {
  id: number;
  fullName: string;
  documentNumber: string;
  email: string;
  status: string;
  lines: CustomerLineDto[];
}

export interface RechargeRequest {
  rechargeType: RechargeType;
  amountInput: number;
}

export interface RechargeResult {
  rechargeId: number;
  msisdn: string;
  rechargeType: RechargeType;
  amountInput: number | string;
  convertedMb?: number | string | null;
  balanceUsd: number | string;
  dataMb: number;
}

export interface RechargeRecord {
  id: number;
  rechargeType: RechargeType;
  amountInput: number | string;
  creditedUsd?: number | string | null;
  creditedMb?: number | string | null;
  createdAt?: string;
}

export interface UsageSimulationRequest {
  transactionType: TransactionType;
  quantity: number;
}

export interface UsageSimulationResult {
  transactionId: number;
  msisdn: string;
  transactionType: TransactionType;
  quantity: number | string;
  chargedUsd: number | string;
  balanceUsd: number | string;
  dataMb: number;
  status: TransactionStatus;
  failureReason?: string | null;
}

export interface UsageTransactionRecord {
  id: number;
  transactionType: TransactionType;
  quantity: number | string;
  chargedUsd: number | string;
  status: TransactionStatus;
  failureReason?: string | null;
  createdAt?: string;
}

export interface RateTariff {
  id?: number;
  transactionType: TransactionType;
  unit: string;
  rateUsd: number | string;
  active?: boolean;
}