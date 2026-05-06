import { useLatestTaxProfile } from '../hooks/useLatestTaxProfile';
import { TaxProfileDetails } from '../components/TaxProfileDetails';
import { CreateTaxProfileForm } from '../components/CreateTaxProfileForm';

export function TaxProfilePage() {
  const profileQuery = useLatestTaxProfile();

  if (profileQuery.isPending) {
    return (
      <div
        className="flex min-h-[60vh] items-center justify-center"
        role="status"
        aria-label="Loading"
      >
        <div className="h-10 w-10 animate-spin rounded-full border-4 border-accent-light border-t-transparent" />
      </div>
    );
  }

  if (profileQuery.isError) {
    return (
      <div className="mx-auto mt-12 max-w-md rounded-2xl bg-bg-card p-6 shadow-xl">
        <h2 className="text-lg font-semibold text-text-primary">Couldn&apos;t load your profile</h2>
        <p className="mt-2 text-sm text-text-secondary">
          Something went wrong while fetching your tax profile.
        </p>
        <button
          type="button"
          onClick={() => profileQuery.refetch()}
          className="mt-4 rounded-lg bg-accent-light px-4 py-2 text-sm font-semibold text-white transition-colors hover:bg-accent-dark"
        >
          Retry
        </button>
      </div>
    );
  }

  const profile = profileQuery.data;

  return (
    <div className="px-4 py-8">
      {profile ? <TaxProfileDetails profile={profile} /> : <CreateTaxProfileForm />}
    </div>
  );
}