import { useEffect, useRef } from 'react';

import type { ChatMessage } from '@/api/chatApi';

interface ChatMessageListProps {
  messages: ChatMessage[];
  isLoading: boolean;
}

export function ChatMessageList({ messages, isLoading }: ChatMessageListProps) {
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const el = bottomRef.current;
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, isLoading]);

  return (
    <div className="flex-1 space-y-3 overflow-y-auto px-4 py-4">
      {messages.map((message, index) => (
        <div
          key={`${message.role}-${index}-${message.content.slice(0, 24)}`}
          className={`flex animate-chatbot-message-in ${
            message.role === 'user' ? 'justify-end' : 'justify-start'
          }`}
          style={{ animationDelay: `${Math.min(index * 60, 300)}ms` }}
        >
          <div
            className={`max-w-[85%] rounded-lg px-3 py-2 text-sm leading-relaxed ${
              message.role === 'user'
                ? 'bg-navy text-on-dark'
                : 'border border-border bg-bg-elevated text-text-primary'
            }`}
          >
            <p className="whitespace-pre-wrap break-words">{message.content}</p>
          </div>
        </div>
      ))}
      {isLoading ? (
        <div className="flex animate-chatbot-message-in justify-start">
          <div className="rounded-lg border border-border bg-bg-elevated px-3 py-2 text-sm text-text-muted">
            <span className="inline-flex items-center gap-2">
              <span className="flex gap-1" aria-hidden>
                <span className="h-1.5 w-1.5 animate-chatbot-dot rounded-full bg-navy" />
                <span className="h-1.5 w-1.5 animate-chatbot-dot rounded-full bg-navy [animation-delay:150ms]" />
                <span className="h-1.5 w-1.5 animate-chatbot-dot rounded-full bg-navy [animation-delay:300ms]" />
              </span>
              Thinking…
            </span>
          </div>
        </div>
      ) : null}
      <div ref={bottomRef} />
    </div>
  );
}
