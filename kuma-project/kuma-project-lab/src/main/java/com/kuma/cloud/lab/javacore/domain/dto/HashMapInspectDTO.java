package com.kuma.cloud.lab.javacore.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

@Data
public class HashMapInspectDTO {

    // 至少提供一个 key，每个 key 都要有实际内容。列表顺序就是实验的插入顺序。
    @NotEmpty
    private List<@NotBlank String> keys;

}
