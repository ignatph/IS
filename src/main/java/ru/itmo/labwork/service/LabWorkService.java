package ru.itmo.labwork.service;

import ru.itmo.labwork.dao.AuxiliaryDao;
import ru.itmo.labwork.dao.LabWorkDao;
import ru.itmo.labwork.dao.SpecialDao;
import ru.itmo.labwork.model.*;

import javax.ejb.EJB;
import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.OptimisticLockException;
import javax.persistence.PersistenceContext;
import java.util.List;
import java.util.Objects;
import javax.persistence.LockModeType;

@Stateless
public class LabWorkService {

    private static final List<LabWork> deletedWorks = new java.util.ArrayList<>();

    public void rememberDeletion(LabWork work) {
        synchronized (deletedWorks) { deletedWorks.add(work); }
    }

    public int deletionCount() {
        synchronized (deletedWorks) { return deletedWorks.size(); }
    }

    public List<LabWork> deletionsSince(int index) {
        synchronized (deletedWorks) {
            return new java.util.ArrayList<>(deletedWorks.subList(index, deletedWorks.size()));
        }
    }


    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    @EJB
    private LabWorkDao dao;

    @EJB
    private AuxiliaryDao aux;

    @EJB
    private SpecialDao special;

    public List<Location> allLocations() { return aux.allLocations(); }
    public Location findLocation(Integer id) { return aux.findLocation(id); }
    public List<Coordinates> freeCoordinates(Integer id) { return aux.freeCoordinates(id); }
    public Coordinates findCoordinates(Integer id) { return aux.findCoordinates(id); }

    public static String errorMessage(Exception error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof OptimisticLockException) {
                return "Данные уже изменились. Откройте форму заново и повторите изменения.";
            }
            if (t instanceof IllegalArgumentException) return t.getMessage();
        }
        return "Не удалось выполнить операцию. Проверьте поля и обновите страницу.";
    }

    public LabWork find(Integer id) {
        return dao.find(id);
    }

    public void createImported(LabWork lw) {
        dao.lockWrites();
        check(lw);
        Discipline incoming = lw.getDiscipline();
        Discipline existing = findDisciplineByName(incoming.getName());
        if (existing != null) {
            if (!Objects.equals(existing.getSelfStudyHours(), incoming.getSelfStudyHours())) {
                throw new IllegalArgumentException("Для этой дисциплины указано другое количество часов.");
            }
            lw.setDiscipline(existing);
        }
        insert(lw);
    }

    public void create(LabWork lw) {
        dao.lockWrites();
        if (lw.getCoordinates() != null && lw.getCoordinates().getId() != null) {
            Coordinates c = em.find(Coordinates.class, lw.getCoordinates().getId());
            if (c == null) throw new IllegalArgumentException("Координаты не найдены");
            lw.setCoordinates(c);
        }
        if (lw.getDiscipline() != null && lw.getDiscipline().getId() != null) {
            Discipline d = em.find(Discipline.class, lw.getDiscipline().getId());
            if (d == null) throw new IllegalArgumentException("Дисциплина не найдена");
            lw.setDiscipline(d);
        }
        if (lw.getAuthor() != null && lw.getAuthor().getId() != null) {
            Person a = em.find(Person.class, lw.getAuthor().getId());
            if (a == null) throw new IllegalArgumentException("Автор не найден");
            lw.setAuthor(a);
        } else if (lw.getAuthor() != null && lw.getAuthor().getLocation() != null
                && lw.getAuthor().getLocation().getId() != null) {
            Location loc = em.find(Location.class, lw.getAuthor().getLocation().getId());
            if (loc == null) throw new IllegalArgumentException("Локация не найдена");
            lw.getAuthor().setLocation(loc);
        }
        check(lw);
        checkDiscipline(lw.getDiscipline());
        insert(lw);
    }

    private void insert(LabWork lw) {
        checkWorkName(lw);
        dao.create(lw);
        em.flush();
    }

    private Discipline findDisciplineByName(String name) {
        List<Discipline> matches = dao.disciplinesNamed(name);
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Найдено несколько дисциплин с таким названием.");
        }
        return matches.isEmpty() ? null : matches.get(0);
    }

    private void checkDiscipline(Discipline discipline) {
        Discipline other = findDisciplineByName(discipline.getName());
        if (other != null && !other.getId().equals(discipline.getId())) {
            throw new IllegalArgumentException("Дисциплина уже существует. Выберите её из списка.");
        }
    }

    private void checkWorkName(LabWork lw) {
        Integer disciplineId = lw.getDiscipline().getId();
        if (disciplineId != null && dao.nameTaken(lw.getName(), disciplineId, lw.getId())) {
            throw new IllegalArgumentException("Работа с таким названием уже есть в дисциплине.");
        }
    }

    private LabWork current(Integer id, long expectedVersion) {
        LabWork work = dao.find(id);
        if (work == null) throw new IllegalArgumentException("Работа уже удалена. Вернитесь к списку.");
        if (work.getVersion() != expectedVersion)
            throw new IllegalArgumentException("Данные уже изменились. Откройте форму заново.");
        return work;
    }

    public LabWork update(LabWork lw) {
        dao.lockWrites();
        current(lw.getId(), lw.getVersion());
        check(lw);
        checkDiscipline(lw.getDiscipline());
        checkWorkName(lw);
        LabWork updated = dao.update(lw);
        em.lock(updated, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        return updated;
    }

    public LabWork delete(Integer id, long expectedVersion) {
        dao.lockWrites();
        LabWork lw = current(id, expectedVersion);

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
        em.flush();
        return lw;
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
        dao.lockWrites();
        return special.lowerDiff(id, steps);
    }

    public void addHardest(Integer discId) {
        dao.lockWrites();
        special.addHardest(discId);
        if (dao.hasDuplicateNames(discId))
            throw new IllegalArgumentException("Перенос создаст одинаковые названия работ в дисциплине.");
    }

    private void check(LabWork lw) {
        if (lw.getName() == null || lw.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("name пустой");
        }
        if (lw.getCoordinates() == null || lw.getCoordinates().getX() == null
                || lw.getCoordinates().getY() == null || !Float.isFinite(lw.getCoordinates().getY())) {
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
        lw.setName(lw.getName().trim());
        lw.getDiscipline().setName(lw.getDiscipline().getName().trim());
        if (!Double.isFinite(lw.getMinimalPoint()) || lw.getMinimalPoint() <= 0) {
            throw new IllegalArgumentException("minimalPoint > 0");
        }
        Float minimum = lw.getPersonalQualitiesMinimum();
        if (minimum != null && (!Float.isFinite(minimum) || minimum <= 0)) {
            throw new IllegalArgumentException("pqMin > 0 или null");
        }
        if (!Double.isFinite(lw.getPersonalQualitiesMaximum()) || lw.getPersonalQualitiesMaximum() <= 0) {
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
        if (!Double.isFinite(lw.getAuthor().getHeight()) || lw.getAuthor().getHeight() <= 0) {
            throw new IllegalArgumentException("height > 0");
        }
        if (lw.getAuthor().getLocation() != null) {
            Location loc = lw.getAuthor().getLocation();
            if (loc.getX() == null || loc.getY() == null || loc.getZ() == null
                    || !Float.isFinite(loc.getX()) || !Double.isFinite(loc.getY()) || !Double.isFinite(loc.getZ())) {
                throw new IllegalArgumentException("location: нужны x,y,z");
            }
        }
    }
}
