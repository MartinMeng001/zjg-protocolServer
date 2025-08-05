package com.example.protocol.controller;

import com.example.protocol.dto.*;
import com.example.protocol.service.DeviceConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/device/config")
@RequiredArgsConstructor
@Slf4j
public class DeviceConfigController {

    private final DeviceConfigService deviceConfigService;

    /**
     * 配置TCP/IP信息
     */
    @PostMapping("/tcpip")
    public ResponseEntity<MessageResponse> configureTcpIp(@Valid @RequestBody TcpIpConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureTcpIp(
                    request.getDeviceId(),
                    request.getTcpip(),
                    request.getPort()
            );

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("工作时间表配置已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置工作时间表失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置工作时间表失败: " + e.getMessage()));
        }
    }

    /**
     * 查询工作时间表 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/schedule/{week}")
    public ResponseEntity<MessageResponse> querySchedule(
            @PathVariable String deviceId,
            @PathVariable Integer week) {
        try {
            Object scheduleData = deviceConfigService.querySchedule(deviceId, week);
            if (scheduleData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询工作时间表成功", scheduleData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询工作时间表失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询工作时间表失败: " + e.getMessage()));
        }
    }
    /**
     * 配置工作时间表
     */
    @PostMapping("/schedule")
    public ResponseEntity<MessageResponse> configureSchedule(@Valid @RequestBody ScheduleConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureSchedule(request);

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("工作时间表配置已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置工作时间表失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置工作时间表失败: " + e.getMessage()));
        }
    }

    /**
     * 配置电机参数
     */
    @PostMapping("/motor")
    public ResponseEntity<MessageResponse> configureMotor(@Valid @RequestBody MotorConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureMotor(request);

            if (success) {
                String vehicleType = "A".equals(request.getFlag()) ? "清扫车" : "摆渡车";
                return ResponseEntity.ok(MessageResponse.success(vehicleType + "电机参数配置已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置电机参数失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置电机参数失败: " + e.getMessage()));
        }
    }

    /**
     * 查询电机参数 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/motor/{flag}")
    public ResponseEntity<MessageResponse> queryMotorConfig(
            @PathVariable String deviceId,
            @PathVariable String flag) {
        try {
            // 验证flag参数
            if (!"A".equals(flag) && !"C".equals(flag)) {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("Flag参数必须为A(清扫车)或C(摆渡车)"));
            }

            Object motorData = deviceConfigService.queryMotorConfig(deviceId, flag);
            if (motorData != null) {
                String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";
                return ResponseEntity.ok(MessageResponse.success("查询" + vehicleType + "电机参数成功", motorData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询电机参数失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询电机参数失败: " + e.getMessage()));
        }
    }

    /**
     * 查询系统状态 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/system/status")
    public ResponseEntity<MessageResponse> querySystemStatus(@PathVariable String deviceId) {
        try {
            Object statusData = deviceConfigService.querySystemStatus(deviceId);
            if (statusData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询系统状态成功", statusData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询系统状态失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询系统状态失败: " + e.getMessage()));
        }
    }

    /**
     * 查询系统设置 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/system/settings")
    public ResponseEntity<MessageResponse> querySystemSettings(@PathVariable String deviceId) {
        try {
            Object settingsData = deviceConfigService.querySystemSettings(deviceId);
            if (settingsData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询系统设置成功", settingsData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询系统设置失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询系统设置失败: " + e.getMessage()));
        }
    }

    /**
     * 查询系统时间 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/system/time")
    public ResponseEntity<MessageResponse> querySystemTime(@PathVariable String deviceId) {
        try {
            Object timeData = deviceConfigService.querySystemTime(deviceId);
            if (timeData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询系统时间成功", timeData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询系统时间失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询系统时间失败: " + e.getMessage()));
        }
    }
    /**
     * 配置时区
     */
    @PostMapping("/tzone")
    public ResponseEntity<MessageResponse> configureTzone(@Valid @RequestBody TzoneConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureTzone(
                    request.getDeviceId(),
                    request.getTzone()
            );

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("时区配置已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置时区失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置时区失败: " + e.getMessage()));
        }
    }

    /**
     * 查询时区 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/tzone")
    public ResponseEntity<MessageResponse> queryTzone(@PathVariable String deviceId) {
        try {
            Object tzoneData = deviceConfigService.queryTzone(deviceId);
            if (tzoneData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询时区成功", tzoneData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询时区失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询时区失败: " + e.getMessage()));
        }
    }
    /**
     * 配置启动方向
     */
    @PostMapping("/arori")
    public ResponseEntity<MessageResponse> configureAroRi(@Valid @RequestBody AroRiConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureAroRi(
                    request.getDeviceId(),
                    request.getFlag(),
                    request.getAroRi()
            );

            if (success) {
                String vehicleType = "A".equals(request.getFlag()) ? "清扫车" : "摆渡车";
                String direction = request.getAroRi() == 0 ? "正方向" : "反方向";
                return ResponseEntity.ok(MessageResponse.success(
                        vehicleType + "启动方向已设置为: " + direction));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置启动方向失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置启动方向失败: " + e.getMessage()));
        }
    }

    /**
     * 查询启动方向 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/arori/{flag}")
    public ResponseEntity<MessageResponse> queryAroRi(
            @PathVariable String deviceId,
            @PathVariable String flag) {
        try {
            // 验证flag参数
            if (!"A".equals(flag) && !"C".equals(flag)) {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("Flag参数必须为A(清扫车)或C(摆渡车)"));
            }

            Object aroRiData = deviceConfigService.queryAroRi(deviceId, flag);
            if (aroRiData != null) {
                String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";
                return ResponseEntity.ok(MessageResponse.success("查询" + vehicleType + "启动方向成功", aroRiData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询启动方向失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询启动方向失败: " + e.getMessage()));
        }
    }
    /**
     * 配置系统时间
     */
    @PostMapping("/systime")
    public ResponseEntity<MessageResponse> configureSystime(@Valid @RequestBody SystimeConfigRequest request) {
        try {
            boolean success = deviceConfigService.configureSystime(request);

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("系统时间配置已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置系统时间失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置系统时间失败: " + e.getMessage()));
        }
    }

    /**
     * 同步当前系统时间到设备
     */
    @PostMapping("/{deviceId}/systime/sync")
    public ResponseEntity<MessageResponse> syncCurrentTime(@PathVariable String deviceId) {
        try {
            boolean success = deviceConfigService.syncCurrentTime(deviceId);

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("系统时间同步指令已发送"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("同步系统时间失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("同步系统时间失败: " + e.getMessage()));
        }
    }

    /**
     * 查询系统时间 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/systime")
    public ResponseEntity<MessageResponse> querySystime(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "C") String flag) {
        try {
            // 验证flag参数
            if (!"A".equals(flag) && !"C".equals(flag)) {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("Flag参数必须为A或C"));
            }

            Object systimeData = deviceConfigService.querySystime(deviceId, flag);
            if (systimeData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询系统时间成功", systimeData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询系统时间失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询系统时间失败: " + e.getMessage()));
        }
    }
    /**
     * 配置功率选择
     */
    @PostMapping("/power")
    public ResponseEntity<MessageResponse> configurePower(@Valid @RequestBody PowerConfigRequest request) {
        try {
            boolean success = deviceConfigService.configurePower(
                    request.getDeviceId(),
                    request.getPower()
            );

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("功率选择配置已发送: " + request.getPower() + "%"));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或发送失败"));
            }
        } catch (Exception e) {
            log.error("配置功率选择失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("配置功率选择失败: " + e.getMessage()));
        }
    }

    /**
     * 查询功率选择 - 返回实际查询到的数据
     */
    @GetMapping("/{deviceId}/power")
    public ResponseEntity<MessageResponse> queryPower(
            @PathVariable String deviceId,
            @RequestParam(defaultValue = "C") String flag) {
        try {
            // 验证flag参数
            if (!"A".equals(flag) && !"C".equals(flag)) {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("Flag参数必须为A或C"));
            }

            Object powerData = deviceConfigService.queryPower(deviceId, flag);
            if (powerData != null) {
                return ResponseEntity.ok(MessageResponse.success("查询功率选择成功", powerData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不在线或查询超时"));
            }
        } catch (Exception e) {
            log.error("查询功率选择失败: {}", deviceId, e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("查询功率选择失败: " + e.getMessage()));
        }
    }
}