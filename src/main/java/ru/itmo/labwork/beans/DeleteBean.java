package ru.itmo.labwork.beans;

import ru.itmo.labwork.model.LabWork;
import ru.itmo.labwork.service.LabWorkService;
import javax.ejb.EJB;
import javax.annotation.PostConstruct;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;

@Named("deleteBean")
@ViewScoped
public class DeleteBean implements Serializable {
    @EJB private LabWorkService service;
    private Integer id;
    private LabWork labWork;
    private int seen;
    private String deletedText = "";

    @PostConstruct
    public void init() { seen = service.deletionCount(); }

    public void checkDeletions() {
        try {
            java.util.List<LabWork> works = service.deletionsSince(seen);
            for (LabWork work : works) deletedText += backup(work);
            seen += works.size();
        } catch (Exception e) { error("Не удалось проверить удаления. Повторите обновление."); }
    }

    public int getSeen() { return seen; }
    public String getDeletedText() { return deletedText; }

    private String backup(LabWork w) {
        ru.itmo.labwork.model.Person p = w.getAuthor();
        ru.itmo.labwork.model.Discipline d = w.getDiscipline();
        ru.itmo.labwork.model.Location loc = p.getLocation();
        return "Удалена работа №" + w.getId() + ": " + w.getName()
            + "\nДата создания: " + w.getCreationDate()
            + "\nОписание: " + w.getDescription()
            + "\nКоординаты: " + w.getCoordinates()
            + "\nСложность: " + w.getDifficulty()
            + "\nМинимальный балл: " + w.getMinimalPoint()
            + "\nМинимум личных качеств: " + w.getPersonalQualitiesMinimum()
            + "\nМаксимум личных качеств: " + w.getPersonalQualitiesMaximum()
            + "\nДисциплина: " + d.getId() + ", " + d.getName()
            + "\nЧасы самостоятельной работы: " + d.getSelfStudyHours()
            + "\nАвтор: " + p.getId() + ", " + p.getName()
            + "\nЦвет глаз: " + p.getEyeColor() + ", цвет волос: " + p.getHairColor()
            + "\nРост: " + p.getHeight() + ", страна: " + p.getNationality()
            + "\nЛокация: " + (loc == null ? "не задана" : loc.toString());
    }
    public void load() {
        if (id == null) { error("Укажите ID работы."); return; }
        labWork = service.find(id);
        if (labWork == null) error("Работа уже удалена или не существует. Вернитесь к списку.");
    }
    public String delete() {
        try {
            if (labWork == null) throw new IllegalArgumentException("Работа не загружена.");
            LabWork deleted = service.delete(labWork.getId(), labWork.getVersion());
            service.rememberDeletion(deleted);
            return "/index.xhtml?faces-redirect=true";
        } catch (Exception e) { error(LabWorkService.errorMessage(e)); return null; }
    }
    private void error(String text) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, text, null));
    }
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public LabWork getLabWork() { return labWork; }
}
