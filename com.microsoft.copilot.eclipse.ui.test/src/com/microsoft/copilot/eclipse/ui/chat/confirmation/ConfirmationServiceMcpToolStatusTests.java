// Copyright (c) Microsoft Corporation.
// Licensed under the MIT license.

package com.microsoft.copilot.eclipse.ui.chat.confirmation;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;
import org.eclipse.jface.preference.IPreferenceStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.microsoft.copilot.eclipse.core.Constants;
import com.microsoft.copilot.eclipse.core.chat.ConfirmationResult;
import com.microsoft.copilot.eclipse.core.lsp.protocol.InvokeClientToolConfirmationParams;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConfirmationServiceMcpToolStatusTests {
  private static final Gson GSON = new Gson();
  private static final String CONVERSATION_ID = "conv-1";
  private static final String CUSTOM_MODE_ID = "file:///workspace/.github/agents/custom.agent.md";
  private static final String SERVER = "company/platform";
  private static final String TOOL = "search";

  @Mock
  private IPreferenceStore preferenceStore;

  private ConfirmationService service;

  @BeforeEach
  void setUp() {
    when(preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS)).thenReturn("{}");
    when(preferenceStore.getString(Constants.MCP_TOOLS_STATUS)).thenReturn("{}");
    service = new ConfirmationService(preferenceStore, new AttachedFileRegistry());
  }

  @Test
  void evaluate_dismissesDisabledMcpToolBeforePrompting() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, false);

    ConfirmationResult result = service.evaluate(buildMcpParams(), CONVERSATION_ID, CUSTOM_MODE_ID);

    assertTrue(result.isDismissed());
  }

  @Test
  void evaluate_dismissesDisabledMcpToolBeforeYoloAutoApprove() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, false);
    when(preferenceStore.getBoolean(Constants.AUTO_APPROVE_YOLO_MODE)).thenReturn(true);

    ConfirmationResult result = service.evaluate(buildMcpParams(), CONVERSATION_ID, CUSTOM_MODE_ID);

    assertTrue(result.isDismissed());
    verify(preferenceStore, never()).getBoolean(Constants.AUTO_APPROVE_YOLO_MODE);
  }

  private void stubModeStatus(String modeId, String serverName, String toolName, boolean enabled) {
    Map<String, Map<String, Map<String, Boolean>>> status = Map.of(
        modeId, Map.of(serverName, Map.of(toolName, enabled)));
    when(preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS)).thenReturn(GSON.toJson(status));
  }

  private static InvokeClientToolConfirmationParams buildMcpParams() {
    InvokeClientToolConfirmationParams params = new InvokeClientToolConfirmationParams();
    params.setConversationId(CONVERSATION_ID);
    Map<String, Object> input = new HashMap<>();
    input.put("toolType", "mcp_tool");
    input.put("mcpServerName", SERVER);
    input.put("mcpToolName", TOOL);
    params.setInput(input);
    return params;
  }
}
