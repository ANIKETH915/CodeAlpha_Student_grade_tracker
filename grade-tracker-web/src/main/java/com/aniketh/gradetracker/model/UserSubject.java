package com.aniketh.gradetracker.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Locale;
import java.util.Objects;

/**
 * A subject that belongs to one user's own subject list.
 *
 * Each user manages their own subjects in Settings: they can delete the
 * defaults and add their own. A subject name is unique inside one account,
 * case-insensitively, so "Maths" and "maths" are the same entry.
 */
@Entity
@Table(
        name = "user_subjects",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_subjects_owner_name",
                        columnNames = {"owner_id", "name_key"}
                )
        },
        indexes = {
                @Index(name = "idx_user_subjects_owner", columnList = "owner_id")
        }
)
public class UserSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    @NotNull(message = "Owner is required")
    private AppUser owner;

    /** The name exactly as the user typed it, for example "Social Studies". */
    @Column(name = "display_name", length = 60, nullable = false)
    @NotBlank(message = "Subject name is required")
    @Size(max = 60, message = "Subject name can be at most 60 characters")
    private String displayName;

    /** Lower-case version used only to enforce case-insensitive uniqueness. */
    @Column(name = "name_key", length = 60, nullable = false, updatable = false)
    private String nameKey;

    protected UserSubject() {
    }

    public UserSubject(AppUser owner, String displayName) {
        this.owner = owner;
        this.displayName = clean(displayName);
        this.nameKey = key(displayName);
    }

    @PrePersist
    void onCreate() {
        this.displayName = clean(displayName);
        this.nameKey = key(displayName);
    }

    public Long getId() {
        return id;
    }

    public AppUser getOwner() {
        return owner;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getNameKey() {
        return nameKey;
    }

    private static String clean(String value) {
        return value == null ? null : value.trim().replaceAll("\\s+", " ");
    }

    private static String key(String value) {
        String cleaned = clean(value);
        return cleaned == null ? null : cleaned.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UserSubject that)) {
            return false;
        }
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
