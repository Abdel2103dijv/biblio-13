package sn.isi.biblio;

import sn.isi.biblio.dao.StatisticsDao;
import sn.isi.biblio.dao.StatisticsDaoImpl;

public class Main {
    public static void main(String[] args) {
        StatisticsDao stats = new StatisticsDaoImpl();

        System.out.println("=== Les 5 livres les plus empruntés ===");
        int rank = 1;
        for (StatisticsDao.StatEntry e : stats.topBorrowedBooks(5)) {
            System.out.println(rank++ + ". " + e.label() + " : " + e.value() + " emprunt(s)");
        }

        System.out.println("=== Emprunts par catégorie ===");
        stats.loansByCategory().forEach(e ->
                System.out.println(e.label() + " : " + e.value() + " emprunt(s)"));

        System.out.println("=== Les 5 étudiants les plus actifs ===");
        rank = 1;
        for (StatisticsDao.StatEntry e : stats.topActiveStudents(5)) {
            System.out.println(rank++ + ". " + e.label() + " : " + e.value() + " emprunt(s)");
        }

        StatisticsDao.Occupancy o = stats.occupancyRate();
        System.out.println("=== Taux d'occupation du fonds ===");
        System.out.println(o.borrowedCopies() + " exemplaire(s) empruntés sur " + o.totalCopies()
                + " = " + o.ratePercent() + " %");
    }
}