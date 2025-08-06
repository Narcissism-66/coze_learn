package com.example.backend.service.Impl;

/*
 * @Auther:fz
 * @Date:2025/8/5
 * @Description:
 */

import com.example.backend.properties.CozeProperties;
import com.example.backend.service.CozeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class CozeServiceImpl implements CozeService {

    @Autowired
    CozeProperties cozeProperties;

//    private static final String API_URL = "https://api.coze.cn/open_api/v2/chat";
//    private static final String API_KEY = "pat_VYYvFxak5sxRt1cFsj1b5crMtAiIbcJABEoX8sBaicd77r9ryLZFNRkD2xNnetyk";
//    private static final String BOT_ID = "7534892865378631707";

    /**
     * 向Coze发送消息并获取回复
     * @param message
     * @return
     * @throws IOException
     * @throws InterruptedException
     */
    public  String sendMessageToCoze(String message) throws IOException, InterruptedException {
        // 构建请求体JSON
        String requestBody = String.format("""
        {
            "bot_id": "%s",
            "user": "user123",
            "query": "%s",
            "stream": false,
            "conversation_id": "conv_123"
        }
        """, cozeProperties.getBotId(), message);

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(cozeProperties.getApiUrl()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + cozeProperties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 200) {
            // 解析JSON响应
            return parseResponse(response.body());
        } else {
            throw new RuntimeException("API调用失败: " + response.statusCode() + " - " + response.body());
        }
    }

    /**
     * 解析智能体的回复
     * @param jsonResponse
     * @return
     */
    private static String parseResponse(String jsonResponse) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            JsonNode root = mapper.readTree(jsonResponse);
            JsonNode messages = root.path("messages");

            for (JsonNode message : messages) {
                if ("answer".equals(message.path("type").asText())) {
                    return message.path("content").asText();
                }
            }
            return null;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("解析Coze响应失败", e);
        }
    }
}
