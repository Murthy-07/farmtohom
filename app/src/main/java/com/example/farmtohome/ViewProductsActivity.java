package com.example.farmtohome;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Lists products owned by the logged-in farmer with edit/delete actions.
 */
public class ViewProductsActivity extends AppCompatActivity implements FarmerProductAdapter.Listener {

    private FarmerProductAdapter adapter;
    private final List<FarmerProductAdapter.Item> items = new ArrayList<>();
    private DatabaseReference productsRef;
    private String farmerId;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_products);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        farmerId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        RecyclerView rv = findViewById(R.id.recyclerView);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FarmerProductAdapter(items, this);
        rv.setAdapter(adapter);

        productsRef = FirebaseDatabase.getInstance().getReference("products");
    }

    @Override
    protected void onStart() {
        super.onStart();
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                items.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Product p = child.getValue(Product.class);
                    String key = child.getKey();
                    if (p == null || key == null) {
                        continue;
                    }
                    if (p.farmerId != null && p.farmerId.equals(farmerId)) {
                        items.add(new FarmerProductAdapter.Item(key, p));
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(ViewProductsActivity.this,
                        "Failed to load products",
                        Toast.LENGTH_SHORT).show();
            }
        };
        productsRef.addValueEventListener(listener);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (productsRef != null && listener != null) {
            productsRef.removeEventListener(listener);
        }
    }

    @Override
    public void onEdit(String productKey) {
        Intent i = new Intent(this, EditProductActivity.class);
        i.putExtra(EditProductActivity.EXTRA_PRODUCT_KEY, productKey);
        startActivity(i);
    }

    @Override
    public void onDelete(String productKey, String productName) {
        new AlertDialog.Builder(this)
                .setTitle("Delete product")
                .setMessage("Remove \"" + productName + "\" from the catalog?")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Delete", (d, w) ->
                        FirebaseDatabase.getInstance()
                                .getReference("products")
                                .child(productKey)
                                .removeValue()
                                .addOnSuccessListener(aVoid ->
                                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show()))
                .show();
    }
}
