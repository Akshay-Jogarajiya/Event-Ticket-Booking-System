package com.eventbooking.repository;

import com.eventbooking.domain.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByBookedAtDescIdDesc(Long userId);

    boolean existsByEvent_Id(Long eventId);
}
