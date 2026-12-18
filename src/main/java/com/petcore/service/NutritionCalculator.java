package com.petcore.service;

import com.petcore.entity.Pet;
import com.petcore.entity.Product;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;

@Service
public class NutritionCalculator {

    public BigDecimal calculateRER(BigDecimal weightKg) {
        double w = weightKg.doubleValue();
        double rer = 70 * Math.pow(w, 0.75);
        return BigDecimal.valueOf(rer).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateDER(Pet pet) {
        BigDecimal rer = calculateRER(pet.getCurrentWeight());
        double multiplier;
        String activityCode = pet.getActivityLevel();
        switch (activityCode != null ? activityCode : "") {
            case "LOW" -> multiplier = 1.2;
            case "MEDIUM" -> multiplier = 1.6;
            case "HIGH" -> multiplier = 2.0;
            default -> multiplier = 1.6;
        }
        if (pet.getDateOfBirth() != null) {
            int months = Period.between(pet.getDateOfBirth(), LocalDate.now()).getMonths() +
                         Period.between(pet.getDateOfBirth(), LocalDate.now()).getYears() * 12;
            if ("DOG".equals(pet.getSpecies()) && months < 12) multiplier *= 1.5;
            else if ("CAT".equals(pet.getSpecies()) && months < 12) multiplier *= 1.3;
        }
        return rer.multiply(BigDecimal.valueOf(multiplier)).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateDailyFoodAmount(Pet pet, Product product) {
        BigDecimal der = calculateDER(pet);
        BigDecimal kcalPer100g = product.getKcalIndex();
        if (kcalPer100g.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return der.divide(kcalPer100g, 4, RoundingMode.HALF_UP)
                  .multiply(BigDecimal.valueOf(100))
                  .setScale(0, RoundingMode.HALF_UP);
    }
}
