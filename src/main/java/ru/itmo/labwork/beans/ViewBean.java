package ru.itmo.labwork.beans;

import ru.itmo.labwork.model.LabWork;
import ru.itmo.labwork.service.LabWorkService;

import javax.ejb.EJB;
import javax.faces.view.ViewScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import java.io.Serializable;

@Named("viewBean")
@ViewScoped
public class ViewBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private LabWorkService service;

    private Integer id;
    private LabWork labWork;

    private boolean missing;
    public boolean isMissing() { return missing; }
    public void refresh() { load(); }
    public void load() {
        if (id != null) {
            labWork = service.find(id);
            missing = labWork == null;
            if (missing) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Объект не найден", null));
            }
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LabWork getLabWork() {
        return labWork;
    }
}
