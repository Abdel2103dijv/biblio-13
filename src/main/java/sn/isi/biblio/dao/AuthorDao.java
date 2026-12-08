package sn.isi.biblio.dao;

import sn.isi.biblio.model.Author;

import java.util.List;

public interface AuthorDao extends GenericDao<Author, Integer> {

    // Recherche partielle, insensible à la casse, sur le nom ou le prénom (Module 2, point 2)
    List<Author> findByName(String keyword);

    // Sert à refuser la suppression d'un auteur qui a encore des livres
    int countBooks(int authorId);
}