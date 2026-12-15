package ru.itmo.labwork.beans;

import ru.itmo.labwork.model.*;
import ru.itmo.labwork.service.LabWorkService;

import javax.ejb.EJB;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.view.ViewScoped;
import javax.inject.Named;
import java.io.Serializable;
import java.util.List;

@Named("editBean")
@ViewScoped
public class EditBean implements Serializable {

    private static final long serialVersionUID = 1L;

    @EJB
    private LabWorkService service;

    private Integer id;
    private LabWork labWork;
    private boolean edit;

    private Integer discId;
    private Integer authorId;
    private boolean useDisc;
    private boolean useAuth;
    private boolean useLoc;

    private List<Discipline> discs;
    private List<Person> persons;
    private List<Location> locations;
    private List<Coordinates> coordinatesOptions;
    private Integer locationId;
    private Integer coordinatesId;
    private boolean useExistingLocation;
    private boolean useExistingCoordinates;
    public List<Location> getLocations() { return locations; }
    public List<Coordinates> getCoordinatesOptions() { return coordinatesOptions; }
    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer id) { locationId = id; }
    public Integer getCoordinatesId() { return coordinatesId; }
    public void setCoordinatesId(Integer id) { coordinatesId = id; }
    public boolean isUseExistingLocation() { return useExistingLocation; }
    public void setUseExistingLocation(boolean value) { useExistingLocation = value; }
    public boolean isUseExistingCoordinates() { return useExistingCoordinates; }
    public void setUseExistingCoordinates(boolean value) { useExistingCoordinates = value; }


    public void initCreate() {
        if (labWork != null) {
            return;
        }
        edit = false;
        labWork = new LabWork();
        labWork.setCoordinates(new Coordinates());
        labWork.setDiscipline(new Discipline());
        Person a = new Person();
        a.setEyeColor(Color.GREEN);
        a.setHeight(1.7);
        a.setLocation(new Location());
        labWork.setAuthor(a);
        labWork.setDifficulty(Difficulty.EASY);
        labWork.setMinimalPoint(1);
        labWork.setPersonalQualitiesMaximum(1);
        useDisc = false;
        useAuth = false;
        useLoc = false;
        loadLists();
        if (!discs.isEmpty()) {
            useDisc = true;
            discId = discs.get(0).getId();
        }
        if (!persons.isEmpty()) {
            useAuth = true;
            authorId = persons.get(0).getId();
        }
    }

    public void initEdit() {
        if (id == null) {
            err("нет id");
            return;
        }
        edit = true;
        labWork = service.find(id);
        if (labWork == null) {
            err("не найден");
            return;
        }
        if (labWork.getAuthor() != null && labWork.getAuthor().getLocation() != null) {
            useLoc = true;
        } else {
            useLoc = false;
            if (labWork.getAuthor() != null && labWork.getAuthor().getLocation() == null) {
                labWork.getAuthor().setLocation(new Location());
            }
        }
        discId = labWork.getDiscipline() != null ? labWork.getDiscipline().getId() : null;
        authorId = labWork.getAuthor() != null ? labWork.getAuthor().getId() : null;
        useDisc = discId != null;
        useAuth = authorId != null;
        loadLists();
    }

    public String save() {
        try {
            link();
            if (!useAuth && !useLoc && labWork.getAuthor() != null) {
                labWork.getAuthor().setLocation(null);
            }
            if (edit) {
                service.update(labWork);
            } else {
                service.create(labWork);
            }
            return "/index.xhtml?faces-redirect=true";
        } catch (Exception e) {
            err(LabWorkService.errorMessage(e));
            return null;
        }
    }

    public String cancel() {
        return "/index.xhtml?faces-redirect=true";
    }

    private void link() {
        if (useExistingCoordinates) {
            Coordinates c = coordinatesId == null ? null : service.findCoordinates(coordinatesId);
            if (c == null) throw new IllegalArgumentException("Выберите доступные координаты.");
            labWork.setCoordinates(c);
        }
        if (!useAuth && useLoc && useExistingLocation) {
            Location loc = locationId == null ? null : service.findLocation(locationId);
            if (loc == null) throw new IllegalArgumentException("Выберите существующую локацию.");
            labWork.getAuthor().setLocation(loc);
        }
        if (useDisc) {
            if (discId == null) {
                throw new IllegalArgumentException("выбери дисциплину");
            }
            Discipline d = service.findDisc(discId);
            if (d == null) {
                throw new IllegalArgumentException("дисциплина не найдена");
            }
            labWork.setDiscipline(d);
        } else {
            if (labWork.getDiscipline() == null) {
                labWork.setDiscipline(new Discipline());
            }
            
        }

        if (useAuth) {
            if (authorId == null) {
                throw new IllegalArgumentException("выбери автора");
            }
            Person p = service.findPerson(authorId);
            if (p == null) {
                throw new IllegalArgumentException("автор не найден");
            }
            labWork.setAuthor(p);
        } else {
            if (labWork.getAuthor() == null) {
                labWork.setAuthor(new Person());
            }
            if (useLoc && labWork.getAuthor().getLocation() == null) {
                labWork.getAuthor().setLocation(new Location());
            }
        }
    }

    private void loadLists() {
        discs = service.allDiscs();
        persons = service.allPersons();
        locations = service.allLocations();
        coordinatesOptions = service.freeCoordinates(labWork.getCoordinates().getId());
    }

    private void err(String m) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, m, null));
    }

    public Difficulty[] getDifficulties() {
        return Difficulty.values();
    }

    public Color[] getColors() {
        return Color.values();
    }

    public Country[] getCountries() {
        return Country.values();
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

    public Integer getDiscId() {
        return discId;
    }

    public void setDiscId(Integer discId) {
        this.discId = discId;
    }

    public Integer getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Integer authorId) {
        this.authorId = authorId;
    }

    public boolean isUseDisc() {
        return useDisc;
    }

    public void setUseDisc(boolean useDisc) {
        this.useDisc = useDisc;
    }

    public boolean isUseAuth() {
        return useAuth;
    }

    public void setUseAuth(boolean useAuth) {
        this.useAuth = useAuth;
    }

    public boolean isUseLoc() {
        return useLoc;
    }

    public void setUseLoc(boolean useLoc) {
        if (useLoc && labWork.getAuthor().getLocation() == null) labWork.getAuthor().setLocation(new Location());
        this.useLoc = useLoc;
    }

    public List<Discipline> getDiscs() {
        return discs;
    }

    public List<Person> getPersons() {
        return persons;
    }
}
