package com.example.protocol.service;

import com.example.protocol.protocol.model.ControlCommand;
import com.example.protocol.protocol.model.DeviceData;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@Slf4j
@RequiredArgsConstructor
public class JsonDataProcessor {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DeviceService deviceService;
    private final RequestResponseManager requestResponseManager;

    public String processJsonData(byte[] data, String connectionId) {
        try {
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
            String jsonStr = new String(data, StandardCharsets.UTF_8);
            log.info("Received JSON from {}: {}", connectionId, jsonStr);

            // 解析JSON获取命令类型
            JsonNode rootNode = objectMapper.readTree(jsonStr);
            String cmd = rootNode.path("CMD").asText();
            String id = rootNode.path("ID").asText();

            // 如果是设备状态数据，缓存到设备服务中
            if ("system".equalsIgnoreCase(cmd) || "ststem".equalsIgnoreCase(cmd) || isDeviceStatusData(rootNode)) {
                cacheDeviceData(rootNode, connectionId);
            }

            // 根据命令类型处理
            switch (cmd.toLowerCase()) {
                case "system":
                //case "ststem": // 处理可能的拼写错误
                    return handleSystemCommand(rootNode, connectionId);
                case "reset":
                    return handleResetCommand(rootNode, connectionId);
                case "control":
                    return handleControlCommand(rootNode, connectionId);
                case "tcpip":
                    return handleTcpipCommand(rootNode, connectionId);
                case "week":
                    return handleWeekCommand(rootNode, connectionId);
                case "mode":
                    return handleModeCommand(rootNode, connectionId);
                case "mon":
                    return handleMonCommand(rootNode, connectionId);
                case "tzone":
                    return handleTimeZone(rootNode, connectionId);
                case "arori":
                    return handleRunDirection(rootNode, connectionId);
                case "systime":
                    return handleSystime(rootNode, connectionId);
                case "power":
                    return handlePower(rootNode, connectionId);
                case "error":
                    log.warn("Error command: {}, don't response", cmd);
                    return null;
                default:
                    // 如果没有明确的CMD字段，但包含设备状态数据，也进行处理
                    if (isDeviceStatusData(rootNode)) {
                        return handleDeviceStatusData(rootNode, connectionId);
                    }
                    log.warn("Unknown command: {}", cmd);
                    return createErrorResponse(id, "Unknown command: " + cmd);
            }

        } catch (Exception e) {
            log.error("Error processing JSON data", e);
            return createErrorResponse("", "JSON processing error: " + e.getMessage());
        }
    }
    /**
     * 处理系统时间设置命令
     */
    private String handleSystime(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();

            // 检查是否是查询请求
            if ("C".equals(flag) || "A".equals(flag)) {
                // 这是查询请求，返回确认（设备会返回系统时间数据）
                log.info("Systime query command for ID: {}, Flag: {}", id, flag);
                return null; // 不需要响应，设备会主动返回时间数据
            }

            // 检查是否是系统时间查询响应（包含时间字段且无Flag字段）
            if (isSystimeQueryResponse(node)) {
                // 这是设备返回的系统时间查询结果，通知等待的请求
                boolean completed = requestResponseManager.completeRequest(id, "systime", "query", node);
                if (completed) {
                    log.debug("Completed systime query request for device: {}", id);
                    return null; // 不需要再次响应
                }
            }

            // 其他情况（系统时间设置）
            Integer year = node.path("year").asInt();
            Integer mon = node.path("mon").asInt();
            Integer day = node.path("day").asInt();
            Integer week = node.path("week").asInt();
            Integer hous = node.path("hous").asInt();
            Integer minu = node.path("minu").asInt();
            Integer sec = node.path("sec").asInt();

            log.info("Systime config: ID={}, time={}-{:02d}-{:02d} {:02d}:{:02d}:{:02d} 星期{}",
                    id, year, mon, day, hous, minu, sec, week);
            return null;
        } catch (Exception e) {
            log.error("Error handling systime command", e);
            return null;
        }
    }

    /**
     * 判断是否是系统时间查询的响应
     */
    private boolean isSystimeQueryResponse(JsonNode node) {
        // 响应数据包含时间字段且不包含Flag字段
        return node.has("year") && node.has("mon") && node.has("day") &&
                node.has("hous") && node.has("minu") && node.has("sec") &&
                !node.has("Flag");
    }
    /**
     * 处理功率选择设置命令
     */
    private String handlePower(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();

            // 检查是否是查询请求
            if ("C".equals(flag) || "A".equals(flag)) {
                // 这是查询请求，返回确认（设备会返回功率数据）
                log.info("Power query command for ID: {}, Flag: {}", id, flag);
                return null; // 不需要响应，设备会主动返回功率数据
            }

            // 检查是否是功率查询响应（包含power字段且无Flag字段）
            if (isPowerQueryResponse(node)) {
                // 这是设备返回的功率查询结果，通知等待的请求
                boolean completed = requestResponseManager.completeRequest(id, "Power", "query", node);
                if (completed) {
                    log.debug("Completed power query request for device: {}", id);
                    return null; // 不需要再次响应
                }
            }

            // 其他情况（功率设置）
            Integer power = node.path("power").asInt();
            if (power == 0) {
                // 尝试大写的Power字段
                power = node.path("Power").asInt();
            }

            log.info("Power config: ID={}, power={}%", id, power);
            return null;
        } catch (Exception e) {
            log.error("Error handling power command", e);
            return null;
        }
    }

    /**
     * 判断是否是功率查询的响应
     */
    private boolean isPowerQueryResponse(JsonNode node) {
        // 响应数据包含power字段且不包含Flag字段
        return (node.has("power") || node.has("Power")) && !node.has("Flag");
    }
    /**
     * 判断是否为设备状态数据
     */
    private boolean isDeviceStatusData(JsonNode node) {
        // 检查是否包含设备状态相关字段
        return node.has("W0") || node.has("W1") || node.has("W2") ||
                node.has("V") || node.has("Mode") || node.has("status");
    }

    /**
     * 缓存设备数据
     */
    private void cacheDeviceData(JsonNode node, String connectionId) {
        try {
            DeviceData deviceData = objectMapper.treeToValue(node, DeviceData.class);
            if (deviceData.getId() != null) {
                deviceService.updateDeviceData(deviceData, connectionId);
                log.debug("Cached device data for: {}", deviceData.getId());
            }
        } catch (Exception e) {
            log.warn("Failed to cache device data", e);
        }
    }

    /**
     * 处理设备状态数据
     */
    private String handleDeviceStatusData(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            log.info("Received device status data from: {}", id);

            // 数据已经在cacheDeviceData中缓存了，这里返回确认响应
            return String.format("{\"ID\": \"%s\", \"STATUS\": \"RECEIVED\"}", id);
        } catch (Exception e) {
            log.error("Error handling device status data", e);
            return createErrorResponse("", "Device status data error");
        }
    }

    /**
     * 处理系统命令
     */
    private String handleSystemCommand(JsonNode node, String connectionId) {
        try {
            String clazz = node.path("class").asText();
            String id = node.path("ID").asText();

            log.info("System command - class: {}, ID: {}", clazz, id);

            // 检查是否是对查询请求的响应
            if (isSystemQueryResponse(node, clazz)) {
                // 这是设备返回的查询结果，通知等待的请求
                boolean completed = requestResponseManager.completeRequest(id, "system", clazz, node);
                if (completed) {
                    log.debug("Completed system query request for device: {}, class: {}", id, clazz);
                    return null; // 不需要再次响应
                }
            }

            // 处理不同的系统命令类型
            switch (clazz) {
                case "updat":
                    return createSystemStatusResponse(id);
                case "setsys":
                    return createSystemSettingsResponse(id);
                case "setlora":
                    return createLoraSettingsResponse(id);
                case "uptime":
                    return createSystemTimeResponse(id);
                default:
                    log.warn("{} Unknown system class: {}", id, clazz);
                    //return createErrorResponse(id, "Unknown system class: " + clazz);
                    return null;
            }
        } catch (Exception e) {
            log.error("Error handling system command", e);
            //return createErrorResponse("", "System command error");
            return null;
        }
    }

    /**
     * 判断是否是系统查询的响应数据
     */
    private boolean isSystemQueryResponse(JsonNode node, String clazz) {
        switch (clazz) {
            case "updat":
                // 系统状态响应包含这些字段
                return node.has("Ms") || node.has("VerA") || node.has("VerC");
            case "setsys":
                // 系统设置响应包含这些字段
                return node.has("Tc") || node.has("freq") || node.has("TCPIP");
            case "setlora":
                // Lora设置响应包含这些字段
                return node.has("sf") || node.has("baud") || node.has("powe");
            case "uptime":
                // 系统时间响应包含这些字段
                return node.has("year") || node.has("mon") || node.has("day");
            default:
                return false;
        }
    }

    /**
     * 处理工作时间表命令
     */
    private String handleWeekCommand(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String clazz = node.path("class").asText();

            log.info("Week command - class: {}, ID: {}", clazz, id);

            // 检查是否是查询请求的响应
            if (isWeekQueryResponse(node)) {
                // 这是设备返回的时间表查询结果，通知等待的请求
                boolean completed = requestResponseManager.completeRequest(id, "Week", "rd", node);
                if (completed) {
                    log.debug("Completed week query request for device: {}", id);
                    return null; // 不需要再次响应
                }
            }

            // 处理查询和设置请求
            if ("rd".equals(clazz)) {
                // 这是查询请求，返回确认
                log.info("Week query command for ID: {}", id);
                //return String.format("{\"ID\":\"%s\",\"CMD\":\"week\",\"Flag\": \"C\"}", id);
                return null;
            } else {
                // 这是设置请求，返回确认
                log.info("Week config command for ID: {}", id);
                //return String.format("{\"ID\":\"%s\",\"CMD\":\"week\",\"Flag\": \"C\"}", id);
                return null;
            }
        } catch (Exception e) {
            log.error("Error handling week command", e);
            //return createErrorResponse("", "Week command error");
            return null;
        }
    }

    /**
     * 判断是否是工作时间表查询的响应
     */
    private boolean isWeekQueryResponse(JsonNode node) {
        // 根据协议文档，工作时间表的响应会包含这些字段
        return node.has("H") && node.has("M") && node.has("dolly") &&
                node.has("class"); // 响应数据包含class字段
    }

    /**
     * 处理电机参数命令
     */
    private String handleMonCommand(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();

            // 检查是否是查询响应（包含Vcall, Cnone, Cover等参数）
            if (isMonQueryResponse(node)) {
                // 这是设备返回的电机参数查询结果，通知等待的请求
                String subType = "A".equals(flag) ? "MonA" : "MonC";
                boolean completed = requestResponseManager.completeRequest(id, "Mon", subType, node);
                if (completed) {
                    log.debug("Completed mon query request for device: {}, flag: {}", id, flag);
                    return null; // 不需要再次响应
                }
            }

            log.info("Mon config: ID={}, Flag={}", id, flag);
            //return String.format("{\"ID\":\"%s\",\"CMD\":\"Mon\",\"Flag\":\"%s\"}", id, flag);
            return null;
        } catch (Exception e) {
            log.error("Error handling mon command", e);
            //return createErrorResponse("", "Mon command error");
            return null;
        }
    }

    private String handleTimeZone(JsonNode node, String connectionId){
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();

            // 检查是否是查询请求
            if ("C".equals(flag)) {
                // 这是查询请求，返回确认（设备会返回时区数据）
                log.info("Tzone query command for ID: {}", id);
                return null; // 不需要响应，设备会主动返回时区数据
            }

            // 检查是否是时区设置响应（包含Tzone参数）
            if (isTzoneResponse(node)) {
                // 这是设备返回的时区查询结果，通知等待的请求
                boolean completed = requestResponseManager.completeRequest(id, "Tzone", "", node);
                if (completed) {
                    log.debug("Completed tzone query request for device: {}", id);
                    return null; // 不需要再次响应
                }
            }

            // 其他情况（时区设置）
            Integer tzone = node.path("Tzone").asInt();
            log.info("Tzone config: ID={}, tzone={}", id, tzone);
            return null;
        } catch (Exception e) {
            log.error("Error handling tzone command", e);
            return null;
        }
    }

    /**
     * 判断是否是时区查询的响应
     */
    private boolean isTzoneResponse(JsonNode node){
        return node.has("Tzone") && !node.has("Flag");
    }

    /**
     * 判断是否是电机参数查询的响应
     */
    private boolean isMonQueryResponse(JsonNode node) {
        return node.has("Vcall") && node.has("Cnone") && node.has("Cover");
    }

    private String handleControlCommand(JsonNode node, String connectionId) {
        try {
            ControlCommand command = objectMapper.treeToValue(node, ControlCommand.class);
            log.info("Control command: key={}, flag={}", command.getKey(), command.getFlag());

//            return String.format("{\"ID\": \"%s\", \"Flag\": \"%s\", \"CMD\": \"Control\"}",
//                    command.getId(), command.getFlag());
            return null;
        } catch (Exception e) {
            log.error("Error handling control command", e);
//            return createErrorResponse("", "Control command error");
            return null;
        }
    }
    /**
     * 处理启动方向设置命令
     */
    private String handleRunDirection(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();
            String clazz = node.path("class").asText();

            // 检查是否是查询请求
            if ("rd".equals(clazz)) {
                // 这是查询请求，返回确认（设备会返回启动方向数据）
                log.info("AroRi query command for ID: {}, Flag: {}", id, flag);
                return null; // 不需要响应，设备会主动返回启动方向数据
            }

            // 检查是否是启动方向设置响应（包含AroRi参数且无class字段）
            if (isAroRiQueryResponse(node)) {
                // 这是设备返回的启动方向查询结果，通知等待的请求
                String subType = "A".equals(flag) ? "AroRiA" : "AroRiC";
                boolean completed = requestResponseManager.completeRequest(id, "AroRi", subType, node);
                if (completed) {
                    log.debug("Completed AroRi query request for device: {}, flag: {}", id, flag);
                    return null; // 不需要再次响应
                }
            }

            // 其他情况（启动方向设置）
            Integer aroRi = node.path("AroRi").asInt();
            String direction = aroRi == 0 ? "正方向" : "反方向";
            String vehicleType = "A".equals(flag) ? "清扫车" : "摆渡车";

            log.info("AroRi config: ID={}, Flag={}, AroRi={} ({})", id, flag, aroRi, direction);
            return null;
        } catch (Exception e) {
            log.error("Error handling AroRi command", e);
            return null;
        }
    }

    /**
     * 判断是否是启动方向查询的响应
     */
    private boolean isAroRiQueryResponse(JsonNode node) {
        // 响应数据包含AroRi字段且不包含class字段
        return node.has("AroRi") && !node.has("class");
    }

    private String handleResetCommand(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String flag = node.path("Flag").asText();

            log.info("Reset command: ID={}, Flag={}", id, flag);

//            return String.format("{\"ID\": \"%s\", \"Flag\": \"%s\", \"CMD\": \"Reset\"}",
//                    id, flag);
            return null;
        } catch (Exception e) {
            log.error("Error handling reset command", e);
            //return createErrorResponse("", "Reset command error");
            return null;
        }
    }

    private String handleTcpipCommand(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            String tcpip = node.path("TCPIP").asText();
            String port = node.path("port").asText();

            log.info("TCPIP config: ID={}, TCPIP={}, port={}", id, tcpip, port);

            //return String.format("{\"ID\": \"%s\", \"Flag\": \"C\", \"CMD\": \"TCPIP\"}", id);
            return null;
        } catch (Exception e) {
            log.error("Error handling TCPIP command", e);
//            return createErrorResponse("", "TCPIP command error");
            return null;
        }
    }

    private String handleModeCommand(JsonNode node, String connectionId) {
        try {
            String id = node.path("ID").asText();
            Integer mode = node.path("mode").asInt();

            log.info("Mode config: ID={}, mode={}", id, mode);

            //return String.format("{\"ID\": \"%s\", \"Flag\": \"C\", \"CMD\": \"Mode\"}", id);
            return null;
        } catch (Exception e) {
            log.error("Error handling mode command", e);
            //return createErrorResponse("", "Mode command error");
            return null;
        }
    }

    private String createSystemStatusResponse(String id) {
        return String.format("{ \"ID\": \"%s\", \"CMD\": \"system\", \"class\": \"ok\"}", id);
    }

    private String createSystemSettingsResponse(String id) {
        return String.format("{ \"ID\": \"%s\", \"CMD\": \"system\", \"class\": \"ok\"}", id);
    }

    private String createLoraSettingsResponse(String id) {
        return String.format("{ \"ID\": \"%s\", \"CMD\": \"system\", \"class\": \"ok\"}", id);
    }

    private String createSystemTimeResponse(String id) {
        return String.format("{ \"ID\": \"%s\", \"CMD\": \"system\", \"class\": \"ok\"}", id);
    }

    private String createErrorResponse(String id, String error) {
        return String.format("{\"ID\": \"%s\", \"ERROR\": \"%s\"}", id, error);
    }
}