package com.example.loan;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TenorValidator.class)
public @interface ValidTenor {
    String message() default "harus 6-60 bulan dan kelipatan 6";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
