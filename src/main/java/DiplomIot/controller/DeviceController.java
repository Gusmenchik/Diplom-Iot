package DiplomIot.controller;

import DiplomIot.dto.DeviceRegisterRequest;
import DiplomIot.entity.IotDevice;
import DiplomIot.entity.User;
import DiplomIot.mqtt.MqttService;
import DiplomIot.repository.UserRepository;
import DiplomIot.service.AuditService;
import DiplomIot.repository.IotDeviceRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/devices")
public class DeviceController {

    @Autowired
    private IotDeviceRepository deviceRepository;

    @Autowired
    private MqttService mqttService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/register")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<?> registerDevice(@Valid @RequestBody DeviceRegisterRequest request,
                                            BindingResult bindingResult,
                                            Authentication authentication) {

        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(
                    bindingResult.getFieldErrors().stream()
                            .map(error -> error.getField() + ": " + error.getDefaultMessage())
                            .collect(Collectors.joining(", "))
            );
        }

        if (deviceRepository.existsBySerialNumber(request.getSerialNumber())) {
            return ResponseEntity.badRequest().body("Device already exists");
        }

        IotDevice device = new IotDevice();
        device.setSerialNumber(request.getSerialNumber());
        device.setDeviceType(request.getDeviceType());
        device.setLocation(request.getLocation());

        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Логика определения владельца
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin && request.getOwnerId() != null) {
            // ADMIN может указать владельца
            device.setOwnerId(request.getOwnerId());
        } else {
            // USER или ADMIN без указания владельца
            device.setOwnerId(user.getId());
        }

        String deviceToken = "DEV_" + System.currentTimeMillis() + "_" +
                UUID.randomUUID().toString().substring(0, 8);
        device.setDeviceToken(deviceToken);

        deviceRepository.save(device);

        auditService.log("DEVICE_REGISTERED",
                String.format("Device %s registered by %s (owner: %d)",
                        request.getSerialNumber(), username, device.getOwnerId()),
                "DEVICE", device.getId(), true, username);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Device registered successfully");
        response.put("deviceToken", deviceToken);
        response.put("ownerId", String.valueOf(device.getOwnerId()));
        response.put("registeredBy", username);

        return ResponseEntity.ok(response);
    }

    // Получение данных конкретного устройства
    @GetMapping("/{deviceId}/data")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<?> getDeviceData(@PathVariable String deviceId,
                                           Authentication authentication) {
        IotDevice device = deviceRepository.findBySerialNumber(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found"));

        // Проверка прав доступа
        if (!hasAccessToDevice(device, authentication)) {
            return ResponseEntity.status(403).body("Access denied to this device");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("deviceId", device.getSerialNumber());
        response.put("location", device.getLocation());
        response.put("lastReading", device.getLastEnergyConsumption());
        response.put("lastReadingTime", device.getLastReadingTime());
        response.put("ownerId", device.getOwnerId());

        return ResponseEntity.ok(response);
    }

    // Вспомогательный метод проверки доступа к устройству
    private boolean hasAccessToDevice(IotDevice device, Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ADMIN имеет доступ ко всем устройствам
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return true;
        }

        // USER имеет доступ только к своим устройствам
        return device.getOwnerId().equals(user.getId());
    }

    // Отправка команды устройству
    @PostMapping("/{deviceId}/command")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendCommand(
            @PathVariable String deviceId,
            @RequestBody Map<String, Object> command) {

        try {
            String cmd = (String) command.get("command");
            Map<String, Object> params = (Map<String, Object>) command.get("params");

            mqttService.sendCommand(deviceId, cmd, params);
            return ResponseEntity.ok("Command sent to device");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Failed to send command: " + e.getMessage());
        }
    }

    @GetMapping("/my-devices")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<?> getUserDevices(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<IotDevice> devices;

        // ADMIN видит все устройства
        if (authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            devices = deviceRepository.findAll();
        } else {
            // USER видит только свои устройства
            devices = deviceRepository.findByOwnerId(user.getId());
        }

        // Преобразуем в DTO
        List<Map<String, Object>> response = devices.stream()
                .map(device -> {
                    Map<String, Object> deviceInfo = new HashMap<>();
                    deviceInfo.put("id", device.getId());
                    deviceInfo.put("serialNumber", device.getSerialNumber());
                    deviceInfo.put("deviceType", device.getDeviceType());
                    deviceInfo.put("location", device.getLocation());
                    deviceInfo.put("lastReading", device.getLastEnergyConsumption());
                    deviceInfo.put("lastReadingTime", device.getLastReadingTime());
                    deviceInfo.put("isActive", device.getIsActive());
                    return deviceInfo;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }
}
