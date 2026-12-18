package com.example.loan;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TenorValidator implements ConstraintValidator<ValidTenor, Integer> {
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        return value == null || (value >= 6 && value <= 60 && value % 6 == 0);
    }
}
