package com.example.protocol.controller;

import com.example.protocol.dto.*;
import com.example.protocol.protocol.model.DeviceData;
import com.example.protocol.service.DeviceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
@Slf4j
public class DeviceController {

    private final DeviceService deviceService;

    /**
     * 获取所有在线设备列表
     */
    @GetMapping("/list")
    public ResponseEntity<MessageResponse> getDeviceList() {
        try {
            List<DeviceInfo> devices = deviceService.getAllDevices();
            return ResponseEntity.ok(MessageResponse.success("获取设备列表成功", devices));
        } catch (Exception e) {
            log.error("获取设备列表失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("获取设备列表失败: " + e.getMessage()));
        }
    }

    /**
     * 获取设备详细信息
     */
    @GetMapping("/{deviceId}")
    public ResponseEntity<MessageResponse> getDeviceInfo(@PathVariable String deviceId) {
        try {
            DeviceData deviceData = deviceService.getDeviceData(deviceId);
            if (deviceData != null) {
                return ResponseEntity.ok(MessageResponse.success("获取设备信息成功", deviceData));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("设备不存在或离线"));
            }
        } catch (Exception e) {
            log.error("获取设备信息失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("获取设备信息失败: " + e.getMessage()));
        }
    }

    /**
     * 查询设备系统状态 - 返回实际查询到的数据
     */
    @PostMapping("/{deviceId}/system/status")
    public ResponseEntity<MessageResponse> querySystemStatus(@PathVariable String deviceId) {
        try {
            Object statusData = deviceService.querySystemStatus(deviceId);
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
     * 查询设备系统设置 - 返回实际查询到的数据
     */
    @PostMapping("/{deviceId}/system/settings")
    public ResponseEntity<MessageResponse> querySystemSettings(@PathVariable String deviceId) {
        try {
            Object settingsData = deviceService.querySystemSettings(deviceId);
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
     * 查询设备时间 - 返回实际查询到的数据
     */
    @PostMapping("/{deviceId}/system/time")
    public ResponseEntity<MessageResponse> querySystemTime(@PathVariable String deviceId) {
        try {
            Object timeData = deviceService.querySystemTime(deviceId);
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
}