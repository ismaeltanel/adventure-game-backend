package com.project.adventuregame.repository;

import com.project.adventuregame.entity.GameWorldState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GameWorldStateRepository extends JpaRepository<GameWorldState, Long> {
    Optional<GameWorldState> findTopByOrderByCreatedAtDesc();
}
