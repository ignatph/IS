package ru.itmo.labwork.beans;

import ru.itmo.labwork.model.Discipline;
import ru.itmo.labwork.model.LabWork;
import ru.itmo.labwork.service.LabWorkService;

import javax.annotation.PostConstruct;
import javax.ejb.EJB;
import javax.enterprise.context.SessionScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.inject.Named;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

@Named("specialBean")
@SessionScoped
public class SpecialBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private LabWorkService service;

    private String namePart;
    private String descStart;
    private Integer lowerId;
    private int steps = 1;
    private Integer discId;

    private List<LabWork> byName = Collections.emptyList();
    private List<LabWork> byDesc = Collections.emptyList();
    private List<Float> pqMins = Collections.emptyList();
    private List<Discipline> discs = Collections.emptyList();
    private String info;

    @PostConstruct
    public void init() {
        discs = service.allDiscs();
    }

    public void findName() {
        try {
            byName = service.byName(namePart == null ? "" : namePart);
            info = "найдено: " + byName.size();
        } catch (Exception e) {
            err(e);
        }
    }

    public void findDesc() {
        try {
            byDesc = service.byDesc(descStart == null ? "" : descStart);
            info = "найдено: " + byDesc.size();
        } catch (Exception e) {
            err(e);
        }
    }

    public void loadPq() {
        try {
            pqMins = service.uniqPqMin();
            info = "уник. pqMin: " + pqMins.size();
        } catch (Exception e) {
            err(e);
        }
    }

    public void lowerDiff() {
        try {
            if (lowerId == null) {
                throw new IllegalArgumentException("укажи id");
            }
            String now = service.lowerDiff(lowerId, steps);
            info = "id=" + lowerId + ", difficulty=" + now + ", steps=" + steps;
        } catch (Exception e) {
            err(e);
        }
    }

    public void addHardest() {
        try {
            if (discId == null) {
                throw new IllegalArgumentException("выбери дисциплину");
            }
            service.addHardest(discId);
            info = "ok, disc=" + discId;
            discs = service.allDiscs();
        } catch (Exception e) {
            err(e);
        }
    }

    private void err(Exception e) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, e.getMessage(), null));
        info = null;
    }

    public String getNamePart() {
        return namePart;
    }

    public void setNamePart(String namePart) {
        this.namePart = namePart;
    }

    public String getDescStart() {
        return descStart;
    }

    public void setDescStart(String descStart) {
        this.descStart = descStart;
    }

    public Integer getLowerId() {
        return lowerId;
    }

    public void setLowerId(Integer lowerId) {
        this.lowerId = lowerId;
    }

    public int getSteps() {
        return steps;
    }

    public void setSteps(int steps) {
        this.steps = steps;
    }

    public Integer getDiscId() {
        return discId;
    }

    public void setDiscId(Integer discId) {
        this.discId = discId;
    }

    public List<LabWork> getByName() {
        return byName;
    }

    public List<LabWork> getByDesc() {
        return byDesc;
    }

    public List<Float> getPqMins() {
        return pqMins;
    }

    public List<Discipline> getDiscs() {
        return discs;
    }

    public String getInfo() {
        return info;
    }
}
