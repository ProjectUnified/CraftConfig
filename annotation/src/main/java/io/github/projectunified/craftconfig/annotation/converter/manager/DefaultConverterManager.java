package io.github.projectunified.craftconfig.annotation.converter.manager;

import io.github.projectunified.craftconfig.annotation.ConfigConverter;
import io.github.projectunified.craftconfig.annotation.converter.Converter;
import io.github.projectunified.craftconfig.annotation.converter.ConverterProvider;
import io.github.projectunified.craftconfig.annotation.converter.impl.*;

import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.net.URL;
import java.time.Instant;
import java.util.*;

/**
 * A manager to specify a default {@link Converter} for a type
 */
public final class DefaultConverterManager {
    private static final List<ConverterProvider> PROVIDERS = new ArrayList<>();
    private static final Map<Type, Converter> CONVERTER_MAP = new HashMap<>();
    private static final Converter DEFAULT_CONVERTER = new DefaultConverter();

    static {
        registerProvider(new PrimitiveConverterProvider());
        registerProvider(new DefaultArrayConverterProvider());
        registerProvider(new DefaultGenericConverterProvider());
        registerProvider(new EnumConverterProvider());
        registerConverter(String.class, new SimpleConverter(Objects::toString));
        registerConverter(URI.class, StringConverter.of(URI::create, URI::toString));
        registerConverter(URL.class, StringConverter.of(s -> {
            try {
                return new URL(s);
            } catch (Exception e) {
                return null;
            }
        }, URL::toString));
        registerConverter(BigInteger.class, StringConverter.of(BigInteger::new, BigInteger::toString));
        registerConverter(BigDecimal.class, StringConverter.of(BigDecimal::new, BigDecimal::toString));
        registerConverter(Instant.class, StringConverter.of(Instant::parse, Instant::toString));
    }

    private DefaultConverterManager() {
    }

    /**
     * Register a converter provider
     *
     * @param provider the provider
     */
    public static void registerProvider(ConverterProvider provider) {
        PROVIDERS.add(provider);
    }

    /**
     * Register the converter for the type
     *
     * @param type      the type class
     * @param converter the converter
     */
    public static void registerConverter(Type type, Converter converter) {
        CONVERTER_MAP.put(type, converter);
    }

    /**
     * Unregister the converter for the type
     *
     * @param type the type
     */
    public static void unregisterConverter(Type type) {
        CONVERTER_MAP.remove(type);
    }

    /**
     * Get the converter for the type if the given converter is the default one
     *
     * @param type      the type
     * @param converter the converter
     * @return the converter
     */
    public static Converter getConverterIfDefault(Type type, Converter converter) {
        if (converter instanceof DefaultConverter) {
            Converter existing = CONVERTER_MAP.get(type);
            if (existing != null) {
                return existing;
            }

            if (type instanceof Class) {
                ConfigConverter annotation = ((Class<?>) type).getAnnotation(ConfigConverter.class);
                if (annotation != null) {
                    Converter annotatedConverter = Converter.createConverterSafe(annotation.value());
                    CONVERTER_MAP.put(type, annotatedConverter);
                    return annotatedConverter;
                }
            }

            for (ConverterProvider provider : PROVIDERS) {
                Optional<Converter> optionalConverter = provider.getConverter(type);
                if (optionalConverter.isPresent()) {
                    Converter finalConverter = optionalConverter.get();
                    // Parameterized converters depend on their element converters, so they cannot be cached safely
                    if (type instanceof Class) {
                        CONVERTER_MAP.put(type, finalConverter);
                    }
                    return finalConverter;
                }
            }
        }
        return converter;
    }

    /**
     * Get the converter for the type if the given converter is the default one
     *
     * @param type           the annotated type
     * @param converter      the converter
     * @return the converter
     */
    public static Converter getConverterIfDefault(AnnotatedType type, Converter converter) {
        if (!(converter instanceof DefaultConverter)) {
            return converter;
        }
        ConfigConverter annotation = type.getAnnotation(ConfigConverter.class);
        if (annotation == null && type.getType() instanceof Class) {
            annotation = ((Class<?>) type.getType()).getAnnotation(ConfigConverter.class);
        }
        if (annotation != null) {
            return Converter.createConverterSafe(annotation.value());
        }
        for (ConverterProvider provider : PROVIDERS) {
            Optional<Converter> optionalConverter = provider.getConverter(type);
            if (optionalConverter.isPresent()) {
                return optionalConverter.get();
            }
        }
        return converter;
    }

    /**
     * Get the converter for the annotated type if the given converter is the default one
     *
     * @param type           the annotated type
     * @param converterClass the class of the converter
     * @return the converter
     */
    public static Converter getConverterIfDefault(AnnotatedType type, Class<? extends Converter> converterClass) {
        return getConverterIfDefault(type, Converter.createConverterSafe(converterClass));
    }

    /**
     * Get the converter for the type if the given converter is the default one
     *
     * @param type           the type
     * @param converterClass the class of the converter
     * @return the converter
     */
    public static Converter getConverterIfDefault(Type type, Class<? extends Converter> converterClass) {
        return getConverterIfDefault(type, Converter.createConverterSafe(converterClass));
    }

    /**
     * Get the converter for the type
     *
     * @param type the type
     * @return the converter
     */
    public static Converter getConverter(Type type) {
        return getConverterIfDefault(type, DEFAULT_CONVERTER);
    }

    /**
     * Get the converter for the annotated type
     *
     * @param type the annotated type
     * @return the converter
     */
    public static Converter getConverter(AnnotatedType type) {
        return getConverterIfDefault(type, DEFAULT_CONVERTER);
    }
}
