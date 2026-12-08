package sn.isi.biblio.dao;

import sn.isi.biblio.model.Category;

import java.util.Map;
import java.util.Optional;

public interface CategoryDao extends GenericDao<Category, Integer> {

    Optional<Category> findByLabel(String label);

    // Chaque catégorie avec son nombre de livres (Module 1, point 2)
    Map<Category, Integer> findAllWithBookCount();

    // Sert à refuser la suppression d'une catégorie qui contient des livres (Module 1, point 3)
    int countBooks(int categoryId);
}