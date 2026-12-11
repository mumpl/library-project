
import config.ApplicationConfig;
import model.Book;
import model.Reader;
import repository.InMemoryBookRepository;
import service.Library;
import monitoring.LibraryMetrics;
import monitoring.MetricsServer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Scanner;

public class Main {

    private static final Logger log =
            LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {

        log.info("Библиотека запущена");

        ApplicationConfig config = ApplicationConfig.load();

        log.info("Окружение: {}", config.getEnvironment());
        log.info("Максимум книг на читателя: {}",
                config.getMaxBooksPerReader());
        log.info("Срок выдачи: {} дней",
                config.getLoanPeriodDays());

        LibraryMetrics metrics = new LibraryMetrics();

        MetricsServer metricsServer = new MetricsServer(metrics, 8080);
        metricsServer.start();

        InMemoryBookRepository repository =
                new InMemoryBookRepository();

        Library library = new Library(repository, metrics, config);

        // Добавляем шесть книг
        library.addBook(new Book("1", "Война и мир", "Толстой"));
        library.addBook(new Book("2", "Преступление и наказание", "Достоевский"));
        library.addBook(new Book("3", "Мастер и Маргарита", "Булгаков"));
        library.addBook(new Book("4", "Отцы и дети", "Тургенев"));
        library.addBook(new Book("5", "Анна Каренина", "Толстой"));
        library.addBook(new Book("6", "Идиот", "Достоевский"));

        Reader ivan = new Reader("R1", "Иван");
        Reader petr = new Reader("R2", "Петр");

        // Первоначальная демонстрация
        log.info("Иван берет 'Война и мир'");
        library.borrowBook("1", ivan);

        log.info("Петр пытается взять уже выданную книгу");
        library.borrowBook("1", petr);

        log.info("Иван возвращает 'Война и мир'");
        library.returnBook("1", ivan);

        try (Scanner scanner = new Scanner(System.in)) {

            boolean running = true;

            while (running) {

                log.info("\nМЕНЮ БИБЛИОТЕКИ");
                log.info("1. Выдать книгу");
                log.info("2. Вернуть книгу");
                log.info("3. Попытаться выдать занятую книгу");
                log.info("4. Продлить срок выдачи книги");
                log.info("0. Завершить работу");

                System.out.println("Выберите действие: ");

                String choice = scanner.nextLine().trim();

                switch (choice) {

                    case "1":
                        System.out.print("Введите ID книги (1-6): ");
                        String borrowId = scanner.nextLine().trim();

                        System.out.print("Читатель (1 - Иван, 2 - Петр): ");
                        String borrowReader = scanner.nextLine().trim();

                        Reader borrower;

                        if (borrowReader.equals("1")) {
                            borrower = ivan;
                        } else if (borrowReader.equals("2")) {
                            borrower = petr;
                        } else {
                            log.info("Неизвестный читатель");
                            break;
                        }

                        library.borrowBook(borrowId, borrower);
                        break;

                    case "2":
                        System.out.print("Введите ID книги (1-6): ");
                        String returnId = scanner.nextLine().trim();

                        System.out.print("Читатель (1 - Иван, 2 - Петр): ");
                        String returnReader = scanner.nextLine().trim();

                        Reader returner;

                        if (returnReader.equals("1")) {
                            returner = ivan;
                        } else if (returnReader.equals("2")) {
                            returner = petr;
                        } else {
                            log.info("Неизвестный читатель");
                            break;
                        }

                        library.returnBook(returnId, returner);
                        break;

                    case "3":
                        System.out.print("Введите ID занятой книги: ");
                        String unavailableId = scanner.nextLine().trim();

                        library.borrowBook(unavailableId, petr);
                        break;


                    case "4":
                        System.out.print("Введите ID книги (1-6): ");
                        String extendId = scanner.nextLine().trim();

                        System.out.print("Читатель (1 - Иван, 2 - Петр): ");
                        String extendReader = scanner.nextLine().trim();

                        Reader extensionReader;

                        if (extendReader.equals("1")) {
                            extensionReader = ivan;
                        } else if (extendReader.equals("2")) {
                            extensionReader = petr;
                        } else {
                            log.info("Неизвестный читатель");
                            break;
                        }

                        System.out.print("Введите ключ продления: ");
                        String extensionKey = scanner.nextLine();

                        library.extendLoan(
                                extendId,
                                extensionReader,
                                extensionKey
                        );
                        break;

                    case "0":
                        running = false;
                        break;

                    default:
                        log.info("Неверный пункт меню");
                }

                log.info("\nМетрики: http://localhost:8080/metrics");
            }

        } finally {
            metricsServer.stop();
        }

        log.info("Библиотека остановлена");
    }
}
