import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { BarChart3 } from 'lucide-react';

import { formatCurrency } from '@/lib/format';
import {
  CHART_COLORS,
  CHART_TOOLTIP_CONTENT_STYLE,
  CHART_TOOLTIP_CURSOR_STYLE,
  CHART_TOOLTIP_ITEM_STYLE,
  CHART_TOOLTIP_LABEL_STYLE,
} from '../chartTheme';
import { ChartCard } from './ChartCard';

interface TaxBreakdownChartProps {
  federalTax: number;
  totalStateTax: number;
}

export function TaxBreakdownChart({ federalTax, totalStateTax }: TaxBreakdownChartProps) {
  const data = [
    { name: 'Federal', amount: federalTax, fill: CHART_COLORS.accentLight },
    { name: 'State (total)', amount: totalStateTax, fill: CHART_COLORS.green },
  ];

  return (
    <ChartCard
      title="Tax breakdown"
      description="Federal versus combined state tax liability."
      icon={<BarChart3 className="h-4 w-4" aria-hidden />}
    >
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: 0, bottom: 0 }}>
          <CartesianGrid stroke={CHART_COLORS.border} strokeDasharray="3 3" vertical={false} />
          <XAxis
            dataKey="name"
            stroke={CHART_COLORS.textMuted}
            tick={{ fontSize: 12 }}
            axisLine={{ stroke: CHART_COLORS.border }}
            tickLine={false}
          />
          <YAxis
            stroke={CHART_COLORS.textMuted}
            tick={{ fontSize: 12 }}
            axisLine={{ stroke: CHART_COLORS.border }}
            tickLine={false}
            tickFormatter={(v: number) => formatCurrency(v)}
          />
          <Tooltip
            contentStyle={CHART_TOOLTIP_CONTENT_STYLE}
            labelStyle={CHART_TOOLTIP_LABEL_STYLE}
            itemStyle={CHART_TOOLTIP_ITEM_STYLE}
            cursor={CHART_TOOLTIP_CURSOR_STYLE}
            formatter={(value: number) => formatCurrency(value)}
          />
          <Bar dataKey="amount" radius={[6, 6, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}
