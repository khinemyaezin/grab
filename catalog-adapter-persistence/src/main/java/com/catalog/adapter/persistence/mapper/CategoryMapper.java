package com.catalog.adapter.persistence.mapper;

import com.grab.framework.id.IdGenerator;
import com.catalog.domain.aggregate.Category;
import com.catalog.adapter.persistence.entity.CategoryEntity;
import com.catalog.adapter.persistence.entity.meta.CategoryEntity_;
import com.catalog.adapter.persistence.mapper.CentralMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class,uses = {IdGenerator.class})
public abstract class CategoryMapper {

    @Mapping(source = "entity." + CategoryEntity_.UUID, target = "id")
    @Mapping(target = "leaf", expression = "java(resolveLeaf(entity))")
    public abstract Category toDomain(CategoryEntity entity, String parentId);

    protected boolean resolveLeaf(CategoryEntity entity) {
        if (entity == null || entity.getLft() == null || entity.getRgt() == null) {
            return true;
        }
        return entity.getRgt() - entity.getLft() == 1;
    }
}
