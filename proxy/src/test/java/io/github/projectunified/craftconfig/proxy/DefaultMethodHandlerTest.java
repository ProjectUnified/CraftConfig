package io.github.projectunified.craftconfig.proxy;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultMethodHandlerTest {
    @Test
    void invokesDefaultMethodWithoutArguments() throws Throwable {
        assertEquals(7, proxy(Parent.class).number());
        assertEquals(7, DefaultMethodHandler.invoke(Parent.class.getMethod("number")));
    }

    @Test
    void invokesDefaultMethodWithArguments() throws Throwable {
        assertEquals("a2", proxy(Parent.class).withArgs("a", 2));
        assertEquals("a2", DefaultMethodHandler.invoke(proxy(Parent.class),
                Parent.class.getMethod("withArgs", String.class, int.class), "a", 2));
    }

    @Test
    void invokesVoidDefaultMethod() {
        assertDoesNotThrow(() -> proxy(Parent.class).nothing());
    }

    @Test
    void invokesInheritedDefaultMethodThroughChildInterface() {
        assertEquals("a3", proxy(Child.class).withArgs("a", 3));
        assertEquals("child", proxy(Child.class).own());
    }

    @Test
    void rejectsMethodWithoutDefaultBody() {
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> proxy(Parent.class).abstractGetter());
        assertTrue(exception.getMessage().contains("not a default method"), exception.getMessage());
    }

    interface Parent {
        default String withArgs(String value, int number) {
            return value + number;
        }

        default int number() {
            return 7;
        }

        default void nothing() {
        }

        String abstractGetter();
    }

    interface Child extends Parent {
        default String own() {
            return "child";
        }
    }

    private static <T> T proxy(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> DefaultMethodHandler.invoke(proxy, method, args)));
    }
}
