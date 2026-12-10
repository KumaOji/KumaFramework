package com.kuma.cloud.lab.javacore.io.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FileReadDTO {

    // 例如 demo/hello.txt。读取时由 FileLabSupport 结合工作目录解析。
    @NotBlank
    private String relativePath;

}
