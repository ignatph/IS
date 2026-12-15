package ru.itmo.labwork.model;

import javax.persistence.*;
import javax.validation.constraints.NotBlank;
import java.io.Serializable;

@Entity
@Table(name = "discipline")
public class Discipline implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Version
    @Column(nullable = false)
    private long version;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @Column(name = "self_study_hours")
    private Integer selfStudyHours;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSelfStudyHours() {
        return selfStudyHours;
    }

    public void setSelfStudyHours(Integer selfStudyHours) {
        this.selfStudyHours = selfStudyHours;
    }

    @Override
    public String toString() {
        return name + (selfStudyHours != null ? " (" + selfStudyHours + " ч)" : "");
    }
}
