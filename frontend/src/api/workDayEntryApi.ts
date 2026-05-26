import { apiClient } from '@/api/client';

export interface ValidationResultDto {
  message: string;
  valid: boolean;
}

export interface CreateWorkDayEntryPayload {
  userId: string;
  homeState: string;
  startDate: string;
  endDate: string;
  income: number;
  workType: string;
}

export interface CreateWorkDayEntryResponseDto {
  message: string;
}

export async function validateWorkDayEntryRange(params: {
  userId: string;
  startDate: string;
  endDate: string;
}): Promise<ValidationResultDto> {
  const { data } = await apiClient.get<ValidationResultDto>(`/api/v1/workdayentry/${params.userId}/validate`, {
    params: {
      startDate: params.startDate,
      endDate: params.endDate,
    },
  });
  return data;
}

export async function createWorkDayEntry(
  payload: CreateWorkDayEntryPayload,
): Promise<CreateWorkDayEntryResponseDto> {
  const { userId, ...body } = payload;
  const { data } = await apiClient.post<CreateWorkDayEntryResponseDto>(
    `/api/v1/workdayentry/${userId}`,
    body,
  );
  return data;
}
