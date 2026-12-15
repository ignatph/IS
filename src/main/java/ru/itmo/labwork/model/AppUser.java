package ru.itmo.labwork.model;

import javax.persistence.*;

@Entity
@Table(name = "app_user")
public class AppUser {
    public enum Role { USER, ADMIN }

    @Id private String login;
    @Column(name = "password_hash") private String passwordHash;
    @Enumerated(EnumType.STRING) private Role role;

    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
}
