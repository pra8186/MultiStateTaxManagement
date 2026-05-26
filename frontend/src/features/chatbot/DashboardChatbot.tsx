import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import toast from 'react-hot-toast';

import type { ChatMessage } from '@/api/chatApi';
import { fetchChatHistory, sendChatMessage } from '@/api/chatApi';
import { getUserFacingApiErrorMessage } from '@/api/client';
import { CHATBOT_WELCOME_MESSAGE } from './chatbotConstants';
import { ChatbotFab } from './ChatbotFab';
import { ChatbotPanel } from './ChatbotPanel';

export interface DashboardChatbotProps {
  userId: string | undefined;
  taxYear: number;
}

export function DashboardChatbot({ userId, taxYear }: DashboardChatbotProps) {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [historyLoaded, setHistoryLoaded] = useState(false);
  const wrapperRef = useRef<HTMLDivElement>(null);

  const displayMessages = useMemo(
    () => [CHATBOT_WELCOME_MESSAGE, ...messages],
    [messages],
  );

  useEffect(() => {
    if (!userId) {
      setMessages([]);
      setHistoryLoaded(false);
      return;
    }

    let cancelled = false;
    setHistoryLoaded(false);

    void fetchChatHistory({ taxYear })
      .then((history) => {
        if (!cancelled) {
          setMessages(history);
          setHistoryLoaded(true);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setMessages([]);
          setHistoryLoaded(true);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [userId, taxYear]);

  useEffect(() => {
    if (!open) {
      return;
    }

    function handleClickOutside(event: MouseEvent): void {
      const target = event.target as Node;
      if (wrapperRef.current && !wrapperRef.current.contains(target)) {
        setOpen(false);
      }
    }

    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, [open]);

  const handleToggle = (): void => {
    setOpen((prev) => !prev);
  };

  const handleSend = useCallback(
    async (text: string): Promise<void> => {
      if (!userId) {
        toast.error('Sign in to use the assistant with your tax data.');
        return;
      }

      const userMessage: ChatMessage = { role: 'user', content: text };
      setMessages((prev) => [...prev, userMessage]);
      setIsLoading(true);

      try {
        const { reply } = await sendChatMessage(text, { taxYear });
        setMessages((prev) => [...prev, { role: 'assistant', content: reply }]);
      } catch (error) {
        setMessages((prev) => prev.slice(0, -1));
        toast.error(getUserFacingApiErrorMessage(error, 'Could not reach the assistant. Please try again.'));
      } finally {
        setIsLoading(false);
      }
    },
    [userId, taxYear],
  );

  return (
    <div ref={wrapperRef} className="fixed bottom-6 right-4 z-40 sm:right-6">
      <ChatbotPanel
        open={open}
        messages={displayMessages}
        isLoading={isLoading || !historyLoaded}
        showSuggestedPrompts={historyLoaded && messages.length === 0}
        taxYear={taxYear}
        onClose={() => setOpen(false)}
        onSend={(text) => void handleSend(text)}
      />
      <ChatbotFab open={open} onClick={handleToggle} />
    </div>
  );
}
