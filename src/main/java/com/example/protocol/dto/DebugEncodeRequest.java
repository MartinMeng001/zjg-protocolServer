package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

@Data
public class DebugEncodeRequest {

    @Pattern(regexp = "^(json|text|hex)$", message = "数据类型必须为: json, text, hex")
    private String dataType = "json";

    @NotBlank(message = "数据内容不能为空")
    private String data;
}
