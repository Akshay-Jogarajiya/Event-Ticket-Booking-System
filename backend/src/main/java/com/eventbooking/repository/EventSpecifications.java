package com.eventbooking.repository;

import com.eventbooking.domain.entity.Event;
import com.eventbooking.dto.request.EventSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> matching(EventSearchCriteria criteria) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(criteria.getName())) {
                predicates.add(builder.like(builder.lower(root.get("name")), contains(criteria.getName()), '\\'));
            }
            if (hasText(criteria.getVenue())) {
                predicates.add(builder.like(builder.lower(root.get("venue")), contains(criteria.getVenue()), '\\'));
            }
            if (criteria.getCategory() != null) {
                predicates.add(builder.equal(root.get("category"), criteria.getCategory()));
            }
            if (criteria.getFrom() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("eventDateTime"), criteria.getFrom()));
            }
            if (criteria.getTo() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("eventDateTime"), criteria.getTo()));
            }
            if (criteria.getMinPrice() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("ticketPrice"), criteria.getMinPrice()));
            }
            if (criteria.getMaxPrice() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("ticketPrice"), criteria.getMaxPrice()));
            }
            if (predicates.isEmpty()) {
                return builder.conjunction();
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String contains(String raw) {
        String escaped = raw.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
