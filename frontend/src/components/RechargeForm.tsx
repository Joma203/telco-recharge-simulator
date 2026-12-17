import { useState } from "react";
import type { SyntheticEvent } from "react";
import type { RechargeResult, RechargeType } from "../types/telco";

interface RechargeFormProps {
  msisdn: string;
  onSubmitRecharge: (
    rechargeType: RechargeType,
    amountInput: number
  ) => Promise<RechargeResult | null>;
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

export function RechargeForm({
  msisdn,
  onSubmitRecharge,
  submitting,
}: RechargeFormProps) {
  const [rechargeType, setRechargeType] = useState<RechargeType>("BALANCE_USD");
  const [amountInput, setAmountInput] = useState("5.00");
  const [lastResult, setLastResult] = useState<RechargeResult | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  async function handleSubmit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMsg(null);
    const numeric = Number(amountInput);
    if (!Number.isFinite(numeric) || numeric <= 0) {
      setErrorMsg("Ingresa una cantidad mayor que cero.");
      return;
    }

    try {
      const res = await onSubmitRecharge(rechargeType, numeric);
      if (res) {
        setLastResult(res);
      }
    } catch (err) {
      setLastResult(null);
      setErrorMsg(err instanceof Error ? err.message : "Error en recarga");
    }
  }

  return (
    <section className="card">
      <h2>Recargar Línea ({msisdn})</h2>
      <form onSubmit={handleSubmit} className="stack-form">
        <label>
          <span>Tipo de recarga</span>
          <select
            value={rechargeType}
            onChange={(e) => setRechargeType(e.target.value as RechargeType)}
          >
            <option value="BALANCE_USD">Saldo USD (BALANCE_USD)</option>
            <option value="DATA_MB">Datos MB (DATA_MB)</option>
            <option value="DATA_GB">Datos GB — 1 GB = 1024 MB (DATA_GB)</option>
          </select>
        </label>

        <label>
          <span>Monto / Cantidad</span>
          <input
            type="number"
            step="any"
            min="0.01"
            value={amountInput}
            onChange={(e) => setAmountInput(e.target.value)}
            required
          />
        </label>

        <button type="submit" className="btn primary" disabled={submitting}>
          {submitting ? "Procesando..." : "Registrar recarga"}
        </button>
      </form>

      {errorMsg && <div className="feedback error">{errorMsg}</div>}
      {lastResult && (
        <div className="feedback ok">
          Recarga #{lastResult.rechargeId} aplicada · Saldo:{" "}
          <strong>{formatUsd(lastResult.balanceUsd)}</strong> · Datos:{" "}
          <strong>{formatMb(lastResult.dataMb)}</strong>
        </div>
      )}
    </section>
  );
}