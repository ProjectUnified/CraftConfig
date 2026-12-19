package io.github.projectunified.craftconfig.annotation.converter.impl;

import io.github.projectunified.craftconfig.annotation.converter.Converter;
import io.github.projectunified.craftconfig.annotation.converter.ConverterProvider;
import io.github.projectunified.craftconfig.annotation.converter.manager.DefaultConverterManager;

import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Array;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.*;

/**
 * A {@link Converter} to convert a {@link Collection} or {@link Map}
 */
public class DefaultGenericConverterProvider implements ConverterProvider {
    private static Class<?> rawClass(Type type) {
        if (type instanceof Class) {
            return (Class<?>) type;
        }
        if (type instanceof ParameterizedType) {
            Type raw = ((ParameterizedType) type).getRawType();
            return raw instanceof Class ? (Class<?>) raw : null;
        }
        return null;
    }

    private static Type[] typeArguments(Type type, int expected) {
        if (!(type instanceof ParameterizedType)) {
            return null;
        }
        Type[] args = ((ParameterizedType) type).getActualTypeArguments();
        return args.length == expected ? args : null;
    }

    private static Collection<Object> createCollection(Class<?> rawType, int size) {
        if (!rawType.isInterface() && !Modifier.isAbstract(rawType.getModifiers())) {
            try {
                @SuppressWarnings("unchecked")
                Collection<Object> collection = (Collection<Object>) rawType.getDeclaredConstructor().newInstance();
                return collection;
            } catch (Exception ignored) {
                // Fall back to a standard collection
            }
        }
        if (SortedSet.class.isAssignableFrom(rawType)) {
            return new TreeSet<>();
        }
        if (Set.class.isAssignableFrom(rawType)) {
            return new LinkedHashSet<>();
        }
        if (Queue.class.isAssignableFrom(rawType) || Deque.class.isAssignableFrom(rawType)) {
            return new ArrayDeque<>();
        }
        return new ArrayList<>(size);
    }

    private static Map<Object, Object> createMap(Class<?> rawType) {
        if (!rawType.isInterface() && !Modifier.isAbstract(rawType.getModifiers())) {
            try {
                @SuppressWarnings("unchecked")
                Map<Object, Object> map = (Map<Object, Object>) rawType.getDeclaredConstructor().newInstance();
                return map;
            } catch (Exception ignored) {
                // Fall back to a standard map
            }
        }
        if (SortedMap.class.isAssignableFrom(rawType)) {
            return new TreeMap<>();
        }
        return new LinkedHashMap<>();
    }

    private static Converter createCollectionConverter(Class<?> rawType, Converter elementConverter) {
        return new Converter() {
            @Override
            public Object convert(Object raw) {
                if (raw == null) {
                    return null;
                }
                Collection<?> source;
                if (raw instanceof Collection) {
                    source = (Collection<?>) raw;
                } else if (raw.getClass().isArray()) {
                    int length = Array.getLength(raw);
                    List<Object> list = new ArrayList<>(length);
                    for (int i = 0; i < length; i++) {
                        list.add(Array.get(raw, i));
                    }
                    source = list;
                } else {
                    return null;
                }
                Collection<Object> result = createCollection(rawType, source.size());
                for (Object element : source) {
                    result.add(elementConverter.convert(element));
                }
                return result;
            }

            @Override
            public Object convertToRaw(Object value) {
                if (!(value instanceof Collection)) {
                    return null;
                }
                Collection<?> collection = (Collection<?>) value;
                List<Object> rawList = new ArrayList<>(collection.size());
                for (Object element : collection) {
                    rawList.add(elementConverter.convertToRaw(element));
                }
                return rawList;
            }
        };
    }

    private static Converter createMapConverter(Class<?> rawType, Converter keyConverter, Converter valueConverter) {
        return new Converter() {
            @Override
            public Object convert(Object raw) {
                if (!(raw instanceof Map)) {
                    return null;
                }
                Map<?, ?> source = (Map<?, ?>) raw;
                Map<Object, Object> result = createMap(rawType);
                for (Map.Entry<?, ?> entry : source.entrySet()) {
                    result.put(keyConverter.convert(entry.getKey()), valueConverter.convert(entry.getValue()));
                }
                return result;
            }

            @Override
            public Object convertToRaw(Object value) {
                if (!(value instanceof Map)) {
                    return null;
                }
                Map<?, ?> source = (Map<?, ?>) value;
                Map<Object, Object> rawMap = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : source.entrySet()) {
                    rawMap.put(keyConverter.convertToRaw(entry.getKey()), valueConverter.convertToRaw(entry.getValue()));
                }
                return rawMap;
            }
        };
    }

    private static Converter getAnnotatedArgument(AnnotatedType type, int index) {
        if (type instanceof AnnotatedParameterizedType) {
            AnnotatedType[] args = ((AnnotatedParameterizedType) type).getAnnotatedActualTypeArguments();
            if (args.length > index) {
                return DefaultConverterManager.getConverter(args[index]);
            }
        }
        return DefaultConverterManager.getConverter(Object.class);
    }

    @Override
    public Optional<Converter> getConverter(Class<?> type) {
        return getConverter((Type) type);
    }

    @Override
    public Optional<Converter> getConverter(AnnotatedType type) {
        Class<?> rawType = rawClass(type.getType());
        if (rawType == null) {
            return Optional.empty();
        }
        if (Collection.class.isAssignableFrom(rawType)) {
            return Optional.of(createCollectionConverter(rawType, getAnnotatedArgument(type, 0)));
        }
        if (Map.class.isAssignableFrom(rawType)) {
            return Optional.of(createMapConverter(rawType, getAnnotatedArgument(type, 0), getAnnotatedArgument(type, 1)));
        }
        return Optional.empty();
    }

    @Override
    public Optional<Converter> getConverter(Type type) {
        Class<?> rawType = rawClass(type);
        if (rawType == null) {
            return Optional.empty();
        }
        if (Collection.class.isAssignableFrom(rawType)) {
            Type[] args = typeArguments(type, 1);
            Converter elementConverter = args != null
                    ? DefaultConverterManager.getConverter(args[0])
                    : DefaultConverterManager.getConverter(Object.class);
            return Optional.of(createCollectionConverter(rawType, elementConverter));
        }
        if (Map.class.isAssignableFrom(rawType)) {
            Type[] args = typeArguments(type, 2);
            Converter keyConverter = args != null
                    ? DefaultConverterManager.getConverter(args[0])
                    : DefaultConverterManager.getConverter(Object.class);
            Converter valueConverter = args != null
                    ? DefaultConverterManager.getConverter(args[1])
                    : DefaultConverterManager.getConverter(Object.class);
            return Optional.of(createMapConverter(rawType, keyConverter, valueConverter));
        }
        return Optional.empty();
    }
}
