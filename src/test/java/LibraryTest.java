
package test;

import config.ApplicationConfig;
import model.Book;
import model.Reader;
import monitoring.LibraryMetrics;
import repository.InMemoryBookRepository;
import service.Library;

import java.time.LocalDate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class LibraryTest {

    private Library library;
    private InMemoryBookRepository repository;
    private Book book;
    private Reader ivan;
    private Reader petr;

    private static final String TEST_KEY = "TEST-KEY";

    @BeforeEach
    void setUp() {
        repository = new InMemoryBookRepository();

        ApplicationConfig config = ApplicationConfig.create(
                "test", 3, 7, TEST_KEY
        );

        library = new Library(repository, new LibraryMetrics(), config);

        book = new Book("1", "Война и мир", "Толстой");
        library.addBook(book);

        ivan = new Reader("R1", "Иван");
        petr = new Reader("R2", "Петр");
    }

    // Успешная выдача
    @Test
    void testSuccessfulBorrow() {
        library.borrowBook("1", ivan);

        assertTrue(book.isBorrowed());
        assertTrue(ivan.getBooks().contains(book));
        assertEquals(1, ivan.getBooks().size());
    }

    // Нельзя взять одну книгу дважды
    @Test
    void testCannotBorrowSameBookTwiceBySameReader() {
        library.borrowBook("1", ivan);
        library.borrowBook("1", ivan);

        assertEquals(1, ivan.getBooks().size());
        assertTrue(book.isBorrowed());
    }

    // Книга уже выдана другому читателю
    @Test
    void testIndividualTask_BookAlreadyBorrowedByAnother() {
        library.borrowBook("1", ivan);
        library.borrowBook("1", petr);

        assertTrue(ivan.getBooks().contains(book));
        assertFalse(petr.getBooks().contains(book));
        assertEquals(0, petr.getBooks().size());
        assertTrue(book.isBorrowed());
    }

    // Нельзя вернуть книгу, которую не брали
    @Test
    void testCannotReturnNotBorrowedBook() {
        library.returnBook("1", ivan);

        assertFalse(book.isBorrowed());
        assertFalse(ivan.getBooks().contains(book));
        assertEquals(0, ivan.getBooks().size());
    }

    // Проверка срока выдачи из конфигурации
    @Test
    void testBorrowSetsLoanPeriodFromConfig() {
        library.borrowBook("1", ivan);

        LocalDate expectedDate = LocalDate.now().plusDays(7);

        assertEquals(expectedDate, book.getDueDate());
    }

    // Проверка ограничения количества книг
    @Test
    void testMaxBooksPerReader() {
        library.addBook(new Book("2", "Книга 2", "Автор 2"));
        library.addBook(new Book("3", "Книга 3", "Автор 3"));
        library.addBook(new Book("4", "Книга 4", "Автор 4"));

        library.borrowBook("1", ivan);
        library.borrowBook("2", ivan);
        library.borrowBook("3", ivan);
        library.borrowBook("4", ivan);

        assertEquals(3, ivan.getBooks().size());
        assertFalse(repository.findById("4").isBorrowed());
    }

    // Продление срока с правильным ключом
    @Test
    void testExtendLoanWithCorrectKey() {
        library.borrowBook("1", ivan);

        LocalDate oldDate = book.getDueDate();

        library.extendLoan("1", ivan, TEST_KEY);

        assertEquals(oldDate.plusDays(7), book.getDueDate());
    }

    // Продление срока с неправильным ключом
    @Test
    void testExtendLoanWithWrongKey() {
        library.borrowBook("1", ivan);

        LocalDate oldDate = book.getDueDate();

        library.extendLoan("1", ivan, "WRONG-KEY");

        assertEquals(oldDate, book.getDueDate());
    }

    // Продление невозможно, если ключ не настроен
    @Test
    void testExtendLoanWithoutConfiguredKey() {
        ApplicationConfig configWithoutKey = ApplicationConfig.create(
                "test", 3, 7, null
        );

        Library libraryWithoutKey = new Library(
                repository,
                new LibraryMetrics(),
                configWithoutKey
        );

        libraryWithoutKey.borrowBook("1", ivan);

        LocalDate oldDate = book.getDueDate();

        libraryWithoutKey.extendLoan("1", ivan, TEST_KEY);

        assertEquals(oldDate, book.getDueDate());
    }

    // Проверка: лимит книг не может быть равен нулю
    @Test
    void testConfigRejectsZeroMaxBooks() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.create("test", 0, 7, TEST_KEY)
        );
    }

    // Проверка: срок выдачи не может быть отрицательным
    @Test
    void testConfigRejectsNegativeLoanPeriod() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ApplicationConfig.create("test", 3, -7, TEST_KEY)
        );
    }


    @Test
    void testConfigRejectsMissingRequiredProperty() throws IOException {
        Path file = Files.createTempFile("invalid-config", ".properties");

        try {
            Files.writeString(file,
                    "app.environment=test\n" +
                            "library.max.books.per.reader=3\n"
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> ApplicationConfig.loadFromFile(file.toString())
            );
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void testConfigRejectsNonNumericValue() throws IOException {
        Path file = Files.createTempFile("invalid-config", ".properties");

        try {
            Files.writeString(file,
                    "app.environment=test\n" +
                            "library.max.books.per.reader=abc\n" +
                            "library.loan.period.days=7\n"
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> ApplicationConfig.loadFromFile(file.toString())
            );
        } finally {
            Files.deleteIfExists(file);
        }
    }

}
