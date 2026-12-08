package sn.isi.biblio.dao;

import java.util.List;

public interface StatisticsDao {

    // Un libellé et un nombre : suffit pour les 3 classements
    record StatEntry(String label, long value) { }

    // Taux d'occupation du fonds
    record Occupancy(long borrowedCopies, long totalCopies, double ratePercent) { }

    List<StatEntry> topBorrowedBooks(int limit);          // les livres les plus empruntés
    List<StatEntry> loansByCategory();                    // nombre d'emprunts par catégorie
    List<StatEntry> topActiveStudents(int limit);         // les étudiants les plus actifs
    Occupancy occupancyRate();                            // exemplaires empruntés / total
}