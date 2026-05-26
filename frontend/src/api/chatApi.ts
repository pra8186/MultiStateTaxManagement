import { apiClient } from '@/api/client';

export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}

export interface ChatResponse {
  reply: string;
}

export interface ChatTaxYearOptions {
  /** Dashboard-selected tax year; scopes Redis chat id (userId + year). */
  taxYear: number;
}

export async function fetchChatHistory(options: ChatTaxYearOptions): Promise<ChatMessage[]> {
  const { data } = await apiClient.get<ChatMessage[]>('/api/v1/chat/history', {
    params: { taxYear: options.taxYear },
  });
  return data;
}

export async function sendChatMessage(
  message: string,
  options: ChatTaxYearOptions,
): Promise<ChatResponse> {
  const { data } = await apiClient.post<ChatResponse>('/api/v1/chat', {
    message,
    history: [],
    taxYear: options.taxYear,
  });
  return data;
}
