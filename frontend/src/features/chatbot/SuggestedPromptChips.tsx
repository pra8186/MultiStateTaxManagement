import { CHATBOT_SUGGESTED_PROMPTS } from './chatbotConstants';

interface SuggestedPromptChipsProps {
  disabled: boolean;
  onSelect: (message: string) => void;
}

export function SuggestedPromptChips({ disabled, onSelect }: SuggestedPromptChipsProps) {
  return (
    <div
      className="border-t border-border bg-bg-card px-3 pt-3"
      role="group"
      aria-label="Suggested questions"
    >
      <p className="mb-2 text-xs font-medium text-text-muted">Try asking</p>
      <div className="flex flex-wrap gap-2 pb-1">
        {CHATBOT_SUGGESTED_PROMPTS.map((prompt) => (
          <button
            key={prompt.label}
            type="button"
            disabled={disabled}
            onClick={() => onSelect(prompt.message)}
            aria-label={`Ask: ${prompt.label}`}
            className="rounded-full border border-border bg-bg-input px-3 py-1.5 text-left text-xs text-text-primary transition-colors hover:border-navy/40 hover:bg-navy/5 focus:outline-none focus:ring-2 focus:ring-navy/20 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {prompt.label}
          </button>
        ))}
      </div>
    </div>
  );
}
