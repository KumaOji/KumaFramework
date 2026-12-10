package com.kuma.cloud.lab.javacore.io.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class FileWriteDTO {

    // 文件名相对于实验工作目录。
    @NotBlank
    private String relativePath;

    // 请求提供非空白文本，写入时统一编码为 UTF-8。
    @NotBlank
    private String content;

    // true 从文件末尾追加，默认 false 会覆盖已有文本。
    private boolean append;

}
