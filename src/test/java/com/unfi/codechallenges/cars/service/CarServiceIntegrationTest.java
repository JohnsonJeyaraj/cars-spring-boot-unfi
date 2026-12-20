
package com.unfi.codechallenges.cars.service;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.entity.Car;
import com.unfi.codechallenges.cars.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CarServiceIntegrationTest {

    @Autowired
    private CarService carService;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void deletedCarShouldNotAppearInGetAll() {

        // Create and persist a test car
        Car car = new Car(
                "Audi",
                "S4",
                "2020",
                "BUG3-TEST-VIN-001"
        );

        Car savedCar = carRepository.saveAndFlush(car);

        // Soft-delete the car
        CarDto carDto = CarDto.builder()
                .id(savedCar.getId())
                .build();

        carService.delete(carDto);

        // Verify deleted car is not returned
        assertFalse(
                carService.getAll().stream()
                        .anyMatch(c -> c.getId().equals(savedCar.getId())),
                "Deleted car should not appear in the car list"
        );
    }

    @Test
    void updateShouldRollbackWhenTransactionFails() {

        Car car = new Car(
                "Audi",
                "A6",
                "2022",
                "ROLLBACK-TEST-001"
        );

        Car savedCar = carRepository.saveAndFlush(car);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        assertThrows(RuntimeException.class, () ->
                transactionTemplate.executeWithoutResult(status -> {

                    CarDto updateRequest = CarDto.builder()
                            .id(savedCar.getId())
                            .make("BMW")
                            .model("X5")
                            .year("2024")
                            .vin("ROLLBACK-TEST-001")
                            .build();

                    carService.update(updateRequest);

                    throw new RuntimeException("Simulating transaction failure");
                })
        );

        Car persistedCar = carRepository.findById(savedCar.getId())
                .orElseThrow();

        assertEquals("Audi", persistedCar.getMake());
        assertEquals("A6", persistedCar.getModel());
        assertEquals("2022", persistedCar.getYear());
    }
}
