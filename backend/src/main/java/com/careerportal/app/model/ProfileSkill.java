package com.careerportal.app.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

@Entity
@Table(name = "profile_skills", uniqueConstraints = @UniqueConstraint(
        name = "uq_profile_skill",
        columnNames = {"profile_id", "name"}
))
public class ProfileSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private CandidateProfile profile;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private SkillProficiency proficiency;

    @Column(name = "primary_skill", nullable = false)
    private boolean primarySkill;

    protected ProfileSkill() {
    }

    public ProfileSkill(String name, SkillProficiency proficiency, boolean primarySkill) {
        this.name = name;
        this.proficiency = proficiency;
        this.primarySkill = primarySkill;
    }

    public UUID getId() { return id; }
    public CandidateProfile getProfile() { return profile; }
    public String getName() { return name; }
    public SkillProficiency getProficiency() { return proficiency; }
    public boolean isPrimarySkill() { return primarySkill; }
    public void setProfile(CandidateProfile profile) { this.profile = profile; }
}
