import { useMemo } from 'react';
import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { CalendarDays } from 'lucide-react';

import type { StateTax } from '@/api/computeApi';
import { formatNumber } from '@/lib/format';
import {
  CHART_COLORS,
  CHART_TOOLTIP_CONTENT_STYLE,
  CHART_TOOLTIP_CURSOR_STYLE,
  CHART_TOOLTIP_ITEM_STYLE,
  CHART_TOOLTIP_LABEL_STYLE,
} from '../chartTheme';
import { colorForState } from '../stateColors';
import { ChartCard } from './ChartCard';

interface DaysWorkedChartProps {
  states: StateTax[];
}

export function DaysWorkedChart({ states }: DaysWorkedChartProps) {
  const data = useMemo(
    () =>
      [...states]
        .sort((a, b) => b.daysWorked - a.daysWorked)
        .map((s) => ({ name: s.stateCode, days: s.daysWorked })),
    [states],
  );

  return (
    <ChartCard
      title="Days worked by state"
      description="Day count drives state allocation."
      icon={<CalendarDays className="h-4 w-4" aria-hidden />}
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} layout="vertical" margin={{ top: 0, right: 16, left: 0, bottom: 0 }}>
          <CartesianGrid stroke={CHART_COLORS.border} strokeDasharray="3 3" horizontal={false} />
          <XAxis
            type="number"
            stroke={CHART_COLORS.textMuted}
            tick={{ fontSize: 12 }}
            axisLine={{ stroke: CHART_COLORS.border }}
            tickLine={false}
          />
          <YAxis
            type="category"
            dataKey="name"
            stroke={CHART_COLORS.textMuted}
            tick={{ fontSize: 12 }}
            axisLine={{ stroke: CHART_COLORS.border }}
            tickLine={false}
            width={48}
          />
          <Tooltip
            contentStyle={CHART_TOOLTIP_CONTENT_STYLE}
            labelStyle={CHART_TOOLTIP_LABEL_STYLE}
            itemStyle={CHART_TOOLTIP_ITEM_STYLE}
            cursor={CHART_TOOLTIP_CURSOR_STYLE}
            formatter={(value: number) => `${formatNumber(value)} days`}
          />
          <Bar dataKey="days" radius={[0, 6, 6, 0]}>
            {data.map((entry, index) => (
              <Cell key={entry.name} fill={colorForState(entry.name, index)} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}
