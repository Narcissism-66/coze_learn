package com.example.backend.controller.AI;

/*
 * @Auther:fz
 * @Date:2025/8/5
 * @Description:
 */

import com.example.backend.service.CozeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/coze")
public class CozeController {
    @Autowired
    CozeService cozeService;


    @GetMapping("/chat")
    public String getCozeResponse(@RequestParam("msg") String msg) throws IOException, InterruptedException {
        return cozeService.sendMessageToCoze(msg);
    }

}
