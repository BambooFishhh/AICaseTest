package com.testagent.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;

@Data
public class UpdateSettingsRequest {

    private String llmProvider;

    private String llmModel;

    private String llmBaseUrl;

    // 兼容旧客户端提交的空字段。仅记录是否尝试提交密钥，不在 DTO 中保留原文。
    @JsonIgnore
    @Setter(AccessLevel.NONE)
    private boolean apiKeySupplied;

    @JsonSetter("llmApiKey")
    @JsonAlias("llm_api_key")
    public void checkLegacyApiKey(JsonNode value) {
        if (value != null && !value.isNull() && (!value.isTextual() || !value.textValue().isBlank())) {
            apiKeySupplied = true;
        }
    }
}
