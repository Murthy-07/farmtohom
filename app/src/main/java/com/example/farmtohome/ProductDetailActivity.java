package com.example.farmtohome;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Build;
import android.os.Bundle;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Rich product page: hero image, details, delivery slot pickers, add to cart.
 */
public class ProductDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_KEY = "productKey";

    private String productKey;
    private Product loadedProduct;

    private TextView deliveryDateSummary;
    private TextView deliveryTimeSummary;
    private TextInputEditText quantityField;
    private ProgressBar detailProgress;
    private MaterialButton btnAddToCart;

    private String selectedDateStr = "";
    private String selectedTimeStr = "";

    private final Calendar datePickerCalendar = Calendar.getInstance();
    private int pickedHour = 10;
    private int pickedMinute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        productKey = getIntent().getStringExtra(EXTRA_PRODUCT_KEY);
        if (productKey == null || productKey.isEmpty()) {
            Toast.makeText(this, "Invalid product", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        deliveryDateSummary = findViewById(R.id.deliveryDateSummary);
        deliveryTimeSummary = findViewById(R.id.deliveryTimeSummary);
        quantityField = findViewById(R.id.quantity);
        detailProgress = findViewById(R.id.detailProgress);
        btnAddToCart = findViewById(R.id.btnAddToCart);

        findViewById(R.id.btnPickDate).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnPickTime).setOnClickListener(v -> showTimePicker());
        btnAddToCart.setOnClickListener(v -> addToCartWithAnimation());

        loadProduct();
    }

    private void loadProduct() {
        detailProgress.setVisibility(android.view.View.VISIBLE);
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("products").child(productKey);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                detailProgress.setVisibility(android.view.View.GONE);
                try {
                    Product p = snapshot.getValue(Product.class);
                    if (p == null) {
                        Toast.makeText(ProductDetailActivity.this, "Product not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    loadedProduct = p;
                    bindProduct(p);
                } catch (Exception e) {
                    Toast.makeText(ProductDetailActivity.this, "Could not load product", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                detailProgress.setVisibility(android.view.View.GONE);
                Toast.makeText(ProductDetailActivity.this,
                        "Failed to load: " + (error.getMessage() != null ? error.getMessage() : "error"),
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void bindProduct(Product p) {
        TextView name = findViewById(R.id.productName);
        TextView price = findViewById(R.id.productPrice);
        TextView desc = findViewById(R.id.productDescription);
        Chip categoryChip = findViewById(R.id.categoryChip);
        ImageView hero = findViewById(R.id.heroImage);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);

        name.setText(p.getName());
        price.setText(PriceUtils.formatRupee(PriceUtils.parsePrice(p.getPrice())));
        desc.setText(p.getDescription());
        categoryChip.setText(p.getCategory());
        toolbar.setTitle(p.getName());

        ImageLoader.loadProductHero(this, p.getImageUrl(), hero);

        selectedDateStr = p.getDeliveryDate() != null ? p.getDeliveryDate().trim() : "";
        selectedTimeStr = p.getDeliveryTime() != null ? p.getDeliveryTime().trim() : "";

        if (selectedDateStr.isEmpty()) {
            selectedDateStr = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                    .format(datePickerCalendar.getTime());
        }
        if (selectedTimeStr.isEmpty()) {
            Calendar t = timeCalendar();
            selectedTimeStr = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                    .format(t.getTime());
        }

        deliveryDateSummary.setText(selectedDateStr);
        deliveryTimeSummary.setText(selectedTimeStr);
    }

    private Calendar timeCalendar() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, pickedHour);
        c.set(Calendar.MINUTE, pickedMinute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private void showDatePicker() {
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    datePickerCalendar.set(year, month, dayOfMonth);
                    selectedDateStr = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                            .format(datePickerCalendar.getTime());
                    deliveryDateSummary.setText(selectedDateStr);
                },
                datePickerCalendar.get(Calendar.YEAR),
                datePickerCalendar.get(Calendar.MONTH),
                datePickerCalendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void showTimePicker() {
        boolean is24h = android.text.format.DateFormat.is24HourFormat(this);
        new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    pickedHour = hourOfDay;
                    pickedMinute = minute;
                    Calendar c = timeCalendar();
                    selectedTimeStr = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                            .format(c.getTime());
                    deliveryTimeSummary.setText(selectedTimeStr);
                },
                pickedHour,
                pickedMinute,
                is24h
        ).show();
    }

    private void addToCartWithAnimation() {
        try {
            btnAddToCart.startAnimation(AnimationUtils.loadAnimation(this, R.anim.button_press));
        } catch (Exception ignored) {
        }
        addToCart();
    }

    private void addToCart() {
        if (loadedProduct == null) {
            Toast.makeText(this, "Product not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDateStr == null || selectedDateStr.trim().isEmpty()
                || selectedTimeStr == null || selectedTimeStr.trim().isEmpty()) {
            Toast.makeText(this, "Please choose delivery date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show();
            return;
        }

        int quantity = 1;
        try {
            if (quantityField.getText() != null) {
                String q = quantityField.getText().toString().trim();
                if (!q.isEmpty()) {
                    quantity = Integer.parseInt(q);
                }
            }
        } catch (NumberFormatException e) {
            quantity = 1;
        }
        if (quantity < 1) {
            quantity = 1;
        }

        Product p = loadedProduct;
        String userId = user.getUid();
        String priceStored = p.price != null ? p.price : PriceUtils.formatForStorage(0);

        Cart cart = new Cart(
                p.getName(),
                priceStored,
                quantity,
                userId,
                p.getFarmerId(),
                p.getImageUrl(),
                selectedDateStr.trim(),
                selectedTimeStr.trim(),
                p.getCategory()
        );

        try {
            FirebaseDatabase.getInstance()
                    .getReference("cart")
                    .push()
                    .setValue(cart)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(ProductDetailActivity.this, "Added to cart", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(ProductDetailActivity.this,
                                    "Could not add: " + (e.getMessage() != null ? e.getMessage() : "error"),
                                    Toast.LENGTH_LONG).show());
        } catch (Exception e) {
            Toast.makeText(this, "Could not add to cart", Toast.LENGTH_SHORT).show();
        }
    }
}
