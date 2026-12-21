
package com.unfi.codechallenges.cars.controller;

import com.unfi.codechallenges.cars.SecurityConfig;
import com.unfi.codechallenges.cars.dto.CarDto;
import com.unfi.codechallenges.cars.exception.CarNotFoundException;
import com.unfi.codechallenges.cars.exception.GlobalExceptionHandler;
import com.unfi.codechallenges.cars.service.CarService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CarsController.class)
@Import(SecurityConfig.class)
class CarsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CarService carService;


    @Test
    void createCarShouldReturn201Created() throws Exception {

        CarDto response = CarDto.builder()
                .id(1L)
                .make("Audi")
                .model("S4")
                .year("2020")
                .vin("AASDF90UA90JN309A2")
                .build();

        when(carService.createCar(any(CarDto.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""

                                {
                                "make": "Audi",
                                "model": "S4",
                                "year": "2020",
                                "vin": "AASDF90UA90JN309A2"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.make").value("Audi"));
    }

    @Test
    void updateCarShouldReturn200OK() throws Exception {

        CarDto response = CarDto.builder()
                .id(1L)
                .make("Audi")
                .model("A6")
                .year("2022")
                .vin("AUDI123456789")
                .build();

        when(carService.update(any(CarDto.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/cars/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "make": "Audi",
                                "model": "A6",
                                "year": "2022",
                                "vin": "AUDI123456789"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.make").value("Audi"));

        verify(carService).update(any(CarDto.class));
    }

    @Test
    void deleteCarShouldReturn204NoContent() throws Exception {

        mockMvc.perform(delete("/api/cars/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        ArgumentCaptor<CarDto> captor = ArgumentCaptor.forClass(CarDto.class);
        verify(carService).delete(captor.capture());
        assertEquals(1L, captor.getValue().getId());
    }

    @Test
    void createCarWithMissingMakeShouldReturn400BadRequest() throws Exception {

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "make": "",
                                "model": "A6",
                                "year": "2022",
                                "vin": "AUDI123456789"
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("make: Make is mandatory"));

        verify(carService, never()).createCar(any(CarDto.class));
    }
    @Test
    void carNotFoundExceptionShouldReturn404() throws Exception {

        mockMvc = MockMvcBuilders
                .standaloneSetup(new CarsController(carService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        when(carService.update(any(CarDto.class)))
                .thenThrow(new CarNotFoundException("Car not found with id: 99"));

        mockMvc.perform(put("/api/cars/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "make": "Audi",
                                "model": "A6",
                                "year": "2022",
                                "vin": "AUDI123456789"
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Car not found with id: 99"));
    }
    @Test
    void createCarWithMalformedJsonShouldReturn400() throws Exception {

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "make": "Audi",
                                "model":
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid or malformed JSON request"));

        verify(carService, never()).createCar(any(CarDto.class));
    }

    @Test
    void unexpectedExceptionShouldReturn500() throws Exception {

        mockMvc = MockMvcBuilders
                .standaloneSetup(new CarsController(carService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        when(carService.createCar(any(CarDto.class)))
                .thenThrow(new RuntimeException("Database connection failed"));

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "make": "Audi",
                                "model": "A6",
                                "year": "2022",
                                "vin": "AUDI123456789"
                            }
                            """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message")
                        .value("An unexpected error occurred"));
    }

    @Test
    void getCarByIdShouldReturn200OK() throws Exception {

        CarDto response = CarDto.builder()
                .id(1L)
                .make("Audi")
                .model("A6")
                .year("2022")
                .vin("AUDI123456789")
                .build();

        when(carService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/cars/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.make").value("Audi"))
                .andExpect(jsonPath("$.model").value("A6"))
                .andExpect(jsonPath("$.year").value("2022"))
                .andExpect(jsonPath("$.vin").value("AUDI123456789"));

        verify(carService).getById(1L);
    }

    @Test
    void getCarByIdWhenCarDoesNotExistShouldReturn404() throws Exception {

        when(carService.getById(99L))
                .thenThrow(new CarNotFoundException("Car not found with id: 99"));

        mockMvc.perform(get("/api/cars/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Car not found with id: 99"));

        verify(carService).getById(99L);
    }
}
