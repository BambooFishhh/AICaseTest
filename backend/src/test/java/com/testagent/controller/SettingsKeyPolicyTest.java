package com.testagent.controller;

import com.testagent.common.GlobalExceptionHandler;
import com.testagent.entity.SystemSetting;
import com.testagent.repository.SystemSettingRepository;
import com.testagent.service.SettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SettingsKeyPolicyTest {

    private final SystemSettingRepository settings = mock(SystemSettingRepository.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        SettingsService service = new SettingsService();
        ReflectionTestUtils.setField(service, "systemSettingRepository", settings);
        SettingsController controller = new SettingsController();
        ReflectionTestUtils.setField(controller, "settingsService", service);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void getNeverLoadsOrReturnsTheLegacyField() throws Exception {
        mvc.perform(get("/api/settings").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.llmModel").exists())
                .andExpect(jsonPath("$.data.llmApiKey").doesNotHaveJsonPath());
        verify(settings, never()).findById("llm_api_key");
    }

    @Test
    void rejectKeyBeforeWritingOtherSettingsWithoutEchoingIt() throws Exception {
        String marker = UUID.randomUUID().toString();
        for (String field : new String[]{"llmApiKey", "llm_api_key"}) {
            mvc.perform(put("/api/settings").accept(MediaType.APPLICATION_JSON).contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"llmModel":"example","%s":"%s","llmApiKey":null,"apiKeySupplied":false}
                                    """.formatted(field, marker)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(40002))
                    .andExpect(content().string(not(containsString(marker))));
        }
        verifyNoInteractions(settings);
    }

    @Test
    void malformedSettingsDoNotEchoTheRequest() throws Exception {
        String marker = UUID.randomUUID().toString();
        mvc.perform(put("/api/settings").accept(MediaType.APPLICATION_JSON).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"llmApiKey\":" + marker + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString(marker))));
        verifyNoInteractions(settings);
    }

    @Test
    void blankLegacyFieldStillAllowsOrdinarySettingsUpdates() throws Exception {
        mvc.perform(put("/api/settings").accept(MediaType.APPLICATION_JSON).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"llmModel":"example","llmApiKey":""}
                                """))
                .andExpect(status().isOk());
        verify(settings, never()).findById("llm_api_key");
        verify(settings).save(argThat((SystemSetting row) ->
                "llm_model".equals(row.getSettingKey()) && "example".equals(row.getSettingValue())));
    }
}
