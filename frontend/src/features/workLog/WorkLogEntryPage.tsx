import { useCallback, useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import { yupResolver } from '@hookform/resolvers/yup';
import { useQuery } from '@tanstack/react-query';
import { Controller, useForm, type Resolver } from 'react-hook-form';
import { useParams } from 'react-router-dom';
import toast from 'react-hot-toast';
import * as yup from 'yup';
import { CalendarDays, CheckCircle2, ClipboardList } from 'lucide-react';

import { fetchStates } from '@/api/statesApi';
import { createWorkDayEntry, validateWorkDayEntryRange } from '@/api/workDayEntryApi';
import { PageContainer } from '@/components/PageContainer';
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
      <PageContainer>
        <ErrorMessage
          title="No user selected"
          message="A user id is required to log work days."
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer className="mx-auto max-w-4xl">
      <header className="dashboard-hero mb-8 flex items-start gap-4 px-6 py-6 sm:px-8">
        <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-md bg-navy text-on-dark">
          <CalendarDays className="h-6 w-6" aria-hidden />
        </span>
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-navy sm:text-[1.75rem]">
            Work day entry
          </h1>
          <p className="mt-1 max-w-2xl text-sm leading-relaxed text-text-secondary">
            Log gross income and dates for this user. The date range is validated against existing
            entries before you can save.
          </p>
        </div>
      </header>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-[minmax(0,1fr)_240px]">
        <form
          className="surface-card flex flex-col gap-6 p-6 sm:p-8"
          onSubmit={handleSubmit(onSubmit)}
          noValidate
        >
          <div>
            <h2 className="page-section-title border-0 pb-0">
              Income
            </h2>
            <div className="mt-3">
              <label htmlFor="grossIncome" className="mb-1.5 block text-sm font-medium text-text-primary">
                Gross income
              </label>
              <input
                id="grossIncome"
                type="text"
                inputMode="decimal"
                autoComplete="off"
                placeholder="0.00"
                className="input-field"
                {...register('grossIncome')}
              />
              {errors.grossIncome ? (
                <p className="mt-1.5 text-sm text-red" role="alert">
                  {errors.grossIncome.message}
                </p>
              ) : null}
            </div>
          </div>

          <div>
            <h2 className="page-section-title border-0 pb-0">
              Date range
            </h2>
            <div className="mt-3 grid grid-cols-1 gap-4 sm:grid-cols-2">
              <fieldset className="min-w-0 border-0 p-0">
                <legend className="mb-1.5 block text-sm font-medium text-text-primary">
                  Start date
                </legend>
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
                  <p className="mt-1.5 text-sm text-red" role="alert">
                    {errors.startDate.message}
                  </p>
                ) : null}
              </fieldset>
              <fieldset className="min-w-0 border-0 p-0">
                <legend className="mb-1.5 block text-sm font-medium text-text-primary">End date</legend>
                <Controller
                  name="endDate"
                  control={control}
                  render={({ field }) =>
                    endDateDisabled ? (
                      <div
                        className="rounded-lg border border-dashed border-border bg-bg-input/60 px-3 py-2.5 text-sm text-text-muted"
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
                  <p className="mt-1.5 text-sm text-red" role="alert">
                    {errors.endDate.message}
                  </p>
                ) : null}
              </fieldset>
            </div>

            <div className="mt-4 min-w-0">
              <span className="mb-1.5 block text-sm font-medium text-text-primary">
                Date range check
              </span>
              <div
                className={`rounded-lg px-3.5 py-3 transition-all duration-200 ${
                  dateRangeChecking
                    ? 'border border-border bg-bg-input'
                    : dateRangeOk
                      ? 'border border-green/40 bg-green/10'
                      : dateRangeMessage && !dateRangeOk
                        ? 'border-2 border-red/60 bg-red/10'
                        : 'border border-border bg-bg-input'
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
                  <p className="flex items-center gap-2 text-sm font-medium text-green" role="status">
                    <CheckCircle2 className="h-4 w-4 shrink-0" aria-hidden />
                    {dateRangeMessage ?? 'Date range is valid.'}
                  </p>
                ) : (
                  <p className="text-sm text-text-secondary">
                    Select start and end dates to validate the range.
                  </p>
                )}
              </div>
            </div>
          </div>

          <div>
            <h2 className="page-section-title border-0 pb-0">
              Location &amp; type
            </h2>
            <div className="mt-3 grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="workingState" className="mb-1.5 block text-sm font-medium text-text-primary">
                  Working state
                </label>
                <Controller
                  name="workingState"
                  control={control}
                  render={({ field }) => (
                    <select
                      id="workingState"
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
                <label htmlFor="workType" className="mb-1.5 block text-sm font-medium text-text-primary">
                  Work type
                </label>
                <Controller
                  name="workType"
                  control={control}
                  render={({ field }) => (
                    <select id="workType" className="select-field" {...field}>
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

          <div className="border-t border-border pt-2">
            <button type="submit" disabled={!canLog} className="btn-primary w-full sm:w-auto">
              Log work day entry
            </button>
          </div>
        </form>

        <aside className="hidden lg:block">
          <div className="surface-card sticky top-24 space-y-4 p-5">
            <div className="flex items-center gap-2 text-navy">
              <ClipboardList className="h-5 w-5" aria-hidden />
              <h2 className="text-sm font-semibold text-text-primary">Tips</h2>
            </div>
            <ul className="space-y-3 text-xs leading-relaxed text-text-secondary">
              <li>End date can extend through December 31 of the year after your start date.</li>
              <li>Overlapping entries are blocked automatically before save.</li>
              <li>Entries feed your tax dashboard for the matching calendar year.</li>
            </ul>
          </div>
        </aside>
      </div>
    </PageContainer>
  );
}
