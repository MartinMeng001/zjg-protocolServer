package com.example.protocol.service;

import com.example.protocol.dto.MotorConfigRequest;
import com.example.protocol.dto.ScheduleConfigRequest;
import com.example.protocol.dto.SystimeConfigRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeoutException;

@Service
@Slf4j
@RequiredArgsConstructor
public class DeviceConfigService {

    private final DeviceService deviceService;
    private final ProtocolService protocolService;
    private final RequestResponseManager requestResponseManager;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 配置TCP/IP信息
     */
    public boolean configureTcpIp(String deviceId, String tcpip, String port) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"TCPIP\",\"TCPIP\":\"%s\",\"port\":\"%s\"}",
                    deviceId, tcpip, port
            );

            log.info("配置设备 {} TCP/IP: {}:{}", deviceId, tcpip, port);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置TCP/IP失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 配置工作时间表
     */
    public boolean configureSchedule(ScheduleConfigRequest request) {
        try {
            StringBuilder commandBuilder = new StringBuilder();
            commandBuilder.append(String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Week\",\"week\":%d,\"H\":%d,\"M\":%d,\"dolly\":%d",
                    request.getDeviceId(), request.getWeek(),
                    request.getH(), request.getM(), request.getDolly()
            ));

            // 添加第二时段
            if (request.getH1() != null && request.getM1() != null && request.getDolly1() != null) {
                commandBuilder.append(String.format(
                        ",\"H1\":%d,\"M1\":%d,\"dolly1\":%d",
                        request.getH1(), request.getM1(), request.getDolly1()
                ));
            }

            // 添加第三时段
            if (request.getH2() != null && request.getM2() != null && request.getDolly2() != null) {
                commandBuilder.append(String.format(
                        ",\"H2\":%d,\"M2\":%d,\"dolly2\":%d",
                        request.getH2(), request.getM2(), request.getDolly2()
                ));
            }

            commandBuilder.append(",\"class\":\"wr\"}");
            String command = commandBuilder.toString();

            log.info("配置设备 {} 工作时间表: 星期{}", request.getDeviceId(), request.getWeek());
            return sendCommandToDevice(request.getDeviceId(), command);
        } catch (Exception e) {
            log.error("配置工作时间表失败: {}", request.getDeviceId(), e);
            return false;
        }
    }

    /**
     * 查询工作时间表 - 同步等待返回实际数据
     */
    public Object querySchedule(String deviceId, Integer week) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询工作时间表", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "Week", "rd", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Week\",\"week\":%d,\"class\":\"rd\"}",
                    deviceId, week
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "Week", "rd", "Send command failed");
                log.error("发送查询工作时间表命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 星期{} 工作时间表命令，等待响应...", deviceId, week);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 星期{} 工作时间表数据", deviceId, week);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        }  catch (InterruptedException e) {
            log.error("查询设备 {} 工作时间表被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询工作时间表失败: {}", deviceId, e);
            return null;
        }
    }

    /**
     * 配置电机参数
     */
    public boolean configureMotor(MotorConfigRequest request) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Mon\",\"Vcall\":%.1f,\"Cnone\":%.1f,\"Cover\":%.1f,\"Flag\":\"%s\"}",
                    request.getDeviceId(), request.getVcall(),
                    request.getCnone(), request.getCover(), request.getFlag()
            );

            String vehicleType = "A".equals(request.getFlag()) ? "清扫车" : "摆渡车";
            log.info("配置设备 {} {} 电机参数: 报警电压={}, 空转电流={}, 过载电流={}",
                    request.getDeviceId(), vehicleType,
                    request.getVcall(), request.getCnone(), request.getCover());

            return sendCommandToDevice(request.getDeviceId(), command);
        } catch (Exception e) {
            log.error("配置电机参数失败: {}", request.getDeviceId(), e);
            return false;
        }
    }

    /**
     * 查询电机参数 - 同步等待返回实际数据
     */
    public Object queryMotorConfig(String deviceId, String flag) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询电机参数", deviceId);
                return null;
            }

            // 根据flag确定子类型
            String subType = "A".equals(flag) ? "MonA" : "MonC";

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "Mon", subType, 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Mon\",\"Flag\":\"%s\",\"class\":\"rd\"}",
                    deviceId, flag
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "Mon", subType, "Send command failed");
                log.error("发送查询电机参数命令失败: {}", deviceId);
                return null;
            }

            String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";
            log.info("已发送查询设备 {} {} 电机参数命令，等待响应...", deviceId, vehicleType);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} {} 电机参数数据", deviceId, vehicleType);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 电机参数被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询电机参数失败: {}", deviceId, e);
            return null;
        }
    }

    /**
     * 查询系统状态 - 同步等待返回实际数据
     */
    public Object querySystemStatus(String deviceId) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询系统状态", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "system", "updat", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"system\",\"class\":\"updat\"}",
                    deviceId
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "system", "updat", "Send command failed");
                log.error("发送查询系统状态命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 系统状态命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 系统状态数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 系统状态被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询系统状态失败: {}", deviceId, e);
            return null;
        }
    }

    /**
     * 查询系统设置 - 同步等待返回实际数据
     */
    public Object querySystemSettings(String deviceId) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询系统设置", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "system", "setsys", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"system\",\"class\":\"setsys\"}",
                    deviceId
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "system", "setsys", "Send command failed");
                log.error("发送查询系统设置命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 系统设置命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 系统设置数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 系统设置被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询系统设置失败: {}", deviceId, e);
            return null;
        }
    }

    /**
     * 查询系统时间 - 同步等待返回实际数据
     */
    public Object querySystemTime(String deviceId) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询系统时间", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "system", "uptime", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"system\",\"class\":\"uptime\"}",
                    deviceId
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "system", "uptime", "Send command failed");
                log.error("发送查询系统时间命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 系统时间命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 系统时间数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 系统时间被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询系统时间失败: {}", deviceId, e);
            return null;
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

            log.info("配置设备 {} 时区: {}", deviceId, tzone);
            return sendCommandToDevice(deviceId, command);
        } catch (Exception e) {
            log.error("配置时区失败: {}", deviceId, e);
            return false;
        }
    }

    /**
     * 查询设备时区 - 同步等待返回实际数据
     */
    public Object queryTzone(String deviceId) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询时区", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "Tzone", "", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Tzone\",\"Flag\":\"C\"}",
                    deviceId
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "Tzone", "", "Send command failed");
                log.error("发送查询时区命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 时区命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 时区数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 时区被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询时区失败: {}", deviceId, e);
            return null;
        }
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
     * 查询启动方向 - 同步等待返回实际数据
     */
    public Object queryAroRi(String deviceId, String flag) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询启动方向", deviceId);
                return null;
            }

            // 根据flag确定子类型
            String subType = "A".equals(flag) ? "AroRiA" : "AroRiC";

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "AroRi", subType, 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"AroRi\",\"Flag\":\"%s\",\"class\":\"rd\"}",
                    deviceId, flag
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "AroRi", subType, "Send command failed");
                log.error("发送查询启动方向命令失败: {}", deviceId);
                return null;
            }

            String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";
            log.info("已发送查询设备 {} {} 启动方向命令，等待响应...", deviceId, vehicleType);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} {} 启动方向数据", deviceId, vehicleType);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 启动方向被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询启动方向失败: {}", deviceId, e);
            return null;
        }
    }
    /**
     * 配置系统时间
     */
    public boolean configureSystime(SystimeConfigRequest request) {
        try {
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"systime\",\"year\":%d,\"mon\":%d,\"day\":%d,\"week\":%d,\"hous\":%d,\"minu\":%d,\"sec\":%d}",
                    request.getDeviceId(), request.getYear(), request.getMon(), request.getDay(),
                    request.getWeek(), request.getHous(), request.getMinu(), request.getSec()
            );

            log.info("配置设备 {} 系统时间: {}-{:02d}-{:02d} {:02d}:{:02d}:{:02d} 星期{}",
                    request.getDeviceId(), request.getYear(), request.getMon(), request.getDay(),
                    request.getHous(), request.getMinu(), request.getSec(), request.getWeek());
            return sendCommandToDevice(request.getDeviceId(), command);
        } catch (Exception e) {
            log.error("配置系统时间失败: {}", request.getDeviceId(), e);
            return false;
        }
    }

    /**
     * 查询系统时间 - 同步等待返回实际数据
     */
    public Object querySystime(String deviceId, String flag) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询系统时间", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "systime", "query", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"systime\",\"Flag\":\"%s\"}",
                    deviceId, flag
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "systime", "query", "Send command failed");
                log.error("发送查询系统时间命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 系统时间命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 系统时间数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 系统时间被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询系统时间失败: {}", deviceId, e);
            return null;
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

    /**
     * 查询功率选择 - 同步等待返回实际数据
     */
    public Object queryPower(String deviceId, String flag) {
        try {
            // 先检查设备是否在线
            if (!isDeviceOnline(deviceId)) {
                log.warn("设备 {} 不在线，无法查询功率选择", deviceId);
                return null;
            }

            // 注册等待响应
            var responseFuture = requestResponseManager.waitForResponse(deviceId, "Power", "query", 30);

            // 发送查询命令
            String command = String.format(
                    "{\"ID\":\"%s\",\"CMD\":\"Power\",\"Flag\":\"%s\"}",
                    deviceId, flag
            );

            boolean sent = sendCommandToDevice(deviceId, command);
            if (!sent) {
                requestResponseManager.cancelRequest(deviceId, "Power", "query", "Send command failed");
                log.error("发送查询功率选择命令失败: {}", deviceId);
                return null;
            }

            log.info("已发送查询设备 {} 功率选择命令，等待响应...", deviceId);

            // 等待设备响应
            JsonNode responseData = responseFuture.get();
            log.info("成功获取设备 {} 功率选择数据", deviceId);

            // 将JsonNode转换为Map以便返回
            return objectMapper.treeToValue(responseData, Object.class);

        } catch (InterruptedException e) {
            log.error("查询设备 {} 功率选择被中断", deviceId);
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.error("查询功率选择失败: {}", deviceId, e);
            return null;
        }
    }
    /**
     * 使用当前系统时间配置设备时间
     */
    public boolean syncCurrentTime(String deviceId) {
        try {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            java.time.DayOfWeek dayOfWeek = now.getDayOfWeek();

            SystimeConfigRequest request = new SystimeConfigRequest();
            request.setDeviceId(deviceId);
            request.setYear(now.getYear());
            request.setMon(now.getMonthValue());
            request.setDay(now.getDayOfMonth());
            request.setWeek(dayOfWeek.getValue()); // 1=周一, 7=周日
            request.setHous(now.getHour());
            request.setMinu(now.getMinute());
            request.setSec(now.getSecond());

            log.info("同步设备 {} 到当前系统时间", deviceId);
            return configureSystime(request);
        } catch (Exception e) {
            log.error("同步系统时间失败: {}", deviceId, e);
            return false;
        }
    }
    /**
     * 检查设备是否在线
     */
    private boolean isDeviceOnline(String deviceId) {
        String connectionId = findConnectionIdByDeviceId(deviceId);
        return connectionId != null;
    }

    /**
     * 发送命令到设备
     */
    public boolean sendCommandToDevice(String deviceId, String command) {
        String connectionId = findConnectionIdByDeviceId(deviceId);
        if (connectionId != null) {
            return protocolService.sendMessage(connectionId, command);
        }else{
            log.info("Not found Device:{} for cmd:{}", deviceId, command);
        }
        return false;
    }

    /**
     * 根据设备ID查找连接ID
     */
    private String findConnectionIdByDeviceId(String deviceId) {
        return deviceService.getAllDevices().stream()
                .filter(info -> deviceId.equals(info.getDeviceId()))
                .map(info -> info.getConnectionId())
                .findFirst()
                .orElse(null);
    }
}