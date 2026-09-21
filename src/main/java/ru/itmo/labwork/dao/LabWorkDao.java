package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.LabWork;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.List;

@Stateless
public class LabWorkDao {

    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    public LabWork find(Integer id) {
        return em.find(LabWork.class, id);
    }

    public void create(LabWork labWork) {
        em.persist(labWork);
    }

    public LabWork update(LabWork labWork) {
        return em.merge(labWork);
    }

    public long count(String col, String val) {
        String jpql = "SELECT COUNT(l) FROM LabWork l WHERE 1=1";
        if (col != null && val != null && !val.trim().isEmpty()) {
            if ("name".equals(col)) {
                jpql += " AND LOWER(l.name) LIKE LOWER(:fv)";
            } else if ("description".equals(col)) {
                jpql += " AND l.description IS NOT NULL AND LOWER(l.description) LIKE LOWER(:fv)";
            } else if ("discipline".equals(col)) {
                jpql += " AND LOWER(l.discipline.name) LIKE LOWER(:fv)";
            } else if ("author".equals(col)) {
                jpql += " AND LOWER(l.author.name) LIKE LOWER(:fv)";
            }
        }
        TypedQuery<Long> q = em.createQuery(jpql, Long.class);
        if (jpql.contains(":fv")) {
            q.setParameter("fv", "%" + val.trim() + "%");
        }
        return q.getSingleResult();
    }

    public List<LabWork> page(int from, int size, String col, String val, String sort, boolean asc) {
        String jpql = "SELECT l FROM LabWork l WHERE 1=1";
        if (col != null && val != null && !val.trim().isEmpty()) {
            if ("name".equals(col)) {
                jpql += " AND LOWER(l.name) LIKE LOWER(:fv)";
            } else if ("description".equals(col)) {
                jpql += " AND l.description IS NOT NULL AND LOWER(l.description) LIKE LOWER(:fv)";
            } else if ("discipline".equals(col)) {
                jpql += " AND LOWER(l.discipline.name) LIKE LOWER(:fv)";
            } else if ("author".equals(col)) {
                jpql += " AND LOWER(l.author.name) LIKE LOWER(:fv)";
            }
        }
        String dir = asc ? "ASC" : "DESC";
        if ("name".equals(sort)) {
            jpql += " ORDER BY l.name " + dir;
        } else if ("description".equals(sort)) {
            jpql += " ORDER BY l.description " + dir;
        } else if ("difficulty".equals(sort)) {
            jpql += " ORDER BY l.difficulty " + dir;
        } else if ("discipline".equals(sort)) {
            jpql += " ORDER BY l.discipline.name " + dir;
        } else if ("author".equals(sort)) {
            jpql += " ORDER BY l.author.name " + dir;
        } else if ("minimalPoint".equals(sort)) {
            jpql += " ORDER BY l.minimalPoint " + dir;
        } else if ("creationDate".equals(sort)) {
            jpql += " ORDER BY l.creationDate " + dir;
        } else {
            jpql += " ORDER BY l.id " + dir;
        }
        TypedQuery<LabWork> q = em.createQuery(jpql, LabWork.class);
        if (jpql.contains(":fv")) {
            q.setParameter("fv", "%" + val.trim() + "%");
        }
        q.setFirstResult(from);
        q.setMaxResults(size);
        return q.getResultList();
    }
}
