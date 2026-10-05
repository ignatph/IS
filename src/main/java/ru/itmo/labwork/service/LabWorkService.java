package ru.itmo.labwork.service;

import ru.itmo.labwork.dao.AuxiliaryDao;
import ru.itmo.labwork.dao.LabWorkDao;
import ru.itmo.labwork.dao.SpecialDao;
import ru.itmo.labwork.model.*;

import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;

@Stateless
public class LabWorkService {

    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    @EJB
    private LabWorkDao dao;

    @EJB
    private AuxiliaryDao aux;

    @EJB
    private SpecialDao special;

    public LabWork find(Integer id) {
        return dao.find(id);
    }

    public void create(LabWork lw) {
        check(lw);
        dao.create(lw);
    }

    public LabWork update(LabWork lw) {
        check(lw);
        return dao.update(lw);
    }

    public void delete(Integer id) {
        LabWork lw = dao.find(id);
        if (lw == null) {
            throw new IllegalArgumentException("нет объекта id=" + id);
        }

        Integer authorId = lw.getAuthor() != null ? lw.getAuthor().getId() : null;
        Integer locId = (lw.getAuthor() != null && lw.getAuthor().getLocation() != null)
                ? lw.getAuthor().getLocation().getId() : null;
        Integer discId = lw.getDiscipline() != null ? lw.getDiscipline().getId() : null;

        em.remove(lw);
        em.flush();

        if (authorId != null) {
            Long n = em.createQuery(
                    "SELECT COUNT(l) FROM LabWork l WHERE l.author.id = :aid", Long.class)
                    .setParameter("aid", authorId)
                    .getSingleResult();
            if (n == 0) {
                Person p = em.find(Person.class, authorId);
                if (p != null) {
                    em.remove(p);
                    em.flush();
                }
            }
        }
        if (locId != null) {
            Long n = em.createQuery(
                    "SELECT COUNT(p) FROM Person p WHERE p.location.id = :lid", Long.class)
                    .setParameter("lid", locId)
                    .getSingleResult();
            if (n == 0) {
                Location loc = em.find(Location.class, locId);
                if (loc != null) {
                    em.remove(loc);
                }
            }
        }
        if (discId != null) {
            Long n = em.createQuery(
                    "SELECT COUNT(l) FROM LabWork l WHERE l.discipline.id = :did", Long.class)
                    .setParameter("did", discId)
                    .getSingleResult();
            if (n == 0) {
                Discipline d = em.find(Discipline.class, discId);
                if (d != null) {
                    em.remove(d);
                }
            }
        }
    }

    public long count(String col, String val) {
        return dao.count(col, val);
    }

    public List<LabWork> page(int from, int size, String col, String val, String sort, boolean asc) {
        return dao.page(from, size, col, val, sort, asc);
    }

    public List<Discipline> allDiscs() {
        return aux.allDiscs();
    }

    public List<Person> allPersons() {
        return aux.allPersons();
    }

    public Discipline findDisc(Integer id) {
        return aux.findDisc(id);
    }

    public Person findPerson(Integer id) {
        return aux.findPerson(id);
    }

    public List<LabWork> byName(String part) {
        return special.byName(part);
    }

    public List<LabWork> byDesc(String start) {
        return special.byDesc(start);
    }

    public List<Float> uniqPqMin() {
        return special.uniqPqMin();
    }

    public String lowerDiff(Integer id, int steps) {
        return special.lowerDiff(id, steps);
    }

    public void addHardest(Integer discId) {
        special.addHardest(discId);
    }

    private void check(LabWork lw) {
        if (lw.getName() == null || lw.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("name пустой");
        }
        if (lw.getCoordinates() == null || lw.getCoordinates().getX() == null
                || lw.getCoordinates().getY() == null) {
            throw new IllegalArgumentException("нужны coordinates x,y");
        }
        if (lw.getDifficulty() == null) {
            throw new IllegalArgumentException("нужен difficulty");
        }
        if (lw.getDiscipline() == null
                || lw.getDiscipline().getName() == null
                || lw.getDiscipline().getName().trim().isEmpty()) {
            throw new IllegalArgumentException("нужна discipline");
        }
        if (lw.getMinimalPoint() <= 0) {
            throw new IllegalArgumentException("minimalPoint > 0");
        }
        if (lw.getPersonalQualitiesMinimum() != null && lw.getPersonalQualitiesMinimum() <= 0) {
            throw new IllegalArgumentException("pqMin > 0 или null");
        }
        if (lw.getPersonalQualitiesMaximum() <= 0) {
            throw new IllegalArgumentException("pqMax > 0");
        }
        if (lw.getAuthor() == null
                || lw.getAuthor().getName() == null
                || lw.getAuthor().getName().trim().isEmpty()) {
            throw new IllegalArgumentException("нужен author");
        }
        if (lw.getAuthor().getEyeColor() == null) {
            throw new IllegalArgumentException("нужен eyeColor");
        }
        if (lw.getAuthor().getHeight() <= 0) {
            throw new IllegalArgumentException("height > 0");
        }
        if (lw.getAuthor().getLocation() != null) {
            Location loc = lw.getAuthor().getLocation();
            if (loc.getX() == null || loc.getY() == null || loc.getZ() == null) {
                throw new IllegalArgumentException("location: нужны x,y,z");
            }
        }
    }
}
