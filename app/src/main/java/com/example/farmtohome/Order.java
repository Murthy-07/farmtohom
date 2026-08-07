package com.example.farmtohome;

public class Order {

    public String productName;
    public String price;
    public int quantity;

    public String userId;
    public String name;
    public String mobile;
    public String address;

    public String payment;
    public String status;

    public String farmerId;
    /** Set when status is {@link OrderStatus#REJECTED}. */
    public String rejectionReason;

    /** Snapshot from product when the order is placed. */
    public String productImageUrl;
    public String deliveryDate;
    public String deliveryTime;

    public Order() {
    }

    public Order(String productName, String price, int quantity,
                 String userId, String name, String mobile, String address,
                 String payment, String status, String farmerId) {
        this(productName, price, quantity, userId, name, mobile, address,
                payment, status, farmerId, null, null, null, null);
    }

    public Order(String productName, String price, int quantity,
                 String userId, String name, String mobile, String address,
                 String payment, String status, String farmerId, String rejectionReason) {
        this(productName, price, quantity, userId, name, mobile, address,
                payment, status, farmerId, null, null, null, rejectionReason);
    }

    public Order(String productName, String price, int quantity,
                 String userId, String name, String mobile, String address,
                 String payment, String status, String farmerId,
                 String productImageUrl, String deliveryDate, String deliveryTime,
                 String rejectionReason) {

        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
        this.userId = userId;
        this.name = name;
        this.mobile = mobile;
        this.address = address;
        this.payment = payment;
        this.status = status;
        this.farmerId = farmerId;
        this.rejectionReason = rejectionReason;
        this.productImageUrl = productImageUrl != null ? productImageUrl : "";
        this.deliveryDate = deliveryDate != null ? deliveryDate : "";
        this.deliveryTime = deliveryTime != null ? deliveryTime : "";
    }

    public double lineTotal() {
        return PriceUtils.parsePrice(price) * quantity;
    }
}
