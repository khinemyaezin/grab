package com.catalog.adapter.persistence.repository;

import com.catalog.adapter.persistence.entity.CategoryEntity;
import com.catalog.application.model.read.CategoryView;
import com.catalog.domain.valueobject.ListingRestriction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryJpaRepo extends EntityRepository<CategoryEntity, Long>, JpaRepository<CategoryEntity,Long>{
    Optional<CategoryEntity> findByUuid(String uuid);

    @Query("""
            select ancestor.uuid
            from CategoryEntity node, CategoryEntity ancestor
            where node.uuid = :categoryUuid
              and ancestor.lft <= node.lft
              and ancestor.rgt >= node.rgt
            order by ancestor.depth desc
            """)
    List<String> findAncestorUuidsFromLeaf(@Param("categoryUuid") String categoryUuid);

    @Query("""
            select new com.catalog.application.model.read.CategoryView(
                c.uuid,
                c.name,
                p.uuid,
                c.active,
                c.listingAllowed,
                c.listingRestriction,
                (c.rgt - c.lft = 1)
            )
            from CategoryEntity c
            left join CategoryEntity p on p.lft < c.lft and p.rgt > c.rgt and p.depth = c.depth - 1
            where c.uuid in :categoryUuid
            """)
    List<CategoryView> findAllByUuids(@Param("categoryUuid") List<String> categoryUuids);

    List<CategoryEntity> findByDepthOrderByLftAsc(Integer depth);

    @Query("""
            select new com.catalog.application.model.read.CategoryView(
                c.uuid,
                c.name,
                p.uuid,
                coalesce(c.active, false),
                c.listingAllowed,
                c.listingRestriction,
                true
            )
            from CategoryEntity c
            left join CategoryEntity p on p.lft < c.lft and p.rgt > c.rgt and p.depth = c.depth - 1
            where (c.rgt - c.lft = 1)
              and (:namePattern is null or lower(c.name) like :namePattern)
              and (:listingRestriction is null or (c.listingRestriction = :listingRestriction and (:listingRestriction <> com.catalog.domain.valueobject.ListingRestriction.OPEN or (c.active = true and c.listingAllowed = true))))
            order by c.name asc
            """)
    List<CategoryView> findLeafViews(
            @Param("namePattern") String namePattern,
            @Param("listingRestriction") ListingRestriction listingRestriction
    );
}
