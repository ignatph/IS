package ru.itmo.labwork.dao;

import ru.itmo.labwork.model.AppUser;
import ru.itmo.labwork.model.ImportOperation;
import javax.ejb.*;
import javax.persistence.*;
import java.util.List;

@Stateless
public class ImportOperationDao {
    @PersistenceContext(unitName = "labworkPU") private EntityManager em;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public long start(String login) {
        ImportOperation op = new ImportOperation(login);
        em.persist(op);
        em.flush();
        return op.getId();
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void fail(long id, String message) {
        em.find(ImportOperation.class, id).fail(message);
    }

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public void succeed(long id, int count) {
        em.find(ImportOperation.class, id).succeed(count);
    }

    public List<ImportOperation> history(String login) {
        AppUser user = em.find(AppUser.class, login);
        if (user.getRole() == AppUser.Role.ADMIN) {
            return em.createQuery("SELECT op FROM ImportOperation op ORDER BY op.id DESC", ImportOperation.class)
                    .getResultList();
        }
        return em.createQuery("SELECT op FROM ImportOperation op WHERE op.login = :login ORDER BY op.id DESC",
                        ImportOperation.class)
                .setParameter("login", login)
                .getResultList();
    }
}
