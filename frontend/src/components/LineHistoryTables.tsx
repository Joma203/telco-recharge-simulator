import type { RechargeRecord, UsageTransactionRecord } from "../types/telco";

interface LineHistoryTablesProps {
  msisdn: string;
  recharges: RechargeRecord[];
  transactions: UsageTransactionRecord[];
}

function formatAmountUsd(value: number | string | undefined | null): string {
  if (value === null || value === undefined || value === "") return "—";
  const parsed = Number(value);
  return Number.isFinite(parsed) ? `$${parsed.toFixed(2)}` : "—";
}

export function LineHistoryTables({
  msisdn,
  recharges,
  transactions,
}: LineHistoryTablesProps) {
  return (
    <section className="card full-span">
      <h2>Historiales de la línea {msisdn}</h2>
      <div className="history-grid">
        <div>
          <h3>Recargas</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Tipo</th>
                  <th>Entrada</th>
                  <th>Acreditado</th>
                </tr>
              </thead>
              <tbody>
                {recharges.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="muted">
                      Sin recargas registradas
                    </td>
                  </tr>
                ) : (
                  recharges.map((r) => (
                    <tr key={r.id}>
                      <td>{r.id}</td>
                      <td>{r.rechargeType}</td>
                      <td>{r.amountInput}</td>
                      <td>
                        {r.rechargeType === "BALANCE_USD" &&
                        r.creditedUsd != null
                          ? formatAmountUsd(r.creditedUsd)
                          : r.creditedMb != null
                          ? `${r.creditedMb} MB`
                          : "—"}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div>
          <h3>Simulaciones de consumo</h3>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Tipo</th>
                  <th>Cant.</th>
                  <th>Cobro</th>
                  <th>Estado</th>
                  <th>Motivo</th>
                </tr>
              </thead>
              <tbody>
                {transactions.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="muted">
                      Sin transacciones registradas
                    </td>
                  </tr>
                ) : (
                  transactions.map((t) => {
                    const normalizedStatus = (t.status ?? "").toLowerCase();
                    return (
                      <tr key={t.id}>
                        <td>{t.id}</td>
                        <td>{t.transactionType}</td>
                        <td>{t.quantity}</td>
                        <td>{formatAmountUsd(t.chargedUsd)}</td>
                        <td>
                          <span className={`badge status-${normalizedStatus}`}>
                            {t.status || "UNKNOWN"}
                          </span>
                        </td>
                        <td>{t.failureReason || "—"}</td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </section>
  );
}