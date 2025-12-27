package DiplomIot.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import DiplomIot.entity.IotDevice;
import DiplomIot.repository.IotDeviceRepository;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class MqttService {

    @Autowired
    private MessageChannel mqttOutboundChannel;

    @Autowired
    private IotDeviceRepository deviceRepository;

    @Autowired
    private ObjectMapper objectMapper;

    // Публикация сообщения в топик
    public void publish(String topic, String payload) throws MqttException {
        try {
            Message<String> message = MessageBuilder
                    .withPayload(payload)
                    .setHeader(MqttHeaders.TOPIC, topic)
                    .build();
            mqttOutboundChannel.send(message);
        } catch (Exception e) {
            throw new MqttException(e);
        }
    }

    // Публикация JSON данных от устройства (с аутентификацией)
    public void publishDeviceData(String deviceId, Map<String, Object> data) throws Exception {
        IotDevice device = deviceRepository.findBySerialNumber(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        // Проверяем токен устройства
        String deviceToken = (String) data.get("deviceToken");
        if (deviceToken == null || !deviceToken.equals(device.getDeviceToken())) {
            throw new SecurityException("Invalid device token");
        }

        // Добавляем метаданные
        data.put("deviceId", deviceId);
        data.put("timestamp", System.currentTimeMillis());
        data.put("location", device.getLocation());

        String payload = objectMapper.writeValueAsString(data);
        String topic = "devices/" + deviceId + "/data";

        publish(topic, payload);

        // Обновляем последние показания устройства
        if (data.containsKey("energyConsumption")) {
            device.setLastEnergyConsumption(Double.valueOf(data.get("energyConsumption").toString()));
            device.setLastReadingTime(LocalDateTime.now());
            deviceRepository.save(device);
        }
    }

    // Команда устройству
    public void sendCommand(String deviceId, String command, Map<String, Object> params) throws Exception {
        Map<String, Object> message = Map.of(
                "command", command,
                "params", params,
                "timestamp", System.currentTimeMillis()
        );

        String payload = objectMapper.writeValueAsString(message);
        String topic = "devices/" + deviceId + "/commands";

        publish(topic, payload);
    }
}