package ru.itmo.labwork.service;

import ru.itmo.labwork.dao.ImportOperationDao;
import ru.itmo.labwork.model.LabWork;
import javax.ejb.*;
import javax.json.JsonArray;

@Stateless
public class ImportTransactionService {
    @EJB private LabWorkService works;
    @EJB private ImportOperationDao history;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void save(long id, JsonArray rows) {
        for (int i = 0; i < rows.size(); i++) {
            try {
                LabWork work = ImportParser.map(rows.get(i));
                works.createImported(work);
            } catch (Exception e) {
                throw new IllegalArgumentException("Запись №" + (i + 1) + ". " + LabWorkService.errorMessage(e), e);
            }
        }
        history.succeed(id, rows.size());
    }
}
