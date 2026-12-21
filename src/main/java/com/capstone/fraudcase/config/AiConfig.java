package com.capstone.fraudcase.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI wiring. The application is deliberately usable with no live model:
 * a ChatClient bean is built from the auto-configured builder, but if no
 * ChatModel is configured (no API key / provider) any attempt to call it
 * fails fast inside the LLM agent, which converts the failure into a safe
 * manual-review fallback. Rules mode never touches the model at all.
 */
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    /** Only exists when a real ChatModel is configured (e.g. spring.ai.model.chat=openai
     *  plus an API key). Consumers inject it via ObjectProvider and must degrade safely. */
    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnBean(org.springframework.ai.chat.model.ChatModel.class)
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    /** Case-scoped memory uses a bounded message window; keyed by conversation
     *  id = caseId at call time, so cases can never share a conversation. */
    @Bean
    public ChatMemory chatMemory(ChatMemoryRepository repository, CapstoneProperties properties) {
        log.info("Case memory: in-memory message window, size {}", properties.getMemory().getWindowSize());
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(repository)
                .maxMessages(properties.getMemory().getWindowSize())
                .build();
    }
}
