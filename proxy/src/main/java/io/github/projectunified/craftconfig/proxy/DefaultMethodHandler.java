package io.github.projectunified.craftconfig.proxy;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Invokes interface default methods on Java 8 and later.
 * <p>
 * Java 9+ resolves them with {@link MethodHandles.Lookup#findSpecial}. Java 8 rejects that call for a method of
 * another class, so the lookup has to be built through the private {@code Lookup(Class)} constructor, which is closed
 * to reflection since Java 16. The fallback is therefore attempted at most once per JVM.
 */
final class DefaultMethodHandler {
    private static final Object[] NO_ARGS = new Object[0];
    private static final Map<Method, MethodHandle> HANDLES = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Object> PROXIES = new ConcurrentHashMap<>();

    /**
     * Set when the Java 8 lookup is known to be unavailable, so it is not retried for every method.
     */
    private static volatile boolean java8LookupUnavailable;

    private DefaultMethodHandler() {
    }

    static Object invoke(Object proxy, Method method) throws Throwable {
        return invoke(proxy, method, NO_ARGS);
    }

    static Object invoke(Object proxy, Method method, Object... args) throws Throwable {
        // a Proxy passes null instead of an empty array for a method without parameters
        int count = args == null ? 0 : args.length;
        MethodHandle handle = handle(method).bindTo(proxy);
        if (count > 0) {
            return handle.invokeWithArguments(args);
        }
        if (method.getReturnType() == void.class) {
            handle.invoke();
            return null;
        }
        // invoke() is signature-polymorphic and does not box, unlike invokeWithArguments
        return handle.invoke();
    }

    static Object invoke(Method method) throws Throwable {
        Class<?> declaringClass = method.getDeclaringClass();
        Object proxy = PROXIES.computeIfAbsent(declaringClass, DefaultMethodHandler::newProxy);
        return invoke(proxy, method, NO_ARGS);
    }

    private static Object newProxy(Class<?> declaringClass) {
        return Proxy.newProxyInstance(
                declaringClass.getClassLoader(),
                new Class<?>[]{declaringClass},
                (proxy, method, args) -> null);
    }

    private static MethodHandle handle(Method method) {
        MethodHandle handle = HANDLES.get(method);
        if (handle != null) {
            return handle;
        }
        handle = resolveHandle(method);
        HANDLES.put(method, handle);
        return handle;
    }

    private static MethodHandle resolveHandle(Method method) {
        if (!method.isDefault()) {
            throw new IllegalStateException(method + " is not a default method, so there is no body to invoke");
        }
        Class<?> declaringClass = method.getDeclaringClass();
        MethodType type = MethodType.methodType(method.getReturnType(), method.getParameterTypes());
        try {
            return MethodHandles.lookup().findSpecial(declaringClass, method.getName(), type, declaringClass);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            return resolveHandleJava8(method, declaringClass, e);
        }
    }

    private static MethodHandle resolveHandleJava8(Method method, Class<?> declaringClass, Exception reason) {
        if (java8LookupUnavailable) {
            throw notAccessible(method, reason);
        }
        Constructor<MethodHandles.Lookup> constructor;
        try {
            constructor = MethodHandles.Lookup.class.getDeclaredConstructor(Class.class);
            constructor.setAccessible(true);
        } catch (NoSuchMethodException | RuntimeException e) {
            java8LookupUnavailable = true;
            throw notAccessible(method, e);
        }
        try {
            return constructor.newInstance(declaringClass)
                    .in(declaringClass)
                    .unreflectSpecial(method, declaringClass);
        } catch (ReflectiveOperationException | RuntimeException e) {
            java8LookupUnavailable = true;
            throw notAccessible(method, e);
        }
    }

    private static IllegalStateException notAccessible(Method method, Throwable cause) {
        return new IllegalStateException("Cannot invoke the default method " + method
                + ": it is not accessible. Make the interface and its methods public", cause);
    }
}
