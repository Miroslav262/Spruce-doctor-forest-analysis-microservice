package classes;

public interface IApplicationFactory extends AutoCloseable{
    <T> void addSingleton(Class<T> type, T instance);

    <T> T get(Class<T> type);

    @Override
    void close();
}
