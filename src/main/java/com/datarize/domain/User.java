package com.datarize.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    protected User() {
    }

    public User(String name, LocalDate birthDate) {
        validate(name, birthDate);
        this.name = name;
        this.birthDate = birthDate;
    }

    public static User register(String name, LocalDate birthDate) {
        return new User(name, birthDate);
    }

    private void validate(String name, LocalDate birthDate) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("이름은 1자 이상이어야 합니다.");
        }
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("생년월일이 유효하지 않습니다.");
        }
    }

    public Long getId() {
        return id;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }
}
