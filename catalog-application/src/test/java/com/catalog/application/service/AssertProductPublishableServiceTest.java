package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.catalog.application.model.read.CheckProductPublishableResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssertProductPublishableServiceTest {

    @Test
    void execute_publishableProduct_completesNormally() {
        AssertProductPublishableService service = new AssertProductPublishableService(
                query -> new CheckProductPublishableResult(true, true, true)
        );
        AssertProductPublishableQuery query = new AssertProductPublishableQuery("prod-1", "merchant-1");
        assertThatCode(() -> service.execute(query)).doesNotThrowAnyException();
    }

    @Test
    void execute_unpublishableProduct_throwsSealedCatalogServiceException() {
        AssertProductPublishableService service = new AssertProductPublishableService(
                query -> new CheckProductPublishableResult(true, true, false)
        );
        AssertProductPublishableQuery query = new AssertProductPublishableQuery("prod-draft", "merchant-1");
        assertThatThrownBy(() -> service.execute(query))
                .isInstanceOf(CatalogServiceException.class)
                .satisfies(ex -> {
                    CatalogServiceException catalogEx = (CatalogServiceException) ex;
                    assertThat(catalogEx.getMessageSource().code()).isEqualTo("cat.service.product.not_publishable");
                });
    }
}
