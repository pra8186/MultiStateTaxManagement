package com.capstoneproject.service.chat.tool;

import java.util.Map;
import java.util.UUID;

public interface ChatTool {

    String name();

    String description();

    Map<String, Object> inputSchema();

    String execute(UUID userId, int dashboardTaxYear, Map<String, Object> input);
}
