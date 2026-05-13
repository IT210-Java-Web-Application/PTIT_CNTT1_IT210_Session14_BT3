package com.rk.bt3.demo;

import com.rk.bt3.service.ProductService;

public class FlashSaleDemo {

    public static void run() {

        ProductService service = new ProductService();

        for (int i = 1; i <= 10; i++) {
            Thread thread = new Thread(() -> {
                service.buyProduct(1L);
            });

            thread.setName("User-" + i);

            thread.start();
        }
    }
}
