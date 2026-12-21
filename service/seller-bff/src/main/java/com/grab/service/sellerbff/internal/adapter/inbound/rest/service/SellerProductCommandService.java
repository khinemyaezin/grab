package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.BatchVariantImagesRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductDescriptionsRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductMediaRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductStatusRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.BatchVariantImagesResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductModerationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductDescriptionsResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductMediaResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateProductMediaUploadMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerProductMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateStagedMediaUploadMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.DeleteSellerProductMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.DeleteSellerVariantMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ModerateSellerProductMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ReplaceProductDescriptionsMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ReplaceProductMediaMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.RestoreSellerVariantMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SetVariantMediaMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerProductMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.UpdateSellerProductStatusMapper;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateProductMediaUploadCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateSellerProductCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateStagedMediaUploadCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.DeleteSellerProductCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.DeleteSellerVariantCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ModerateSellerProductCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductDescriptionsCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductMediaCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.RestoreSellerVariantCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.SetVariantMediaCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.UpdateSellerProductCommand;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.UpdateSellerProductStatusCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductDescriptionsOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductModerationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SellerProductCommandService {

    private final CommandBus commandBus;
    private final CreateSellerProductMapper createProductMapper;
    private final UpdateSellerProductMapper updateProductMapper;
    private final DeleteSellerProductMapper deleteProductMapper;
    private final UpdateSellerProductStatusMapper updateProductStatusMapper;
    private final CreateStagedMediaUploadMapper createStagedMediaUploadMapper;
    private final CreateProductMediaUploadMapper createProductMediaUploadMapper;
    private final ReplaceProductMediaMapper replaceProductMediaMapper;
    private final ReplaceProductDescriptionsMapper replaceProductDescriptionsMapper;
    private final SetVariantMediaMapper setVariantMediaMapper;
    private final ModerateSellerProductMapper moderateProductMapper;
    private final DeleteSellerVariantMapper deleteVariantMapper;
    private final RestoreSellerVariantMapper restoreVariantMapper;

    public SellerProductCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            CreateSellerProductMapper createProductMapper,
            UpdateSellerProductMapper updateProductMapper,
            DeleteSellerProductMapper deleteProductMapper,
            UpdateSellerProductStatusMapper updateProductStatusMapper,
            CreateStagedMediaUploadMapper createStagedMediaUploadMapper,
            CreateProductMediaUploadMapper createProductMediaUploadMapper,
            ReplaceProductMediaMapper replaceProductMediaMapper,
            ReplaceProductDescriptionsMapper replaceProductDescriptionsMapper,
            SetVariantMediaMapper setVariantMediaMapper,
            ModerateSellerProductMapper moderateProductMapper,
            DeleteSellerVariantMapper deleteVariantMapper,
            RestoreSellerVariantMapper restoreVariantMapper) {
        this.commandBus = commandBus;
        this.createProductMapper = createProductMapper;
        this.updateProductMapper = updateProductMapper;
        this.deleteProductMapper = deleteProductMapper;
        this.updateProductStatusMapper = updateProductStatusMapper;
        this.createStagedMediaUploadMapper = createStagedMediaUploadMapper;
        this.createProductMediaUploadMapper = createProductMediaUploadMapper;
        this.replaceProductMediaMapper = replaceProductMediaMapper;
        this.replaceProductDescriptionsMapper = replaceProductDescriptionsMapper;
        this.setVariantMediaMapper = setVariantMediaMapper;
        this.moderateProductMapper = moderateProductMapper;
        this.deleteVariantMapper = deleteVariantMapper;
        this.restoreVariantMapper = restoreVariantMapper;
    }

    public ProductResponse createProduct(String merchantIdStr, CreateProductRequest request) {
        CreateSellerProductCommand command = createProductMapper.toCommand(merchantIdStr, request);
        ProductOutboundResult result = commandBus.dispatch(command);
        return createProductMapper.toResponse(result);
    }

    public ProductResponse updateProduct(String merchantIdStr, String productIdStr, UpdateProductRequest request) {
        UpdateSellerProductCommand command = updateProductMapper.toCommand(merchantIdStr, productIdStr, request);
        ProductOutboundResult result = commandBus.dispatch(command);
        return updateProductMapper.toResponse(result);
    }

    public void deleteProduct(String merchantIdStr, String productIdStr) {
        DeleteSellerProductCommand command = deleteProductMapper.toCommand(merchantIdStr, productIdStr);
        commandBus.dispatch(command);
    }

    public ProductResponse updateProductStatus(String merchantIdStr, String productIdStr, UpdateProductStatusRequest request) {
        UpdateSellerProductStatusCommand command = updateProductStatusMapper.toCommand(merchantIdStr, productIdStr, request);
        ProductOutboundResult result = commandBus.dispatch(command);
        return updateProductStatusMapper.toResponse(result);
    }

    public ProductMediaUploadResponse createStagedMediaUpload(
            String merchantIdStr,
            CreateProductMediaUploadRequest request) {
        CreateStagedMediaUploadCommand command = createStagedMediaUploadMapper.toCommand(merchantIdStr, request);
        ProductMediaUploadOutboundResult result = commandBus.dispatch(command);
        return createStagedMediaUploadMapper.toResponse(result);
    }

    public ProductMediaUploadResponse createProductMediaUpload(
            String merchantIdStr,
            String productIdStr,
            CreateProductMediaUploadRequest request) {
        CreateProductMediaUploadCommand command = createProductMediaUploadMapper.toCommand(
                merchantIdStr, productIdStr, request);
        ProductMediaUploadOutboundResult result = commandBus.dispatch(command);
        return createProductMediaUploadMapper.toResponse(result);
    }

    public ReplaceProductMediaResponse replaceProductMedia(
            String merchantIdStr,
            String productIdStr,
            ReplaceProductMediaRequest request) {
        ReplaceProductMediaCommand command = replaceProductMediaMapper.toCommand(merchantIdStr, productIdStr, request);
        ProductMediaOutboundResult result = commandBus.dispatch(command);
        return replaceProductMediaMapper.toResponse(result);
    }

    public ReplaceProductDescriptionsResponse replaceProductDescriptions(
            String merchantIdStr,
            String productIdStr,
            ReplaceProductDescriptionsRequest request) {
        ReplaceProductDescriptionsCommand command = replaceProductDescriptionsMapper.toCommand(
                merchantIdStr, productIdStr, request);
        ProductDescriptionsOutboundResult result = commandBus.dispatch(command);
        return replaceProductDescriptionsMapper.toResponse(result);
    }

    public BatchVariantImagesResponse setVariantMedia(
            String merchantIdStr,
            String productIdStr,
            String variantIdStr,
            BatchVariantImagesRequest request) {
        SetVariantMediaCommand command = setVariantMediaMapper.toCommand(
                merchantIdStr, productIdStr, variantIdStr, request);
        SetVariantMediaOutboundResult result = commandBus.dispatch(command);
        return setVariantMediaMapper.toResponse(result);
    }

    public ProductModerationResponse moderateProduct(
            String merchantIdStr,
            String productIdStr,
            String action,
            String reason,
            String targetStatus) {
        ModerateSellerProductCommand command = moderateProductMapper.toCommand(
                merchantIdStr, productIdStr, action, reason, targetStatus);
        ProductModerationOutboundResult result = commandBus.dispatch(command);
        return moderateProductMapper.toResponse(result);
    }

    public void deleteVariant(String merchantIdStr, String productIdStr, String variantIdStr) {
        DeleteSellerVariantCommand command = deleteVariantMapper.toCommand(merchantIdStr, productIdStr, variantIdStr);
        commandBus.dispatch(command);
    }

    public void restoreVariant(String merchantIdStr, String productIdStr, String variantIdStr) {
        RestoreSellerVariantCommand command = restoreVariantMapper.toCommand(merchantIdStr, productIdStr, variantIdStr);
        commandBus.dispatch(command);
    }
}
