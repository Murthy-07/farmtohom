package com.example.farmtohome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class CartActivity extends AppCompatActivity {

    private ListView listView;
    private TextView totalPriceText;

    private final ArrayList<Cart> cartList = new ArrayList<>();
    private final ArrayList<String> keys = new ArrayList<>();

    private CartAdapter adapter;
    private DatabaseReference db;
    private ValueEventListener listener;

    private double cartTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        listView = findViewById(R.id.listView);
        totalPriceText = findViewById(R.id.totalPrice);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        db = FirebaseDatabase.getInstance().getReference("cart");

        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {

                cartList.clear();
                keys.clear();
                cartTotal = 0;

                for (DataSnapshot data : snapshot.getChildren()) {
                    Cart c = data.getValue(Cart.class);
                    String key = data.getKey();

                    if (c != null && key != null
                            && c.userId != null
                            && c.userId.equals(userId)) {

                        cartList.add(c);
                        keys.add(key);
                        cartTotal += PriceUtils.parsePrice(c.price) * c.quantity;
                    }
                }

                adapter = new CartAdapter(CartActivity.this, cartList, keys);
                listView.setAdapter(adapter);

                totalPriceText.setText("Total: " + PriceUtils.formatRupee(cartTotal));
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(CartActivity.this,
                        "Failed to load cart",
                        Toast.LENGTH_SHORT).show();
            }
        };
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (db != null && listener != null) {
            db.addValueEventListener(listener);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (db != null && listener != null) {
            db.removeEventListener(listener);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    public void checkoutAll(View view) {
        if (cartTotal <= 0) {
            Toast.makeText(this, "Cart is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra("totalPrice", cartTotal);
        startActivity(intent);
    }
}
