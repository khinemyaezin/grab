package com.grab.service.account.customer.internal.adapter.inbound.http;

import com.customer.application.model.read.CustomerView;
import com.customer.application.model.read.GetCustomerByIdQuery;
import com.customer.application.model.read.GetCustomerByUserIdQuery;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.customer.internal.adapter.inbound.http.mapper.GetCustomerByIdHttpMapper;
import com.grab.service.account.customer.internal.adapter.inbound.http.mapper.GetCustomerByUserIdHttpMapper;
import com.grab.service.contract.http.account.customer.CustomerHttpResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/customers")
public class CustomerHttpAdapter {

    private final QueryBus queryBus;
    private final GetCustomerByIdHttpMapper getCustomerByIdMapper;
    private final GetCustomerByUserIdHttpMapper getCustomerByUserIdMapper;

    public CustomerHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetCustomerByIdHttpMapper getCustomerByIdMapper,
            GetCustomerByUserIdHttpMapper getCustomerByUserIdMapper) {
        this.queryBus = queryBus;
        this.getCustomerByIdMapper = getCustomerByIdMapper;
        this.getCustomerByUserIdMapper = getCustomerByUserIdMapper;
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerHttpResponse> getCustomerById(@PathVariable String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetCustomerByIdQuery query = getCustomerByIdMapper.toQuery(customerId);
        CustomerView view = queryBus.dispatch(query);
        if (view == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getCustomerByIdMapper.toResponse(view));
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<CustomerHttpResponse> getCustomerByUserId(@PathVariable String userId) {
        if (userId == null || userId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetCustomerByUserIdQuery query = getCustomerByUserIdMapper.toQuery(userId);
        CustomerView view = queryBus.dispatch(query);
        if (view == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getCustomerByUserIdMapper.toResponse(view));
    }
}
