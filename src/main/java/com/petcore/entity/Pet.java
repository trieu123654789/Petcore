package com.petcore.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pet")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pet_id")
    private Long petId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "name", length = 50)
    private String name;

    @Column(name = "species", length = 50)
    private String species;

    @Column(name = "breed", length = 50)
    private String breed;

    @Column(name = "gender", length = 50)
    private String gender;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "current_weight", precision = 5, scale = 2)
    private BigDecimal currentWeight;

    @Column(name = "activity_level", length = 50)
    private String activityLevel;

    @Column(name = "health_note", columnDefinition = "TEXT")
    private String healthNote;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @JsonIgnore
    @OneToMany(mappedBy = "pet")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<WeightHistory> weightHistories;

    @JsonIgnore
    @OneToMany(mappedBy = "pet")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<CareSchedule> careSchedules;

    @JsonIgnore
    @OneToMany(mappedBy = "pet")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ChatSession> chatSessions;
}
