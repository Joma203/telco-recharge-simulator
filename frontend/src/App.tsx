import { useCallback, useEffect, useState } from "react";
import {
  createRecharge,
  getRechargeHistory,
  getTariffs,
  getUsageHistory,
  searchCustomer,
  simulateUsage,
} from "./api/telcoApi";
import { CustomerLinesPanel } from "./components/CustomerLinesPanel";
import { CustomerSearch } from "./components/CustomerSearch";
import { LineHistoryTables } from "./components/LineHistoryTables";
import { RechargeForm } from "./components/RechargeForm";
import { UsageSimulationForm } from "./components/UsageSimulationForm";
import type {
  CustomerResponse,
  RateTariff,
  RechargeRecord,
  RechargeType,
  SearchMode,
  TransactionType,
  UsageTransactionRecord,
} from "./types/telco";

const INITIAL_MSISDN = "50370001111";

type TariffItem = RateTariff & {
  costUsd?: number | string;
  unitLabel?: string;
};

function formatCostUsd(costUsd?: number | string): string {
  if (costUsd === undefined || costUsd === null) return "";
  const numeric = typeof costUsd === "number" ? costUsd : Number(costUsd);
  return Number.isFinite(numeric) ? `$${numeric.toFixed(2)}` : `$${String(costUsd)}`;
}

