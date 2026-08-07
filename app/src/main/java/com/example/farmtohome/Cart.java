package com.example.farmtohome;

public class Cart {
    public String productName;
    public String price;
    public String userId;
    public String farmerId;
    public int quantity;
    /** Copied from product at add-to-cart time for checkout / orders. */
    public String imageUrl;
    public String deliveryDate;
    public String deliveryTime;
    public String category;

    public Cart() {
    }

    public Cart(String productName, String price, int quantity, String userId, String farmerId,
                String imageUrl, String deliveryDate, String deliveryTime, String category) {
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
        this.userId = userId;
        this.farmerId = farmerId;
        this.imageUrl = imageUrl != null ? imageUrl : "";
        this.deliveryDate = deliveryDate != null ? deliveryDate : "";
        this.deliveryTime = deliveryTime != null ? deliveryTime : "";
        this.category = category != null ? category : "";
    }

    public Cart(String productName, String price, int quantity, String userId, String farmerId) {
        this(productName, price, quantity, userId, farmerId, "", "", "", "");
    }
}
