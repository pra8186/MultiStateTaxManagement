import { useState, type ChangeEvent } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import { Lock, Mail, User } from 'lucide-react';

import { registerSchema, type RegisterFormValues } from '../schemas/registerSchema';
import { useRegister } from '../hooks/useRegister';
import { PasswordStrengthMeter } from './PasswordStrengthMeter';
import { formatSsnDisplay, stripSsn } from '@/lib/ssnFormat';
import { PasswordInput } from '@/components/PasswordInput';
import { AuthFormBody, AuthFormField, AuthFormSection } from './AuthFormField';

export function RegisterForm() {
  const {
    register,
    handleSubmit,
    setError,
    setValue,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: yupResolver(registerSchema),
    defaultValues: { email: '', password: '', firstName: '', lastName: '', ssn: '' },
  });

  const [ssnDisplay, setSsnDisplay] = useState('');
  const passwordValue = watch('password') ?? '';

  const registerMutation = useRegister();

  const handleSsnChange = (e: ChangeEvent<HTMLInputElement>) => {
    const formatted = formatSsnDisplay(e.target.value);
    setSsnDisplay(formatted);
    setValue('ssn', stripSsn(formatted), { shouldValidate: true });
  };

  const onSubmit = (values: RegisterFormValues) => {
    registerMutation.mutate(values, {
      onError: (err) => {
        if (err.isDuplicateEmail) {
          setError('email', { type: 'server', message: 'This email is already registered' });
        } else if (err.status === 400 && err.message.toLowerCase().includes('email')) {
          setError('email', { type: 'server', message: err.message });
        }
      },
    });
  };

  const labelWithIcon = (Icon: typeof User, text: string) => (
    <span className="inline-flex items-center gap-2">
      <span>{text}</span>
      <Icon className="h-3.5 w-3.5 shrink-0 text-text-muted" aria-hidden />
    </span>
  );

  return (
    <AuthFormBody>
      <form onSubmit={handleSubmit(onSubmit)} noValidate className="auth-form">
        <AuthFormSection title="Personal information">
          <div className="grid w-full grid-cols-1 gap-4 sm:grid-cols-2">
            <AuthFormField
              id="firstName"
              label={labelWithIcon(User, 'First name')}
              error={errors.firstName?.message}
            >
              <input
                id="firstName"
                type="text"
                autoComplete="given-name"
                placeholder="Jane"
                {...register('firstName')}
                className="input-field w-full"
              />
            </AuthFormField>

            <AuthFormField id="lastName" label="Last name" error={errors.lastName?.message}>
              <input
                id="lastName"
                type="text"
                autoComplete="family-name"
                placeholder="Doe"
                {...register('lastName')}
                className="input-field w-full"
              />
            </AuthFormField>
          </div>
        </AuthFormSection>

        <AuthFormSection
          title="Account credentials"
          description="Use a work email you check regularly. We will send a verification link before you can access the dashboard."
        >
          <AuthFormField
            id="email"
            label={labelWithIcon(Mail, 'Work email')}
            error={errors.email?.message}
          >
            <input
              id="email"
              type="email"
              autoComplete="email"
              placeholder="you@company.com"
              {...register('email')}
              className="input-field w-full"
            />
          </AuthFormField>

          <AuthFormField
            id="password"
            label={labelWithIcon(Lock, 'Password')}
            error={errors.password?.message}
          >
            <PasswordInput
              id="password"
              autoComplete="new-password"
              placeholder="Create a strong password"
              {...register('password')}
              className="input-field w-full"
            />
            <PasswordStrengthMeter password={passwordValue} />
          </AuthFormField>
        </AuthFormSection>

        <AuthFormSection
          title="Tax profile (required)"
          description="Your Social Security Number is used to match your tax profile and compute obligations. It is transmitted securely and never displayed in full after registration."
          variant="highlight"
        >
          <AuthFormField id="ssn" label="Social Security Number" error={errors.ssn?.message}>
            <input
              id="ssn"
              type="text"
              inputMode="numeric"
              autoComplete="off"
              placeholder="XXX-XX-XXXX"
              value={ssnDisplay}
              onChange={handleSsnChange}
              className="input-field w-full font-mono tracking-wider"
            />
          </AuthFormField>
        </AuthFormSection>

        <div className="auth-form-actions">
          <button
            type="submit"
            disabled={isSubmitting || registerMutation.isPending}
            className="btn-primary w-full py-3 text-base"
          >
            {registerMutation.isPending ? 'Creating account…' : 'Create account'}
          </button>
          <p className="auth-prose">
            By creating an account, you agree to use StateTrack for lawful tax record-keeping
            purposes.
          </p>
        </div>
      </form>
    </AuthFormBody>
  );
}
