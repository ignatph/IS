package ru.itmo.labwork.beans;

import ru.itmo.labwork.dao.ImportOperationDao;
import ru.itmo.labwork.model.ImportOperation;
import ru.itmo.labwork.service.ImportService;
import javax.ejb.EJB;
import javax.enterprise.context.RequestScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import javax.servlet.http.Part;
import java.util.List;

@Named
@RequestScoped
public class ImportBean {
    @EJB private ImportService imports;
    @EJB private ImportOperationDao operations;
    private Part file;
    private List<ImportOperation> history;

    private String login() {
        return (String) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("account");
    }

    public String upload() {
        String error = imports.upload(file, login());
        if (error == null) return "/history.xhtml?faces-redirect=true";
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Импорт отменён. " + error));
        return null;
    }

    public List<ImportOperation> getHistory() {
        if (history == null) history = operations.history(login());
        return history;
    }

    public Part getFile() { return file; }
    public void setFile(Part file) { this.file = file; }
}
