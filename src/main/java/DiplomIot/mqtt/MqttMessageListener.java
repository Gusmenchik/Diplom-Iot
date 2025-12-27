package DiplomIot.mqtt;

import DiplomIot.service.DeviceUpdateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import DiplomIot.entity.IotDevice;
import DiplomIot.repository.IotDeviceRepository;
import DiplomIot.service.AuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class MqttMessageListener {

    @Autowired
    private DeviceUpdateService deviceUpdateService;

    @Autowired
    private IotDeviceRepository deviceRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AuditService auditService;

    @ServiceActivator(inputChannel = "mqttInputChannel")
    public void handleMessage(Message<?> message) {
        System.out.println(">>> MQTT HANDLER STARTED <<<");
        System.out.println(">>> Thread: " + Thread.currentThread().getName());
        System.out.println(">>> Topic: " + message.getHeaders().get("mqtt_receivedTopic"));
        System.out.println(">>> Payload type: " + message.getPayload().getClass());

        try {
            String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
            String payload = (String) message.getPayload();

            System.out.println(">>> Processing topic: " + topic);
            System.out.println(">>> Payload: " + payload);

            // Парсим топик: devices/{deviceId}/data
            String[] parts = topic.split("/");
            if (parts.length < 3) {
                System.out.println("Invalid topic format");
                return;
            }

            String deviceId = parts[1];
            String messageType = parts[2]; // data или status

            if ("data".equals(messageType)) {
                processDeviceData(deviceId, payload);
            } else if ("status".equals(messageType)) {
                processDeviceStatus(deviceId, payload);
            }

        } catch (Exception e) {
            System.err.println("Error processing MQTT message: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println(">>> MQTT HANDLER FINISHED <<<");
    }

    @Transactional
    private void processDeviceData(String deviceId, String payload) {
        System.out.println(">>> ENTERED processDeviceData <<<");

        try {
            // Попробуем несколько вариантов парсинга
            System.out.println(">>> Raw payload: " + payload);

            // Вариант 1: Стандартный JSON парсинг
            Map<String, Object> data;
            try {
                data = objectMapper.readValue(payload, Map.class);
                System.out.println(">>> Parsed successfully with standard JSON");
            } catch (Exception e1) {
                // Вариант 2: Попробуем добавить кавычки если их нет
                System.out.println(">>> Standard parsing failed, trying to fix JSON...");

                // Простая попытка исправить JSON
                String fixedJson = payload
                        .replaceAll("(\\w+):", "\"$1\":")  // key: -> "key":
                        .replaceAll(":([a-zA-Z_][\\w]*)", ":\"$1\""); // :value -> :"value"

                System.out.println(">>> Fixed JSON: " + fixedJson);
                data = objectMapper.readValue(fixedJson, Map.class);
            }

            System.out.println(">>> Parsed data: " + data);

            // Проверяем что deviceUpdateService инжектирован
            if (deviceUpdateService == null) {
                System.out.println(">>> ERROR: deviceUpdateService is null!");
                return;
            }

            // Обновляем данные
            if (data.containsKey("energyConsumption")) {
                Double consumption = Double.valueOf(data.get("energyConsumption").toString());
                System.out.println(">>> Calling update with consumption: " + consumption);

                try {
                    deviceUpdateService.updateDeviceData(deviceId, consumption);
                    System.out.println(">>> Update service called successfully");
                } catch (Exception e) {
                    System.err.println(">>> Update service error: " + e.getMessage());
                    e.printStackTrace();
                }
            }

        } catch (Exception e) {
            System.err.println(">>> ERROR in processDeviceData: " + e.getMessage());
            System.err.println(">>> Payload was: " + payload);
        }

        System.out.println(">>> EXITING processDeviceData <<<");
    }

    private void processDeviceStatus(String deviceId, String payload) {
        try {
            Map<String, Object> status = objectMapper.readValue(payload, Map.class);
            String deviceStatus = (String) status.get("status");

            System.out.println("Device status update: " + deviceId +
                    " -> " + deviceStatus);

            auditService.log("STATUS_UPDATE",
                    "Device " + deviceId + " status: " + deviceStatus,
                    "DEVICE", null, true);

        } catch (Exception e) {
            // Игнорируем ошибки парсинга статуса
        }
    }
}