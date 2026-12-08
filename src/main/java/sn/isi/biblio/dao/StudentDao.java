package sn.isi.biblio.dao;

import sn.isi.biblio.model.Student;

import java.util.List;
import java.util.Optional;

public interface StudentDao extends GenericDao<Student, Integer> {

    // Recherche exacte par matricule (Module 4, point 2)
    Optional<Student> findByStudentNumber(String studentNumber);

    // Recherche partielle, insensible à la casse, sur le nom ou le prénom (Module 4, point 2)
    List<Student> findByName(String keyword);
}