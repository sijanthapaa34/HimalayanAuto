package com.HimalayanAuto.CFMoto.Specification;

import com.HimalayanAuto.CFMoto.dto.service.ServiceDtos;
import com.HimalayanAuto.CFMoto.model.crm.Customer;
import com.HimalayanAuto.CFMoto.model.service.JobCard;
import com.HimalayanAuto.CFMoto.model.service.Technician;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public final class JobCardSpecs {
    private JobCardSpecs() {}

    public static Specification<JobCard> from(ServiceDtos.JobCardSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            if (hasText(c.customer())) {
                Join<JobCard, Customer> cust = root.join("customer");
                String like = "%" + c.customer().trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(cust.get("name")), like),
                        cb.like(cust.get("phone"), "%" + c.customer().trim() + "%")
                ));
            }
            if (hasText(c.technician())) {
                Join<JobCard, Technician> tech = root.join("technician");   // inner join is fine, filter implies assigned
                p.add(cb.like(cb.lower(tech.get("fullName")),                // ASSUMPTION: your field name
                        "%" + c.technician().trim().toLowerCase() + "%"));
            }
            if (c.technicianId() != null) {
                p.add(cb.equal(root.join("technician").get("id"), c.technicianId()));
            }
            if (c.status() != null) {
                p.add(cb.equal(root.get("status"), c.status()));
            }
            if (hasText(c.jobCardNo())) {
                p.add(cb.like(cb.lower(root.get("jobCardNo")),
                        "%" + c.jobCardNo().trim().toLowerCase() + "%"));
            }
            if (hasText(c.regNo())) {
                p.add(cb.like(cb.lower(root.get("bikeDetails").get("regNo")),
                        "%" + c.regNo().trim().toLowerCase() + "%"));
            }
            if (hasText(c.search())) {
                String search = "%" + c.search().trim().toLowerCase() + "%";
                String phoneSearch = "%" + c.search().trim() + "%";
                Join<JobCard, Customer> cust = root.join("customer", JoinType.LEFT);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("jobCardNo")), search),
                        cb.like(cb.lower(cust.get("name")), search),
                        cb.like(cust.get("phone"), phoneSearch),
                        cb.like(cb.lower(root.get("bikeDetails").get("regNo")), search),
                        cb.like(cb.lower(root.get("bikeDetails").get("engineNo")), search)
                ));
            }
            if (c.from() != null) {
                p.add(cb.greaterThanOrEqualTo(root.get("createdAt"),
                        c.from().atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            if (c.to() != null) {
                p.add(cb.lessThan(root.get("createdAt"),
                        c.to().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String s) { return s != null && !s.isBlank(); }
}