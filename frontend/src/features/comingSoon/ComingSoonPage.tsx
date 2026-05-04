interface ComingSoonPageProps {
  feature: string;
}

export function ComingSoonPage({ feature }: ComingSoonPageProps) {
  return (
    <div className="flex min-h-[60vh] items-center justify-center p-6">
      <div className="max-w-md rounded border border-border bg-bg-card p-8 text-center">
        <h1 className="text-xl font-semibold text-text-primary">{feature}</h1>
        <p className="mt-2 text-sm text-text-secondary">
          Coming soon. This feature is being built by another teammate and will appear here once
          their story lands.
        </p>
      </div>
    </div>
  );
}
