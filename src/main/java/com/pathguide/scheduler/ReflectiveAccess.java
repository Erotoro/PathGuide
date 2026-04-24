package com.pathguide.scheduler;

import java.lang.reflect.Method;
import java.util.Objects;

final class ReflectiveAccess {

    private ReflectiveAccess() {
    }

    static Method publicMethod(Class<?> ownerType, String methodName, Class<?>... parameterTypes) {
        Objects.requireNonNull(ownerType, "ownerType");
        Objects.requireNonNull(methodName, "methodName");

        try {
            return ownerType.getMethod(methodName, parameterTypes);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                "Unable to resolve public method '" + ownerType.getName() + "#" + methodName + "'.",
                exception
            );
        }
    }

    static Object invoke(Method method, Object target, Object... arguments) {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(target, "target");

        try {
            return method.invoke(target, arguments);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to invoke method '" + method + "'.", exception);
        }
    }
}
