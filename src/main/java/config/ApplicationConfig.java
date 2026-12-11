
package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class ApplicationConfig {

    private final String environment;
    private final int maxBooksPerReader;
    private final int loanPeriodDays;
    private final String extensionKey;

    private ApplicationConfig(
            String environment,
            int maxBooksPerReader,
            int loanPeriodDays,
            String extensionKey
    ) {
        this.environment = environment;
        this.maxBooksPerReader = maxBooksPerReader;
        this.loanPeriodDays = loanPeriodDays;
        this.extensionKey = extensionKey;
    }

    public static ApplicationConfig create(
            String environment,
            int maxBooksPerReader,
            int loanPeriodDays,
            String extensionKey
    ) {
        if (environment == null || environment.isBlank()) {
            throw new IllegalArgumentException("Не задано окружение");
        }
        if (maxBooksPerReader <= 0) {
            throw new IllegalArgumentException(
                    "Лимит книг должен быть больше нуля"
            );
        }
        if (loanPeriodDays <= 0) {
            throw new IllegalArgumentException(
                    "Срок выдачи должен быть больше нуля"
            );
        }

        return new ApplicationConfig(
                environment,
                maxBooksPerReader,
                loanPeriodDays,
                extensionKey
        );
    }


    public static ApplicationConfig load() {
        String configPath = System.getProperty("app.config");

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
        }

        if (configPath == null || configPath.isBlank()) {
            configPath = "config/dev.properties";
        }

        return loadFromFile(configPath);
    }

    public static ApplicationConfig loadFromFile(String configPath) {
        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(Path.of(configPath))) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Не удалось загрузить конфигурацию: " + configPath, e
            );
        }

        String environment = getRequired(properties, "app.environment");

        int maxBooks = getPositiveInt(
                properties, "library.max.books.per.reader"
        );

        int loanDays = getPositiveInt(
                properties, "library.loan.period.days"
        );

        String extensionKey = System.getenv("LIBRARY_EXTENSION_KEY");

        return new ApplicationConfig(
                environment, maxBooks, loanDays, extensionKey
        );
    }


    private static String getRequired(
            Properties properties, String name
    ) {
        String value = properties.getProperty(name);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательная настройка: " + name
            );
        }

        return value.trim();
    }

    private static int getPositiveInt(
            Properties properties, String name
    ) {
        String value = getRequired(properties, name);

        try {
            int number = Integer.parseInt(value);

            if (number <= 0) {
                throw new IllegalArgumentException(
                        "Настройка " + name + " должна быть больше нуля"
                );
            }

            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Настройка " + name + " должна быть целым числом", e
            );
        }
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxBooksPerReader() {
        return maxBooksPerReader;
    }

    public int getLoanPeriodDays() {
        return loanPeriodDays;
    }

    public String getExtensionKey() {
        return extensionKey;
    }
}

