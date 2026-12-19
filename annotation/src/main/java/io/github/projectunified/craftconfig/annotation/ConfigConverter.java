package io.github.projectunified.craftconfig.annotation;

import io.github.projectunified.craftconfig.annotation.converter.Converter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares the converter for a custom value type.
 * Applies wherever the type is used, including as a collection element or map key/value.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ConfigConverter {
    /**
     * Get the converter class
     *
     * @return the converter class
     */
    Class<? extends Converter> value();
}
