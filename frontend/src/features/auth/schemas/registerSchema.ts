import * as yup from 'yup';

export const registerSchema = yup.object({
  email: yup
    .string()
    .trim()
    .email('Please enter a valid email address')
    .required('Email is required'),
  password: yup
    .string()
    .min(8, 'Password must be at least 8 characters')
    .required('Password is required'),
  firstName: yup.string().trim().required('First name is required'),
  lastName: yup.string().trim().required('Last name is required'),
  ssn: yup
    .string()
    .matches(/^\d{9}$/, 'SSN must be exactly 9 digits')
    .required('SSN is required'),
});

export type RegisterFormValues = yup.InferType<typeof registerSchema>;