package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentDaoImpl implements StudentDao {

    private static final String SELECT_ALL =
            "SELECT id, student_number, last_name, first_name, email, program, level FROM student";

    @Override
    public Student save(Student student) {
        String sql = "INSERT INTO student (student_number, last_name, first_name, email, program, level) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, student.getStudentNumber());
            ps.setString(2, student.getLastName());
            ps.setString(3, student.getFirstName());
            ps.setString(4, student.getEmail());
            ps.setString(5, student.getProgram());
            ps.setString(6, student.getLevel());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getInt("id"));
                }
            }
            return student;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible d'ajouter l'étudiant"), e);
        }
    }

    @Override
    public Optional<Student> findById(Integer id) {
        String sql = SELECT_ALL + " WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire l'étudiant " + id, e);
        }
    }

    @Override
    public Optional<Student> findByStudentNumber(String studentNumber) {
        String sql = SELECT_ALL + " WHERE student_number = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, studentNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Impossible de rechercher l'étudiant par matricule", e);
        }
    }

    @Override
    public List<Student> findAll() {
        String sql = SELECT_ALL + " ORDER BY last_name, first_name";
        List<Student> students = new ArrayList<>();
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                students.add(mapRow(rs));
            }
            return students;
        } catch (SQLException e) {
            throw new DaoException("Impossible de lister les étudiants", e);
        }
    }

    @Override
    public List<Student> findByName(String keyword) {
        String sql = SELECT_ALL
                + " WHERE LOWER(last_name) LIKE LOWER(?) OR LOWER(first_name) LIKE LOWER(?)"
                + " ORDER BY last_name, first_name";
        List<Student> students = new ArrayList<>();
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            String pattern = "%" + keyword + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    students.add(mapRow(rs));
                }
            }
            return students;
        } catch (SQLException e) {
            throw new DaoException("Impossible de rechercher les étudiants", e);
        }
    }

    @Override
    public boolean update(Student student) {
        String sql = "UPDATE student SET student_number = ?, last_name = ?, first_name = ?, "
                + "email = ?, program = ?, level = ? WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, student.getStudentNumber());
            ps.setString(2, student.getLastName());
            ps.setString(3, student.getFirstName());
            ps.setString(4, student.getEmail());
            ps.setString(5, student.getProgram());
            ps.setString(6, student.getLevel());
            ps.setInt(7, student.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible de modifier l'étudiant"), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM student WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible de supprimer l'étudiant"), e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        return new Student(
                rs.getInt("id"),
                rs.getString("student_number"),
                rs.getString("last_name"),
                rs.getString("first_name"),
                rs.getString("email"),
                rs.getString("program"),
                rs.getString("level"));
    }

    // Traduit les violations de contraintes PostgreSQL en messages lisibles
    private String messageFor(SQLException e, String defaultMessage) {
        String state = e.getSQLState();
        if ("23505".equals(state)) {
            return defaultMessage + " : matricule ou email déjà utilisé";
        }
        if ("23514".equals(state)) {
            return defaultMessage + " : niveau invalide (L1, L2, L3, M1 ou M2)";
        }
        if ("23503".equals(state)) {
            return defaultMessage + " : l'étudiant a des emprunts enregistrés";
        }
        return defaultMessage;
    }
}