package com.grab.service.checkout.cart.internal.adapter.inbound.http;

import com.cart.application.model.read.CartResult;
import com.cart.application.model.read.GetCurrentCartQuery;
import com.cart.application.model.write.AddItemToCartCommand;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.checkout.cart.internal.adapter.inbound.http.mapper.AddItemToCartHttpMapper;
import com.grab.service.checkout.cart.internal.adapter.inbound.http.mapper.GetCurrentCartHttpMapper;
import com.grab.service.contract.http.checkout.cart.AddCartItemHttpRequest;
import com.grab.service.contract.http.checkout.cart.CartHttpResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/carts")
public class CartHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final GetCurrentCartHttpMapper getCurrentCartMapper;
    private final AddItemToCartHttpMapper addItemToCartMapper;

    public CartHttpAdapter(
            @Qualifier("checkoutCommandBus") CommandBus commandBus,
            @Qualifier("checkoutQueryBus") QueryBus queryBus,
            GetCurrentCartHttpMapper getCurrentCartMapper,
            AddItemToCartHttpMapper addItemToCartMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.getCurrentCartMapper = getCurrentCartMapper;
        this.addItemToCartMapper = addItemToCartMapper;
    }

    @GetMapping("/current")
    public ResponseEntity<CartHttpResponse> getCurrentCart(
            @RequestParam(required = false) String guestToken,
            @RequestParam String salesChannelId,
            @RequestParam(required = false) String regionId) {
        GetCurrentCartQuery query = getCurrentCartMapper.toQuery(guestToken, salesChannelId, regionId);
        CartResult result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(getCurrentCartMapper.toResponse(result));
    }

    @PostMapping("/items")
    public ResponseEntity<CartHttpResponse> addItem(@RequestBody AddCartItemHttpRequest request) {
        AddItemToCartCommand command = addItemToCartMapper.toCommand(request);
        CartResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(addItemToCartMapper.toResponse(result));
    }
}
