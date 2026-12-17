import type { CustomerLineDto, CustomerResponse } from "../types/telco";

interface CustomerLinesPanelProps {
  customer: CustomerResponse;
  selectedMsisdn: string | null;
  onSelectLine: (msisdn: string) => void;
}

function formatUsd(val: number | string | undefined | null): string {
  if (val === null || val === undefined || val === "") return "Sin registro";
  const parsed = Number(val);
  return Number.isFinite(parsed) ? `$${parsed.toFixed(2)}` : "Sin registro";
}

function formatMb(mb: number | undefined | null): string {
  if (mb === null || mb === undefined) return "Sin registro";
  const parsed = Number(mb);
  if (!Number.isFinite(parsed)) return "Sin registro";
  return `${parsed} MB (${(parsed / 1024).toFixed(2)} GB)`;
}

function LineCard({
  line,
  selected,
  onSelect,
}: {
  line: CustomerLineDto;
  selected: boolean;
  onSelect: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onSelect}
      className={`line-card ${selected ? "selected" : ""}`}
    >
      <div className="line-header">
        <strong>{line.msisdn}</strong>
        <span className={`badge status-${line.lineStatus.toLowerCase()}`}>
          {line.lineStatus}
        </span>
      </div>
      <div className="line-meta">
        {line.primary ? "Línea principal" : "Línea secundaria"}
      </div>
      <div className="metrics">
        <div>
          <small>Saldo USD</small>
          <div>{formatUsd(line.balance?.balanceUsd)}</div>
        </div>
        <div>
          <small>Paquete datos</small>
          <div>{formatMb(line.balance?.dataMb)}</div>
        </div>
      </div>
    </button>
  );
}

export function CustomerLinesPanel({
  customer,
  selectedMsisdn,
  onSelectLine,
}: CustomerLinesPanelProps) {
  return (
    <section className="card full-span">
      <div className="customer-top">
        <div>
          <h2>{customer.fullName}</h2>
          <p className="muted">
            ID #{customer.id} · Doc: {customer.documentNumber} · {customer.email}
          </p>
        </div>
        <span className={`badge status-${customer.status.toLowerCase()}`}>
          {customer.status}
        </span>
      </div>

      <h3>Líneas del cliente</h3>
      <div className="lines-grid">
        {customer.lines.map((line) => (
          <LineCard
            key={line.msisdn}
            line={line}
            selected={line.msisdn === selectedMsisdn}
            onSelect={() => onSelectLine(line.msisdn)}
          />
        ))}
      </div>
    </section>
  );
}