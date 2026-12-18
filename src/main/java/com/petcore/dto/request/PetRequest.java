package com.petcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PetRequest {
    @NotBlank
    private String name;

    @NotBlank
    private String species;

    private String breed;

    @NotBlank
    private String gender;

    @NotNull
    @Past
    private LocalDate dateOfBirth;

    @NotNull
    @Positive
    private Double currentWeight;

    @NotBlank
    private String activityLevel;

    private String healthNote;
}
