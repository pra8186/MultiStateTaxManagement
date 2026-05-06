import { Outlet } from 'react-router-dom';
import { SideNav } from '@/components/SideNav';
import { ProfileMenu } from '@/components/ProfileMenu';

export function AppShell() {
  return (
    <div className="flex min-h-screen bg-bg-body text-text-primary">
      <SideNav />
      <div className="flex flex-1 flex-col overflow-x-hidden md:ml-0">
        <header className="flex h-16 items-center justify-end border-b border-border bg-bg-sidebar px-6">
          <ProfileMenu />
        </header>
        <main className="flex-1">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
