package sn.isi.biblio.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Loan {
    private int id;
    private Student student;
    private Book book;
    private LocalDate loanDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int penalty;

    public Loan() {
    }

    // Nouvel emprunt : seuls les identifiants sont connus (utilisé dans borrowBook)
    public Loan(int studentId, int bookId) {
        this.student = new Student();
        this.student.setId(studentId);
        this.book = new Book();
        this.book.setId(bookId);
        this.loanDate = LocalDate.now();
        this.dueDate = this.loanDate.plusDays(14);
    }

    // Emprunt reconstruit à partir d'une ligne de la base
    public Loan(int id, Student student, Book book, LocalDate loanDate,
                LocalDate dueDate, LocalDate returnDate, int penalty) {
        this.id = id;
        this.student = student;
        this.book = book;
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.penalty = penalty;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public Book getBook() {
        return book;
    }

    public void setBook(Book book) {
        this.book = book;
    }

    public LocalDate getLoanDate() {
        return loanDate;
    }

    public void setLoanDate(LocalDate loanDate) {
        this.loanDate = loanDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public int getPenalty() {
        return penalty;
    }

    public void setPenalty(int penalty) {
        this.penalty = penalty;
    }

    // Jours de retard : 0 si l'emprunt n'est pas en retard.
    // Emprunt en cours : on compare à aujourd'hui. Emprunt rendu : on compare à la date de retour.
    public long getDaysLate() {
        if (dueDate == null) {
            return 0;
        }
        LocalDate end = (returnDate != null) ? returnDate : LocalDate.now();
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, end));
    }

    @Override
    public String toString() {
        return "Loan{id=" + id
                + ", student=" + (student != null ? student.getLastName() + " " + student.getFirstName() : "null")
                + ", book=" + (book != null ? book.getTitle() : "null")
                + ", loanDate=" + loanDate
                + ", dueDate=" + dueDate
                + ", returnDate=" + returnDate
                + ", penalty=" + penalty
                + '}';
    }
}