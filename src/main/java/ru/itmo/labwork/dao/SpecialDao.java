package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.LabWork;

import javax.ejb.Stateless;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;

@Stateless
public class SpecialDao {

    @PersistenceContext(unitName = "labworkPU")
    private EntityManager em;

    @SuppressWarnings("unchecked")
    public List<LabWork> byName(String part) {
        List<Number> ids = em.createNativeQuery("SELECT id FROM labs_by_name(?1)")
                .setParameter(1, part)
                .getResultList();
        return byIds(ids);
    }

    @SuppressWarnings("unchecked")
    public List<LabWork> byDesc(String start) {
        List<Number> ids = em.createNativeQuery("SELECT id FROM labs_by_desc(?1)")
                .setParameter(1, start)
                .getResultList();
        return byIds(ids);
    }

    @SuppressWarnings("unchecked")
    public List<Float> uniqPqMin() {
        List<Number> vals = em.createNativeQuery("SELECT value FROM uniq_pqmin()")
                .getResultList();
        List<Float> res = new ArrayList<>();
        for (Number v : vals) {
            if (v != null) {
                res.add(v.floatValue());
            }
        }
        return res;
    }

    public String lowerDiff(Integer id, int steps) {
        Object res = em.createNativeQuery("SELECT lower_diff(?1, ?2)")
                .setParameter(1, id)
                .setParameter(2, steps)
                .getSingleResult();
        invalidateLabWorkCache();
        return res != null ? res.toString() : null;
    }

    public void addHardest(Integer discId) {
        em.createNativeQuery("SELECT add_hardest(?1)")
                .setParameter(1, discId)
                .getResultList();
        invalidateLabWorkCache();
    }

    /** native SQL обходит JPA — без этого список показывает старый difficulty */
    private void invalidateLabWorkCache() {
        em.clear();
        em.getEntityManagerFactory().getCache().evict(LabWork.class);
    }

    private List<LabWork> byIds(List<Number> ids) {
        List<LabWork> res = new ArrayList<>();
        for (Number id : ids) {
            LabWork lw = em.find(LabWork.class, id.intValue());
            if (lw != null) {
                res.add(lw);
            }
        }
        return res;
    }
}
