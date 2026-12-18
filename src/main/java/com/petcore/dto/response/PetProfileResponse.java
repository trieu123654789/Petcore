package com.petcore.dto.response;

import com.petcore.entity.WeightHistory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PetProfileResponse {
    private Long petId;
    private String name;
    private String species;
    private String breed;
    private String gender;
    private LocalDate dateOfBirth;
    private Double currentWeight;
    private String activityLevel;
    private String healthNote;
    private String age;
    private List<WeightHistory> weightHistory;
}
