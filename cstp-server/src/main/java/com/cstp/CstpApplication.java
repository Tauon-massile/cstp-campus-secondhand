package com.cstp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * CSTP 校园二手物品交易平台后端启动类。
 * 对应详细设计说明书 23 个程序单元，按模块分包实现。
 */
@SpringBootApplication
@EnableScheduling
public class CstpApplication {
    public static void main(String[] args) {
        SpringApplication.run(CstpApplication.class, args);
    }
}
