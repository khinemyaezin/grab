package com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper;

import com.catalog.application.model.write.ProductBeforeSnapshot;
import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.update.ProductBeforeSnapshotPayload;
import com.grab.service.contract.event.workflow.sellableproduct.update.RestoreProductSnapshotUndo;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RestoreProductSnapshotWorkflowMapper {

    public abstract RestoreProductSnapshotCommand toCommand(RestoreProductSnapshotUndo undoPayload);

    protected abstract ProductBeforeSnapshot toAppSnapshot(ProductBeforeSnapshotPayload snapshot);

    protected abstract ProductBeforeSnapshot.DescriptionSnapshot toAppDescription(
            ProductBeforeSnapshotPayload.DescriptionSnapshot description
    );

    protected abstract ProductBeforeSnapshot.MediaSnapshot toAppMedia(
            ProductBeforeSnapshotPayload.MediaSnapshot media
    );

    protected abstract ProductBeforeSnapshot.VariantSnapshot toAppVariant(
            ProductBeforeSnapshotPayload.VariantSnapshot variant
    );

    protected abstract ProductBeforeSnapshot.VariationSnapshot toAppVariation(
            ProductBeforeSnapshotPayload.VariationSnapshot variation
    );
}
