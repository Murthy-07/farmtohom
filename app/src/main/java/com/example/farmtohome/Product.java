package com.example.farmtohome;

public class Product {

    public String name;
    public String price;
    public String description;
    public String imageUrl;
    public String farmerId;
    public String category;
    public String deliveryDate;
    public String deliveryTime;

    public Product() {
    }

    public Product(String name, String price, String description, String imageUrl, String farmerId,
                   String category, String deliveryDate, String deliveryTime) {
        this.name = name;
        this.price = price;
        this.description = description;
        this.imageUrl = imageUrl;
        this.farmerId = farmerId;
        this.category = category;
        this.deliveryDate = deliveryDate;
        this.deliveryTime = deliveryTime;
    }

    public Product(String name, String price, String description, String imageUrl, String farmerId) {
        this(name, price, description, imageUrl, farmerId,
                ProductCategory.VEGETABLES, "", "");
    }

    public Product(String name, String price, String description, String imageUrl) {
        this(name, price, description, imageUrl, "",
                ProductCategory.VEGETABLES, "", "");
    }

    public String getName() {
        return name != null ? name : "";
    }

    public String getPrice() {
        return price != null ? price : "0";
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public String getImageUrl() {
        return imageUrl != null ? imageUrl : "";
    }

    public String getFarmerId() {
        return farmerId != null ? farmerId : "";
    }

    public String getCategory() {
        return ProductCategory.normalize(category);
    }

    public String getDeliveryDate() {
        return deliveryDate != null ? deliveryDate : "";
    }

    public String getDeliveryTime() {
        return deliveryTime != null ? deliveryTime : "";
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setFarmerId(String farmerId) {
        this.farmerId = farmerId;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setDeliveryDate(String deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public void setDeliveryTime(String deliveryTime) {
        this.deliveryTime = deliveryTime;
    }
}