export function App() {
  const [tariffs, setTariffs] = useState<TariffItem[]>([]);
  const [customer, setCustomer] = useState<CustomerResponse | null>(null);
  const [selectedMsisdn, setSelectedMsisdn] = useState<string | null>(null);
  const [recharges, setRecharges] = useState<RechargeRecord[]>([]);
  const [transactions, setTransactions] = useState<UsageTransactionRecord[]>([]);
  const [searching, setSearching] = useState(false);
  const [mutating, setMutating] = useState(false);
  const [globalError, setGlobalError] = useState<string | null>(null);

  const loadHistoryForLine = useCallback(async (msisdn: string) => {
    const [nextRecharges, nextTransactions] = await Promise.all([
      getRechargeHistory(msisdn),
      getUsageHistory(msisdn),
    ]);
    setRecharges(nextRecharges);
    setTransactions(nextTransactions);
  }, []);

  const handleSearch = useCallback(
    async (mode: SearchMode, value: string) => {
      const trimmed = value.trim();
      if (!trimmed) return;

      setSearching(true);
      setGlobalError(null);
      try {
        const found = await searchCustomer(mode, trimmed);
        setCustomer(found);

        const preferredLine =
          mode === "msisdn" && found.lines.some((l) => l.msisdn === trimmed)
            ? trimmed
            : selectedMsisdn && found.lines.some((l) => l.msisdn === selectedMsisdn)
            ? selectedMsisdn
            : found.lines[0]?.msisdn ?? null;

        setSelectedMsisdn(preferredLine);
        if (preferredLine) {
          await loadHistoryForLine(preferredLine);
        } else {
          setRecharges([]);
          setTransactions([]);
        }
      } catch (err) {
        setCustomer(null);
        setSelectedMsisdn(null);
        setRecharges([]);
        setTransactions([]);
        setGlobalError(
          err instanceof Error ? err.message : "No se pudo consultar el cliente"
        );
      } finally {
        setSearching(false);
      }
    },
    [loadHistoryForLine, selectedMsisdn]
  );

  useEffect(() => {
    let cancelled = false;

    getTariffs()
      .then((list) => {
        if (!cancelled) {
          setTariffs((list as TariffItem[]).filter((t) => t.active !== false));
        }
      })
      .catch(() => {
        if (!cancelled) setTariffs([]);
      });

    (async () => {
      setSearching(true);
      setGlobalError(null);
      try {
        const found = await searchCustomer("msisdn", INITIAL_MSISDN);
        if (cancelled) return;

        setCustomer(found);
        const initialLine =
          found.lines.find((l) => l.msisdn === INITIAL_MSISDN)?.msisdn ??
          found.lines[0]?.msisdn ??
          null;
        setSelectedMsisdn(initialLine);

        if (initialLine) {
          const [nextRecharges, nextTransactions] = await Promise.all([
            getRechargeHistory(initialLine),
            getUsageHistory(initialLine),
          ]);
          if (!cancelled) {
            setRecharges(nextRecharges);
            setTransactions(nextTransactions);
          }
        }
      } catch (err) {
        if (!cancelled) {
          setCustomer(null);
          setSelectedMsisdn(null);
          setGlobalError(
            err instanceof Error ? err.message : "No se pudo consultar el cliente"
          );
        }
      } finally {
        if (!cancelled) setSearching(false);
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  async function handleSelectLine(msisdn: string) {
    setSelectedMsisdn(msisdn);
    setGlobalError(null);
    try {
      await loadHistoryForLine(msisdn);
    } catch (err) {
      setGlobalError(
        err instanceof Error ? err.message : "Error cargando historial de línea"
      );
    }
  }

  async function refreshSelectedLineState(msisdn: string, customerId?: number) {
    if (customerId !== undefined) {
      const updatedCustomer = await searchCustomer("id", String(customerId));
      setCustomer(updatedCustomer);
    } else {
      const updatedCustomer = await searchCustomer("msisdn", msisdn);
      setCustomer(updatedCustomer);
    }
    await loadHistoryForLine(msisdn);
  }

  async function handleRecharge(rechargeType: RechargeType, amountInput: number) {
    if (!selectedMsisdn) return null;
    setMutating(true);
    try {
      const result = await createRecharge(selectedMsisdn, {
        rechargeType,
        amountInput,
      });
      await refreshSelectedLineState(selectedMsisdn, customer?.id);
      return result;
    } finally {
      setMutating(false);
    }
  }

  async function handleSimulate(
    transactionType: TransactionType,
    quantity: number
  ) {
    if (!selectedMsisdn) return null;
    setMutating(true);
    try {
      const result = await simulateUsage(selectedMsisdn, {
        transactionType,
        quantity,
      });
      await refreshSelectedLineState(selectedMsisdn, customer?.id);
      return result;
    } finally {
      setMutating(false);
    }
  }

  return (
    <div className="page">
      <header className="topbar">
        <div className="container topbar-flex">
          <div>
            <h1>Telco Recharge Simulator</h1>
            <p className="subtitle">Consola prepago</p>
          </div>

          {tariffs.length > 0 && (
            <div className="topbar-tariffs" aria-label="Tarifas activas">
              {tariffs.map((tariff, index) => {
                const price = formatCostUsd(tariff.costUsd);
                const unit = tariff.unitLabel?.trim();
                return (
                  <span
                    key={tariff.id ?? `${tariff.transactionType}-${index}`}
                    className="tariff-badge"
                  >
                    <strong>{tariff.transactionType}</strong>
                    {price ? `: ${price}` : ""}
                    {unit ? ` / ${unit}` : ""}
                  </span>
                );
              })}
            </div>
          )}
        </div>
      </header>

      <main className="container grid">
        <CustomerSearch onSearch={handleSearch} loading={searching} />

        {globalError && (
          <div className="feedback error full-span" role="alert">
            {globalError}
          </div>
        )}

        {customer && (
          <CustomerLinesPanel
            customer={customer}
            selectedMsisdn={selectedMsisdn}
            onSelectLine={handleSelectLine}
          />
        )}

        {selectedMsisdn && (
          <>
            <RechargeForm
              msisdn={selectedMsisdn}
              onSubmitRecharge={handleRecharge}
              submitting={mutating}
            />
            <UsageSimulationForm
              msisdn={selectedMsisdn}
              onSubmitSimulation={handleSimulate}
              submitting={mutating}
            />
            <LineHistoryTables
              msisdn={selectedMsisdn}
              recharges={recharges}
              transactions={transactions}
            />
          </>
        )}
      </main>
    </div>
  );
}

export default App;