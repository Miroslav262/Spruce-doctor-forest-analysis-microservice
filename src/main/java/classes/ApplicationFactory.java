package classes;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ApplicationFactory implements IApplicationFactory {

    private final Map<Class<?>, Object> components = new HashMap<>();

    public ApplicationFactory() {
    }

    @Override
    public <T> void addSingleton(Class<T> type, T instance) {
        Objects.requireNonNull(type, "Component type cannot be null");
        Objects.requireNonNull(instance, "Component instance cannot be null");

        if (!type.isInstance(instance)) {
            throw new IllegalArgumentException(
                    instance.getClass().getName()
                            + " does not implement " + type.getName()
            );
        }

        if (components.containsKey(type)) {
            throw new IllegalStateException(
                    "Component already registered: " + type.getName()
            );
        }

        components.put(type, instance);
    }

    @Override
    public <T> T get(Class<T> type) {
        Objects.requireNonNull(type, "Component type cannot be null");

        Object instance = components.get(type);

        if (instance == null) {
            throw new IllegalStateException(
                    "Component is not registered: " + type.getName()
            );
        }

        return type.cast(instance);
    }



    @Override
    public void close() {}
}
