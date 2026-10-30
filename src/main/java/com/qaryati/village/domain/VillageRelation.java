package com.qaryati.village.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "village_relation")
@Getter
@Setter
@NoArgsConstructor
public class VillageRelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "village_id", nullable = false)
    private Village village;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_village_id")
    private Village relatedVillage;

    @Column(name = "related_place_name", length = 150)
    private String relatedPlaceName;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false, length = 30)
    private RelationType relationType;

    @Column(name = "distance_km", precision = 7, scale = 2)
    private BigDecimal distanceKm;
}