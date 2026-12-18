package com.unfi.codechallenges.cars.controller;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.service.CarService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/cars")
public class CarsController {

    private final CarService carService;

    public CarsController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping
    public ResponseEntity<List<CarDto>> getAllCars() {
        log.info("Getting all active cars");
        return ResponseEntity.ok(carService.getAll());
    }

    @PostMapping
    public ResponseEntity<CarDto> createCar(@Valid @RequestBody CarDto car) {
        CarDto createdCar = carService.createCar(car);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdCar);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CarDto> updateCar(
            @PathVariable Long id,
            @Valid @RequestBody CarDto car) {
        car.setId(id);
        return ResponseEntity.ok(carService.update(car));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCar(@PathVariable Long id) {
        CarDto car = CarDto.builder()
                .id(id)
                .build();
        carService.delete(car);
        return ResponseEntity.noContent().build();
    }

    // Custom exception handler for validation errors
    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<String> handleValidationExceptions(Exception e) {
        log.error("Uh oh, an exception happened.");
        return ResponseEntity.badRequest().body(e.getMessage());
    }

}