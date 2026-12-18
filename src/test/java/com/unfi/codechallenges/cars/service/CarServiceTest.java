package com.unfi.codechallenges.cars.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.entity.Car;
import com.unfi.codechallenges.cars.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    @Mock
    private CarRepository carRepository;

    @InjectMocks
    private CarService carService;

    @Test
    void testCreateCarSuccessfullyWithVin() {

        CarDto request = CarDto.builder()
                .make("Audi")
                .model("S4")
                .year("2020")
                .vin("AASDF90UA90JN309A2")
                .build();

        when(carRepository.save(any(Car.class))).thenAnswer(invocation -> {
            Car savedCar = invocation.getArgument(0);
            savedCar.setId(1L);
            return savedCar;
        });

        CarDto response = carService.createCar(request);

        ArgumentCaptor<Car> carCaptor = ArgumentCaptor.forClass(Car.class);
        verify(carRepository).save(carCaptor.capture());

        Car savedCar = carCaptor.getValue();

        // Verify all fields passed to the repository
        assertEquals("Audi", savedCar.getMake());
        assertEquals("S4", savedCar.getModel());
        assertEquals("2020", savedCar.getYear());
        assertEquals("AASDF90UA90JN309A2", savedCar.getVin());

        // Verify returned DTO
        assertEquals(1L, response.getId());
        assertEquals("Audi", response.getMake());
        assertEquals("S4", response.getModel());
        assertEquals("2020", response.getYear());
        assertEquals("AASDF90UA90JN309A2", response.getVin());
    }

}