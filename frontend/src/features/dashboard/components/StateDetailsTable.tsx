import type { StateTax } from '@/api/computeApi';
import { formatCurrency, formatPercent, formatNumber } from '@/lib/format';
import { FilingBadge } from './FilingBadge';

interface StateDetailsTableProps {
  states: StateTax[];
}

export function StateDetailsTable({ states }: StateDetailsTableProps) {
  return (
    <div className="overflow-hidden rounded border border-border bg-bg-card">
      <div className="border-b border-border px-5 py-4">
        <h3 className="text-sm font-semibold text-text-primary">State details</h3>
        <p className="text-xs text-text-secondary">
          Per-state breakdown of income, days worked, and tax.
        </p>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-bg-input text-xs uppercase tracking-wider text-text-muted">
            <tr>
              <th scope="col" className="px-5 py-3 font-medium">
                State
              </th>
              <th scope="col" className="px-5 py-3 font-medium">
                Days
              </th>
              <th scope="col" className="px-5 py-3 font-medium">
                Income
              </th>
              <th scope="col" className="px-5 py-3 font-medium">
                Tax (after credits)
              </th>
              <th scope="col" className="px-5 py-3 font-medium">
                Effective rate
              </th>
              <th scope="col" className="px-5 py-3 font-medium">
                Status
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {states.map((s) => (
              <tr key={s.stateCode} className="hover:bg-bg-card-hover">
                <td className="px-5 py-3">
                  <div className="font-medium text-text-primary">{s.stateName}</div>
                  <div className="text-xs text-text-muted">{s.stateCode}</div>
                </td>
                <td className="px-5 py-3 text-text-secondary">{formatNumber(s.daysWorked)}</td>
                <td className="px-5 py-3 text-text-secondary">{formatCurrency(s.stateIncome)}</td>
                <td className="px-5 py-3 text-text-primary">
                  {formatCurrency(s.stateTaxAfterCredits, { precise: true })}
                </td>
                <td className="px-5 py-3 text-text-secondary">{formatPercent(s.effectiveRate)}</td>
                <td className="px-5 py-3">
                  <FilingBadge belowThreshold={s.belowThreshold} bracketType={s.bracketType} />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
