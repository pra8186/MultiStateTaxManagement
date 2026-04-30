import { Outlet } from 'react-router-dom';
import { SideNav } from '@/components/SideNav';

export function AppShell() {
  return (
    <div className="flex min-h-screen bg-bg-body text-text-primary">
      <SideNav />
      <main className="flex-1 overflow-x-hidden md:ml-0">
        <Outlet />
      </main>
    </div>
  );
}
