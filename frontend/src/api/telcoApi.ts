import type {
    CustomerResponse,
    RateTariff,
    RechargeRecord,
    RechargeRequest,
    RechargeResult,
    SearchMode,
    UsageSimulationRequest,
    UsageSimulationResult,
    UsageTransactionRecord,
} from "../types/telco";

export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    headers: {
      "Content-Type": "application/json",
      ...(init?.headers ?? {}),
    },
    ...init,
  });

  const rawText = await response.text();
  let parsedBody: Record<string, unknown> | null = null;

  if (rawText) {
    try {
      parsedBody = JSON.parse(rawText) as Record<string, unknown>;
    } catch {
      parsedBody = null;
    }
  }

  if (!response.ok) {
    const backendMessage =
      (parsedBody?.message as string | undefined) ||
      (parsedBody?.detail as string | undefined) ||
      (parsedBody?.error as string | undefined) ||
      `Error HTTP ${response.status}`;
    throw new ApiError(backendMessage, response.status);
  }

  return parsedBody as T;
}

export function getTariffs(): Promise<RateTariff[]> {
  return request<RateTariff[]>("/api/tariffs");
}

export function searchCustomer(
  mode: SearchMode,
  rawValue: string
): Promise<CustomerResponse> {
  const value = encodeURIComponent(rawValue.trim());

  switch (mode) {
    case "id":
      return request<CustomerResponse>(`/api/customers/${value}`);
    case "documentNumber":
      return request<CustomerResponse>(`/api/customers?documentNumber=${value}`);
    case "msisdn":
      return request<CustomerResponse>(`/api/customers?msisdn=${value}`);
  }
}

export function createRecharge(
  msisdn: string,
  payload: RechargeRequest
): Promise<RechargeResult> {
  return request<RechargeResult>(
    `/api/lines/${encodeURIComponent(msisdn)}/recharges`,
    {
      method: "POST",
      body: JSON.stringify(payload),
    }
  );
}

export function getRechargeHistory(msisdn: string): Promise<RechargeRecord[]> {
  return request<RechargeRecord[]>(
    `/api/lines/${encodeURIComponent(msisdn)}/recharges`
  );
}

export function simulateUsage(
  msisdn: string,
  payload: UsageSimulationRequest
): Promise<UsageSimulationResult> {
  return request<UsageSimulationResult>(
    `/api/lines/${encodeURIComponent(msisdn)}/transactions/simulate`,
    {
      method: "POST",
      body: JSON.stringify(payload),
    }
  );
}

export function getUsageHistory(
  msisdn: string
): Promise<UsageTransactionRecord[]> {
  return request<UsageTransactionRecord[]>(
    `/api/lines/${encodeURIComponent(msisdn)}/transactions`
  );
}