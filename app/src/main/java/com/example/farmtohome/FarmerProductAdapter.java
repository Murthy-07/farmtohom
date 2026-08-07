package com.example.farmtohome;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class FarmerProductAdapter extends RecyclerView.Adapter<FarmerProductAdapter.VH> {

    public interface Listener {
        void onEdit(String productKey);

        void onDelete(String productKey, String productName);
    }

    public static class Item {
        public final String key;
        public final Product product;

        public Item(String key, Product product) {
            this.key = key;
            this.product = product;
        }
    }

    private final List<Item> items;
    private final Listener listener;

    public FarmerProductAdapter(List<Item> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_farmer_product_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Item row = items.get(position);
        Product p = row.product;

        h.name.setText(p.name != null ? p.name : "—");
        h.price.setText(PriceUtils.formatRupee(PriceUtils.parsePrice(p.price)));
        h.desc.setText(p.description != null ? p.description : "");
        h.categoryLine.setText("Category: " + p.getCategory());

        ImageLoader.loadProduct(h.itemView.getContext(), p.getImageUrl(), h.image);

        h.btnEdit.setOnClickListener(v -> listener.onEdit(row.key));
        h.btnDelete.setOnClickListener(v -> {
            String label = p.name != null ? p.name : "item";
            listener.onDelete(row.key, label);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name;
        final TextView price;
        final TextView desc;
        final TextView categoryLine;
        final MaterialButton btnEdit;
        final MaterialButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.image);
            name = itemView.findViewById(R.id.name);
            price = itemView.findViewById(R.id.price);
            desc = itemView.findViewById(R.id.desc);
            categoryLine = itemView.findViewById(R.id.categoryLine);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
