package sn.isi.biblio.service;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.LoanDaoImpl;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Loan;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class LoanService {

    public static final int MAX_ACTIVE_LOANS = 3;
    public static final int PENALTY_PER_DAY = 100; // FCFA

    private final LoanDao loanDao;
    private final BookDao bookDao;
    private final StudentDao studentDao;

    public LoanService() {
        this(new LoanDaoImpl(), new BookDaoImpl(), new StudentDaoImpl());
    }

    public LoanService(LoanDao loanDao, BookDao bookDao, StudentDao studentDao) {
        this.loanDao = loanDao;
        this.bookDao = bookDao;
        this.studentDao = studentDao;
    }

    // ------------------------------------------------------------ emprunt

    public Loan borrowBook(int studentId, int bookId) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            cnx.setAutoCommit(false);
            try {
                checkBusinessRules(cnx, studentId, bookId);
                Loan loan = loanDao.save(cnx, new Loan(studentId, bookId));
                if (!bookDao.decrementAvailableCopies(cnx, bookId)) {
                    throw new BusinessRuleException("Aucun exemplaire disponible pour ce livre");
                }
                cnx.commit();
                return loan;
            } catch (Exception ex) {
                cnx.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DaoException("Emprunt impossible", ex);
        }
    }

    // Règles métier du sujet : exemplaire disponible, moins de 3 emprunts en cours, aucun retard
    private void checkBusinessRules(Connection cnx, int studentId, int bookId) {
        if (studentDao.findById(studentId).isEmpty()) {
            throw new BusinessRuleException("Étudiant introuvable (id " + studentId + ")");
        }
        Book book = bookDao.findById(bookId)
                .orElseThrow(() -> new BusinessRuleException("Livre introuvable (id " + bookId + ")"));

        if (book.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("Aucun exemplaire disponible pour « " + book.getTitle() + " »");
        }
        if (loanDao.countActiveByStudent(cnx, studentId) >= MAX_ACTIVE_LOANS) {
            throw new BusinessRuleException("L'étudiant a déjà " + MAX_ACTIVE_LOANS + " emprunts en cours");
        }
        if (loanDao.countOverdueByStudent(cnx, studentId) > 0) {
            throw new BusinessRuleException("L'étudiant a un emprunt en retard : il doit d'abord rendre ses livres");
        }
    }

    // ------------------------------------------------------------ retour

    public Loan returnBook(int loanId) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            cnx.setAutoCommit(false);
            try {
                Loan loan = loanDao.findById(cnx, loanId)
                        .orElseThrow(() -> new BusinessRuleException("Emprunt introuvable (id " + loanId + ")"));
                if (loan.getReturnDate() != null) {
                    throw new BusinessRuleException("Cet emprunt a déjà été rendu le " + loan.getReturnDate());
                }

                LocalDate today = LocalDate.now();
                int penalty = computePenalty(loan.getDueDate(), today);

                if (!loanDao.markReturned(cnx, loanId, today, penalty)) {
                    throw new BusinessRuleException("Cet emprunt a déjà été rendu");
                }
                if (!bookDao.incrementAvailableCopies(cnx, loan.getBook().getId())) {
                    throw new DaoException("Stock incohérent pour le livre " + loan.getBook().getId());
                }
                cnx.commit();

                loan.setReturnDate(today);
                loan.setPenalty(penalty);
                return loan;
            } catch (Exception ex) {
                cnx.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DaoException("Retour impossible", ex);
        }
    }

    // 100 FCFA par jour de retard (0 si rendu à temps)
    public int computePenalty(LocalDate dueDate, LocalDate returnDate) {
        long lateDays = Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
        return (int) lateDays * PENALTY_PER_DAY;
    }

    // ------------------------------------------------------------ consultation

    public List<Loan> findActiveLoans() {
        return loanDao.findActive();
    }

    public List<Loan> findOverdueLoans() {
        return loanDao.findOverdue();
    }

    public List<Loan> findStudentHistory(int studentId) {
        if (studentDao.findById(studentId).isEmpty()) {
            throw new BusinessRuleException("Étudiant introuvable (id " + studentId + ")");
        }
        return loanDao.findByStudentId(studentId);
    }
}