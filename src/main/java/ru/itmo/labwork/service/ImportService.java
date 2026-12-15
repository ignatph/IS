package ru.itmo.labwork.service;

import ru.itmo.labwork.dao.ImportOperationDao;
import javax.ejb.*;
import javax.json.JsonArray;
import javax.servlet.http.Part;
import java.io.InputStream;

@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class ImportService {
    @EJB private ImportOperationDao history;
    @EJB private ImportTransactionService transaction;

    public String upload(Part file, String login) {
        long id = history.start(login);
        try {
            if (file.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("Файл больше 5 МБ.");
            JsonArray rows;
            try (InputStream input = file.getInputStream()) {
                rows = ImportParser.read(input);
            }
            transaction.save(id, rows);
            return null;
        } catch (Exception ex) {
            String message = LabWorkService.errorMessage(ex);
            history.fail(id, message);
            return message;
        }
    }
}
