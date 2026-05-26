package com.capstoneproject.service.chat;

import com.capstoneproject.service.chat.tool.ChatTool;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ChatToolRegistry {

    private final Map<String, ChatTool> toolsByName;

    public ChatToolRegistry(List<ChatTool> tools) {
        Map<String, ChatTool> map = new LinkedHashMap<>();
        for (ChatTool tool : tools) {
            map.put(tool.name(), tool);
        }
        this.toolsByName = Map.copyOf(map);
    }

    public List<Map<String, Object>> anthropicToolDefinitions() {
        return toolsByName.values().stream()
                .map(tool -> {
                    Map<String, Object> definition = new LinkedHashMap<>();
                    definition.put("name", tool.name());
                    definition.put("description", tool.description().trim());
                    definition.put("input_schema", tool.inputSchema());
                    return definition;
                })
                .toList();
    }

    public ChatTool require(String name) {
        ChatTool tool = toolsByName.get(name);
        if (tool == null) {
            throw new IllegalArgumentException("Unknown chat tool: " + name);
        }
        return tool;
    }
}
