package com.scope.shared;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.jspecify.annotations.Nullable;

/**
 * Champ d'adresse web : vide, sans schéma (complété en {@code https://}) ou en
 * http(s). Voir {@link WebUrls}.
 */
@Documented
@Constraint(validatedBy = WebUrl.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface WebUrl {

    String message() default "doit être une adresse http(s)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Validateur associé ; {@code null} est laissé à {@code @NotNull}. */
    final class Validator implements ConstraintValidator<WebUrl, String> {

        @Override
        public boolean isValid(@Nullable String value, ConstraintValidatorContext context) {
            return value == null || WebUrls.isAcceptable(value);
        }
    }
}
