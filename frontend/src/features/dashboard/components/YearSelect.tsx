interface YearSelectProps {
  value: number;
  onChange: (year: number) => void;
  options: readonly number[];
}

export function YearSelect({ value, onChange, options }: YearSelectProps) {
  return (
    <label className="flex items-center gap-2 text-sm text-text-secondary">
      <span>Tax year</span>
      <select
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="rounded border border-border bg-bg-input px-3 py-1.5 text-sm text-text-primary focus:border-accent focus:outline-none focus:ring-1 focus:ring-accent"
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
