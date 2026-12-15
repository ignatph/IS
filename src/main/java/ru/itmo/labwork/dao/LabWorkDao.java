package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.LabWork;
import ru.itmo.labwork.model.Discipline;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.util.List;

@Stateless
public class LabWorkDao {

    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    public void lockWrites() {
        em.createNativeQuery("DO $$ BEGIN PERFORM pg_advisory_xact_lock(96900705); END $$")
                .executeUpdate();
    }

    public List<Discipline> disciplinesNamed(String name) {
        return em.createQuery("SELECT d FROM Discipline d WHERE LOWER(TRIM(d.name)) = LOWER(:name)", Discipline.class)
                .setParameter("name", name.trim()).setMaxResults(2).getResultList();
    }

    public boolean nameTaken(String name, Integer disciplineId, Integer exceptId) {
        return em.createQuery("SELECT COUNT(l) FROM LabWork l WHERE l.discipline.id = :disc "
                + "AND LOWER(TRIM(l.name)) = LOWER(:name) AND l.id <> :exceptId", Long.class)
                .setParameter("disc", disciplineId).setParameter("name", name.trim())
                .setParameter("exceptId", exceptId == null ? 0 : exceptId).getSingleResult() > 0;
    }

    public boolean hasDuplicateNames(Integer disciplineId) {
        return !em.createNativeQuery("SELECT 1 FROM lab_work WHERE discipline_id = ?1 "
                + "GROUP BY lower(trim(name)) HAVING count(*) > 1")
                .setParameter(1, disciplineId).setMaxResults(1).getResultList().isEmpty();
    }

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
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.name)) > 0";
            } else if ("description".equals(col)) {
                jpql += " AND l.description IS NOT NULL AND LOCATE(LOWER(:fv), LOWER(l.description)) > 0";
            } else if ("difficulty".equals(col)) {
                jpql += " AND l.difficulty IN :difficulties";
            } else if ("discipline".equals(col)) {
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.discipline.name)) > 0";
            } else if ("author".equals(col)) {
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.author.name)) > 0";
            }
        }
        TypedQuery<Long> q = em.createQuery(jpql, Long.class);
        if (jpql.contains(":fv")) {
            q.setParameter("fv", val.trim());
        }
        if (jpql.contains(":difficulties")) q.setParameter("difficulties", matchingDifficulties(val));
        return q.getSingleResult();
    }

    public List<LabWork> page(int from, int size, String col, String val, String sort, boolean asc) {
        String jpql = "SELECT l FROM LabWork l WHERE 1=1";
        if (col != null && val != null && !val.trim().isEmpty()) {
            if ("name".equals(col)) {
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.name)) > 0";
            } else if ("description".equals(col)) {
                jpql += " AND l.description IS NOT NULL AND LOCATE(LOWER(:fv), LOWER(l.description)) > 0";
            } else if ("difficulty".equals(col)) {
                jpql += " AND l.difficulty IN :difficulties";
            } else if ("discipline".equals(col)) {
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.discipline.name)) > 0";
            } else if ("author".equals(col)) {
                jpql += " AND LOCATE(LOWER(:fv), LOWER(l.author.name)) > 0";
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
        jpql += ", l.id ASC";
        TypedQuery<LabWork> q = em.createQuery(jpql, LabWork.class);
        if (jpql.contains(":fv")) {
            q.setParameter("fv", val.trim());
        }
        if (jpql.contains(":difficulties")) q.setParameter("difficulties", matchingDifficulties(val));
        q.setFirstResult(from);
        q.setMaxResults(size);
        return q.getResultList();
    }
    private java.util.List<ru.itmo.labwork.model.Difficulty> matchingDifficulties(String value) {
        java.util.List<ru.itmo.labwork.model.Difficulty> result = new java.util.ArrayList<>();
        for (ru.itmo.labwork.model.Difficulty d : ru.itmo.labwork.model.Difficulty.values())
            if (d.name().toLowerCase(java.util.Locale.ROOT).contains(value.trim().toLowerCase(java.util.Locale.ROOT))) result.add(d);
        if (result.isEmpty()) result.add(null);
        return result;
    }
}
