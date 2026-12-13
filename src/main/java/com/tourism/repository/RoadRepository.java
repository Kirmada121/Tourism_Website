package com.tourism.repository;

import com.tourism.model.Road;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Repository for Road entity.
 */
@Repository
public interface RoadRepository extends JpaRepository<Road, Integer> {

    /**
     * Find all roads originating from a given location.
     */
    List<Road> findBySourceId(Integer sourceId);

    /**
     * Update traffic level for a specific road.
     * Used during simulation to simulate congestion changes.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Road r SET r.trafficLevel = :level WHERE r.id = :id")
    void updateTrafficLevel(@Param("id") Integer id, @Param("level") Integer level);
}
