package com.ldyn.checkout.web;

import com.ldyn.checkout.application.CheckoutService;
import com.ldyn.checkout.application.CheckoutService.AddressInput;
import com.ldyn.checkout.web.dto.AddressRequest;
import com.ldyn.checkout.web.dto.AddressResponse;
import com.ldyn.checkout.web.dto.CheckoutRequest;
import com.ldyn.checkout.web.dto.CheckoutResponse;
import com.ldyn.identity.domain.CustomerPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CheckoutController {
    private final CheckoutService service;
    public CheckoutController(CheckoutService service) { this.service = service; }

    @GetMapping("/addresses")
    public List<AddressResponse> addresses(@AuthenticationPrincipal CustomerPrincipal principal) {
        return service.addresses(principal.userId()).stream().map(AddressResponse::from).toList();
    }
    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse createAddress(@AuthenticationPrincipal CustomerPrincipal principal, @RequestBody AddressRequest body) {
        return AddressResponse.from(service.createAddress(principal.userId(), input(body)));
    }
    @PutMapping("/addresses/{addressId}")
    public AddressResponse updateAddress(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID addressId, @RequestBody AddressRequest body) {
        return AddressResponse.from(service.updateAddress(principal.userId(), addressId, input(body)));
    }
    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID addressId) {
        service.deleteAddress(principal.userId(), addressId);
    }

    @PostMapping("/checkout")
    public CheckoutResponse prepare(@AuthenticationPrincipal CustomerPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestParam(defaultValue = "vi") String locale, @RequestBody CheckoutRequest body) {
        return CheckoutResponse.from(service.prepare(principal.userId(), body == null ? null : body.addressId(), key, locale));
    }
    @GetMapping("/checkout/{checkoutId}")
    public CheckoutResponse checkout(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID checkoutId) {
        return CheckoutResponse.from(service.get(principal.userId(), checkoutId));
    }

    private static AddressInput input(AddressRequest body) {
        if (body == null) return null;
        return new AddressInput(body.recipientName(), body.phone(), body.provinceCode(), body.provinceName(), body.wardCode(), body.wardName(), body.addressLine(), body.postalCode(), body.label(), body.isDefault());
    }
}
