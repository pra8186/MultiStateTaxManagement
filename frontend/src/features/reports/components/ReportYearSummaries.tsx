import type { TaxReportYearSummary } from '@/api/reportApi';
import { formatCurrency } from '@/lib/format';

interface ReportYearSummariesProps {
  summaries: TaxReportYearSummary[];
}

export function ReportYearSummaries({ summaries }: ReportYearSummariesProps) {
  if (summaries.length === 0) {
    return null;
  }

  return (
    <div className="surface-card overflow-hidden">
      <div className="border-b border-border px-5 py-4 sm:px-6">
        <h3 className="text-base font-bold text-navy">Year-wise deduction summary</h3>
        <p className="mt-0.5 text-xs text-text-secondary">
          Tax breakdown by calendar year within your selected range.
        </p>
      </div>
      <div className="divide-y divide-border">
        {summaries.map((summary) => (
          <div key={summary.taxYear} className="px-5 py-5 sm:px-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
              <h4 className="text-sm font-bold text-navy">Tax year {summary.taxYear}</h4>
              <p className="text-sm text-text-secondary">
                Net after tax:{' '}
                <span className="font-semibold text-text-primary">
                  {formatCurrency(summary.netIncomeAfterTax, { precise: true })}
                </span>
              </p>
            </div>
            <dl className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div>
                <dt className="text-xs uppercase tracking-wide text-text-secondary">Income</dt>
                <dd className="mt-1 text-sm font-medium text-text-primary">
                  {formatCurrency(summary.totalIncome, { precise: true })}
                </dd>
              </div>
              <div>
                <dt className="text-xs uppercase tracking-wide text-text-secondary">Tax deducted</dt>
                <dd className="mt-1 text-sm font-medium text-text-primary">
                  {formatCurrency(summary.totalTaxDeducted, { precise: true })}
                </dd>
              </div>
              {summary.federalTax != null && summary.federalTax > 0 ? (
                <div>
                  <dt className="text-xs uppercase tracking-wide text-text-secondary">Federal tax</dt>
                  <dd className="mt-1 text-sm font-medium text-text-primary">
                    {formatCurrency(summary.federalTax, { precise: true })}
                  </dd>
                </div>
              ) : null}
            </dl>
            {summary.states && summary.states.length > 0 ? (
              <div className="mt-4 overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="text-xs font-semibold uppercase tracking-wider text-text-secondary">
                    <tr>
                      <th className="py-2 pr-4">State</th>
                      <th className="py-2 pr-4">State tax</th>
                      <th className="py-2 pr-4">Standard deduction</th>
                      <th className="py-2 pr-4">Dependent exemption</th>
                      <th className="py-2">Reciprocity credit</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {summary.states.map((state) => (
                      <tr key={state.stateCode}>
                        <td className="py-2 pr-4 font-medium text-text-primary">
                          {state.stateName}
                        </td>
                        <td className="py-2 pr-4 tabular-nums text-text-secondary">
                          {state.stateTaxDeducted != null
                            ? formatCurrency(state.stateTaxDeducted, { precise: true })
                            : '—'}
                        </td>
                        <td className="py-2 pr-4 tabular-nums text-text-secondary">
                          {state.standardDeduction != null
                            ? formatCurrency(state.standardDeduction, { precise: true })
                            : '—'}
                        </td>
                        <td className="py-2 pr-4 tabular-nums text-text-secondary">
                          {state.dependentExemption != null
                            ? formatCurrency(state.dependentExemption, { precise: true })
                            : '—'}
                        </td>
                        <td className="py-2 tabular-nums text-text-secondary">
                          {state.reciprocityCredit != null
                            ? formatCurrency(state.reciprocityCredit, { precise: true })
                            : '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : null}
          </div>
        ))}
      </div>
    </div>
  );
}
