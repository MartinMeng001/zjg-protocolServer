package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

@Data
public class PowerConfigRequest {
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    @NotNull(message = "功率值不能为空")
    @Min(value = 0, message = "功率值最小为0")
    @Max(value = 100, message = "功率值最大为100")
    private Integer power; // 功率百分比 0-100%
}
