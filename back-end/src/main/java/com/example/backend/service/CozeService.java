package com.example.backend.service;

/*
 * @Auther:fz
 * @Date:2025/8/5
 * @Description:
 */

import java.io.IOException;

public interface CozeService {
    String sendMessageToCoze(String msg) throws IOException, InterruptedException;
}
