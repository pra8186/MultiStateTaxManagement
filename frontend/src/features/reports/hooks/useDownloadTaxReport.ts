import { useMutation } from '@tanstack/react-query';
import axios from 'axios';
import { downloadTaxReport, type TaxReportParams } from '@/api/reportApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { showErrorToast, showSuccessToast } from '@/lib/appToast';

export function useDownloadTaxReport() {
  return useMutation<void, Error, TaxReportParams>({
    mutationFn: async (params) => {
      try {
        await downloadTaxReport(params);
      } catch (err) {
        if (axios.isAxiosError(err) && err.response) {
          const data = err.response.data as { message?: string } | undefined;
          throw new Error(data?.message ?? 'Unable to request report download.');
        }
        throw new Error(getUserFacingApiErrorMessage(err));
      }
    },
    onSuccess: () => {
      showSuccessToast('PDF will be sent to your registered email id');
    },
    onError: (err) => {
      showErrorToast(err.message);
    },
  });
}
