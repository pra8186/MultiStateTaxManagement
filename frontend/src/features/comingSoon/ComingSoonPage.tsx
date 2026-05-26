import { Construction } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';

interface ComingSoonPageProps {
  feature: string;
}

export function ComingSoonPage({ feature }: ComingSoonPageProps) {
  return (
    <PageContainer className="flex min-h-[60vh] items-center justify-center">
      <div className="surface-card max-w-md p-10 text-center">
        <span className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-md bg-bg-elevated text-navy">
          <Construction className="h-7 w-7" aria-hidden />
        </span>
        <h1 className="text-xl font-bold text-navy">{feature}</h1>
        <p className="mt-3 text-sm leading-relaxed text-text-secondary">
          Coming soon. This feature is being built by another teammate and will appear here once
          their story lands.
        </p>
      </div>
    </PageContainer>
  );
}
