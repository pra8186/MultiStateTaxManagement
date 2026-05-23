import { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import {
  createTaxProfileSchema,
  type CreateTaxProfileFormValues,
} from '../schemas/createTaxProfileSchema';
import { useUpdateMyTaxProfile } from '../hooks/useUpdateMyTaxProfile';
import { useStates } from '../hooks/useStates';
import type { TaxProfileDetails } from '@/api/taxProfileApi';

const FILING_STATUS_OPTIONS = [
  { value: 'SINGLE', label: 'Single' },
  { value: 'MFJ', label: 'Married Filing Jointly' },
  { value: 'MFS', label: 'Married Filing Separately' },
  { value: 'HOH', label: 'Head of Household' },
] as const;

interface UpdateTaxProfileFormProps {
  profile: TaxProfileDetails;
}

export function UpdateTaxProfileForm({ profile }: UpdateTaxProfileFormProps) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CreateTaxProfileFormValues>({
    resolver: yupResolver(createTaxProfileSchema),
    defaultValues: {
      homeStateCode: profile.homeStateCode,
      filingStatus: profile.filingStatus,
      dependentCount: profile.dependentCount,
    },
  });

  useEffect(() => {
    reset({
      homeStateCode: profile.homeStateCode,
      filingStatus: profile.filingStatus,
      dependentCount: profile.dependentCount,
    });
  }, [profile, reset]);

  const statesQuery = useStates();
  const updateMutation = useUpdateMyTaxProfile();

  const onSubmit = (values: CreateTaxProfileFormValues) => {
    updateMutation.mutate(values);
  };

  return (
    <div className="mx-auto max-w-md rounded-2xl bg-bg-card p-8 shadow-xl">
      <h2 className="text-2xl font-semibold text-text-primary">Update your tax profile</h2>
      <p className="mt-1 text-sm text-text-secondary">
        Review and save changes for the upcoming tax year.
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
            className="input-field disabled:opacity-50"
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
            className="input-field"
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
            className="input-field"
          />
          {errors.dependentCount && (
            <p className="mt-1 text-sm text-red-500" role="alert">
              {errors.dependentCount.message}
            </p>
          )}
        </div>

        <button
          type="submit"
          disabled={updateMutation.isPending || statesQuery.isPending}
          className="btn-primary mt-2 w-full disabled:cursor-not-allowed disabled:opacity-50"
        >
          {updateMutation.isPending ? 'Saving...' : 'Save'}
        </button>
      </form>
    </div>
  );
}
