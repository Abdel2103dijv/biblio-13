package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.exception.DaoException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StatisticsDaoImpl implements StatisticsDao {

    @Override
    public List<StatEntry> topBorrowedBooks(int limit) {
        String sql = "SELECT b.title AS label, COUNT(l.id) AS total "
                + "FROM book b JOIN loan l ON l.book_id = b.id "
                + "GROUP BY b.id, b.title "
                + "ORDER BY total DESC, b.title "
                + "LIMIT ?";
        return queryEntries(sql, limit);
    }

    @Override
    public List<StatEntry> loansByCategory() {
        // LEFT JOIN : une catégorie sans emprunt apparaît quand même, avec 0
        String sql = "SELECT c.label AS label, COUNT(l.id) AS total "
                + "FROM category c "
                + "LEFT JOIN book b ON b.category_id = c.id "
                + "LEFT JOIN loan l ON l.book_id = b.id "
                + "GROUP BY c.id, c.label "
                + "ORDER BY total DESC, c.label";
        return queryEntries(sql);
    }

    @Override
    public List<StatEntry> topActiveStudents(int limit) {
        String sql = "SELECT CONCAT(s.last_name, ' ', s.first_name) AS label, COUNT(l.id) AS total "
                + "FROM student s JOIN loan l ON l.student_id = s.id "
                + "GROUP BY s.id, s.last_name, s.first_name "
                + "ORDER BY total DESC, s.last_name "
                + "LIMIT ?";
        return queryEntries(sql, limit);
    }

    @Override
    public Occupancy occupancyRate() {
        // Tout est calculé par la base : exemplaires empruntés, total, et pourcentage
        String sql = "SELECT COALESCE(SUM(total_copies - available_copies), 0) AS borrowed, "
                + "COALESCE(SUM(total_copies), 0) AS total, "
                + "COALESCE(ROUND(100.0 * SUM(total_copies - available_copies) "
                + "/ NULLIF(SUM(total_copies), 0), 2), 0) AS rate "
                + "FROM book";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new Occupancy(rs.getLong("borrowed"), rs.getLong("total"), rs.getDouble("rate"));
        } catch (SQLException e) {
            throw new DaoException("Impossible de calculer le taux d'occupation", e);
        }
    }

    // Exécute une requête qui renvoie (label, total) et l'enveloppe dans des StatEntry
    private List<StatEntry> queryEntries(String sql, Object... params) {
        List<StatEntry> entries = new ArrayList<>();
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new StatEntry(rs.getString("label"), rs.getLong("total")));
                }
            }
            return entries;
        } catch (SQLException e) {
            throw new DaoException("Impossible de calculer les statistiques", e);
        }
    }
}