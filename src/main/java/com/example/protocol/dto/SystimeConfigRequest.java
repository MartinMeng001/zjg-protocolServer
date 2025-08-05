package com.example.protocol.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;
import javax.validation.constraints.NotNull;

@Data
public class SystimeConfigRequest {
    @NotBlank(message = "设备ID不能为空")
    private String deviceId;

    @NotNull(message = "年份不能为空")
    @Min(value = 2020, message = "年份最小为2020")
    @Max(value = 2099, message = "年份最大为2099")
    private Integer year; // 年份

    @NotNull(message = "月份不能为空")
    @Min(value = 1, message = "月份最小为1")
    @Max(value = 12, message = "月份最大为12")
    private Integer mon; // 月份

    @NotNull(message = "日期不能为空")
    @Min(value = 1, message = "日期最小为1")
    @Max(value = 31, message = "日期最大为31")
    private Integer day; // 日期

    @NotNull(message = "星期不能为空")
    @Min(value = 1, message = "星期最小为1")
    @Max(value = 7, message = "星期最大为7")
    private Integer week; // 星期

    @NotNull(message = "小时不能为空")
    @Min(value = 0, message = "小时最小为0")
    @Max(value = 23, message = "小时最大为23")
    private Integer hous; // 小时 (协议文档中使用hous)

    @NotNull(message = "分钟不能为空")
    @Min(value = 0, message = "分钟最小为0")
    @Max(value = 59, message = "分钟最大为59")
    private Integer minu; // 分钟 (协议文档中使用minu)

    @NotNull(message = "秒不能为空")
    @Min(value = 0, message = "秒最小为0")
    @Max(value = 59, message = "秒最大为59")
    private Integer sec; // 秒
}
