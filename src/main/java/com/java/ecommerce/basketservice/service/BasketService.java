package com.java.ecommerce.basketservice.service;

import com.java.ecommerce.basketservice.client.response.PlatziProductResponse;
import com.java.ecommerce.basketservice.controller.request.BasketRequest;
import com.java.ecommerce.basketservice.controller.request.PaymentRequest;
import com.java.ecommerce.basketservice.entity.Basket;
import com.java.ecommerce.basketservice.entity.Product;
import com.java.ecommerce.basketservice.entity.Status;
import com.java.ecommerce.basketservice.exceptions.BusinessException;
import com.java.ecommerce.basketservice.exceptions.DataNotFoundException;
import com.java.ecommerce.basketservice.repository.BasketRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BasketService {

    private final BasketRepository basketRepository;
    private final ProductService productService;

    public Basket getBasketById(String id){
        return basketRepository.findById(id).orElseThrow(() -> new DataNotFoundException("Carrinho não encontrado!"));
    }

    public Basket createBasket(BasketRequest basketRequest){
        basketRepository.findByClientAndStatus(basketRequest.clientId(), Status.OPEN)
                .ifPresent(basket -> {
                    throw new BusinessException("Esse carrinho já está aberto para esse cliente.");
                });

        List<Product> products = getProducts(basketRequest);

        Basket basket = Basket.builder()
                .client(basketRequest.clientId())
                .status(Status.OPEN)
                .products(products)
                .build();

        basket.calculateTotalPrice();
        return basketRepository.save(basket);
    }

    public Basket updateBasket(String basketId, BasketRequest basketRequest){
        Basket savedBasket = getBasketById(basketId);

        List<Product> products = getProducts(basketRequest);

        savedBasket.setProducts(products);
        savedBasket.calculateTotalPrice();
        return basketRepository.save(savedBasket);
    }

    public Basket payBasket(String basketId, PaymentRequest request){
        Basket savedBasket = getBasketById(basketId);
        savedBasket.setPaymentMethod(request.getPaymentMethod());
        savedBasket.setStatus(Status.SOLD);
        return basketRepository.save(savedBasket);
    }

    public void deleteBasket(String id){
        basketRepository.delete(getBasketById(id));
    }

    private @NonNull List<Product> getProducts(BasketRequest basketRequest) {
        List<Product> products = new ArrayList<>();
        basketRequest.products().forEach(productRequest -> {
            PlatziProductResponse platziProductResponse = productService.getProductById(productRequest.id());

            products.add(Product.builder()
                    .id(platziProductResponse.id())
                    .title(platziProductResponse.title())
                    .price(platziProductResponse.price())
                    .quantity(productRequest.quantity())
                    .build());
        });
        return products;
    }
}
