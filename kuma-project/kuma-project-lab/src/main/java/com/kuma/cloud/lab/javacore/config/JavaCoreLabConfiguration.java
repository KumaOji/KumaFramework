package com.kuma.cloud.lab.javacore.config;

import com.kuma.cloud.lab.javacore.io.FileLabSupport;
import com.kuma.cloud.lab.network.socket.support.SocketLabSupport;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 根据 Lab 配置创建 HTTP 实验需要的文件与 Socket 工具。 */
@Configuration
public class JavaCoreLabConfiguration {

    // Spring 关闭上下文时调用 close，释放 Socket 监听和工作线程。
    @Bean(destroyMethod = "close")
    SocketLabSupport socketLabSupport(JavaCoreLabProperties properties) {
        return new SocketLabSupport(properties.getSocketPort(), properties.getSocketTimeoutMillis());
    }

    @Bean
    FileLabSupport fileLabSupport(JavaCoreLabProperties properties) {
        // 文件操作统一从配置指定的实验目录解析路径。
        return new FileLabSupport(properties.getFileWorkspace());
    }

}
