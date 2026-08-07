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

public class CustomerOrdersAdapter extends RecyclerView.Adapter<CustomerOrdersAdapter.VH> {

    public interface OrderActionListener {
        void onCancelOrder(String orderKey);
    }

    public static class Row {
        public final String key;
        public final Order order;

        public Row(String key, Order order) {
            this.key = key;
            this.order = order;
        }
    }

    private final List<Row> rows;
    private final OrderActionListener actionListener;

    public CustomerOrdersAdapter(List<Row> rows, OrderActionListener actionListener) {
        this.rows = rows;
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order_customer_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Row row = rows.get(position);
        Order o = row.order;

        String product = o.productName != null ? o.productName : "—";
        double unit = PriceUtils.parsePrice(o.price);
        int qty = o.quantity;
        double line = o.lineTotal();

        h.productLine.setText("Product: " + product);
        h.pricingLine.setText("Unit " + PriceUtils.formatRupee(unit) + " × " + qty);
        h.totalLine.setText("Order total: " + PriceUtils.formatRupee(line));

        String slot = formatSlot(o.deliveryDate, o.deliveryTime);
        if (slot.isEmpty()) {
            h.deliverySlotLine.setVisibility(View.GONE);
        } else {
            h.deliverySlotLine.setVisibility(View.VISIBLE);
            h.deliverySlotLine.setText(slot);
        }

        String norm = OrderStatus.normalize(o.status);
        h.statusLine.setText("Status: " + norm);

        h.addressLine.setText("Deliver to: " + safe(o.address));

        if (OrderStatus.REJECTED.equals(norm) && o.rejectionReason != null && !o.rejectionReason.isEmpty()) {
            h.rejectReasonLine.setVisibility(View.VISIBLE);
            h.rejectReasonLine.setText("Rejection reason: " + o.rejectionReason);
        } else {
            h.rejectReasonLine.setVisibility(View.GONE);
        }

        ImageLoader.loadProduct(h.itemView.getContext(), safeUrl(o.productImageUrl), h.productImage);

        boolean canCancel = OrderStatus.isCancellableByCustomer(o.status);
        h.btnCancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        h.btnCancel.setOnClickListener(v -> actionListener.onCancelOrder(row.key));
    }

    private static String formatSlot(String date, String time) {
        boolean hasDate = date != null && !date.isEmpty();
        boolean hasTime = time != null && !time.isEmpty();
        if (!hasDate && !hasTime) {
            return "";
        }
        if (hasDate && hasTime) {
            return "Scheduled delivery: " + date + " · " + time;
        }
        if (hasDate) {
            return "Scheduled delivery: " + date;
        }
        return "Scheduled delivery: " + time;
    }

    private static String safeUrl(String url) {
        return url != null ? url : "";
    }

    private static String safe(String s) {
        return s != null ? s : "—";
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView productImage;
        final TextView productLine;
        final TextView pricingLine;
        final TextView totalLine;
        final TextView deliverySlotLine;
        final TextView statusLine;
        final TextView addressLine;
        final TextView rejectReasonLine;
        final MaterialButton btnCancel;

        VH(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.productImage);
            productLine = itemView.findViewById(R.id.productLine);
            pricingLine = itemView.findViewById(R.id.pricingLine);
            totalLine = itemView.findViewById(R.id.totalLine);
            deliverySlotLine = itemView.findViewById(R.id.deliverySlotLine);
            statusLine = itemView.findViewById(R.id.statusLine);
            addressLine = itemView.findViewById(R.id.addressLine);
            rejectReasonLine = itemView.findViewById(R.id.rejectReasonLine);
            btnCancel = itemView.findViewById(R.id.btnCancelOrder);
        }
    }
}
