package ru.itmo.labwork.model;

import javax.persistence.*;
import java.util.Date;

@Entity
@Table(name = "import_operation")
public class ImportOperation {
    public enum Status {
        RUNNING("В процессе"), SUCCESS("Успешно"), FAILED("Ошибка");

        private final String label;

        Status(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "initiated_by")
    private String login;
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "started_at")
    private Date startedAt;
    @Enumerated(EnumType.STRING)
    private Status status;
    @Column(name = "added_count")
    private Integer addedCount;
    private String detail;

    protected ImportOperation() {}

    public ImportOperation(String login) {
        this.login = login;
        startedAt = new Date();
        status = Status.RUNNING;
    }

    public void succeed(int count) {
        status = Status.SUCCESS;
        addedCount = count;
    }

    public void fail(String message) {
        status = Status.FAILED;
        detail = message.substring(0, Math.min(500, message.length()));
    }

    public Long getId() { return id; }
    public String getLogin() { return login; }
    public Date getStartedAt() { return startedAt; }
    public Status getStatus() { return status; }
    public Integer getAddedCount() { return addedCount; }
    public String getDetail() { return detail; }
}
