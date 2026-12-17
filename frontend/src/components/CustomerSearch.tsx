import { useState } from "react";
import type { SyntheticEvent } from "react";
import type { SearchMode } from "../types/telco";

interface CustomerSearchProps {
  onSearch: (mode: SearchMode, value: string) => Promise<void>;
  loading: boolean;
}

const SEED_SHORTCUTS: Array<{ label: string; mode: SearchMode; value: string }> = [
  { label: "50370001111 (Ana)", mode: "msisdn", value: "50370001111" },
  { label: "06123456-3 (Carlos)", mode: "documentNumber", value: "06123456-3" },
  { label: "50370005555 (Sin saldo)", mode: "msisdn", value: "50370005555" },
];

export function CustomerSearch({ onSearch, loading }: CustomerSearchProps) {
  const [mode, setMode] = useState<SearchMode>("msisdn");
  const [value, setValue] = useState("50370001111");

  async function handleSubmit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!value.trim()) return;
    await onSearch(mode, value);
  }

  async function handleQuickSelect(
    nextMode: SearchMode,
    nextValue: string
  ) {
    setMode(nextMode);
    setValue(nextValue);
    await onSearch(nextMode, nextValue);
  }

  return (
    <section className="card full-span">
      <div className="card-header">
        <h2>Búsqueda de Cliente</h2>
      </div>

      <form onSubmit={handleSubmit} className="row-form">
        <label>
          <span>Buscar por</span>
          <select
            value={mode}
            onChange={(e) => setMode(e.target.value as SearchMode)}
          >
            <option value="msisdn">MSISDN (línea)</option>
            <option value="documentNumber">Número de documento</option>
            <option value="id">ID de cliente</option>
          </select>
        </label>

        <label className="grow">
          <span>Valor</span>
          <input
            type="text"
            value={value}
            onChange={(e) => setValue(e.target.value)}
            placeholder="Ej. 50370001111, 04512345-7 o 1"
            required
          />
        </label>

        <button type="submit" className="btn primary" disabled={loading}>
          {loading ? "Buscando..." : "Buscar"}
        </button>
      </form>
    </section>
  );
}