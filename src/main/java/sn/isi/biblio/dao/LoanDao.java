package sn.isi.biblio.dao;

import sn.isi.biblio.model.Loan;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanDao extends GenericDao<Loan, Integer> {

    // Listes (Module 4 point 3 et Module 5 point 5)
    List<Loan> findByStudentId(int studentId);
    List<Loan> findActive();
    List<Loan> findOverdue();

    // Méthodes de la transaction : elles reçoivent la Connection du service
    // (pas de commit, pas de fermeture : c'est le service qui décide)
    Loan save(Connection cnx, Loan loan);
    Optional<Loan> findById(Connection cnx, int loanId);
    boolean markReturned(Connection cnx, int loanId, LocalDate returnDate, int penalty);

    // Pour les règles métier de l'emprunt
    int countActiveByStudent(Connection cnx, int studentId);
    int countOverdueByStudent(Connection cnx, int studentId);
}