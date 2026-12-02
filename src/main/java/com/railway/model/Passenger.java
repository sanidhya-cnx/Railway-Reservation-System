package com.railway.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a registered passenger.
 */
public class Passenger {
    private Long id;
    private String fullName;
    private int age;
    private String gender;
    private String email;
    private String phone;
    private LocalDateTime createdAt;

    public Passenger() {
    }

    public Passenger(String fullName, int age, String gender, String email, String phone) {
        this.fullName = fullName;
        this.age = age;
        this.gender = gender;
        this.email = email;
        this.phone = phone;
    }

    public Passenger(Long id, String fullName, int age, String gender, String email,
                     String phone, LocalDateTime createdAt) {
        this(fullName, age, gender, email, phone);
        this.id = id;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Passenger passenger)) {
            return false;
        }
        return Objects.equals(id, passenger.id) && Objects.equals(email, passenger.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        return "Passenger{"
                + "id=" + id
                + ", fullName='" + fullName + '\''
                + ", age=" + age
                + ", gender='" + gender + '\''
                + ", email='" + email + '\''
                + ", phone='" + phone + '\''
                + '}';
    }
}
