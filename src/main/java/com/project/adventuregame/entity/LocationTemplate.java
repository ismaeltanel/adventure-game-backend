package com.project.adventuregame.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LocationTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String type;

    @ElementCollection
    @CollectionTable(name = "location_descriptions", joinColumns = @JoinColumn(name = "template_id"))
    @Column(name = "description")
    private List<String> possibleDescriptions = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "location_enemy_types", joinColumns = @JoinColumn(name = "template_id"))
    @Column(name = "enemy_type")
    private List<String> possibleEnemyTypes = new ArrayList<>();

    private int weight;
    private int maxInstances;

    @Transient
    private int currentInstances;

    private boolean isShop;
    private boolean isDangerArea;
    private boolean hasInitialItems;

    public LocationTemplate(String type, List<String> possibleDescriptions, int weight, int maxInstances, int currentInstances, boolean isShop, boolean isDangerArea, boolean hasInitialItems) {
        this.type = type;
        this.possibleDescriptions = new ArrayList<>(possibleDescriptions);
        this.weight = weight;
        this.maxInstances = maxInstances;
        this.currentInstances = 0;
        this.isShop = isShop;
        this.isDangerArea = isDangerArea;
        this.hasInitialItems = hasInitialItems;
    }

    public LocationTemplate(String type, List<String> possibleDescriptions, int weight, int maxInstances, boolean isShop, boolean isDangerArea, boolean hasInitialItems) {
        this.type = type;
        this.possibleDescriptions = new ArrayList<>(possibleDescriptions);
        this.weight = weight;
        this.maxInstances = maxInstances;
        this.isShop = isShop;
        this.isDangerArea = isDangerArea;
        this.hasInitialItems = hasInitialItems;
    }
}
