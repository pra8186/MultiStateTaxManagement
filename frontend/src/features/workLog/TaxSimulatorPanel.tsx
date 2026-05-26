import { useCallback, useMemo, useState } from 'react';
import { yupResolver } from '@hookform/resolvers/yup';
import { useQuery } from '@tanstack/react-query';
import { Controller, useForm, type Resolver } from 'react-hook-form';
import * as yup from 'yup';
import { Calculator, CheckCircle2 } from 'lucide-react';

import { simulateTax, type TaxSimulationResult } from '@/api/taxSimulationApi';
import { fetchStates } from '@/api/statesApi';
import { showApiErrorToast } from '@/lib/appToast';
import {
  addDaysToDateInput,
  compareDateInputs,
  toDateInputValue,
  yearBoundsForCalendarYear,
} from '@/lib/dates';
import { formatCurrency } from '@/lib/format';

const WORK_TYPES = ['REMOTE', 'ONSITE', 'CONFERENCE', 'RELOCATION'] as const;

type WorkTypeValue = (typeof WORK_TYPES)[number];

interface SimulatorFormValues {
  income: string;
  workDays: string;
  workingState: string;
  workType: WorkTypeValue | '';
}

const YEAR_LIMIT_MESSAGE = 'The number of days should not exceed the current year limit.';

function buildSimulatorSchema() {
  return yup.object({
    income: yup
      .string()
      .required('Income is required')
      .matches(/^\d+(\.\d+)?$/, 'Enter a positive decimal number')
      .test('positive', 'Income must be greater than zero', (v) => {
        if (v === undefined || v === '') return false;
        return Number.parseFloat(v) > 0;
      }),
    workDays: yup
      .string()
      .required('Number of work days is required')
      .matches(/^\d+$/, 'Enter a whole number')
      .test('positive', 'Number of work days must be greater than zero', (v) => {
        if (v === undefined || v === '') return false;
        return Number.parseInt(v, 10) > 0;
      }),
    workingState: yup.string().required('Working state is required'),
    workType: yup
      .string()
      .oneOf([...WORK_TYPES], 'Work type is required')
      .required('Work type is required'),
  });
}

interface TaxSimulatorPanelProps {
  userId: string;
}

