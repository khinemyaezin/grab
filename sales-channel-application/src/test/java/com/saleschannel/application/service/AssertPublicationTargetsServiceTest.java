package com.saleschannel.application.service;

import com.saleschannel.application.exception.SalesChannelServiceException;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import com.saleschannel.application.model.read.CheckSalesChannelUsableQuery;
import com.saleschannel.application.model.read.CheckSalesChannelUsableResult;
import com.saleschannel.application.port.inbound.CheckSalesChannelUsableUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssertPublicationTargetsServiceTest {

    @Mock
    private CheckSalesChannelUsableUseCase checkSalesChannelUsableUseCase;

    private AssertPublicationTargetsService service;

    @BeforeEach
    void setUp() {
        service = new AssertPublicationTargetsService(checkSalesChannelUsableUseCase);
    }

    @Test
    void execute_usableAndUnusableTargets_passesUsableAndThrowsSealedExceptionForUnusable() {
        CheckSalesChannelUsableQuery enabledQuery = new CheckSalesChannelUsableQuery("ch-enabled", "merchant-1");
        CheckSalesChannelUsableQuery disabledQuery = new CheckSalesChannelUsableQuery("ch-disabled", "merchant-1");
        when(checkSalesChannelUsableUseCase.execute(enabledQuery))
                .thenReturn(new CheckSalesChannelUsableResult(true, true, true));
        when(checkSalesChannelUsableUseCase.execute(disabledQuery))
                .thenReturn(new CheckSalesChannelUsableResult(true, false, true));

        service.execute(new AssertPublicationTargetsQuery("merchant-1", List.of("ch-enabled")));
        verify(checkSalesChannelUsableUseCase).execute(enabledQuery);

        AssertPublicationTargetsQuery failingQuery = new AssertPublicationTargetsQuery(
                "merchant-1",
                List.of("ch-disabled")
        );
        assertThatThrownBy(() -> service.execute(failingQuery))
                .isInstanceOf(SalesChannelServiceException.class)
                .satisfies(error -> {
                    SalesChannelServiceException exception = (SalesChannelServiceException) error;
                    String code = exception.getMessageSource().code();
                    assertThat(code).isEqualTo("sc.service.channel.not_usable");
                });
    }

    @Test
    void execute_unpublishTargets_allowsOwnedDisabledChannelAndRejectsForeignOrMissingChannel() {
        CheckSalesChannelUsableQuery disabledOwnedQuery = new CheckSalesChannelUsableQuery("ch-disabled-owned", "merchant-1");
        CheckSalesChannelUsableQuery foreignQuery = new CheckSalesChannelUsableQuery("ch-foreign", "merchant-1");
        when(checkSalesChannelUsableUseCase.execute(disabledOwnedQuery))
                .thenReturn(new CheckSalesChannelUsableResult(true, false, true));
        when(checkSalesChannelUsableUseCase.execute(foreignQuery))
                .thenReturn(new CheckSalesChannelUsableResult(true, true, false));

        service.execute(new AssertPublicationTargetsQuery("merchant-1", List.of(), List.of("ch-disabled-owned")));
        verify(checkSalesChannelUsableUseCase).execute(disabledOwnedQuery);

        AssertPublicationTargetsQuery foreignUnpublish = new AssertPublicationTargetsQuery(
                "merchant-1",
                List.of(),
                List.of("ch-foreign")
        );
        assertThatThrownBy(() -> service.execute(foreignUnpublish))
                .isInstanceOf(SalesChannelServiceException.class)
                .satisfies(error -> {
                    SalesChannelServiceException exception = (SalesChannelServiceException) error;
                    String code = exception.getMessageSource().code();
                    assertThat(code).isEqualTo("sc.service.channel.not_usable");
                });
    }
}
