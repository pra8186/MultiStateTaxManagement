import type { StateTax } from '@/api/computeApi';
import { formatCurrency, formatPercent, formatNumber } from '@/lib/format';
import { colorForState } from '../stateColors';
import { FilingBadge } from './FilingBadge';

interface StateDetailsTableProps {
  states: StateTax[];
}

export function StateDetailsTable({ states }: StateDetailsTableProps) {
  return (
    <div className="surface-card overflow-hidden">
      <div className="border-b border-border px-5 py-4 sm:px-6">
        <h3 className="text-base font-bold text-navy">State details</h3>
        <p className="mt-0.5 text-xs text-text-secondary">
          Per-state breakdown of income, days worked, and tax.
        </p>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="bg-bg-elevated text-xs font-semibold uppercase tracking-wider text-navy">
            <tr>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                State
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Days
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Income
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Tax (after credits)
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Effective rate
              </th>
              <th scope="col" className="px-5 py-3 font-medium sm:px-6">
                Status
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {states.map((s, index) => (
              <tr
                key={s.stateCode}
                className={`transition-colors duration-200 hover:bg-bg-card-hover ${
                  index % 2 === 1 ? 'bg-bg-card-hover/30' : ''
                }`}
              >
                <td className="px-5 py-3.5 sm:px-6">
                  <div className="flex items-center gap-2.5">
                    <span
                      aria-hidden
                      className="inline-block h-2.5 w-2.5 flex-shrink-0 rounded-full ring-2 ring-border"
                      style={{ backgroundColor: colorForState(s.stateCode, index) }}
                    />
                    <div>
                      <div className="font-medium text-text-primary">{s.stateName}</div>
                      <div className="text-xs text-text-muted">{s.stateCode}</div>
                    </div>
                  </div>
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {formatNumber(s.daysWorked)}
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {formatCurrency(s.stateIncome)}
                </td>
                <td className="px-5 py-3.5 tabular-nums font-medium text-text-primary sm:px-6">
                  {formatCurrency(s.stateTaxAfterCredits, { precise: true })}
                </td>
                <td className="px-5 py-3.5 tabular-nums text-text-secondary sm:px-6">
                  {formatPercent(s.effectiveRate)}
                </td>
                <td className="px-5 py-3.5 sm:px-6">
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
