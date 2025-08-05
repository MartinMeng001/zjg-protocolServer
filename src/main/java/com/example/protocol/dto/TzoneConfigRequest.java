package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

@Data
public class TzoneConfigRequest {
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    @Min(value = -12, message = "时区值最小为-12")
    @Max(value = 12, message = "时区值最大为12")
    private Integer tzone; // 时区值，范围 -12 到 +12
}
