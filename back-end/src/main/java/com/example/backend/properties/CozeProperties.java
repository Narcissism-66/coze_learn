package com.example.backend.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/*
* @Auther:fz
* @Date:2025/8/6
* @Description:
*/
@Data
@Configuration
@ConfigurationProperties(prefix = "coze.api")
public class CozeProperties {
    private String ApiUrl;
    private String ApiKey;
    private String workflowId;
    private String WorkUrl;
    private String BotId;

    public String getApiUrl() {
        return ApiUrl;
    }

    public void setApiUrl(String apiUrl) {
        ApiUrl = apiUrl;
    }

    public String getApiKey() {
        return ApiKey;
    }

    public void setApiKey(String apiKey) {
        ApiKey = apiKey;
    }

    public String getWorkflowId() {
        return workflowId;
    }

    public void setWorkflowId(String workflowId) {
        this.workflowId = workflowId;
    }

    public String getWorkUrl() {
        return WorkUrl;
    }

    public void setWorkUrl(String workUrl) {
        WorkUrl = workUrl;
    }

    public String getBotId() {
        return BotId;
    }

    public void setBotId(String botId) {
        BotId = botId;
    }
}
