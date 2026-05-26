import { useEffect, useRef, useState } from 'react';
import { Bot, Loader2, Send, X } from 'lucide-react';

import type { ChatMessage } from '@/api/chatApi';
import { ChatMessageList } from './ChatMessageList';
import { SuggestedPromptChips } from './SuggestedPromptChips';

interface ChatbotPanelProps {
  open: boolean;
  messages: ChatMessage[];
  isLoading: boolean;
  showSuggestedPrompts: boolean;
  taxYear: number;
  onClose: () => void;
  onSend: (text: string) => void;
}

export function ChatbotPanel({
  open,
  messages,
  isLoading,
  showSuggestedPrompts,
  taxYear,
  onClose,
  onSend,
}: ChatbotPanelProps) {
  const [input, setInput] = useState('');
  const panelRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    if (!open) {
      return;
    }
    const focusTimer = window.setTimeout(() => {
      inputRef.current?.focus();
    }, 280);
    return () => window.clearTimeout(focusTimer);
  }, [open]);

  useEffect(() => {
    if (!open) {
      return;
    }

    function handleKeyDown(event: KeyboardEvent): void {
      if (event.key === 'Escape') {
        onClose();
      }
    }

    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [open, onClose]);

  const submitMessage = (): void => {
    const trimmed = input.trim();
    if (!trimmed || isLoading) {
      return;
    }
    onSend(trimmed);
    setInput('');
  };

  const handleSubmit = (event: React.FormEvent): void => {
    event.preventDefault();
    submitMessage();
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLTextAreaElement>): void => {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      submitMessage();
    }
  };

  return (
    <div
      ref={panelRef}
      role="dialog"
      aria-label="Tax buddy chat"
      aria-hidden={!open}
      className={`fixed bottom-24 right-4 z-40 flex w-[min(100vw-2rem,380px)] origin-bottom-right flex-col overflow-hidden rounded-xl border border-border bg-bg-card shadow-card-hover transition-all duration-300 ease-out sm:right-6 ${
        open
          ? 'pointer-events-auto scale-100 opacity-100 translate-y-0 animate-chatbot-panel-in'
          : 'pointer-events-none scale-90 opacity-0 translate-y-6'
      }`}
      style={{ height: 'min(480px, calc(100vh - 7rem))' }}
    >
      <header className="flex items-center justify-between border-b border-border bg-gradient-to-r from-navy to-navy-light px-4 py-3 text-on-dark">
        <div className="flex items-center gap-3">
          <span className="flex h-9 w-9 items-center justify-center rounded-full bg-on-dark/15 animate-chatbot-bounce">
            <Bot className="h-5 w-5" aria-hidden />
          </span>
          <div>
            <p className="text-sm font-semibold">Tax Buddy</p>
            <p className="text-xs text-on-dark-muted">
              Agent · tax year {taxYear}
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close chat"
          className="flex h-8 w-8 items-center justify-center rounded-md text-on-dark-muted transition-colors hover:bg-on-dark/10 hover:text-on-dark focus:outline-none focus:ring-2 focus:ring-on-dark/30"
        >
          <X className="h-4 w-4" aria-hidden />
        </button>
      </header>

      <ChatMessageList messages={messages} isLoading={isLoading} />

      {showSuggestedPrompts && (
        <SuggestedPromptChips
          disabled={isLoading || !open}
          onSelect={(text) => onSend(text)}
        />
      )}

      <form
        onSubmit={handleSubmit}
        className={`border-t border-border bg-bg-card p-3 ${showSuggestedPrompts ? 'border-t-0' : ''}`}
      >
        <div className="flex items-end gap-2">
          <textarea
            ref={inputRef}
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={handleKeyDown}
            rows={2}
            placeholder="Ask about your taxes or the app…"
            disabled={isLoading || !open}
            aria-label="Chat message"
            className="min-h-[2.5rem] flex-1 resize-none rounded-md border border-border bg-bg-input px-3 py-2 text-sm text-text-primary placeholder:text-text-muted focus:border-navy focus:outline-none focus:ring-2 focus:ring-navy/15 disabled:opacity-60"
          />
          <button
            type="submit"
            disabled={isLoading || input.trim() === '' || !open}
            aria-label="Send message"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-md bg-navy text-on-dark transition-colors hover:bg-navy-light disabled:cursor-not-allowed disabled:opacity-50 focus:outline-none focus:ring-2 focus:ring-navy/30"
          >
            {isLoading ? (
              <Loader2 className="h-4 w-4 animate-spin" aria-hidden />
            ) : (
              <Send className="h-4 w-4" aria-hidden />
            )}
          </button>
        </div>
      </form>
    </div>
  );
}
