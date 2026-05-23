import { Calendar, Loader2 } from 'lucide-react';

interface YearSelectProps {
  value: number;
  onChange: (year: number) => void;
  options: readonly number[];
  loading?: boolean;
}

export function YearSelect({ value, onChange, options, loading }: YearSelectProps) {
  return (
    <label className="flex shrink-0 items-center gap-2 rounded-md border border-border bg-bg-elevated px-3 py-2.5 text-sm shadow-sm transition-colors focus-within:border-navy-light focus-within:ring-2 focus-within:ring-navy/10">
      {loading ? (
        <Loader2 className="h-4 w-4 shrink-0 animate-spin text-navy" aria-hidden />
      ) : (
        <Calendar className="h-4 w-4 shrink-0 text-navy" aria-hidden />
      )}
      <span className="font-semibold text-text-secondary">Tax year</span>
      <select
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        disabled={loading || options.length === 0}
        className="cursor-pointer border-0 bg-transparent py-0 pl-1 pr-6 text-sm font-bold text-navy focus:outline-none focus:ring-0 disabled:cursor-wait disabled:opacity-70"
      >
        {options.map((y) => (
          <option key={y} value={y}>
            {y}
          </option>
        ))}
      </select>
    </label>
  );
}
