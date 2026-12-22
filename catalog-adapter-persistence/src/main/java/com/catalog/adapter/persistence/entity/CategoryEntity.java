package com.catalog.adapter.persistence.entity;

import com.nestedset.library.annotation.DepthColumn;
import com.nestedset.library.annotation.LeftColumn;
import com.nestedset.library.annotation.NameColumn;
import com.nestedset.library.annotation.RightColumn;
import com.nestedset.library.model.NestedSet;
import com.catalog.adapter.persistence.category.ICategory;
import com.catalog.domain.valueobject.ListingRestriction;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "category", indexes = {
        @Index(name = "leftIndex", columnList = "lft"),
        @Index(name = "depthNameLeftIndex", columnList = "depth,name,lft")
})
public class CategoryEntity implements NestedSet<Long>, ICategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String uuid;

    @NameColumn
    private String name;

    @LeftColumn
    private Integer lft;

    @RightColumn
    private Integer rgt;

    @DepthColumn
    private Integer depth;

    @Column
    private Boolean active = true;

    @Column(name = "listing_allowed", nullable = false)
    private Boolean listingAllowed = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "listing_restriction", nullable = false, length = 32)
    private ListingRestriction listingRestriction = ListingRestriction.OPEN;

    public CategoryEntity() {

    }
}
