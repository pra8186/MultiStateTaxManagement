import { Loader2, Pencil } from 'lucide-react';

import { PageContainer } from '@/components/PageContainer';
import { useLatestTaxProfile } from '../hooks/useLatestTaxProfile';
import { useRequestEditTaxProfile } from '../hooks/useRequestEditTaxProfile';
import { TaxProfileDetails } from '../components/TaxProfileDetails';
import { CreateTaxProfileForm } from '../components/CreateTaxProfileForm';

export function TaxProfilePage() {
  const profileQuery = useLatestTaxProfile();
  const editMutation = useRequestEditTaxProfile();

  if (profileQuery.isPending) {
    return (
      <PageContainer className="flex min-h-[60vh] items-center justify-center">
        <div role="status" aria-label="Loading">
          <Loader2 className="h-10 w-10 animate-spin text-navy" aria-hidden />
        </div>
      </PageContainer>
    );
  }

  if (profileQuery.isError) {
    return (
      <PageContainer className="mx-auto mt-12 max-w-md">
        <div className="surface-card p-6">
        <h2 className="text-lg font-semibold text-text-primary">Couldn&apos;t load your profile</h2>
        <p className="mt-2 text-sm text-text-secondary">
          Something went wrong while fetching your tax profile.
        </p>
        <button
          type="button"
          onClick={() => profileQuery.refetch()}
          className="btn-primary mt-4"
        >
          Retry
        </button>
        </div>
      </PageContainer>
    );
  }

  const profile = profileQuery.data;

  return (
    <PageContainer>
      {profile ? (
        <div className="mx-auto max-w-2xl space-y-4">
          <p className="flex justify-stretch sm:justify-end">
            <button
              type="button"
              onClick={() => editMutation.mutate()}
              disabled={editMutation.isPending}
              className="btn-primary inline-flex w-full items-center justify-center gap-2 sm:w-auto disabled:cursor-not-allowed disabled:opacity-50"
            >
              <Pencil className="h-4 w-4" aria-hidden />
              {editMutation.isPending ? 'Checking...' : 'Edit profile'}
            </button>
          </p>
          <TaxProfileDetails profile={profile} />
        </div>
      ) : (
        <CreateTaxProfileForm />
      )}
    </PageContainer>
  );
}