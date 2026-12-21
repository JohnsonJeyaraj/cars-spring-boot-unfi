package com.unfi.codechallenges.cars.service;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.entity.Car;
import com.unfi.codechallenges.cars.exception.CarNotFoundException;
import com.unfi.codechallenges.cars.repository.CarRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@Transactional
public class CarService {

    private final CarRepository carRepository;

    public CarService(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    @CacheEvict(value = {"cars", "carById"}, allEntries = true)
    public CarDto createCar(CarDto car) {
        var newCar = new Car(car.getMake(), car.getModel(), car.getYear(), car.getVin());
        log.info("Creating car");
        var createdCar = carRepository.save(newCar);
        log.info("Created car with id: {}", createdCar.getId());
        return mapToDto(createdCar);
    }

    @CacheEvict(value = {"cars", "carById"}, allEntries = true)
    public CarDto update(CarDto car) {
        log.info("Updating car with id: {}", car.getId());
        var foundCar = carRepository.findById(car.getId())
                .orElseThrow(() -> new CarNotFoundException(
                        "Car not found with id: " + car.getId()));
        foundCar.setMake(car.getMake());
        foundCar.setModel(car.getModel());
        foundCar.setYear(car.getYear());
        foundCar.setVin(car.getVin());
        foundCar.setIsActive(true);
        var updatedCar = carRepository.save(foundCar);
        log.info("Successfully updated car with id: {}", updatedCar.getId());
        return mapToDto(updatedCar);
    }

    @CacheEvict(value = {"cars", "carById"}, allEntries = true)
    public void delete(CarDto car) {
        var foundCar = carRepository.findById(car.getId())
                .orElseThrow(() -> new CarNotFoundException(
                        "Car not found with id: " + car.getId()));
        log.info("Soft deleting car with id: {}", foundCar.getId());
        foundCar.setIsActive(false);
        carRepository.save(foundCar);
        log.info("Successfully soft deleted car with id: {}", foundCar.getId());
    }

    @Cacheable(value = "cars")
    @Transactional(readOnly = true)
    public List<CarDto> getAll() {
        log.info("Fetching all active cars");
        var cars = carRepository.findAllByIsActiveTrue()
                .stream()
                .map(this::mapToDto)
                .toList();
        log.info("Successfully fetched {} active cars", cars.size());
        return cars;
    }

    @Cacheable(value = "carById", key = "#id")
    @Transactional(readOnly = true)
    public CarDto getById(Long id) {
        log.info("Fetching car with id: {}", id);
        var car = carRepository.findById(id)
                .filter(Car::getIsActive)
                .orElseThrow(() -> new CarNotFoundException(
                        "Car not found with id: " + id));
        log.info("Successfully fetched car with id: {}", id);
        return mapToDto(car);
    }

    private CarDto mapToDto(Car car) {
        return CarDto.builder()
                .id(car.getId())
                .make(car.getMake())
                .model(car.getModel())
                .year(car.getYear())
                .vin(car.getVin())
                .build();
    }
}
