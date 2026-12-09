package com.catalog.application.command.handler;

import com.catalog.application.model.write.UnpublishProductFromChannelCommand;
import com.catalog.application.model.write.UnpublishProductFromChannelResult;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.catalog.application.port.inbound.UnpublishProductFromChannelUseCase;
import com.catalog.application.service.UnpublishProductTargetsService;
import com.grab.framework.id.impl.CommonId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnpublishProductTargetsServiceTest {

    @Mock
    private UnpublishProductFromChannelUseCase unpublishProductFromChannelUseCase;

    private UnpublishProductTargetsService service;

    @BeforeEach
    void setUp() {
        service = new UnpublishProductTargetsService(unpublishProductFromChannelUseCase);
    }

    @Test
    void execute_returnsOnlyActuallyDeletedTargets() {
        CommonId merchantId = new CommonId("merchant-1");
        CommonId productId = new CommonId("prod-1");
        CommonId variantId = new CommonId("var-1");
        CommonId missingChannel = new CommonId("ch-missing");
        CommonId removedChannel = new CommonId("ch-removed");

        when(unpublishProductFromChannelUseCase.execute(
                new UnpublishProductFromChannelCommand(merchantId, productId, variantId, missingChannel)))
                .thenReturn(new UnpublishProductFromChannelResult("prod-1", "var-1", "ch-missing", false));
        when(unpublishProductFromChannelUseCase.execute(
                new UnpublishProductFromChannelCommand(merchantId, productId, variantId, removedChannel)))
                .thenReturn(new UnpublishProductFromChannelResult("prod-1", "var-1", "ch-removed", true));

        UnpublishProductTargetsCommand command = new UnpublishProductTargetsCommand(
                merchantId,
                productId,
                List.of(
                        new UnpublishProductTargetsCommand.Target(variantId, missingChannel),
                        new UnpublishProductTargetsCommand.Target(variantId, removedChannel)
                )
        );

        UnpublishProductTargetsResult result = service.execute(command);

        assertThat(result.unpublishedTargets()).containsExactly(
                new UnpublishProductTargetsResult.UnpublishedTarget("var-1", "ch-removed")
        );
    }
}
