package com.capstone.fraudcase.application;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Case-scoped conversation memory. The conversation id IS the case id:
 * there is no global memory, so facts from one case cannot leak into another.
 * Only information required for the case conversation is stored, bounded by
 * the configured message window.
 */
@Service
public class CaseMemoryService {

    private final ChatMemory chatMemory;

    public CaseMemoryService(ChatMemory chatMemory) {
        this.chatMemory = chatMemory;
    }

    public void addUserMessage(String caseId, String content) {
        chatMemory.add(caseId, new UserMessage(content));
    }

    public void add(String caseId, List<Message> messages) {
        chatMemory.add(caseId, messages);
    }

    public List<Message> conversation(String caseId) {
        return chatMemory.get(caseId);
    }

    /** Check whether any stored message in this case's memory contains the text. */
    public boolean memoryContains(String caseId, String text) {
        return conversation(caseId).stream()
                .anyMatch(m -> m.getText() != null && m.getText().contains(text));
    }

    public void clear(String caseId) {
        chatMemory.clear(caseId);
    }
}
