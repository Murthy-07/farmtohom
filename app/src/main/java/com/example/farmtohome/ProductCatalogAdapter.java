package com.example.farmtohome;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Customer home grid: compact cards (Flipkart-style) + quick add.
 */
public class ProductCatalogAdapter extends RecyclerView.Adapter<ProductCatalogAdapter.VH> {

    public interface ProductCatalogListener {
        void onOpenProductDetail(@NonNull String productKey);
    }

    public static class Row {
        public final String key;
        public final Product product;

        public Row(String key, Product product) {
            this.key = key;
            this.product = product;
        }
    }

    private final List<Row> rows;
    @Nullable
    private final ProductCatalogListener listener;

    public ProductCatalogAdapter(List<Row> rows, @Nullable ProductCatalogListener listener) {
        this.rows = rows != null ? rows : new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        if (rows == null || position < 0 || position >= rows.size()) {
            return;
        }
        Row row = rows.get(position);
        if (row == null || row.product == null || row.key == null) {
            return;
        }
        Product p = row.product;

        try {
            h.name.setText(p.name != null ? p.name : "—");
            h.price.setText(PriceUtils.formatRupee(PriceUtils.parsePrice(p.price)));
            ImageLoader.loadProduct(h.itemView.getContext(), p.getImageUrl(), h.image);

            h.openDetailArea.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOpenProductDetail(row.key);
                }
            });

            h.btnAdd.setOnClickListener(v -> quickAddToCart(h.itemView, p));
        } catch (Exception e) {
            Toast.makeText(h.itemView.getContext(), "Could not show product", Toast.LENGTH_SHORT).show();
        }
    }

    private void quickAddToCart(View anchor, Product p) {
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                Toast.makeText(anchor.getContext(), "Login required", Toast.LENGTH_SHORT).show();
                return;
            }

            String userId = user.getUid();
            String priceStored = p.price != null ? p.price : PriceUtils.formatForStorage(0);
            String dDate = p.getDeliveryDate() != null ? p.getDeliveryDate().trim() : "";
            String dTime = p.getDeliveryTime() != null ? p.getDeliveryTime().trim() : "";
            if (dDate.isEmpty()) {
                dDate = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                        .format(Calendar.getInstance().getTime());
            }
            if (dTime.isEmpty()) {
                dTime = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                        .format(Calendar.getInstance().getTime());
            }
            Cart cart = new Cart(
                    p.name != null ? p.name : "Product",
                    priceStored,
                    1,
                    userId,
                    p.farmerId != null ? p.farmerId : "",
                    p.getImageUrl(),
                    dDate,
                    dTime,
                    p.getCategory()
            );

            FirebaseDatabase.getInstance()
                    .getReference("cart")
                    .push()
                    .setValue(cart)
                    .addOnSuccessListener(unused ->
                            Toast.makeText(anchor.getContext(), "Added to cart", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e ->
                            Toast.makeText(anchor.getContext(),
                                    "Could not add: " + (e.getMessage() != null ? e.getMessage() : ""),
                                    Toast.LENGTH_SHORT).show());
        } catch (Exception e) {
            Toast.makeText(anchor.getContext(), "Could not add to cart", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int getItemCount() {
        return rows == null ? 0 : rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final View openDetailArea;
        final ImageView image;
        final TextView name;
        final TextView price;
        final MaterialButton btnAdd;

        VH(@NonNull View itemView) {
            super(itemView);
            openDetailArea = itemView.findViewById(R.id.openDetailArea);
            image = itemView.findViewById(R.id.image);
            name = itemView.findViewById(R.id.name);
            price = itemView.findViewById(R.id.price);
            btnAdd = itemView.findViewById(R.id.btnAddCart);
        }
    }
}
