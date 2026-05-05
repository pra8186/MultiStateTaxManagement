import * as yup from 'yup';

export const createTaxProfileSchema = yup.object({
  homeStateCode: yup
    .string()
    .matches(/^[A-Z]{2}$/, 'Please select a state')
    .required('Please select a state'),
  filingStatus: yup
    .string()
    .oneOf(['SINGLE', 'MFJ', 'MFS', 'HOH'], 'Please select a filing status')
    .required('Please select a filing status'),
  dependentCount: yup
    .number()
    .typeError('Dependent count must be a number')
    .integer('Dependent count must be a whole number')
    .min(0, 'Dependent count cannot be negative')
    .max(20, 'Dependent count seems unusually high — please verify')
    .required('Dependent count is required'),
});

export type CreateTaxProfileFormValues = yup.InferType<typeof createTaxProfileSchema>;