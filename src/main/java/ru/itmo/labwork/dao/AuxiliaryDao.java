package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.Discipline;
import ru.itmo.labwork.model.Person;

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
}
