import { useMemo } from 'react';
import { Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';

import type { StateTax } from '@/api/computeApi';
import { formatCurrency } from '@/lib/format';
import {
  CHART_COLORS,
  CHART_PALETTE,
  CHART_TOOLTIP_CONTENT_STYLE,
  CHART_TOOLTIP_ITEM_STYLE,
  CHART_TOOLTIP_LABEL_STYLE,
} from '../chartTheme';
import { ChartCard } from './ChartCard';

interface IncomeChartProps {
  states: StateTax[];
}

interface Slice {
  name: string;
  value: number;
}

export function IncomeChart({ states }: IncomeChartProps) {
  const data = useMemo<Slice[]>(
    () =>
      states
        .filter((s) => s.stateIncome > 0)
        .map((s) => ({ name: s.stateName, value: s.stateIncome })),
    [states],
  );

  return (
    <ChartCard title="Income by state" description="Share of gross income earned in each state.">
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={data}
            dataKey="value"
            nameKey="name"
            innerRadius={60}
            outerRadius={95}
            paddingAngle={2}
            stroke={CHART_COLORS.bgCard}
          >
            {data.map((entry, index) => (
              <Cell key={entry.name} fill={CHART_PALETTE[index % CHART_PALETTE.length]} />
            ))}
          </Pie>
          <Tooltip
            contentStyle={CHART_TOOLTIP_CONTENT_STYLE}
            labelStyle={CHART_TOOLTIP_LABEL_STYLE}
            itemStyle={CHART_TOOLTIP_ITEM_STYLE}
            formatter={(value: number) => formatCurrency(value)}
          />
          <Legend
            wrapperStyle={{ fontSize: 12, color: CHART_COLORS.textSecondary }}
            iconType="circle"
          />
        </PieChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}
