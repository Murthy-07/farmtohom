package com.example.farmtohome;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class CheckoutActivity extends AppCompatActivity {

    private TextInputEditText nameField;
    private TextInputEditText mobileField;
    private TextInputEditText addressField;
    private TextView totalText;
    private ProgressBar checkoutProgress;
    private MaterialButton btnPlaceOrder;
    private DatabaseReference db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        nameField = findViewById(R.id.name);
        mobileField = findViewById(R.id.mobile);
        addressField = findViewById(R.id.address);
        totalText = findViewById(R.id.totalText);
        checkoutProgress = findViewById(R.id.checkoutProgress);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);
        db = FirebaseDatabase.getInstance().getReference();

        double fromIntent = getIntent().getDoubleExtra("totalPrice", -1);
        refreshCartTotal(fromIntent);
    }

    /** Shows sum of (unit price × quantity) for the signed-in user's cart. */
    private void refreshCartTotal(double intentFallback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            totalText.setText("Cart total: " + PriceUtils.formatRupee(0));
            return;
        }
        String userId = user.getUid();

        db.child("cart").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                double sum = 0;
                for (DataSnapshot data : snapshot.getChildren()) {
                    Cart c = data.getValue(Cart.class);
                    if (c != null && c.userId != null && c.userId.equals(userId)) {
                        sum += PriceUtils.parsePrice(c.price) * c.quantity;
                    }
                }
                double shown = sum > 0 ? sum : Math.max(intentFallback, 0);
                totalText.setText("Cart total: " + PriceUtils.formatRupee(shown));
            }

            @Override
            public void onCancelled(DatabaseError error) {
                double shown = Math.max(intentFallback, 0);
                totalText.setText("Cart total: " + PriceUtils.formatRupee(shown));
            }
        });
    }

    public void placeOrder(View view) {
        String n = textOf(nameField);
        String m = textOf(mobileField);
        String a = textOf(addressField);

        if (n.isEmpty() || m.isEmpty() || a.isEmpty()) {
            Toast.makeText(this, "Fill all details", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show();
            return;
        }
        String userId = user.getUid();

        checkoutProgress.setVisibility(View.VISIBLE);
        btnPlaceOrder.setEnabled(false);

        db.child("cart").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                try {
                    List<DataSnapshot> mine = new ArrayList<>();
                    if (snapshot != null && snapshot.exists()) {
                        for (DataSnapshot data : snapshot.getChildren()) {
                            Cart c = data.getValue(Cart.class);
                            if (c != null && c.userId != null && c.userId.equals(userId)) {
                                mine.add(data);
                            }
                        }
                    }

                    if (mine.isEmpty()) {
                        checkoutProgress.setVisibility(View.GONE);
                        btnPlaceOrder.setEnabled(true);
                        Toast.makeText(CheckoutActivity.this, "Cart is empty", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    for (DataSnapshot data : mine) {
                        Cart c = data.getValue(Cart.class);
                        if (c == null) {
                            continue;
                        }
                        String slotDate = c.deliveryDate != null ? c.deliveryDate.trim() : "";
                        String slotTime = c.deliveryTime != null ? c.deliveryTime.trim() : "";
                        if (slotDate.isEmpty() || slotTime.isEmpty()) {
                            checkoutProgress.setVisibility(View.GONE);
                            btnPlaceOrder.setEnabled(true);
                            Toast.makeText(CheckoutActivity.this,
                                    "Each item needs a delivery date and time. Open a product, choose date & time, then add to cart again.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                    }

                    for (DataSnapshot data : mine) {
                        Cart c = data.getValue(Cart.class);
                        if (c == null) {
                            continue;
                        }
                        double unit = PriceUtils.parsePrice(c.price);
                        String storedUnit = PriceUtils.formatForStorage(unit);

                        Order order = new Order(
                                c.productName != null ? c.productName : "Product",
                                storedUnit,
                                c.quantity,
                                userId,
                                n,
                                m,
                                a,
                                "COD",
                                OrderStatus.PENDING,
                                c.farmerId != null ? c.farmerId : "",
                                c.imageUrl != null ? c.imageUrl : "",
                                c.deliveryDate != null ? c.deliveryDate : "",
                                c.deliveryTime != null ? c.deliveryTime : "",
                                null
                        );

                        db.child("orders").push().setValue(order);
                    }

                    for (DataSnapshot data : mine) {
                        data.getRef().removeValue();
                    }

                    checkoutProgress.setVisibility(View.GONE);
                    btnPlaceOrder.setEnabled(true);
                    Toast.makeText(CheckoutActivity.this,
                            "Order placed successfully",
                            Toast.LENGTH_SHORT).show();
                    finish();
                } catch (Exception e) {
                    checkoutProgress.setVisibility(View.GONE);
                    btnPlaceOrder.setEnabled(true);
                    Toast.makeText(CheckoutActivity.this,
                            "Could not complete checkout",
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                checkoutProgress.setVisibility(View.GONE);
                btnPlaceOrder.setEnabled(true);
                Toast.makeText(CheckoutActivity.this,
                        "Failed to place order",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static String textOf(TextInputEditText field) {
        if (field == null || field.getText() == null) {
            return "";
        }
        return field.getText().toString().trim();
    }
}
