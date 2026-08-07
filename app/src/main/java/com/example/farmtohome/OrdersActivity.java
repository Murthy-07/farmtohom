package com.example.farmtohome;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Farmer: view orders for this farm and mark Delivered / Rejected.
 */
public class OrdersActivity extends AppCompatActivity implements FarmerOrdersAdapter.ActionListener {

    private RecyclerView recyclerView;
    private TextView emptyView;
    private final List<FarmerOrdersAdapter.Row> rows = new ArrayList<>();
    private FarmerOrdersAdapter adapter;
    private DatabaseReference db;
    private String farmerId;
    private ValueEventListener listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_orders);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setTitle("Farmer orders");

        recyclerView = findViewById(R.id.recyclerView);
        emptyView = findViewById(R.id.emptyView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FarmerOrdersAdapter(rows, this);
        recyclerView.setAdapter(adapter);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        farmerId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db = FirebaseDatabase.getInstance().getReference("orders");
    }

    @Override
    protected void onStart() {
        super.onStart();
        listener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                rows.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Order o = data.getValue(Order.class);
                    String key = data.getKey();
                    if (o == null || key == null) {
                        continue;
                    }
                    if (o.farmerId != null && o.farmerId.equals(farmerId)) {
                        rows.add(new FarmerOrdersAdapter.Row(key, o));
                    }
                }
                adapter.notifyDataSetChanged();
                boolean empty = rows.isEmpty();
                emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(OrdersActivity.this,
                        "Error: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        };
        if (db != null) {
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
    public void onMarkDelivered(String key) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", OrderStatus.DELIVERED);
        updates.put("rejectionReason", null);
        db.child(key).updateChildren(updates)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Marked as Delivered", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onReject(String key, String reason) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", OrderStatus.REJECTED);
        updates.put("rejectionReason", reason);
        db.child(key).updateChildren(updates)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Order rejected", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
