
package model;

import org.apache.commons.lang3.StringUtils;
import java.time.LocalDate;

public class Book {
    private String id;
    private String title;
    private String author;
    private boolean borrowed;
    private LocalDate dueDate;

    public Book(String id, String title, String author) {
        if (StringUtils.isBlank(title)) {
            throw new IllegalArgumentException(
                    "Название книги не может быть пустым"
            );
        }

        if (StringUtils.isBlank(author)) {
            throw new IllegalArgumentException(
                    "Автор не может быть пустым"
            );
        }

        this.id = id;
        this.title = title;
        this.author = author;
        this.borrowed = false;
        this.dueDate = null;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public boolean isBorrowed() {
        return borrowed;
    }

    public void setBorrowed(boolean borrowed) {
        this.borrowed = borrowed;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    @Override
    public String toString() {
        return StringUtils.capitalize(title) + " (" + author + ") - "
                + (borrowed ? "выдана" : "доступна");
    }
}
