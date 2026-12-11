
package service;

import config.ApplicationConfig;
import model.Book;
import model.Reader;
import repository.BookRepository;
import monitoring.LibraryMetrics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Library {

    private static final Logger log =
            LoggerFactory.getLogger(Library.class);

    private final BookRepository repository;
    private final LibraryMetrics metrics;
    private final ApplicationConfig config;

    public Library(BookRepository repository) {
        this(repository, new LibraryMetrics(), ApplicationConfig.load());
    }

    public Library(BookRepository repository, LibraryMetrics metrics) {
        this(repository, metrics, ApplicationConfig.load());
    }

    public Library(
            BookRepository repository,
            LibraryMetrics metrics,
            ApplicationConfig config
    ) {
        this.repository = repository;
        this.metrics = metrics;
        this.config = config;
    }

    public void borrowBook(String bookId, Reader reader) {
        Book book = repository.findById(bookId);

        if (book == null) {
            log.error("Книга с ID {} не найдена", bookId);
            metrics.recordBorrowError(false);
            return;
        }

        if (book.isBorrowed()) {
            log.warn("ОШИБКА: Книга '{}' уже выдана!", book.getTitle());
            metrics.recordBorrowError(true);
            return;
        }

        if (reader.getBooks().size() >= config.getMaxBooksPerReader()) {
            log.warn(
                    "Читатель '{}' уже достиг лимита в {} книг",
                    reader.getName(),
                    config.getMaxBooksPerReader()
            );
            metrics.recordBorrowError(false);
            return;
        }

        book.setBorrowed(true);

        book.setDueDate(
                LocalDate.now().plusDays(config.getLoanPeriodDays())
        );

        reader.addBook(book);
        repository.update(book);

        metrics.recordBorrowSuccess();

        log.info(
                "Книга '{}' выдана {}. Вернуть до: {}",
                book.getTitle(),
                reader.getName(),
                book.getDueDate()
        );
    }

    public void returnBook(String bookId, Reader reader) {
        Book book = repository.findById(bookId);

        if (book == null) {
            log.error("Книга с ID {} не найдена", bookId);
            metrics.recordReturnError();
            return;
        }

        if (!book.isBorrowed()) {
            log.warn("Книга '{}' и так в библиотеке", book.getTitle());
            metrics.recordReturnError();
            return;
        }

        book.setBorrowed(false);
        book.setDueDate(null);

        reader.removeBook(book);
        repository.update(book);

        metrics.recordReturnSuccess();

        log.info("Книга '{}' возвращена", book.getTitle());
    }


    public void extendLoan(String bookId, Reader reader, String providedKey) {

        Book book = repository.findById(bookId);

        // Проверяем существование книги
        if (book == null) {
            log.error("Книга с ID {} не найдена", bookId);
            return;
        }

        // Проверяем, что книга выдана
        if (!book.isBorrowed()) {
            log.warn("Нельзя продлить срок: книга '{}' не выдана",
                    book.getTitle());
            return;
        }

        // Проверяем, что книга числится за этим читателем
        if (!reader.getBooks().contains(book)) {
            log.warn("Книга '{}' не числится за читателем '{}'",
                    book.getTitle(), reader.getName());
            return;
        }

        // Проверяем наличие ключа в конфигурации
        String expectedKey = config.getExtensionKey();

        if (expectedKey == null || expectedKey.isBlank()) {
            log.error("Продление недоступно: ключ не настроен");
            return;
        }

        // Проверяем введённый ключ
        if (providedKey == null || !expectedKey.equals(providedKey)) {
            log.warn("Продление отклонено: неверный ключ доступа");
            return;
        }

        // Продлеваем срок от текущей даты возврата
        LocalDate currentDueDate = book.getDueDate();

        if (currentDueDate == null) {
            log.error("У книги '{}' не указана дата возврата",
                    book.getTitle());
            return;
        }

        LocalDate newDueDate = currentDueDate.plusDays(
                config.getLoanPeriodDays()
        );

        book.setDueDate(newDueDate);
        repository.update(book);

        log.info("Срок выдачи книги '{}' продлён до {}",
                book.getTitle(), newDueDate);
    }


    public List<Book> getAvailableBooks() {
        List<Book> available = new ArrayList<>();

        for (Book book : repository.findAll()) {
            if (!book.isBorrowed()) {
                available.add(book);
            }
        }

        return available;
    }

    public void addBook(Book book) {
        repository.save(book);
    }
}