export function TaxSimulatorPanel({ userId }: TaxSimulatorPanelProps) {
  const today = useMemo(() => toDateInputValue(new Date()), []);
  const calendarYear = useMemo(() => new Date().getFullYear(), []);
  const { max: yearEnd } = useMemo(
    () => yearBoundsForCalendarYear(calendarYear),
    [calendarYear],
  );
  const schema = useMemo(() => buildSimulatorSchema(), []);

  const { data: states = [], isLoading: statesLoading } = useQuery({
    queryKey: ['states'],
    queryFn: fetchStates,
  });

  const {
    register,
    control,
    handleSubmit,
    watch,
    formState: { errors, isValid },
  } = useForm<SimulatorFormValues>({
    resolver: yupResolver(schema) as Resolver<SimulatorFormValues>,
    mode: 'onChange',
    defaultValues: {
      income: '',
      workDays: '',
      workingState: '',
      workType: '',
    },
  });

  const workDaysValue = watch('workDays');
  const [simulating, setSimulating] = useState(false);
  const [result, setResult] = useState<TaxSimulationResult | null>(null);

  const yearLimitExceeded = useMemo(() => {
    if (!workDaysValue || !/^\d+$/.test(workDaysValue)) {
      return false;
    }
    const days = Number.parseInt(workDaysValue, 10);
    if (days <= 0) {
      return false;
    }
    const projectedEnd = addDaysToDateInput(today, days);
    return compareDateInputs(projectedEnd, yearEnd) > 0;
  }, [today, workDaysValue, yearEnd]);

  const canSimulate = Boolean(userId) && isValid && !yearLimitExceeded && !simulating;

  const onSubmit = useCallback(
    async (values: SimulatorFormValues) => {
      if (!userId || yearLimitExceeded) return;
      setSimulating(true);
      setResult(null);
      try {
        const simulation = await simulateTax({
          userId,
          state: values.workingState,
          income: Number.parseFloat(values.income),
          workType: values.workType as WorkTypeValue,
          workDays: Number.parseInt(values.workDays, 10),
        });
        setResult(simulation);
      } catch (err: unknown) {
        showApiErrorToast(err);
      } finally {
        setSimulating(false);
      }
    },
    [userId, yearLimitExceeded],
  );

  return (
    <div className="surface-card flex flex-col gap-6 p-5 sm:p-6">
      <div className="flex items-center gap-2 text-navy">
        <Calculator className="h-5 w-5 shrink-0" aria-hidden />
        <h2 className="text-sm font-semibold text-text-primary">Tax simulator</h2>
      </div>
      <p className="-mt-2 text-xs leading-relaxed text-text-secondary">
        Estimate tax impact for a hypothetical work scenario using your current-year tax profile.
      </p>

      <form className="flex flex-col gap-5" onSubmit={handleSubmit(onSubmit)} noValidate>
        <div>
          <h3 className="page-section-title border-0 pb-0 text-sm">Income</h3>
          <div className="mt-3">
            <label htmlFor="simIncome" className="mb-1.5 block text-sm font-medium text-text-primary">
              Gross income
            </label>
            <input
              id="simIncome"
              type="text"
              inputMode="decimal"
              autoComplete="off"
              placeholder="0.00"
              className="input-field"
              {...register('income')}
            />
            {errors.income ? (
              <p className="mt-1.5 text-sm text-red" role="alert">
                {errors.income.message}
              </p>
            ) : null}
          </div>
        </div>

        <div>
          <h3 className="page-section-title border-0 pb-0 text-sm">Work days</h3>
          <div className="mt-3">
            <label htmlFor="simWorkDays" className="mb-1.5 block text-sm font-medium text-text-primary">
              Number of work days
            </label>
            <input
              id="simWorkDays"
              type="text"
              inputMode="numeric"
              autoComplete="off"
              placeholder="0"
              className="input-field"
              {...register('workDays')}
            />
            {errors.workDays ? (
              <p className="mt-1.5 text-sm text-red" role="alert">
                {errors.workDays.message}
              </p>
            ) : null}
            {yearLimitExceeded ? (
              <div className="mt-3 rounded-lg border-2 border-red/60 bg-red/10 px-3.5 py-3" aria-live="polite">
                <p className="text-sm font-semibold leading-snug text-red" role="alert">
                  {YEAR_LIMIT_MESSAGE}
                </p>
              </div>
            ) : null}
          </div>
        </div>

        <div>
          <h3 className="page-section-title border-0 pb-0 text-sm">Location &amp; type</h3>
          <div className="mt-3 grid grid-cols-1 gap-4">
            <div>
              <label htmlFor="simWorkingState" className="mb-1.5 block text-sm font-medium text-text-primary">
                Working state
              </label>
              <Controller
                name="workingState"
                control={control}
                render={({ field }) => (
                  <select
                    id="simWorkingState"
                    className="select-field"
                    disabled={statesLoading}
                    {...field}
                  >
                    <option value="">Select state</option>
                    {states.map((s) => (
                      <option key={s.stateCode} value={s.stateName}>
                        {s.stateName}
                      </option>
                    ))}
                  </select>
                )}
              />
              {errors.workingState ? (
                <p className="mt-1.5 text-sm text-red" role="alert">
                  {errors.workingState.message}
                </p>
              ) : null}
            </div>

            <div>
              <label htmlFor="simWorkType" className="mb-1.5 block text-sm font-medium text-text-primary">
                Work type
              </label>
              <Controller
                name="workType"
                control={control}
                render={({ field }) => (
                  <select id="simWorkType" className="select-field" {...field}>
                    <option value="">Select work type</option>
                    {WORK_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                )}
              />
              {errors.workType ? (
                <p className="mt-1.5 text-sm text-red" role="alert">
                  {errors.workType.message}
                </p>
              ) : null}
            </div>
          </div>
        </div>

        <div className="flex justify-center border-t border-border pt-4">
          <button type="submit" disabled={!canSimulate} className="btn-primary min-w-[9rem] px-8">
            {simulating ? 'Simulating…' : 'Show'}
          </button>
        </div>

        {result ? (
          <div
            className="rounded-lg border border-green/40 bg-green/10 px-3.5 py-3"
            aria-live="polite"
          >
            <p className="mb-3 flex items-center gap-2 text-sm font-semibold text-green" role="status">
              <CheckCircle2 className="h-4 w-4 shrink-0" aria-hidden />
              Simulation results
            </p>
            <dl className="space-y-2 text-sm">
              <div className="flex items-start justify-between gap-3">
                <dt className="text-text-secondary">Net income after deductions</dt>
                <dd className="font-semibold text-text-primary">
                  {formatCurrency(result.netIncomeAfterDeductionsAndRelaxations, { precise: true })}
                </dd>
              </div>
              <div className="flex items-start justify-between gap-3">
                <dt className="text-text-secondary">Working state tax</dt>
                <dd className="font-semibold text-text-primary">
                  {formatCurrency(result.workingStateTaxDeducted, { precise: true })}
                </dd>
              </div>
              <div className="flex items-start justify-between gap-3">
                <dt className="text-text-secondary">Federal tax</dt>
                <dd className="font-semibold text-text-primary">
                  {formatCurrency(result.centralTaxDeducted, { precise: true })}
                </dd>
              </div>
            </dl>
          </div>
        ) : null}
      </form>
    </div>
  );
}
