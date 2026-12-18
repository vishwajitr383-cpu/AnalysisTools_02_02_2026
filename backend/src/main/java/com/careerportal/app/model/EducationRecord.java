package com.careerportal.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "education_records")
public class EducationRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private CandidateProfile profile;

    @Column(nullable = false, length = 160)
    private String degree;

    @Column(nullable = false, length = 200)
    private String university;

    @Column(name = "field_of_study", length = 160)
    private String fieldOfStudy;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(length = 40)
    private String score;

    @Column(columnDefinition = "text")
    private String achievement;

    protected EducationRecord() {
    }

    public EducationRecord(
            String degree,
            String university,
            String fieldOfStudy,
            Integer startYear,
            Integer graduationYear,
            String score,
            String achievement
    ) {
        this.degree = degree;
        this.university = university;
        this.fieldOfStudy = fieldOfStudy;
        this.startYear = startYear;
        this.graduationYear = graduationYear;
        this.score = score;
        this.achievement = achievement;
    }

    public UUID getId() { return id; }
    public String getDegree() { return degree; }
    public String getUniversity() { return university; }
    public String getFieldOfStudy() { return fieldOfStudy; }
    public Integer getStartYear() { return startYear; }
    public Integer getGraduationYear() { return graduationYear; }
    public String getScore() { return score; }
    public String getAchievement() { return achievement; }
    public void setProfile(CandidateProfile profile) { this.profile = profile; }
}
