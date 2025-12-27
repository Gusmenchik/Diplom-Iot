package DiplomIot.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class DeviceRegisterRequest {
    @NotBlank(message = "Serial number is required")
    private String serialNumber;

    @NotBlank(message = "Device type is required")
    private String deviceType;

    @NotBlank(message = "Location is required")
    private String location;

    // Опционально, только для ADMIN
    private Long ownerId;
}
