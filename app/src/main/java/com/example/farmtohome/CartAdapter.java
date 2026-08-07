package com.example.farmtohome;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class CartAdapter extends ArrayAdapter<Cart> {

    private final ArrayList<String> keys;

    public CartAdapter(Context context, ArrayList<Cart> list, ArrayList<String> keys) {
        super(context, 0, list);
        this.keys = keys;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_cart, parent, false);
        }

        Cart c = getItem(position);
        if (c == null || position >= keys.size()) {
            return convertView;
        }

        ImageView thumb = convertView.findViewById(R.id.thumb);
        TextView name = convertView.findViewById(R.id.name);
        TextView price = convertView.findViewById(R.id.price);
        TextView qty = convertView.findViewById(R.id.qty);
        Button plus = convertView.findViewById(R.id.plus);
        Button minus = convertView.findViewById(R.id.minus);
        Button remove = convertView.findViewById(R.id.removeBtn);

        name.setText(c.productName != null ? c.productName : "—");
        price.setText(PriceUtils.formatRupee(PriceUtils.parsePrice(c.price)));
        qty.setText(String.valueOf(c.quantity));

        ImageLoader.loadProduct(getContext(),
                c.imageUrl != null ? c.imageUrl : "",
                thumb);

        String key = keys.get(position);

        plus.setOnClickListener(v -> {
            if (c.userId == null) {
                return;
            }
            int newQty = c.quantity + 1;
            FirebaseDatabase.getInstance()
                    .getReference("cart")
                    .child(key)
                    .child("quantity")
                    .setValue(newQty);
        });

        minus.setOnClickListener(v -> {
            if (c.userId == null) {
                return;
            }
            if (c.quantity > 1) {
                FirebaseDatabase.getInstance()
                        .getReference("cart")
                        .child(key)
                        .child("quantity")
                        .setValue(c.quantity - 1);
            }
        });

        remove.setOnClickListener(v ->
                FirebaseDatabase.getInstance()
                        .getReference("cart")
                        .child(key)
                        .removeValue());

        return convertView;
    }
}
