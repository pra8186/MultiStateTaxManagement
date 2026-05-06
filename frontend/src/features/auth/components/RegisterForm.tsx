import { useState, type ChangeEvent } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';

import { registerSchema, type RegisterFormValues } from '../schemas/registerSchema';
import { useRegister } from '../hooks/useRegister';
import { PasswordStrengthMeter } from './PasswordStrengthMeter';
import { formatSsnDisplay, stripSsn } from '@/lib/ssnFormat';
import { PasswordInput } from '@/components/PasswordInput';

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

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="flex flex-col gap-4">
      <div>
        <label htmlFor="firstName" className="block text-sm font-medium text-text-primary">
          First name
        </label>
        <input
          id="firstName"
          type="text"
          autoComplete="given-name"
          {...register('firstName')}
          className="mt-1 w-full rounded-sm border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none"
        />
        {errors.firstName && (
          <p className="mt-1 text-xs text-red" role="alert">
            {errors.firstName.message}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="lastName" className="block text-sm font-medium text-text-primary">
          Last name
        </label>
        <input
          id="lastName"
          type="text"
          autoComplete="family-name"
          {...register('lastName')}
          className="mt-1 w-full rounded-sm border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none"
        />
        {errors.lastName && (
          <p className="mt-1 text-xs text-red" role="alert">
            {errors.lastName.message}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="email" className="block text-sm font-medium text-text-primary">
          Email
        </label>
        <input
          id="email"
          type="email"
          autoComplete="email"
          {...register('email')}
          className="mt-1 w-full rounded-sm border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none"
        />
        {errors.email && (
          <p className="mt-1 text-xs text-red" role="alert">
            {errors.email.message}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="password" className="block text-sm font-medium text-text-primary">
          Password
        </label>
        <PasswordInput
          id="password"
          autoComplete="new-password"
          {...register('password')}
          className="mt-1 w-full rounded-sm border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none"
        />
        <PasswordStrengthMeter password={passwordValue} />
        {errors.password && (
          <p className="mt-1 text-xs text-red" role="alert">
            {errors.password.message}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="ssn" className="block text-sm font-medium text-text-primary">
          Social Security Number
        </label>
        <input
          id="ssn"
          type="text"
          inputMode="numeric"
          autoComplete="off"
          placeholder="XXX-XX-XXXX"
          value={ssnDisplay}
          onChange={handleSsnChange}
          className="mt-1 w-full rounded-sm border border-border bg-bg-input px-3 py-2 text-sm text-text-primary focus:border-accent focus:outline-none"
        />
        {errors.ssn && (
          <p className="mt-1 text-xs text-red" role="alert">
            {errors.ssn.message}
          </p>
        )}
      </div>

      <button
        type="submit"
        disabled={isSubmitting || registerMutation.isPending}
        className="mt-2 rounded-sm bg-accent px-4 py-2 text-sm font-medium text-text-primary transition-colors hover:bg-accent-dark disabled:opacity-50"
      >
        {registerMutation.isPending ? 'Creating account…' : 'Create account'}
      </button>
    </form>
  );
}