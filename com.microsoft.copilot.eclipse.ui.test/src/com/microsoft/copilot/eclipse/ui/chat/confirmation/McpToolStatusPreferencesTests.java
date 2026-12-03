// Copyright (c) Microsoft Corporation.
// Licensed under the MIT license.

package com.microsoft.copilot.eclipse.ui.chat.confirmation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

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
import com.microsoft.copilot.eclipse.ui.preferences.CustomAgentToolStatusResolver;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class McpToolStatusPreferencesTests {
  private static final Gson GSON = new Gson();
  private static final String CUSTOM_MODE_ID = "file:///workspace/.github/agents/custom.agent.md";
  private static final String SERVER = "company/platform";
  private static final String TOOL = "search";

  @Mock
  private IPreferenceStore preferenceStore;

  private McpToolStatusPreferences preferences;

  @BeforeEach
  void setUp() {
    preferences = new McpToolStatusPreferences(preferenceStore);
    when(preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS)).thenReturn("{}");
    when(preferenceStore.getString(Constants.MCP_TOOLS_STATUS)).thenReturn("{}");
  }

  @Test
  void isToolDisabled_returnsTrueForCustomModeDisabledTool() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, false);

    assertTrue(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_returnsFalseForCustomModeEnabledTool() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, true);

    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_returnsFalseWhenToolStatusIsMissing() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, "otherTool", false);

    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_mapsBuiltInAgentNameToAgentModeStatus() {
    stubModeStatus(CustomAgentToolStatusResolver.AGENT_MODE_ID, SERVER, TOOL, false);

    assertTrue(preferences.isToolDisabled("Agent", SERVER, TOOL));
  }

  @Test
  void isToolDisabled_fallsBackToLegacyStatusForAgentMode() {
    stubLegacyStatus(SERVER, TOOL, false);

    assertTrue(preferences.isToolDisabled(CustomAgentToolStatusResolver.AGENT_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_doesNotUseLegacyStatusForCustomMode() {
    stubLegacyStatus(SERVER, TOOL, false);

    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_matchesServerAndToolCaseInsensitively() {
    stubModeStatus(CUSTOM_MODE_ID, "Company/Platform", "Search", false);

    assertTrue(preferences.isToolDisabled(CUSTOM_MODE_ID, "company/platform", "search"));
  }

  @Test
  void isToolDisabled_returnsFalseForUnknownMode() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, false);

    assertFalse(preferences.isToolDisabled("file:///workspace/.github/agents/other.agent.md", SERVER, TOOL));
  }

  @Test
  void isToolDisabled_returnsFalseForInvalidModeStatusJson() {
    when(preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS)).thenReturn("not-json");

    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, TOOL));
  }

  @Test
  void isToolDisabled_returnsFalseWhenServerOrToolIsBlank() {
    stubModeStatus(CUSTOM_MODE_ID, SERVER, TOOL, false);

    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, "", TOOL));
    assertFalse(preferences.isToolDisabled(CUSTOM_MODE_ID, SERVER, " "));
  }

  private void stubModeStatus(String modeId, String serverName, String toolName, boolean enabled) {
    Map<String, Map<String, Map<String, Boolean>>> status = Map.of(
        modeId, Map.of(serverName, Map.of(toolName, enabled)));
    when(preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS)).thenReturn(GSON.toJson(status));
  }

  private void stubLegacyStatus(String serverName, String toolName, boolean enabled) {
    Map<String, Map<String, Boolean>> status = Map.of(serverName, Map.of(toolName, enabled));
    when(preferenceStore.getString(Constants.MCP_TOOLS_STATUS)).thenReturn(GSON.toJson(status));
  }
}
