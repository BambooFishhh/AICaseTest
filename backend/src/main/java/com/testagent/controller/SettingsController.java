package com.testagent.controller;

import com.testagent.common.ApiResponse;
import com.testagent.dto.GenerationParams;
import com.testagent.dto.SettingsDTO;
import com.testagent.dto.UpdateSettingsRequest;
import com.testagent.service.SettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    @Autowired
    private SettingsService settingsService;

    // 解析异常可能含原始请求片段，不能回显给客户端。
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> invalidSettingsBody() {
        return ApiResponse.error(40002, "设置请求格式错误");
    }

    @GetMapping
    public ApiResponse<SettingsDTO> getSettings() {
        return ApiResponse.success(settingsService.getSettings());
    }

    @PutMapping
    public ApiResponse<Void> updateSettings(@RequestBody UpdateSettingsRequest req) {
        settingsService.updateSettings(req);
        return ApiResponse.success(null, "设置已更新");
    }

    @PostMapping("/test-llm")
    public ApiResponse<Map<String, Object>> testLlm() {
        return ApiResponse.success(settingsService.testLlm());
    }

    // v3.17: 系统级默认生成参数
    @GetMapping("/generation-params")
    public ApiResponse<GenerationParams> getDefaultGenerationParams() {
        return ApiResponse.success(settingsService.getDefaultGenerationParams());
    }

    @PutMapping("/generation-params")
    public ApiResponse<GenerationParams> updateDefaultGenerationParams(@RequestBody GenerationParams params) {
        return ApiResponse.success(settingsService.updateDefaultGenerationParams(params));
    }
}
