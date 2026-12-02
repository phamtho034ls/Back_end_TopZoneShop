package com.example.first.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "users")
public class AppUser {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(nullable = false)
  private String email;
  @Column(nullable = false, length = 100)
  private String passwordHash;
  @Column(nullable = false, length = 150)
  private String fullName;
  @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
  private Role role = Role.ADMIN;
  @Column(nullable = false)
  private boolean enabled = true;
  @CreationTimestamp @Column(nullable = false, updatable = false)
  private Instant createdAt;
  @UpdateTimestamp @Column(nullable = false)
  private Instant updatedAt;

  public Long getId() { return id; }
  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }
  public String getPasswordHash() { return passwordHash; }
  public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
  public String getFullName() { return fullName; }
  public void setFullName(String fullName) { this.fullName = fullName; }
  public Role getRole() { return role; }
  public void setRole(Role role) { this.role = role; }
  public boolean isEnabled() { return enabled; }
  public void setEnabled(boolean enabled) { this.enabled = enabled; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
}
