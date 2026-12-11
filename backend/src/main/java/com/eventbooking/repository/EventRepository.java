package com.eventbooking.repository;

import com.eventbooking.domain.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    Optional<Event> findByEventCode(String eventCode);

    boolean existsByEventCode(String eventCode);

    boolean existsByEventCodeIgnoreCase(String eventCode);

    boolean existsByEventCodeAndIdNot(String eventCode, Long id);

    boolean existsByEventCodeIgnoreCaseAndIdNot(String eventCode, Long id);

    List<Event> findByEventDateTimeAfterOrderByEventDateTimeAsc(LocalDateTime cutoff);
}
