package DiplomIot.repository;

import DiplomIot.entity.IotDevice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IotDeviceRepository extends JpaRepository<IotDevice, Long> {
    Optional<IotDevice> findBySerialNumber(String serialNumber);
    boolean existsBySerialNumber(String serialNumber);
    List<IotDevice> findByOwnerId(Long ownerId);
    @Query("SELECT COUNT(d) FROM IotDevice d WHERE d.ownerId = :ownerId")
    long countByOwnerId(@Param("ownerId") Long ownerId);
    @Query("SELECT SUM(d.lastEnergyConsumption) FROM IotDevice d WHERE d.ownerId = :ownerId")
    Double getTotalConsumptionByOwner(@Param("ownerId") Long ownerId);


}
