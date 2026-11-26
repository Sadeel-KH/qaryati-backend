package com.qaryati.village.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "village_name")
@Getter
@Setter
@NoArgsConstructor
public class VillageName {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "village_id", nullable = false)
    private Village village;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "name_type", nullable = false, length = 30)
    private VillageNameType nameType;

    @Column(length = 10)
    private String language;

    @Column(columnDefinition = "TEXT")
    private String notes;
}