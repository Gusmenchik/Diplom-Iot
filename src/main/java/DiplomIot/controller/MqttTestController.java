package DiplomIot.controller;

import DiplomIot.mqtt.MqttService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/test/mqtt")
public class MqttTestController {

    @Autowired
    private MqttService mqttService;

    @PostMapping("/publish")
    public String publishTest(@RequestBody Map<String, String> request) {
        try {
            String topic = request.get("topic");
            String message = request.get("message");

            mqttService.publish(topic, message);
            return "Published to " + topic + ": " + message;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    @GetMapping("/check")
    public Map<String, String> checkConnection() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "MQTT Test Endpoint Active");
        result.put("broker", "localhost:1883");
        return result;
    }
}
