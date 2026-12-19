package io.github.projectunified.craftconfig.annotation.converter.impl;

import io.github.projectunified.craftconfig.annotation.converter.Converter;
import io.github.projectunified.craftconfig.annotation.converter.ConverterProvider;
import io.github.projectunified.craftconfig.annotation.converter.manager.DefaultConverterManager;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Optional;

/**
 * A {@link Converter} to convert an array
 */
public class DefaultArrayConverterProvider implements ConverterProvider {
    private static Converter createConverter(Class<?> componentClass, Converter elementConverter) {
        return new Converter() {
            @Override
            public Object convert(Object raw) {
                if (raw == null) {
                    return null;
                }
                Object[] elements;
                if (raw.getClass().isArray()) {
                    int length = Array.getLength(raw);
                    elements = new Object[length];
                    for (int i = 0; i < length; i++) {
                        elements[i] = Array.get(raw, i);
                    }
                } else if (raw instanceof Collection) {
                    elements = ((Collection<?>) raw).toArray();
                } else {
                    return null;
                }
                Object result = Array.newInstance(componentClass, elements.length);
                for (int i = 0; i < elements.length; i++) {
                    Array.set(result, i, elementConverter.convert(elements[i]));
                }
                return result;
            }

            @Override
            public Object convertToRaw(Object value) {
                if (value == null || !value.getClass().isArray()) {
                    return null;
                }
                int length = Array.getLength(value);
                Object[] rawArray = new Object[length];
                for (int i = 0; i < length; i++) {
                    rawArray[i] = elementConverter.convertToRaw(Array.get(value, i));
                }
                return rawArray;
            }
        };
    }

    @Override
    public Optional<Converter> getConverter(Class<?> type) {
        Class<?> componentClass = type.getComponentType();
        if (componentClass == null) {
            return Optional.empty();
        }
        return Optional.of(createConverter(componentClass, DefaultConverterManager.getConverter(componentClass)));
    }
}
