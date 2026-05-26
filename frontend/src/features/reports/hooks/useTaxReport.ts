import { useQuery, type UseQueryResult } from '@tanstack/react-query';
import axios from 'axios';
import { getTaxReport, type TaxReportParams, type TaxReportResult } from '@/api/reportApi';

export const TAX_REPORT_QUERY_KEY = ['taxReport'] as const;

export function useTaxReport(
  params: TaxReportParams,
  enabled: boolean,
): UseQueryResult<TaxReportResult, Error> {
  return useQuery<TaxReportResult, Error>({
    queryKey: [...TAX_REPORT_QUERY_KEY, params.startDate, params.endDate],
    queryFn: () => getTaxReport(params),
    enabled,
    retry: (failureCount, err) => {
      if (axios.isAxiosError(err) && err.response && err.response.status < 500) {
        return false;
      }
      return failureCount < 1;
    },
  });
}
