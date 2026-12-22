package com.catalog.application.query.handler;

import com.catalog.application.service.GetCategoryLeafNodesByNameService;

import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.model.read.CategoryLeavesResult;
import com.catalog.application.model.read.GetCategoryLeafNodesByNameQuery;
import com.catalog.domain.valueobject.ListingRestriction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetCategoryLeafNodesByNameServiceTest {

    @Mock
    private CategoryQueryPort categoryQueryRepository;

    private GetCategoryLeafNodesByNameService service;

    @BeforeEach
    void setUp() {
        service = new GetCategoryLeafNodesByNameService(categoryQueryRepository);
    }

    @Test
    void handle_mapsLeafNodesFromQueryRepository() {
        when(categoryQueryRepository.findLeafNodesByName("elect", null)).thenReturn(List.of(
                new CategoryView("cat-4", "Android Phones", "cat-2", true, true, ListingRestriction.OPEN, true)
        ));

        CategoryLeavesResult result = service.execute(new GetCategoryLeafNodesByNameQuery("elect", null));

        assertThat(result.leaves()).singleElement()
                .satisfies(leaf -> {
                    assertThat(leaf.id()).isEqualTo("cat-4");
                    assertThat(leaf.name()).isEqualTo("Android Phones");
                    assertThat(leaf.parentId()).isEqualTo("cat-2");
                });
    }
}
