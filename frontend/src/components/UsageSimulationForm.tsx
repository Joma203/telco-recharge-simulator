import { useState } from "react";
import type { SyntheticEvent } from "react";
import type { TransactionType, UsageSimulationResult } from "../types/telco";

interface UsageSimulationFormProps {
  msisdn: string;
  onSubmitSimulation: (
    transactionType: TransactionType,
    quantity: number
  ) => Promise<UsageSimulationResult | null>;
  submitting: boolean;
}

function formatUsd(value: number | string | undefined | null): string {
  if (value === null || value === undefined || value === "") return "$0.00";
  const parsed = Number(value);
  return Number.isFinite(parsed) ? `$${parsed.toFixed(2)}` : "$0.00";
}

function formatMb(value: number | undefined | null): string {
  if (value === null || value === undefined) return "0 MB";
  const parsed = Number(value);
  return Number.isFinite(parsed) ? `${parsed} MB` : "0 MB";
}

export function UsageSimulationForm({
  msisdn,
  onSubmitSimulation,
  submitting,
}: UsageSimulationFormProps) {
  const [transactionType, setTransactionType] =
    useState<TransactionType>("CALL_MIN");
  const [quantity, setQuantity] = useState("3");
  const [lastResult, setLastResult] = useState<UsageSimulationResult | null>(
    null
  );
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  async function handleSubmit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMsg(null);
    const numeric = Number(quantity);
    if (!Number.isFinite(numeric) || numeric <= 0) {
      setErrorMsg("Ingresa una cantidad mayor que cero.");
      return;
    }

    try {
      const res = await onSubmitSimulation(transactionType, numeric);
      if (res) {
        setLastResult(res);
      }
    } catch (err) {
      setLastResult(null);
      setErrorMsg(
        err instanceof Error ? err.message : "Error al simular consumo"
      );
    }
  }

  return (
    <section className="card">
      <h2>Simular Consumo ({msisdn})</h2>
      <form onSubmit={handleSubmit} className="stack-form">
        <label>
          <span>Tipo de consumo</span>
          <select
            value={transactionType}
            onChange={(e) =>
              setTransactionType(e.target.value as TransactionType)
            }
          >
            <option value="CALL_MIN">Llamada — minutos (CALL_MIN)</option>
            <option value="SMS">SMS — cantidad (SMS)</option>
            <option value="NAVIGATION_MB">Navegación — MB (NAVIGATION_MB)</option>
          </select>
        </label>

        <label>
          <span>Cantidad</span>
          <input
            type="number"
            step="any"
            min="0.01"
            value={quantity}
            onChange={(e) => setQuantity(e.target.value)}
            required
          />
        </label>

        <button type="submit" className="btn accent" disabled={submitting}>
          {submitting ? "Simulando..." : "Simular consumo"}
        </button>
      </form>

      {errorMsg && <div className="feedback error">{errorMsg}</div>}
      {lastResult && (
        <div
          className={`feedback ${
            lastResult.status === "REJECTED" ? "error" : "ok"
          }`}
        >
          <strong>{lastResult.status}</strong> (#{lastResult.transactionId}) ·
          Cobrado: <strong>{formatUsd(lastResult.chargedUsd)}</strong> ·
          Saldo: <strong>{formatUsd(lastResult.balanceUsd)}</strong> ·
          Datos: <strong>{formatMb(lastResult.dataMb)}</strong>
          {lastResult.failureReason ? ` · Motivo: ${lastResult.failureReason}` : ""}
        </div>
      )}
    </section>
  );
}