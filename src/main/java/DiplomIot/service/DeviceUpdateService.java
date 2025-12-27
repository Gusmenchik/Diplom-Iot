package DiplomIot.service;

import DiplomIot.entity.IotDevice;
import DiplomIot.repository.IotDeviceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class DeviceUpdateService {

    @Autowired
    private IotDeviceRepository deviceRepository;

    @Transactional
    public void updateDeviceData(String deviceId, Double consumption) {
        System.out.println("TRANSACTION: Updating device " + deviceId + " with " + consumption);

        IotDevice device = deviceRepository.findBySerialNumber(deviceId)
                .orElseThrow(() -> new RuntimeException("Device not found: " + deviceId));

        device.setLastEnergyConsumption(consumption);
        device.setLastReadingTime(LocalDateTime.now());

        deviceRepository.save(device);
        deviceRepository.flush(); // Гарантированное выполнение

        System.out.println("TRANSACTION: Update completed for device ID: " + device.getId());
    }
}
