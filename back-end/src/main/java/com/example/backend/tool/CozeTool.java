package com.example.backend.tool;

/*
 * @Auther:fz
 * @Date:2025/8/6
 * @Description:
 */

import com.example.backend.service.CozeService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CozeTool {
    @Autowired
    CozeService cozeService;

    @Tool(description = "生成PPT演示文稿，当用户需要制作幻灯片、演示文稿或PPT相关内容时使用此工具")
    String generatePPT(String message) throws IOException, InterruptedException {
        return cozeService.sendMessageToCoze(message);
    }

}
