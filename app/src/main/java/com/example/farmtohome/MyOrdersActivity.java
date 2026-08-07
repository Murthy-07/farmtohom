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
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyOrdersActivity extends AppCompatActivity implements CustomerOrdersAdapter.OrderActionListener {

    private RecyclerView recyclerView;
    private TextView emptyView;
    private final List<CustomerOrdersAdapter.Row> rows = new ArrayList<>();
    private CustomerOrdersAdapter adapter;
    private DatabaseReference db;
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
        toolbar.setTitle("My orders");

        recyclerView = findViewById(R.id.recyclerView);
        emptyView = findViewById(R.id.emptyView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CustomerOrdersAdapter(rows, this);
        recyclerView.setAdapter(adapter);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        final String userId = user.getUid();
        db = FirebaseDatabase.getInstance().getReference("orders");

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
                    if (o.userId != null && o.userId.equals(userId)) {
                        rows.add(new CustomerOrdersAdapter.Row(key, o));
                    }
                }
                adapter.notifyDataSetChanged();
                boolean empty = rows.isEmpty();
                emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(MyOrdersActivity.this,
                        "Could not load orders",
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

    @Override
    public void onCancelOrder(String orderKey) {
        if (orderKey == null || orderKey.isEmpty()) {
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", OrderStatus.CANCELLED);
        updates.put("rejectionReason", null);
        db.child(orderKey).updateChildren(updates)
                .addOnSuccessListener(aVoid ->
                        Toast.makeText(this, "Order cancelled", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
