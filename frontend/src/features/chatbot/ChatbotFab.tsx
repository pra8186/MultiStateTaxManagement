import { Bot, X } from 'lucide-react';

interface ChatbotFabProps {
  open: boolean;
  onClick: () => void;
}

export function ChatbotFab({ open, onClick }: ChatbotFabProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={open ? 'Close tax buddy chat' : 'Open tax buddy chat'}
      aria-expanded={open}
      className={`group relative flex h-14 w-14 items-center justify-center rounded-full bg-navy text-on-dark shadow-card-hover transition-transform duration-300 hover:scale-110 focus:outline-none focus:ring-2 focus:ring-navy/30 focus:ring-offset-2 ${
        open ? 'rotate-0' : 'animate-chatbot-fab-idle'
      }`}
    >
      <span
        className={`absolute inset-[-4px] rounded-full border-2 border-accent/40 ${
          open ? 'scale-100 opacity-60' : 'animate-chatbot-ring'
        }`}
        aria-hidden
      />
      <span
        className={`absolute inset-0 rounded-full bg-accent/25 ${
          open ? 'opacity-0' : 'animate-chatbot-pulse'
        }`}
        aria-hidden
      />
      <span
        className={`relative flex h-11 w-11 items-center justify-center rounded-full bg-navy-light transition-transform duration-300 ${
          open ? 'scale-95 rotate-90' : 'animate-chatbot-bounce'
        }`}
        aria-hidden
      >
        {open ? (
          <X className="h-6 w-6" aria-hidden />
        ) : (
          <Bot className="h-6 w-6 animate-chatbot-icon-wiggle" aria-hidden />
        )}
        {!open ? (
          <span
            className="absolute -right-0.5 -top-0.5 h-2.5 w-2.5 rounded-full bg-accent animate-chatbot-sparkle"
            aria-hidden
          />
        ) : null}
      </span>
    </button>
  );
}
