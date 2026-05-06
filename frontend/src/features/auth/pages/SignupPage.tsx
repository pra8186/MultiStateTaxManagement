import { Link } from 'react-router-dom';

import { RegisterForm } from '../components/RegisterForm';

export function SignupPage() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-bg-body px-4 py-8">
      <div className="w-full max-w-md rounded border border-border bg-bg-card p-6 shadow-lg sm:p-8">
        <header className="mb-6">
          <h1 className="text-2xl font-bold text-text-primary">Create your StateTrack account</h1>
          <p className="mt-1 text-sm text-text-secondary">
            Track your multi-state work days and tax obligations.
          </p>
        </header>

        <RegisterForm />

        <p className="mt-6 text-center text-sm text-text-secondary">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-accent-light hover:underline">
            Log in
          </Link>
        </p>
      </div>
    </div>
  );
}