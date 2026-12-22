package com.testagent.service;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.web.client.RestClientResponseException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 上游错误正文可能回显认证信息。日志和接口仅保留状态码或异常类型。 */
final class LlmFailure {

    private static final Pattern HTTP_STATUS = Pattern.compile(
            "(?i)(?:^|\\bhttp\\s+|\\bstatus[ :=]+|\\[)([45]\\d{2})\\b");

    private LlmFailure() {
    }

    static String describe(Exception error) {
        if (error == null) {
            return "unknown";
        }
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(error);
        if (cause instanceof RestClientResponseException http) {
            return "HTTP " + http.getStatusCode().value();
        }
        // Spring AI 会将部分 HTTP 错误包装为普通异常。
        if (cause.getMessage() != null) {
            Matcher status = HTTP_STATUS.matcher(cause.getMessage());
            if (status.find()) {
                return "HTTP " + status.group(1);
            }
        }
        return cause.getClass().getSimpleName();
    }
}
