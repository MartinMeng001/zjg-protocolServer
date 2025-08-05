package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

@Data
public class AroRiConfigRequest {
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    @Pattern(regexp = "^[AC]$", message = "Flag必须为A(清扫车)或C(摆渡车)")
    private String flag;

    @Min(value = 0, message = "启动方向值最小为0")
    @Max(value = 1, message = "启动方向值最大为1")
    private Integer aroRi; // 启动方向：0-正方向，1-反方向
}
