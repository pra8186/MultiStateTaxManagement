import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import {
  createTaxProfileSchema,
  type CreateTaxProfileFormValues,
} from '../schemas/createTaxProfileSchema';
import { useCreateMyTaxProfile } from '../hooks/useCreateMyTaxProfile';
import { useStates } from '../hooks/useStates';

const FILING_STATUS_OPTIONS = [
  { value: 'SINGLE', label: 'Single' },
  { value: 'MFJ', label: 'Married Filing Jointly' },
  { value: 'MFS', label: 'Married Filing Separately' },
  { value: 'HOH', label: 'Head of Household' },
] as const;

export function CreateTaxProfileForm() {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<CreateTaxProfileFormValues>({
    resolver: yupResolver(createTaxProfileSchema),
    defaultValues: {
      homeStateCode: '',
      filingStatus: '' as CreateTaxProfileFormValues['filingStatus'],
      dependentCount: 0,
    },
  });

  const statesQuery = useStates();
  const createMutation = useCreateMyTaxProfile();

  const onSubmit = (values: CreateTaxProfileFormValues) => {
    createMutation.mutate(values);
  };

  return (
    <div className="mx-auto max-w-md rounded-2xl bg-bg-card p-8 shadow-xl">
      <h2 className="text-2xl font-semibold text-text-primary">Create your tax profile</h2>
      <p className="mt-1 text-sm text-text-secondary">
        Tell us about your situation so we can track your work days correctly.
      </p>

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 flex flex-col gap-4">
        <div>
          <label
            htmlFor="homeStateCode"
            className="mb-1 block text-sm font-medium text-text-primary"
          >
            Home state
          </label>
          <select
            id="homeStateCode"
            {...register('homeStateCode')}
            disabled={statesQuery.isPending}
            className="w-full rounded-lg border border-border bg-bg-body px-4 py-2.5 text-text-primary focus:border-accent-light focus:outline-none focus:ring-1 focus:ring-accent-light disabled:opacity-50"
          >
            <option value="">
              {statesQuery.isPending ? 'Loading states...' : 'Select a state...'}
            </option>
            {statesQuery.data?.map((s) => (
              <option key={s.stateCode} value={s.stateCode}>
                {s.stateName}
              </option>
            ))}
          </select>
          {errors.homeStateCode && (
            <p className="mt-1 text-sm text-red-500" role="alert">
              {errors.homeStateCode.message}
            </p>
          )}
          {statesQuery.isError && (
            <p className="mt-1 text-sm text-red-500" role="alert">
              Could not load states. Please refresh the page.
            </p>
          )}
        </div>

        <div>
          <label
            htmlFor="filingStatus"
            className="mb-1 block text-sm font-medium text-text-primary"
          >
            Filing status
          </label>
          <select
            id="filingStatus"
            {...register('filingStatus')}
            className="w-full rounded-lg border border-border bg-bg-body px-4 py-2.5 text-text-primary focus:border-accent-light focus:outline-none focus:ring-1 focus:ring-accent-light"
          >
            <option value="">Select filing status...</option>
            {FILING_STATUS_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
          {errors.filingStatus && (
            <p className="mt-1 text-sm text-red-500" role="alert">
              {errors.filingStatus.message}
            </p>
          )}
        </div>

        <div>
          <label
            htmlFor="dependentCount"
            className="mb-1 block text-sm font-medium text-text-primary"
          >
            Number of dependents
          </label>
          <input
            id="dependentCount"
            type="number"
            min={0}
            max={20}
            step={1}
            {...register('dependentCount', { valueAsNumber: true })}
            className="w-full rounded-lg border border-border bg-bg-body px-4 py-2.5 text-text-primary focus:border-accent-light focus:outline-none focus:ring-1 focus:ring-accent-light"
          />
          {errors.dependentCount && (
            <p className="mt-1 text-sm text-red-500" role="alert">
              {errors.dependentCount.message}
            </p>
          )}
        </div>

        <button
          type="submit"
          disabled={createMutation.isPending || statesQuery.isPending}
          className="mt-2 w-full rounded-lg bg-accent-light px-4 py-2.5 font-semibold text-white transition-colors hover:bg-accent-dark disabled:cursor-not-allowed disabled:opacity-50"
        >
          {createMutation.isPending ? 'Creating...' : 'Create tax profile'}
        </button>
      </form>
    </div>
  );
}