package com.kuma.cloud.lab.network.socket.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SocketSendDTO {

    @NotBlank
    private String message;

}
