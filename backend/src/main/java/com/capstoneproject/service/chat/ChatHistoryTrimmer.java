package com.capstoneproject.service.chat;

import com.capstoneproject.dto.ChatMessageDto;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

public final class ChatHistoryTrimmer {

    private ChatHistoryTrimmer() {
    }

    public static List<ChatMessageDto> trimToTokenBudget(List<ChatMessageDto> history, int tokenBudget) {
        if (history == null || history.isEmpty() || tokenBudget <= 0) {
            return List.of();
        }

        LinkedList<ChatMessageDto> kept = new LinkedList<>();
        int usedTokens = 0;

        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessageDto message = history.get(i);
            int messageTokens = estimateTokens(message.content());
            if (!kept.isEmpty() && usedTokens + messageTokens > tokenBudget) {
                break;
            }
            if (kept.isEmpty() && messageTokens > tokenBudget) {
                kept.addFirst(message);
                break;
            }
            kept.addFirst(message);
            usedTokens += messageTokens;
        }

        return Collections.unmodifiableList(kept);
    }

    public static int estimateTokens(String content) {
        if (content == null || content.isEmpty()) {
            return 1;
        }
        return Math.max(1, (int) Math.ceil(content.length() / 4.0));
    }
}
