import { Link } from 'react-router-dom';

import { AuthSplitLayout } from '../components/AuthSplitLayout';
import { RegisterForm } from '../components/RegisterForm';

export function SignupPage() {
  return (
    <AuthSplitLayout
      variant="signup"
      wideForm
      title="Create your StateTrack account"
      subtitle="Set up your profile in a few steps. You will verify your email before accessing the dashboard."
      footer={
        <p className="w-full text-center text-sm text-text-secondary">
          Already have an account?{' '}
          <Link to="/login" className="link-brand font-semibold">
            Log in
          </Link>
        </p>
      }
    >
      <RegisterForm />
    </AuthSplitLayout>
  );
}
