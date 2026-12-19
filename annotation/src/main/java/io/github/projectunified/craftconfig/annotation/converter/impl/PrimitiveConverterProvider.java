package io.github.projectunified.craftconfig.annotation.converter.impl;

import io.github.projectunified.craftconfig.annotation.converter.Converter;
import io.github.projectunified.craftconfig.annotation.converter.ConverterProvider;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * A {@link Converter} to convert primitive types
 */
public class PrimitiveConverterProvider implements ConverterProvider {
    private static Function<String, Object> numericParser(Function<String, ?> parser) {
        return s -> {
            try {
                return parser.apply(s);
            } catch (Exception e) {
                return null;
            }
        };
    }

    private static Function<String, Object> getParser(Class<?> type) {
        if (type == boolean.class || type == Boolean.class) {
            return Boolean::parseBoolean;
        }
        if (type == byte.class || type == Byte.class) {
            return numericParser(Byte::parseByte);
        }
        if (type == short.class || type == Short.class) {
            return numericParser(Short::parseShort);
        }
        if (type == int.class || type == Integer.class) {
            return numericParser(Integer::parseInt);
        }
        if (type == long.class || type == Long.class) {
            return numericParser(Long::parseLong);
        }
        if (type == float.class || type == Float.class) {
            return numericParser(Float::parseFloat);
        }
        if (type == double.class || type == Double.class) {
            return numericParser(Double::parseDouble);
        }
        if (type == char.class || type == Character.class) {
            return s -> s.length() == 1 ? s.charAt(0) : null;
        }
        return null;
    }

    @Override
    public Optional<Converter> getConverter(Class<?> type) {
        Function<String, Object> parser = getParser(type);
        if (parser == null) {
            return Optional.empty();
        }
        return Optional.of(new SimpleConverter(raw -> parser.apply(Objects.toString(raw, ""))));
    }
}
