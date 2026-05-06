import type { TaxProfileDetails as TaxProfileDetailsData } from '@/api/taxProfileApi';

interface TaxProfileDetailsProps {
  profile: TaxProfileDetailsData;
}

const FILING_STATUS_LABELS: Record<TaxProfileDetailsData['filingStatus'], string> = {
  SINGLE: 'Single',
  MFJ: 'Married Filing Jointly',
  MFS: 'Married Filing Separately',
  HOH: 'Head of Household',
};

export function TaxProfileDetails({ profile }: TaxProfileDetailsProps) {
  const initials = `${profile.firstName.charAt(0)}${profile.lastName.charAt(0)}`.toUpperCase();

  return (
    <div className="mx-auto max-w-2xl rounded-2xl bg-bg-card p-8 shadow-xl">
      <div className="flex items-center gap-4 border-b border-border pb-6">
        <div
          className="flex h-16 w-16 items-center justify-center rounded-full bg-accent-light text-xl font-semibold text-white"
          aria-hidden="true"
        >
          {initials}
        </div>
        <div className="min-w-0">
          <h2 className="truncate text-2xl font-semibold text-text-primary">
            {profile.firstName} {profile.lastName}
          </h2>
          <p className="truncate text-sm text-text-secondary">{profile.email}</p>
        </div>
      </div>

      <dl className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">
        <div>
          <dt className="text-xs uppercase tracking-wide text-text-secondary">Home state</dt>
          <dd className="mt-1 text-base text-text-primary">{profile.homeStateName}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-text-secondary">Filing status</dt>
          <dd className="mt-1 text-base text-text-primary">
            {FILING_STATUS_LABELS[profile.filingStatus]}
          </dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-text-secondary">Dependents</dt>
          <dd className="mt-1 text-base text-text-primary">{profile.dependentCount}</dd>
        </div>
      </dl>
    </div>
  );
}