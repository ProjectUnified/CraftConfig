package io.github.projectunified.craftconfig.annotation;

import io.github.projectunified.craftconfig.annotation.converter.Converter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares the converter for a custom value type.
 * Applies wherever the type is used, including as a collection element or map key/value.
 * Can also be placed on a generic type argument, e.g. {@code List<@ConfigConverter(MyConverter.class) MyValue>}.
 */
@Target({ElementType.TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ConfigConverter {
    /**
     * Get the converter class
     *
     * @return the converter class
     */
    Class<? extends Converter> value();
}
