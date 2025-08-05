package com.example.protocol.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class DeviceControlService {

    private final DeviceService deviceService;
    private final ProtocolService protocolService;

    /**
     * 重启设备
     */
    public boolean resetDevice(String deviceId, String flag, String code) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Reset\",\"Code\":\"%s\",\"Flag\":\"%s\"}",
                    deviceId, code, flag
            );

            log.info("发送重启命令到设备 {}: Flag={}", deviceId, flag);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("重启设备失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 控制设备
     */
    public boolean controlDevice(String deviceId, String flag, Integer key) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Control\",\"Flag\":\"%s\",\"key\":%d}",
                    deviceId, flag, key
            );

            log.info("发送控制命令到设备 {}: Flag={}, Key={}", deviceId, flag, key);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("控制设备失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 设置工作模式
     */
    public boolean setWorkMode(String deviceId, Integer mode) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Mode\",\"mode\":%d}",
                    deviceId, mode
            );

            log.info("设置设备 {} 工作模式: {}", deviceId, mode);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("设置工作模式失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 配置设备时区
     */
    public boolean configureTzone(String deviceId, Integer tzone) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Tzone\",\"Tzone\":%d}",
                    deviceId, tzone
            );

            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置时区失败: {}", deviceId, e);
            return false;
        }
    }
    /**
     * 发送命令到设备
     */
    private boolean sendCommandToDevice(String deviceId, String command) {
        // 这里需要根据设备ID找到对应的连接ID
        String connectionId = findConnectionIdByDeviceId(deviceId);
        if (connectionId != null) {
            return protocolService.sendMessage(connectionId, command);
        }
        return false;
    }

    /**
     * 根据设备ID查找连接ID
     */
    private String findConnectionIdByDeviceId(String deviceId) {
        // 从设备服务中获取设备数据来找到连接ID
        var deviceData = deviceService.getDeviceData(deviceId);
        if (deviceData != null) {
            // 这里需要一个映射来找到设备ID对应的连接ID
            // 简化实现：遍历所有连接找到匹配的设备
            return deviceService.getAllDevices().stream()
                    .filter(info -> deviceId.equals(info.getDeviceId()))
                    .map(info -> info.getConnectionId())
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }
    /**
     * 配置启动方向
     */
    public boolean configureAroRi(String deviceId, String flag, Integer aroRi) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"AroRi\",\"Flag\":\"%s\",\"AroRi\":%d}",
                    deviceId, flag, aroRi
            );

            String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";
            String direction = aroRi == 0 ? "正方向" : "反方向";
            log.info("配置设备 {} {} 启动方向: {}", deviceId, vehicleType, direction);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置启动方向失败: {}", deviceId, e);
            return false;
        }
    }
    /**
     * 配置系统时间
     */
    public boolean configureSystime(String deviceId, Integer year, Integer mon, Integer day,
                                    Integer week, Integer hous, Integer minu, Integer sec) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"systime\",\"year\":%d,\"mon\":%d,\"day\":%d,\"week\":%d,\"hous\":%d,\"minu\":%d,\"sec\":%d}",
                    deviceId, year, mon, day, week, hous, minu, sec
            );

            log.info("配置设备 {} 系统时间: {}-{:02d}-{:02d} {:02d}:{:02d}:{:02d} 星期{}",
                    deviceId, year, mon, day, hous, minu, sec, week);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置系统时间失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 同步当前系统时间到设备
     */
    public boolean syncCurrentTime(String deviceId) {
        try {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            java.time.DayOfWeek dayOfWeek = now.getDayOfWeek();

            return configureSystime(deviceId, now.getYear(), now.getMonthValue(), now.getDayOfMonth(),
                    dayOfWeek.getValue(), now.getHour(), now.getMinute(), now.getSecond());
        } catch (Exception e) {
            log.error("同步系统时间失败: {}", deviceId, e);
            return false;
        }
    }
    /**
     * 配置功率选择
     */
    public boolean configurePower(String deviceId, Integer power) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Power\",\"power\":%d}",
                    deviceId, power
            );

            log.info("配置设备 {} 功率选择: {}%", deviceId, power);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置功率选择失败: {}", deviceId, e);
            return false;
        }
    }
}
