package dev.deepmahajan.docsassistant.ask;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("assistant")
public record AssistantProperties(int topK, double minScore) {
}
