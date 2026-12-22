package com.route.lms.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 01, then 0, 1, 2 or 5, then 8 digits. A missing value is valid because the phone is optional. */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EgyptianMobileValidator.class)
public @interface EgyptianMobile {

    String message() default "must be a valid Egyptian mobile number, for example 01012345678";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
