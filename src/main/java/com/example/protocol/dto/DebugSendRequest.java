package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
public class DebugSendRequest {

    @NotBlank(message = "连接ID不能为空")
    private String connectionId;

    @NotBlank(message = "HEX数据不能为空")
    @Pattern(regexp = "^[0-9A-Fa-f\\s]+$", message = "HEX数据格式不正确，只能包含0-9、A-F字符和空格")
    private String hexData;
}
