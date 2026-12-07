package com.qaryati.village.infra;
import com.qaryati.village.domain.VillageName;
import jakarta.persistence.criteria.Subquery;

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

            public static Specification<Village> nameContains(String q)  {
        return (root, query, cb) -> {
            if (q == null || q.isBlank()) return null;
            String pattern = "%" + q.trim()
        .toLowerCase(java.util.Locale.ROOT)
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_") + "%";

            Subquery<Long> sub = query.subquery(Long.class);
            var n = sub.from(VillageName.class);
            sub.select(n.get("village").get("id"))
               .where(cb.equal(n.get("village").get("id"), root.get("id")),
                      cb.like(cb.lower(n.get("name")), pattern, '\\'));

            return cb.or(
                    cb.like(cb.lower(root.get("nameAr")), pattern, '\\'),
                    cb.like(cb.lower(root.get("nameEn")), pattern, '\\'),
                    cb.exists(sub));
        };
    }
}
