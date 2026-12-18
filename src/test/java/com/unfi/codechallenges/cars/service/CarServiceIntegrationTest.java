
package com.unfi.codechallenges.cars.service;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.entity.Car;
import com.unfi.codechallenges.cars.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@Transactional
class CarServiceIntegrationTest {

    @Autowired
    private CarService carService;

    @Autowired
    private CarRepository carRepository;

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
}
