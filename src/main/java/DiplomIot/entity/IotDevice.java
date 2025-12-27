package DiplomIot.entity;

import DiplomIot.entity.convertor.EncryptedStringConverter;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "iot_devices")
@Data
public class IotDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @Convert(converter = EncryptedStringConverter.class)
    private String serialNumber;

    @Column(nullable = false)
    private String deviceType;

    @Column(nullable = false)
    private String location;

    @Column
    private Double lastEnergyConsumption;

    @Column
    private LocalDateTime lastReadingTime;

    @Column(nullable = false)
    private Boolean isActive = true;

    @Column
    @Convert(converter = EncryptedStringConverter.class)
    private String deviceToken;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;
}
