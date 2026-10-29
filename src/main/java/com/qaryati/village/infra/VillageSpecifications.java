package com.qaryati.village.infra;

import com.qaryati.village.domain.Village;
import org.springframework.data.jpa.domain.Specification;

public final class VillageSpecifications {

    private VillageSpecifications() {
    }

    public static Specification<Village> notDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    public static Specification<Village> governorate(Long governorateId) {
        return (root, query, cb) -> governorateId == null
                ? null
                : cb.equal(root.get("governorate").get("id"), governorateId);
    }

    public static Specification<Village> nameContains(String q) {
        return (root, query, cb) -> {
            if (q == null || q.isBlank()) return null;
            String pattern = "%" + q.trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("nameAr")), pattern, '\\'),
                    cb.like(cb.lower(root.get("nameEn")), pattern, '\\'));
        };
    }
}