import type { ChatMessage } from '@/api/chatApi';

export const CHATBOT_WELCOME_MESSAGE: ChatMessage = {
  role: 'assistant',
  content:
    'Hello! I am your Tax Buddy. Ask me about your taxes or the app—I will fetch your data when needed.',
};

export interface SuggestedPrompt {
  label: string;
  message: string;
}

export const CHATBOT_SUGGESTED_PROMPTS: SuggestedPrompt[] = [
  {
    label: "What's my total tax?",
    message: "What's my total tax for this year?",
  },
  {
    label: 'Which states do I owe?',
    message: 'Which states do I owe tax in for this year?',
  },
  {
    label: 'Is my work log complete?',
    message: 'Is my work log complete for this year?',
  },
  {
    label: 'How is tax calculated?',
    message: 'How does StateTrack calculate my tax for this year?',
  },
];
