package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.Discipline;
import ru.itmo.labwork.model.Person;
import ru.itmo.labwork.model.Location;
import ru.itmo.labwork.model.Coordinates;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;

@Stateless
public class AuxiliaryDao {

    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    public List<Discipline> allDiscs() {
        return em.createQuery("SELECT d FROM Discipline d ORDER BY d.name", Discipline.class)
                .getResultList();
    }

    public List<Person> allPersons() {
        return em.createQuery("SELECT p FROM Person p ORDER BY p.name", Person.class)
                .getResultList();
    }

    public Discipline findDisc(Integer id) {
        return em.find(Discipline.class, id);
    }

    public Person findPerson(Integer id) {
        return em.find(Person.class, id);
    }
    public List<Location> allLocations() {
        return em.createQuery("SELECT l FROM Location l ORDER BY l.id", Location.class).getResultList();
    }
    public Location findLocation(Integer id) { return em.find(Location.class, id); }
    public List<Coordinates> freeCoordinates(Integer currentId) {
        return em.createQuery("SELECT c FROM Coordinates c WHERE c.id = :current OR NOT EXISTS (SELECT l.id FROM LabWork l WHERE l.coordinates = c) ORDER BY c.id", Coordinates.class)
            .setParameter("current", currentId).getResultList();
    }
    public Coordinates findCoordinates(Integer id) { return em.find(Coordinates.class, id); }
}
