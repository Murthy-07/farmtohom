package com.example.farmtohome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class FarmerActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_farmer);
    }

    public void openAddProduct(View view) {
        startActivity(new Intent(this, AddProductActivity.class));
    }

    public void openMyProducts(View view) {
        startActivity(new Intent(this, ViewProductsActivity.class));
    }

    public void openOrders(View view) {
        startActivity(new Intent(this, OrdersActivity.class));
    }

    public void logoutUser(View view) {
        FirebaseAuth.getInstance().signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
