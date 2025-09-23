package com.project.adventuregame.repository;

import com.project.adventuregame.entity.LocationTemplate;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LocationTemplateRepository extends JpaRepository<LocationTemplate, Long> {

    @NonNull
    @EntityGraph(attributePaths = {"possibleDescriptions"})
    @Override
    List<LocationTemplate> findAll();

    List<LocationTemplate> findByIsShop(boolean isShop);
}
