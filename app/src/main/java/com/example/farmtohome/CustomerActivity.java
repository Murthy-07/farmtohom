package com.example.farmtohome;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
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
import java.util.Locale;

public class CustomerActivity extends AppCompatActivity {

    private final List<ProductCatalogAdapter.Row> allRows = new ArrayList<>();
    private final List<ProductCatalogAdapter.Row> displayRows = new ArrayList<>();
    private ProductCatalogAdapter adapter;
    private DatabaseReference db;
    private ValueEventListener listener;

    private TextInputEditText searchInput;
    private Spinner categorySpinner;
    private ProgressBar loadingProducts;
    private String categoryFilter = "All";
    private boolean initialLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_customer);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Could not open screen: " + (e.getClass().getSimpleName()),
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
        }

        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        searchInput = findViewById(R.id.searchInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        loadingProducts = findViewById(R.id.loadingProducts);
        RecyclerView rv = findViewById(R.id.recyclerView);

        if (rv == null) {
            Toast.makeText(this, "Layout error", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        GridLayoutManager glm = new GridLayoutManager(this, 2);
        rv.setLayoutManager(glm);
        adapter = new ProductCatalogAdapter(displayRows, productKey -> {
            try {
                Intent i = new Intent(CustomerActivity.this, ProductDetailActivity.class);
                i.putExtra(ProductDetailActivity.EXTRA_PRODUCT_KEY, productKey);
                startActivity(i);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            } catch (Exception e) {
                Toast.makeText(CustomerActivity.this, "Unable to open product", Toast.LENGTH_SHORT).show();
            }
        });
        rv.setAdapter(adapter);

        if (searchInput != null) {
            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    applyFiltersSafe();
                }
            });
        }

        if (categorySpinner != null) {
            try {
                java.util.List<String> categories = new java.util.ArrayList<>();
                categories.add("All");
                categories.add(ProductCategory.VEGETABLES);
                categories.add(ProductCategory.FRUITS);
                categories.add(ProductCategory.SEEDS);
                android.widget.ArrayAdapter<String> categoryAdapter = new android.widget.ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categories
                );
                categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                categorySpinner.setAdapter(categoryAdapter);
                categorySpinner.setSelection(0, false);
                categorySpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        try {
                            Object selected = parent.getItemAtPosition(position);
                            categoryFilter = selected != null ? selected.toString() : "All";
                            applyFiltersSafe();
                        } catch (Exception e) {
                            Toast.makeText(CustomerActivity.this, "Filter error", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {
                        categoryFilter = "All";
                        applyFiltersSafe();
                    }
                });
            } catch (Exception e) {
                Toast.makeText(this, "Category filter unavailable", Toast.LENGTH_SHORT).show();
            }
        }

        try {
            db = FirebaseDatabase.getInstance().getReference("products");
        } catch (Exception e) {
            Toast.makeText(this, "Database unavailable", Toast.LENGTH_SHORT).show();
            db = null;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (db == null) {
            return;
        }
        if (loadingProducts != null) {
            loadingProducts.setVisibility(View.VISIBLE);
        }
        initialLoad = true;

        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                try {
                    allRows.clear();
                    if (snapshot != null && snapshot.exists()) {
                        for (DataSnapshot data : snapshot.getChildren()) {
                            try {
                                Product p = data.getValue(Product.class);
                                String key = data.getKey();
                                if (p != null && key != null) {
                                    allRows.add(new ProductCatalogAdapter.Row(key, p));
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    }
                    if (initialLoad && loadingProducts != null) {
                        loadingProducts.setVisibility(View.GONE);
                        initialLoad = false;
                    }
                    applyFiltersSafe();
                } catch (Exception e) {
                    if (loadingProducts != null) {
                        loadingProducts.setVisibility(View.GONE);
                    }
                    Toast.makeText(CustomerActivity.this, "Could not read products", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                if (loadingProducts != null) {
                    loadingProducts.setVisibility(View.GONE);
                }
                Toast.makeText(CustomerActivity.this,
                        "Failed to load products",
                        Toast.LENGTH_SHORT).show();
            }
        };
        try {
            db.addValueEventListener(listener);
        } catch (Exception e) {
            if (loadingProducts != null) {
                loadingProducts.setVisibility(View.GONE);
            }
            Toast.makeText(this, "Could not attach catalog listener", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        detachCatalogListener();
    }

    @Override
    protected void onDestroy() {
        detachCatalogListener();
        super.onDestroy();
    }

    private void detachCatalogListener() {
        try {
            if (db != null && listener != null) {
                db.removeEventListener(listener);
            }
        } catch (Exception ignored) {
        }
        listener = null;
    }

    private void applyFiltersSafe() {
        try {
            applyFilters();
        } catch (Exception e) {
            Toast.makeText(this, "Could not apply filters", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyFilters() {
        String q = "";
        if (searchInput != null && searchInput.getText() != null) {
            q = searchInput.getText().toString().trim().toLowerCase(Locale.US);
        }

        displayRows.clear();
        for (ProductCatalogAdapter.Row row : allRows) {
            if (row == null || row.product == null) {
                continue;
            }
            Product p = row.product;
            if (!q.isEmpty()) {
                String name = p.getName() != null ? p.getName().toLowerCase(Locale.US) : "";
                if (!name.contains(q)) {
                    continue;
                }
            }
            if (!ProductCategory.matchesFilter(p.category, categoryFilter)) {
                continue;
            }
            displayRows.add(row);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    public void openCart(View view) {
        try {
            startActivity(new Intent(this, CartActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open cart", Toast.LENGTH_SHORT).show();
        }
    }

    public void openMyOrders(View view) {
        try {
            startActivity(new Intent(this, MyOrdersActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open orders", Toast.LENGTH_SHORT).show();
        }
    }

    public void logoutUser(View view) {
        try {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Logout failed", Toast.LENGTH_SHORT).show();
        }
    }
}
