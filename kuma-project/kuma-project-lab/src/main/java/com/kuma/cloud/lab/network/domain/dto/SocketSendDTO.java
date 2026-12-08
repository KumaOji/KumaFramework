package com.kuma.cloud.lab.network.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SocketSendDTO {

    @NotBlank
    private String message;

}
