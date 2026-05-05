import { useCallback, useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import { yupResolver } from '@hookform/resolvers/yup';
import { useQuery } from '@tanstack/react-query';
import { Controller, useForm, type Resolver } from 'react-hook-form';
import { useParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import * as yup from 'yup';

import { fetchStates } from '@/api/statesApi';
import { createWorkDayEntry, validateWorkDayEntryRange } from '@/api/workDayEntryApi';
import {
  compareDateInputs,
  isValidDateInput,
  throughFollowingCalendarYearDec31,
  toDateInputValue,
  yearBoundsForCalendarYear,
} from '@/lib/dates';

import { ErrorMessage } from '@/features/dashboard/components/ErrorMessage';
import { WorkLogTriDatePicker } from '@/features/workLog/WorkLogTriDatePicker';

const WORK_TYPES = ['REMOTE', 'ONSITE', 'CONFERENCE', 'RELOCATION'] as const;

type WorkTypeValue = (typeof WORK_TYPES)[number];

interface WorkLogFormValues {
  grossIncome: string;
  startDate: string;
  endDate: string;
  workingState: string;
  workType: WorkTypeValue | '';
}

function messageFromUnknownHttpError(error: unknown): string {
  if (axios.isAxiosError(error) && error.response?.data && typeof error.response.data === 'object') {
    const d = error.response.data as Record<string, unknown>;
    if (typeof d.message === 'string') return d.message;
    if (typeof d.error === 'string') {
      if (typeof d.detail === 'string' && d.detail.length > 0) return `${d.error}: ${d.detail}`;
      return d.error;
    }
  }
  if (error instanceof Error) return error.message;
  return 'Something went wrong. Please try again.';
}

function buildSchema() {
  return yup.object({
    grossIncome: yup
      .string()
      .required('Gross income is required')
      .matches(/^\d+(\.\d+)?$/, 'Enter a positive decimal number')
      .test('positive', 'Gross income must be greater than zero', (v) => {
        if (v === undefined || v === '') return false;
        return Number.parseFloat(v) > 0;
      }),
    startDate: yup.string().required('Start date is required'),
    endDate: yup
      .string()
      .required('End date is required')
      .test('on-or-after-start', 'End date must be on or after start date', function checkEnd(value) {
        const start = this.parent.startDate as string | undefined;
        if (!start || !value) return true;
        return compareDateInputs(value, start) >= 0;
      }),
    workingState: yup.string().required('Working state is required'),
    workType: yup
      .string()
      .oneOf([...WORK_TYPES], 'Work type is required')
      .required('Work type is required'),
  });
}

export function WorkLogEntryPage() {
  const { userId: userIdParam } = useParams<{ userId: string }>();
  const userId = userIdParam?.trim() ?? '';

  const today = useMemo(() => toDateInputValue(new Date()), []);
  const calendarYear = useMemo(() => new Date().getFullYear(), []);
  const { min: yearStart, max: yearEnd } = useMemo(
    () => yearBoundsForCalendarYear(calendarYear),
    [calendarYear],
  );
  const schema = useMemo(() => buildSchema(), []);

  const { data: states = [], isLoading: statesLoading } = useQuery({
    queryKey: ['states'],
    queryFn: fetchStates,
  });

  const {
    register,
    control,
    handleSubmit,
    watch,
    setValue,
    reset,
    formState: { errors, isValid },
  } = useForm<WorkLogFormValues>({
    resolver: yupResolver(schema) as Resolver<WorkLogFormValues>,
    mode: 'onChange',
    defaultValues: {
      grossIncome: '',
      startDate: today,
      endDate: today,
      workingState: '',
      workType: '',
    },
  });

  const startDate = watch('startDate');
  const endDate = watch('endDate');

  const endDateSelectableMax = useMemo(() => {
    if (!startDate || !isValidDateInput(startDate)) return yearEnd;
    return throughFollowingCalendarYearDec31(startDate);
  }, [startDate, yearEnd]);

  const [dateRangeOk, setDateRangeOk] = useState(false);
  const [dateRangeMessage, setDateRangeMessage] = useState<string | null>(null);
  const [dateRangeChecking, setDateRangeChecking] = useState(false);

  useEffect(() => {
    if (!startDate) {
      setValue('endDate', '', { shouldValidate: true });
      return;
    }
    const latestEndAllowed = throughFollowingCalendarYearDec31(startDate);

    if (endDate && compareDateInputs(endDate, startDate) < 0) {
      setValue('endDate', startDate, { shouldValidate: true, shouldDirty: true });
      return;
    }
    if (endDate && compareDateInputs(endDate, latestEndAllowed) > 0) {
      setValue('endDate', latestEndAllowed, { shouldValidate: true, shouldDirty: true });
    }
  }, [startDate, endDate, setValue]);

  useEffect(() => {
    let cancelled = false;
    if (!userId || !startDate?.trim() || !endDate?.trim()) {
      setDateRangeOk(false);
      setDateRangeMessage(null);
      setDateRangeChecking(false);
      return;
    }
    if (compareDateInputs(endDate, startDate) < 0) {
      setDateRangeOk(false);
      setDateRangeMessage('End date must be on or after start date.');
      setDateRangeChecking(false);
      return;
    }

    setDateRangeChecking(true);
    setDateRangeOk(false);
    setDateRangeMessage(null);

    const handle = window.setTimeout(() => {
      void (async () => {
        try {
          const res = await validateWorkDayEntryRange({ userId, startDate, endDate });
          if (cancelled) return;
          setDateRangeOk(Boolean(res.valid));
          const trimmed = typeof res.message === 'string' ? res.message.trim() : '';
          if (res.valid) {
            setDateRangeMessage(trimmed.length > 0 ? trimmed : null);
          } else {
            setDateRangeMessage(
              trimmed.length > 0
                ? trimmed
                : 'This date range overlaps an existing entry or is otherwise invalid.',
            );
          }
        } catch (err: unknown) {
          if (cancelled) return;
          setDateRangeOk(false);
          setDateRangeMessage(messageFromUnknownHttpError(err));
        } finally {
          if (!cancelled) setDateRangeChecking(false);
        }
      })();
    }, 400);

    return () => {
      cancelled = true;
      window.clearTimeout(handle);
    };
  }, [userId, startDate, endDate]);

  const onSubmit = useCallback(
    async (values: WorkLogFormValues) => {
      if (!userId || !dateRangeOk) return;
      try {
        await createWorkDayEntry({
          userId,
          homeState: values.workingState,
          startDate: values.startDate,
          endDate: values.endDate,
          income: Number.parseFloat(values.grossIncome),
          workType: values.workType as WorkTypeValue,
        });
        toast.success('Work day entry saved.');
        const nextToday = toDateInputValue(new Date());
        reset({
          grossIncome: '',
          startDate: nextToday,
          endDate: nextToday,
          workingState: '',
          workType: '',
        });
        setDateRangeOk(false);
        setDateRangeMessage(null);
      } catch (err: unknown) {
        toast.error(messageFromUnknownHttpError(err));
      }
    },
    [userId, dateRangeOk, reset],
  );

  const endDateDisabled = !startDate;
  const canLog =
    Boolean(userId) &&
    isValid &&
    dateRangeOk &&
    !dateRangeChecking;

  if (!userId) {
    return (
      <div className="p-6">
        <ErrorMessage
          title="No user selected"
          message="A user id is required to log work days."
        />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-xl flex flex-col gap-6 p-6">
      <header>
        <h1 className="text-xl font-semibold text-text-primary">Work log entry</h1>
        <p className="mt-1 text-sm text-text-secondary">
          Log gross income and dates for this user. Date range is checked against existing entries before you
          can save.
        </p>
      </header>

      <form className="flex flex-col gap-5" onSubmit={handleSubmit(onSubmit)} noValidate>
        <div>
          <label htmlFor="grossIncome" className="mb-1 block text-sm font-medium text-text-primary">
            Gross income
          </label>
          <input
            id="grossIncome"
            type="text"
            inputMode="decimal"
            autoComplete="off"
            placeholder="0.00"
            className="w-full rounded border border-border bg-bg-card px-3 py-2 text-sm text-text-primary"
            {...register('grossIncome')}
          />
          {errors.grossIncome ? (
            <p className="mt-1 text-sm text-red-400" role="alert">
              {errors.grossIncome.message}
            </p>
          ) : null}
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <fieldset className="min-w-0 border-0 p-0">
            <legend className="mb-1 block text-sm font-medium text-text-primary">Start date</legend>
            <Controller
              name="startDate"
              control={control}
              render={({ field }) => (
                <WorkLogTriDatePicker
                  ariaLabelPrefix="Start date"
                  value={field.value}
                  onChange={field.onChange}
                  onBlur={field.onBlur}
                  disabled={false}
                  minSelectable={yearStart}
                  maxSelectable={yearEnd}
                  referenceYear={calendarYear}
                />
              )}
            />
            {errors.startDate ? (
              <p className="mt-1 text-sm text-red-400" role="alert">
                {errors.startDate.message}
              </p>
            ) : null}
          </fieldset>
          <fieldset className="min-w-0 border-0 p-0">
            <legend className="mb-1 block text-sm font-medium text-text-primary">End date</legend>
            <Controller
              name="endDate"
              control={control}
              render={({ field }) =>
                endDateDisabled ? (
                  <div
                    className="rounded border border-border bg-bg-card px-3 py-2 text-sm text-text-secondary opacity-60"
                    title="Select a start date first"
                  >
                    Select a start date first
                  </div>
                ) : (
                  <div
                    className="min-w-0"
                    title={`Choose an end date on or after the start date through ${endDateSelectableMax} (December 31 of the year following the start date's year).`}
                  >
                    <WorkLogTriDatePicker
                      key={`${startDate}-${endDateSelectableMax}`}
                      ariaLabelPrefix="End date"
                      value={field.value}
                      onChange={field.onChange}
                      onBlur={field.onBlur}
                      disabled={false}
                      minSelectable={startDate || yearStart}
                      maxSelectable={endDateSelectableMax}
                      referenceYear={
                        startDate && isValidDateInput(startDate)
                          ? Number(startDate.slice(0, 4))
                          : calendarYear
                      }
                    />
                  </div>
                )
              }
            />
            {errors.endDate ? (
              <p className="mt-1 text-sm text-red-400" role="alert">
                {errors.endDate.message}
              </p>
            ) : null}
          </fieldset>
        </div>

        <div className="min-w-0">
          <span className="mb-1 block text-sm font-medium text-text-primary">Date range check</span>
          <div
            className={`rounded px-3 py-2.5 transition-colors duration-150 ${
              dateRangeChecking
                ? 'border border-border bg-bg-card'
                : dateRangeOk
                  ? 'border border-green-500/45 bg-green-500/10'
                  : dateRangeMessage && !dateRangeOk
                    ? 'border-2 border-red-500 bg-red-500/15 text-text-primary outline outline-1 outline-red-500/35'
                    : 'border border-border bg-bg-card'
            }`}
            aria-live="polite"
          >
            {dateRangeChecking ? (
              <p className="text-sm text-text-secondary">Checking for overlaps…</p>
            ) : dateRangeMessage && !dateRangeOk ? (
              <p className="text-sm font-semibold leading-snug text-red" role="alert">
                {dateRangeMessage}
              </p>
            ) : dateRangeOk ? (
              <p className="text-sm font-medium text-green" role="status">
                {dateRangeMessage ?? 'Date range is valid.'}
              </p>
            ) : (
              <p className="text-sm text-text-secondary">Select start and end dates to validate the range.</p>
            )}
          </div>
        </div>

        <div>
          <label htmlFor="workingState" className="mb-1 block text-sm font-medium text-text-primary">
            Working state
          </label>
          <Controller
            name="workingState"
            control={control}
            render={({ field }) => (
              <select
                id="workingState"
                className="w-full rounded border border-border bg-bg-card px-3 py-2 text-sm text-text-primary"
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
            <p className="mt-1 text-sm text-red-400" role="alert">
              {errors.workingState.message}
            </p>
          ) : null}
        </div>

        <div>
          <label htmlFor="workType" className="mb-1 block text-sm font-medium text-text-primary">
            Work type
          </label>
          <Controller
            name="workType"
            control={control}
            render={({ field }) => (
              <select
                id="workType"
                className="w-full rounded border border-border bg-bg-card px-3 py-2 text-sm text-text-primary"
                {...field}
              >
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
            <p className="mt-1 text-sm text-red-400" role="alert">
              {errors.workType.message}
            </p>
          ) : null}
        </div>

        <div>
          <button
            type="submit"
            disabled={!canLog}
            className="rounded bg-accent px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-50"
          >
            Log work day entry
          </button>
        </div>
      </form>
    </div>
  );
}
