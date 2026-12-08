package sn.isi.biblio.dao;

import sn.isi.biblio.model.Book;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface BookDao extends GenericDao<Book, Integer> {

    // Recherches (Module 3, point 4)
    Optional<Book> findByIsbn(String isbn);
    List<Book> findByTitle(String keyword);
    List<Book> findByAuthorName(String keyword);
    List<Book> findByCategoryLabel(String keyword);

    // Listes liées (Module 2 point 3 : livres d'un auteur ; Module 1 : livres d'une catégorie)
    List<Book> findByAuthorId(int authorId);
    List<Book> findByCategoryId(int categoryId);

    // Pagination LIMIT / OFFSET (facultatif)
    List<Book> findPage(int page, int pageSize);
    int countAll();

    // Sert à refuser la suppression d'un livre dont un emprunt est en cours
    int countActiveLoans(int bookId);

    // Utilisées dans la transaction d'emprunt et de retour : elles reçoivent la Connection
    // du service au lieu d'en ouvrir une, donc elles font partie de la même transaction.
    boolean decrementAvailableCopies(Connection cnx, int bookId);
    boolean incrementAvailableCopies(Connection cnx, int bookId);
}