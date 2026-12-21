
package com.unfi.codechallenges.cars.service;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.entity.Car;
import com.unfi.codechallenges.cars.exception.CarNotFoundException;
import com.unfi.codechallenges.cars.repository.CarRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.cache.CacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class CarServiceIntegrationTest {

    @Autowired
    private CarService carService;

    @SpyBean
    private CarRepository carRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private CacheManager cacheManager;


    @BeforeEach
    void clearCaches() {
        cacheManager.getCacheNames().forEach(cacheName ->
                cacheManager.getCache(cacheName).clear()
        );
    }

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

    @Test
    void getAllShouldUseCacheForRepeatedRequests() {

        Car car = new Car(
                "Audi",
                "A6",
                "2022",
                "CACHE-TEST-001"
        );

        carRepository.saveAndFlush(car);

        // Ignore repository calls made while preparing test data
        clearInvocations(carRepository);

        // First request: fetches data from database
        carService.getAll();

        // Second request: should return cached data
        carService.getAll();

        // Only one database query should occur
        verify(carRepository, times(1)).findAllByIsActiveTrue();
    }

    @Test
    void cacheManagerShouldContainExpectedCaches() {
        assertNotNull(cacheManager.getCache("cars"));
        assertNotNull(cacheManager.getCache("carById"));
    }

    @Test
    void updateShouldEvictCarCaches() {

        Car car = new Car(
                "Audi",
                "A6",
                "2022",
                "UPDATE-CACHE-001"
        );

        Car savedCar = carRepository.saveAndFlush(car);

        // Populate both caches
        carService.getAll();
        carService.getById(savedCar.getId());

        // Confirm both caches contain data
        assertNotNull(cacheManager.getCache("cars").get(SimpleKey.EMPTY));
        assertNotNull(cacheManager.getCache("carById").get(savedCar.getId()));

        // Update the car
        CarDto updateRequest = CarDto.builder()
                .id(savedCar.getId())
                .make("BMW")
                .model("X5")
                .year("2024")
                .vin("UPDATE-CACHE-001")
                .build();

        carService.update(updateRequest);

        // Both caches should be cleared
        assertNull(cacheManager.getCache("cars").get(SimpleKey.EMPTY));
        assertNull(cacheManager.getCache("carById").get(savedCar.getId()));

        // Next GET should return updated data
        CarDto updatedCar = carService.getById(savedCar.getId());

        assertEquals("BMW", updatedCar.getMake());
        assertEquals("X5", updatedCar.getModel());
    }

    @Test
    void deleteShouldEvictCarCaches() {

        Car car = new Car(
                "Audi",
                "A6",
                "2022",
                "DELETE-CACHE-001"
        );

        Car savedCar = carRepository.saveAndFlush(car);

        // Populate both caches
        carService.getAll();
        carService.getById(savedCar.getId());

        // Confirm both caches contain data
        assertNotNull(cacheManager.getCache("cars").get(SimpleKey.EMPTY));
        assertNotNull(cacheManager.getCache("carById").get(savedCar.getId()));

        // Delete the car
        carService.delete(
                CarDto.builder()
                        .id(savedCar.getId())
                        .build()
        );

        // Confirm both caches are cleared
        assertNull(cacheManager.getCache("cars").get(SimpleKey.EMPTY));
        assertNull(cacheManager.getCache("carById").get(savedCar.getId()));

        // Confirm the deleted car is no longer returned
        assertFalse(
                carService.getAll().stream()
                        .anyMatch(c -> c.getId().equals(savedCar.getId()))
        );

        // Confirm GET by ID throws not found
        assertThrows(
                CarNotFoundException.class,
                () -> carService.getById(savedCar.getId())
        );
    }

}
