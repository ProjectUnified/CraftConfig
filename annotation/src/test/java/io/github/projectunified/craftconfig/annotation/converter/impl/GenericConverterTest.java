package io.github.projectunified.craftconfig.annotation.converter.impl;

import io.github.projectunified.craftconfig.annotation.ConfigConverter;
import io.github.projectunified.craftconfig.annotation.converter.Converter;
import io.github.projectunified.craftconfig.annotation.converter.manager.DefaultConverterManager;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class GenericConverterTest {
    enum Material {
        STONE, ARROW
    }

    static class Holder {
        List<Integer> numbers;
        Set<Material> materials;
        Map<Material, Integer> map;
        List<List<Integer>> nested;
        List<Custom> customList;
        Map<String, Custom> customMap;
        List<AnnotatedCustom> annotatedList;
        Map<String, AnnotatedCustom> annotatedMap;
    }

    @ConfigConverter(AnnotatedCustomConverter.class)
    static class AnnotatedCustom {
        final String value;

        AnnotatedCustom(String value) {
            this.value = value;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof AnnotatedCustom && value.equals(((AnnotatedCustom) obj).value);
        }

        @Override
        public int hashCode() {
            return value.hashCode();
        }
    }

    public static class AnnotatedCustomConverter implements Converter {
        @Override
        public Object convert(Object raw) {
            return raw == null ? null : new AnnotatedCustom(raw.toString());
        }

        @Override
        public Object convertToRaw(Object value) {
            return value == null ? null : ((AnnotatedCustom) value).value;
        }
    }

    static class Custom {
        final String value;

        Custom(String value) {
            this.value = value;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Custom && value.equals(((Custom) obj).value);
        }

        @Override
        public int hashCode() {
            return value.hashCode();
        }
    }

    private static Converter customConverter() {
        return new Converter() {
            @Override
            public Object convert(Object raw) {
                return raw == null ? null : new Custom(raw.toString());
            }

            @Override
            public Object convertToRaw(Object value) {
                return value == null ? null : ((Custom) value).value;
            }
        };
    }

    private static Type typeOf(String field) throws NoSuchFieldException {
        return Holder.class.getDeclaredField(field).getGenericType();
    }

    @Test
    @SuppressWarnings("unchecked")
    void collectionConvertsElements() throws Exception {
        Converter converter = DefaultConverterManager.getConverter(typeOf("numbers"));
        assertEquals(Arrays.asList(1, 2), converter.convert(Arrays.asList("1", "2")));
        assertEquals(Arrays.asList(3, 4), converter.convertToRaw(Arrays.asList(3, 4)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void setConvertsEnums() throws Exception {
        Converter converter = DefaultConverterManager.getConverter(typeOf("materials"));
        Set<Material> converted = (Set<Material>) converter.convert(Arrays.asList("stone", "arrow"));
        assertEquals(Arrays.asList(Material.STONE, Material.ARROW), new java.util.ArrayList<>(converted));
        assertEquals(Arrays.asList("STONE", "ARROW"), converter.convertToRaw(converted));
    }

    @Test
    @SuppressWarnings("unchecked")
    void mapConvertsKeysAndValues() throws Exception {
        Converter converter = DefaultConverterManager.getConverter(typeOf("map"));
        Map<Object, Object> raw = new LinkedHashMap<>();
        raw.put("stone", "1");

        Map<Material, Integer> converted = (Map<Material, Integer>) converter.convert(raw);
        assertEquals(Integer.valueOf(1), converted.get(Material.STONE));

        Map<?, ?> rawAgain = (Map<?, ?>) converter.convertToRaw(converted);
        assertEquals(Collections.singletonMap("STONE", 1), rawAgain);
    }

    @Test
    void collectionAndMapUseRegisteredValueConverter() throws Exception {
        DefaultConverterManager.registerConverter(Custom.class, customConverter());
        try {
            Converter listConverter = DefaultConverterManager.getConverter(typeOf("customList"));
            assertEquals(Collections.singletonList(new Custom("a")), listConverter.convert(Collections.singletonList("a")));
            assertEquals(Collections.singletonList("a"), listConverter.convertToRaw(Collections.singletonList(new Custom("a"))));

            Converter mapConverter = DefaultConverterManager.getConverter(typeOf("customMap"));
            assertEquals(Collections.singletonMap("k", new Custom("v")), mapConverter.convert(Collections.singletonMap("k", "v")));
            assertEquals(Collections.singletonMap("k", "v"), mapConverter.convertToRaw(Collections.singletonMap("k", new Custom("v"))));
        } finally {
            DefaultConverterManager.unregisterConverter(Custom.class);
        }
    }

    @Test
    void annotatedValueConverterWorksInCollectionAndMap() throws Exception {
        Converter listConverter = DefaultConverterManager.getConverter(typeOf("annotatedList"));
        assertEquals(
                Collections.singletonList(new AnnotatedCustom("a")),
                listConverter.convert(Collections.singletonList("a")));
        assertEquals(
                Collections.singletonList("a"),
                listConverter.convertToRaw(Collections.singletonList(new AnnotatedCustom("a"))));

        Converter mapConverter = DefaultConverterManager.getConverter(typeOf("annotatedMap"));
        assertEquals(
                Collections.singletonMap("k", new AnnotatedCustom("v")),
                mapConverter.convert(Collections.singletonMap("k", "v")));
        assertEquals(
                Collections.singletonMap("k", "v"),
                mapConverter.convertToRaw(Collections.singletonMap("k", new AnnotatedCustom("v"))));
    }

    @Test
    void registeredValueConverterIsPickedUpAfterParameterizedResolution() throws Exception {
        Converter listConverter = DefaultConverterManager.getConverter(typeOf("customList"));
        DefaultConverterManager.registerConverter(Custom.class, customConverter());
        try {
            Converter resolvedAgain = DefaultConverterManager.getConverter(typeOf("customList"));
            assertNotSame(listConverter, resolvedAgain);
            assertEquals(Collections.singletonList(new Custom("a")), resolvedAgain.convert(Collections.singletonList("a")));
        } finally {
            DefaultConverterManager.unregisterConverter(Custom.class);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void nestedCollectionConvertsElements() throws Exception {
        Converter converter = DefaultConverterManager.getConverter(typeOf("nested"));
        assertEquals(
                Arrays.asList(Arrays.asList(1, 2), Collections.singletonList(3)),
                converter.convert(Arrays.asList(Arrays.asList("1", "2"), Collections.singletonList("3"))));
    }
}
