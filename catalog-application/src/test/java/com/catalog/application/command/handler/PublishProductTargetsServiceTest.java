package com.catalog.application.command.handler;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.model.write.PublishProductToChannelCommand;
import com.catalog.application.model.write.PublishProductToChannelResult;
import com.catalog.application.port.inbound.PublishProductToChannelUseCase;
import com.catalog.application.service.PublishProductTargetsService;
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
class PublishProductTargetsServiceTest {

    @Mock
    private PublishProductToChannelUseCase publishProductToChannelUseCase;

    private PublishProductTargetsService service;

    @BeforeEach
    void setUp() {
        service = new PublishProductTargetsService(publishProductToChannelUseCase);
    }

    @Test
    void execute_tracksOnlyNewlyWrittenTargetsInNewlyPublishedTargets() {
        CommonId merchantId = new CommonId("merchant-1");
        CommonId productId = new CommonId("prod-1");
        CommonId variantId = new CommonId("var-1");
        CommonId existingChannel = new CommonId("ch-existing");
        CommonId newChannel = new CommonId("ch-new");

        when(publishProductToChannelUseCase.execute(
                new PublishProductToChannelCommand(merchantId, productId, variantId, existingChannel)))
                .thenReturn(new PublishProductToChannelResult("prod-1", "var-1", "ch-existing", false));
        when(publishProductToChannelUseCase.execute(
                new PublishProductToChannelCommand(merchantId, productId, variantId, newChannel)))
                .thenReturn(new PublishProductToChannelResult("prod-1", "var-1", "ch-new", true));

        PublishProductTargetsCommand command = new PublishProductTargetsCommand(
                merchantId,
                productId,
                List.of(
                        new PublishProductTargetsCommand.Target(variantId, existingChannel),
                        new PublishProductTargetsCommand.Target(variantId, newChannel)
                )
        );

        PublishProductTargetsResult result = service.execute(command);

        assertThat(result.publishedTargets()).containsExactly(
                new PublishProductTargetsResult.PublishedTarget("var-1", "ch-existing"),
                new PublishProductTargetsResult.PublishedTarget("var-1", "ch-new")
        );
        assertThat(result.newlyPublishedTargets()).containsExactly(
                new PublishProductTargetsResult.PublishedTarget("var-1", "ch-new")
        );
    }
}
