package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Loan;
import sn.isi.biblio.model.Student;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoanDaoImpl implements LoanDao {

    // Une seule requête : l'emprunt, l'étudiant et le livre
    private static final String SELECT_JOIN =
            "SELECT l.id, l.loan_date, l.due_date, l.return_date, l.penalty, "
                    + "s.id AS student_id, s.student_number, s.last_name, s.first_name, s.email, s.program, s.level, "
                    + "b.id AS book_id, b.isbn, b.title, b.publication_year, b.publisher, b.page_count, "
                    + "b.total_copies, b.available_copies "
                    + "FROM loan l "
                    + "JOIN student s ON s.id = l.student_id "
                    + "JOIN book b ON b.id = l.book_id";

    // ------------------------------------------------------------ GenericDao

    @Override
    public Loan save(Loan loan) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            return save(cnx, loan);
        } catch (SQLException e) {
            throw new DaoException("Impossible d'enregistrer l'emprunt", e);
        }
    }

    @Override
    public Optional<Loan> findById(Integer id) {
        List<Loan> result = queryList(" WHERE l.id = ?", id);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    @Override
    public List<Loan> findAll() {
        return queryList(" ORDER BY l.loan_date DESC, l.id DESC");
    }

    @Override
    public boolean update(Loan loan) {
        String sql = "UPDATE loan SET loan_date = ?, due_date = ?, return_date = ?, penalty = ? WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(loan.getLoanDate()));
            ps.setDate(2, Date.valueOf(loan.getDueDate()));
            ps.setDate(3, loan.getReturnDate() == null ? null : Date.valueOf(loan.getReturnDate()));
            ps.setInt(4, loan.getPenalty());
            ps.setInt(5, loan.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Impossible de modifier l'emprunt", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM loan WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Impossible de supprimer l'emprunt", e);
        }
    }

    // ------------------------------------------------------------ listes

    @Override
    public List<Loan> findByStudentId(int studentId) {
        return queryList(" WHERE l.student_id = ? ORDER BY l.loan_date DESC, l.id DESC", studentId);
    }

    @Override
    public List<Loan> findActive() {
        return queryList(" WHERE l.return_date IS NULL ORDER BY l.due_date");
    }

    @Override
    public List<Loan> findOverdue() {
        return queryList(" WHERE l.return_date IS NULL AND l.due_date < CURRENT_DATE ORDER BY l.due_date");
    }

    // ------------------------------------------------------------ méthodes transactionnelles
    // Elles utilisent la Connection reçue : jamais de commit ni de close ici.

    @Override
    public Loan save(Connection cnx, Loan loan) {
        String sql = "INSERT INTO loan (student_id, book_id, loan_date, due_date) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, loan.getStudent().getId());
            ps.setInt(2, loan.getBook().getId());
            ps.setDate(3, Date.valueOf(loan.getLoanDate()));
            ps.setDate(4, Date.valueOf(loan.getDueDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    loan.setId(keys.getInt("id"));
                }
            }
            return loan;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible d'enregistrer l'emprunt"), e);
        }
    }

    @Override
    public Optional<Loan> findById(Connection cnx, int loanId) {
        List<Loan> result = queryListIn(cnx, " WHERE l.id = ?", loanId);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    @Override
    public boolean markReturned(Connection cnx, int loanId, LocalDate returnDate, int penalty) {
        // "AND return_date IS NULL" : on ne peut pas rendre deux fois le même emprunt
        String sql = "UPDATE loan SET return_date = ?, penalty = ? WHERE id = ? AND return_date IS NULL";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(returnDate));
            ps.setInt(2, penalty);
            ps.setInt(3, loanId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Impossible d'enregistrer le retour de l'emprunt " + loanId, e);
        }
    }

    @Override
    public int countActiveByStudent(Connection cnx, int studentId) {
        return count(cnx,
                "SELECT COUNT(*) FROM loan WHERE student_id = ? AND return_date IS NULL",
                studentId);
    }

    @Override
    public int countOverdueByStudent(Connection cnx, int studentId) {
        return count(cnx,
                "SELECT COUNT(*) FROM loan WHERE student_id = ? AND return_date IS NULL AND due_date < CURRENT_DATE",
                studentId);
    }

    // ------------------------------------------------------------ utilitaires

    // Ouvre sa propre connexion
    private List<Loan> queryList(String suffix, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            return queryListIn(cnx, suffix, params);
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire les emprunts", e);
        }
    }

    // Utilise la connexion reçue (ne la ferme pas)
    private List<Loan> queryListIn(Connection cnx, String suffix, Object... params) {
        String sql = SELECT_JOIN + suffix;
        List<Loan> loans = new ArrayList<>();
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    loans.add(mapRow(rs));
                }
            }
            return loans;
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire les emprunts", e);
        }
    }

    private int count(Connection cnx, String sql, int param) {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DaoException("Impossible de compter les emprunts", e);
        }
    }

    private Loan mapRow(ResultSet rs) throws SQLException {
        Student student = new Student(
                rs.getInt("student_id"),
                rs.getString("student_number"),
                rs.getString("last_name"),
                rs.getString("first_name"),
                rs.getString("email"),
                rs.getString("program"),
                rs.getString("level"));
        // La catégorie et l'auteur du livre ne sont pas chargés ici (inutiles pour un emprunt)
        Book book = new Book(
                rs.getInt("book_id"),
                rs.getString("isbn"),
                rs.getString("title"),
                rs.getInt("publication_year"),
                rs.getString("publisher"),
                rs.getInt("page_count"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies"),
                null,
                null);
        return new Loan(
                rs.getInt("id"),
                student,
                book,
                rs.getObject("loan_date", LocalDate.class),
                rs.getObject("due_date", LocalDate.class),
                rs.getObject("return_date", LocalDate.class),   // null si le livre n'est pas rendu
                rs.getInt("penalty"));
    }

    private String messageFor(SQLException e, String defaultMessage) {
        if ("23503".equals(e.getSQLState())) {
            return defaultMessage + " : étudiant ou livre inexistant";
        }
        return defaultMessage;
    }
}