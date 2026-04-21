package com.syncscript.common.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class PlainTextExtractor {

    private final ObjectMapper objectMapper;

    public PlainTextExtractor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String extract(String contentJson) {
        try {
            JsonNode root = objectMapper.readTree(contentJson);
            StringBuilder sb = new StringBuilder();
            traverse(root, sb);
            return sb.toString().trim();
        } catch (Exception ignored) {
            return "";
        }
    }

    private void traverse(JsonNode node, StringBuilder sb) {
        if (node == null) {
            return;
        }
        if (node.isTextual()) {
            sb.append(node.asText()).append(' ');
        }
        if (node.isObject()) {
            node.fields().forEachRemaining(e -> traverse(e.getValue(), sb));
        } else if (node.isArray()) {
            node.forEach(child -> traverse(child, sb));
        }
    }
}
