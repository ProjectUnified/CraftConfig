package io.github.projectunified.craftconfig.annotation.converter;

import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Type;
import java.util.Optional;

/**
 * A provider for the {@link Converter}
 */
public interface ConverterProvider {
    /**
     * Get the {@link Converter} for the type
     *
     * @param type the type
     * @return the converter or empty if the type is not supported
     */
    Optional<Converter> getConverter(Class<?> type);

    /**
     * Get the {@link Converter} for a full generic type
     *
     * @param type the type
     * @return the converter or empty if the type is not supported
     */
    default Optional<Converter> getConverter(Type type) {
        return type instanceof Class ? getConverter((Class<?>) type) : Optional.empty();
    }

    /**
     * Get the {@link Converter} for an annotated generic type
     *
     * @param type the annotated type
     * @return the converter or empty if the type is not supported
     */
    default Optional<Converter> getConverter(AnnotatedType type) {
        return getConverter(type.getType());
    }
}
