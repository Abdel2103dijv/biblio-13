package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookDaoImpl implements BookDao {

    // Une seule requête avec JOIN : le livre, sa catégorie et son auteur
    private static final String SELECT_JOIN =
            "SELECT b.id, b.isbn, b.title, b.publication_year, b.publisher, b.page_count, "
                    + "b.total_copies, b.available_copies, "
                    + "c.id AS category_id, c.label AS category_label, "
                    + "a.id AS author_id, a.last_name, a.first_name, a.nationality "
                    + "FROM book b "
                    + "JOIN category c ON c.id = b.category_id "
                    + "JOIN author a ON a.id = b.author_id";

    @Override
    public Book save(Book book) {
        String sql = "INSERT INTO book (isbn, title, publication_year, publisher, page_count, "
                + "total_copies, available_copies, category_id, author_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            setNullableInt(ps, 3, book.getPublicationYear());
            ps.setString(4, book.getPublisher());
            setNullableInt(ps, 5, book.getPageCount());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getAvailableCopies());
            ps.setInt(8, book.getCategory().getId());
            ps.setInt(9, book.getAuthor().getId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    book.setId(keys.getInt("id"));
                }
            }
            return book;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible d'ajouter le livre"), e);
        }
    }

    @Override
    public Optional<Book> findById(Integer id) {
        List<Book> result = queryList(" WHERE b.id = ?", id);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        List<Book> result = queryList(" WHERE b.isbn = ?", isbn);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    @Override
    public List<Book> findAll() {
        return queryList(" ORDER BY b.title");
    }

    @Override
    public List<Book> findByTitle(String keyword) {
        return queryList(" WHERE LOWER(b.title) LIKE LOWER(?) ORDER BY b.title",
                "%" + keyword + "%");
    }

    @Override
    public List<Book> findByAuthorName(String keyword) {
        String pattern = "%" + keyword + "%";
        return queryList(" WHERE LOWER(a.last_name) LIKE LOWER(?) OR LOWER(a.first_name) LIKE LOWER(?)"
                + " ORDER BY b.title", pattern, pattern);
    }

    @Override
    public List<Book> findByCategoryLabel(String keyword) {
        return queryList(" WHERE LOWER(c.label) LIKE LOWER(?) ORDER BY b.title",
                "%" + keyword + "%");
    }

    @Override
    public List<Book> findByAuthorId(int authorId) {
        return queryList(" WHERE b.author_id = ? ORDER BY b.title", authorId);
    }

    @Override
    public List<Book> findByCategoryId(int categoryId) {
        return queryList(" WHERE b.category_id = ? ORDER BY b.title", categoryId);
    }

    @Override
    public List<Book> findPage(int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int offset = (safePage - 1) * pageSize;
        return queryList(" ORDER BY b.title, b.id LIMIT ? OFFSET ?", pageSize, offset);
    }

    @Override
    public int countAll() {
        return count("SELECT COUNT(*) FROM book");
    }

    @Override
    public int countActiveLoans(int bookId) {
        return count("SELECT COUNT(*) FROM loan WHERE book_id = ? AND return_date IS NULL", bookId);
    }

    @Override
    public boolean update(Book book) {
        // Le stock disponible suit la variation du stock total (ex. +2 exemplaires => +2 disponibles).
        // Si on descend sous le nombre d'exemplaires empruntés, le CHECK de la base refuse.
        String sql = "UPDATE book SET isbn = ?, title = ?, publication_year = ?, publisher = ?, "
                + "page_count = ?, available_copies = available_copies + (? - total_copies), "
                + "total_copies = ?, category_id = ?, author_id = ? WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            setNullableInt(ps, 3, book.getPublicationYear());
            ps.setString(4, book.getPublisher());
            setNullableInt(ps, 5, book.getPageCount());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getTotalCopies());
            ps.setInt(8, book.getCategory().getId());
            ps.setInt(9, book.getAuthor().getId());
            ps.setInt(10, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible de modifier le livre"), e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        String sql = "DELETE FROM book WHERE id = ?";
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException(messageFor(e, "Impossible de supprimer le livre"), e);
        }
    }

    // Reçoit la Connection du service : ne la ferme pas, ne fait pas de commit
    @Override
    public boolean decrementAvailableCopies(Connection cnx, int bookId) {
        String sql = "UPDATE book SET available_copies = available_copies - 1 "
                + "WHERE id = ? AND available_copies > 0";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Impossible de décrémenter le stock du livre " + bookId, e);
        }
    }

    @Override
    public boolean incrementAvailableCopies(Connection cnx, int bookId) {
        String sql = "UPDATE book SET available_copies = available_copies + 1 "
                + "WHERE id = ? AND available_copies < total_copies";
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Impossible de réincrémenter le stock du livre " + bookId, e);
        }
    }

    // ----------------------------------------------------------------- utilitaires

    // Exécute SELECT_JOIN + une fin de requête (WHERE / ORDER BY), avec des paramètres '?'
    private List<Book> queryList(String suffix, Object... params) {
        String sql = SELECT_JOIN + suffix;
        List<Book> books = new ArrayList<>();
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(mapRow(rs));
                }
            }
            return books;
        } catch (SQLException e) {
            throw new DaoException("Impossible de lire les livres", e);
        }
    }

    private int count(String sql, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DaoException("Impossible de compter les livres", e);
        }
    }

    // Une valeur <= 0 est enregistrée comme NULL (année ou nombre de pages non renseigné)
    private void setNullableInt(PreparedStatement ps, int index, int value) throws SQLException {
        if (value > 0) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Category category = new Category(rs.getInt("category_id"), rs.getString("category_label"));
        Author author = new Author(
                rs.getInt("author_id"),
                rs.getString("last_name"),
                rs.getString("first_name"),
                rs.getString("nationality"));
        return new Book(
                rs.getInt("id"),
                rs.getString("isbn"),
                rs.getString("title"),
                rs.getInt("publication_year"),
                rs.getString("publisher"),
                rs.getInt("page_count"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies"),
                category,
                author);
    }

    private String messageFor(SQLException e, String defaultMessage) {
        String state = e.getSQLState();
        if ("23505".equals(state)) {
            return defaultMessage + " : ISBN déjà utilisé";
        }
        if ("23514".equals(state)) {
            return defaultMessage + " : valeurs invalides (pages, nombre d'exemplaires)";
        }
        if ("23503".equals(state)) {
            return defaultMessage + " : catégorie ou auteur inexistant, ou livre déjà emprunté";
        }
        return defaultMessage;
    }
}