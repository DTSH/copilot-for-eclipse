// Copyright (c) Microsoft Corporation.
// Licensed under the MIT license.

package com.microsoft.copilot.eclipse.ui.chat.confirmation;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jface.preference.IPreferenceStore;

import com.microsoft.copilot.eclipse.core.Constants;
import com.microsoft.copilot.eclipse.core.CopilotCore;
import com.microsoft.copilot.eclipse.core.utils.GsonUtils;
import com.microsoft.copilot.eclipse.ui.preferences.CustomAgentToolStatusResolver;

/**
 * Reads the persisted per-mode MCP tool status and answers whether a concrete MCP tool is disabled.
 */
class McpToolStatusPreferences {
  private static final Type MODE_STATUS_TYPE =
      new TypeToken<Map<String, Map<String, Map<String, Boolean>>>>() {}.getType();
  private static final Type LEGACY_STATUS_TYPE =
      new TypeToken<Map<String, Map<String, Boolean>>>() {}.getType();

  private final IPreferenceStore preferenceStore;

  McpToolStatusPreferences(IPreferenceStore preferenceStore) {
    this.preferenceStore = preferenceStore;
  }

  boolean isToolDisabled(String modeId, String serverName, String toolName) {
    if (StringUtils.isAnyBlank(serverName, toolName)) {
      return false;
    }

    Map<String, Map<String, Map<String, Boolean>>> modeStatus = loadModeStatus();
    String normalizedModeId = normalizeModeId(modeId);
    Map<String, Map<String, Boolean>> toolStatus = findModeStatus(modeStatus, normalizedModeId);
    if (toolStatus == null && CustomAgentToolStatusResolver.AGENT_MODE_ID.equals(normalizedModeId)) {
      toolStatus = loadLegacyAgentModeStatus();
    }
    if (toolStatus == null || toolStatus.isEmpty()) {
      return false;
    }

    Boolean enabled = findToolStatus(toolStatus, serverName, toolName);
    return Boolean.FALSE.equals(enabled);
  }

  private Map<String, Map<String, Map<String, Boolean>>> loadModeStatus() {
    String json = preferenceStore.getString(Constants.MCP_TOOLS_MODE_STATUS);
    if (StringUtils.isBlank(json)) {
      return new LinkedHashMap<>();
    }
    try {
      Map<String, Map<String, Map<String, Boolean>>> parsed = GsonUtils.getDefault().fromJson(json, MODE_STATUS_TYPE);
      return parsed != null ? parsed : new LinkedHashMap<>();
    } catch (JsonSyntaxException e) {
      CopilotCore.LOGGER.error("Failed to parse MCP mode tools status JSON", e);
      return new LinkedHashMap<>();
    }
  }

  private Map<String, Map<String, Boolean>> loadLegacyAgentModeStatus() {
    String json = preferenceStore.getString(Constants.MCP_TOOLS_STATUS);
    if (StringUtils.isBlank(json)) {
      return null;
    }
    try {
      return GsonUtils.getDefault().fromJson(json, LEGACY_STATUS_TYPE);
    } catch (JsonSyntaxException e) {
      CopilotCore.LOGGER.error("Failed to parse legacy MCP tools status JSON", e);
      return null;
    }
  }

  private Map<String, Map<String, Boolean>> findModeStatus(
      Map<String, Map<String, Map<String, Boolean>>> modeStatus, String modeId) {
    if (StringUtils.isBlank(modeId)) {
      return null;
    }
    Map<String, Map<String, Boolean>> exactMatch = modeStatus.get(modeId);
    if (exactMatch != null) {
      return exactMatch;
    }

    for (Map.Entry<String, Map<String, Map<String, Boolean>>> entry : modeStatus.entrySet()) {
      if (StringUtils.equalsIgnoreCase(entry.getKey(), modeId)) {
        return entry.getValue();
      }
    }
    return null;
  }

  private Boolean findToolStatus(Map<String, Map<String, Boolean>> toolStatus, String serverName, String toolName) {
    Map<String, Boolean> serverStatus = toolStatus.get(serverName);
    if (serverStatus == null) {
      serverStatus = findCaseInsensitive(toolStatus, serverName);
    }
    if (serverStatus == null) {
      return null;
    }

    Boolean status = serverStatus.get(toolName);
    if (status != null) {
      return status;
    }
    String lowerToolName = toolName.toLowerCase(Locale.ROOT);
    for (Map.Entry<String, Boolean> entry : serverStatus.entrySet()) {
      if (entry.getKey() != null && entry.getKey().toLowerCase(Locale.ROOT).equals(lowerToolName)) {
        return entry.getValue();
      }
    }
    return null;
  }

  private Map<String, Boolean> findCaseInsensitive(Map<String, Map<String, Boolean>> toolStatus, String serverName) {
    String lowerServerName = serverName.toLowerCase(Locale.ROOT);
    for (Map.Entry<String, Map<String, Boolean>> entry : toolStatus.entrySet()) {
      if (entry.getKey() != null && entry.getKey().toLowerCase(Locale.ROOT).equals(lowerServerName)) {
        return entry.getValue();
      }
    }
    return null;
  }

  static String normalizeModeId(String modeId) {
    if (StringUtils.equalsIgnoreCase("Agent", modeId)
        || StringUtils.equals(CustomAgentToolStatusResolver.AGENT_MODE_ID, modeId)) {
      return CustomAgentToolStatusResolver.AGENT_MODE_ID;
    }
    return modeId;
  }
}
