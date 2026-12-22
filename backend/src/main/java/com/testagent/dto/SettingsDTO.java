package com.testagent.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SettingsDTO {

    private String llmProvider;

    private String llmModel;

    private String llmBaseUrl;
}
