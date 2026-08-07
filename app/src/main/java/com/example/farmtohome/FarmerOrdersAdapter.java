package com.example.farmtohome;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class FarmerOrdersAdapter extends RecyclerView.Adapter<FarmerOrdersAdapter.VH> {

    public static class Row {
        public final String key;
        public final Order order;

        public Row(String key, Order order) {
            this.key = key;
            this.order = order;
        }
    }

    public interface ActionListener {
        void onMarkDelivered(String key);

        void onReject(String key, String reason);
    }

    private final List<Row> rows;
    private final ActionListener actionListener;

    public FarmerOrdersAdapter(List<Row> rows, ActionListener actionListener) {
        this.rows = rows;
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order_farmer_card, parent, false);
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
        h.pricingLine.setText(
                "Unit " + PriceUtils.formatRupee(unit) + " × " + qty
                        + "  |  Total " + PriceUtils.formatRupee(line));

        String slot = formatSlot(o.deliveryDate, o.deliveryTime);
        if (slot.isEmpty()) {
            h.deliverySlotLine.setVisibility(View.GONE);
        } else {
            h.deliverySlotLine.setVisibility(View.VISIBLE);
            h.deliverySlotLine.setText(slot);
        }

        String customer = "Customer: " + safe(o.name)
                + "\nMobile: " + safe(o.mobile)
                + "\nAddress: " + safe(o.address);
        h.customerLine.setText(customer);

        String norm = OrderStatus.normalize(o.status);
        h.statusLine.setText("Status: " + norm);

        if (OrderStatus.REJECTED.equals(norm) && o.rejectionReason != null && !o.rejectionReason.isEmpty()) {
            h.rejectReasonLine.setVisibility(View.VISIBLE);
            h.rejectReasonLine.setText("Reason: " + o.rejectionReason);
        } else {
            h.rejectReasonLine.setVisibility(View.GONE);
        }

        ImageLoader.loadProduct(h.itemView.getContext(),
                o.productImageUrl != null ? o.productImageUrl : "",
                h.productImage);

        boolean actionable = OrderStatus.isActionableForFarmer(o.status);
        h.actionRow.setVisibility(actionable ? View.VISIBLE : View.GONE);

        h.btnDelivered.setOnClickListener(v ->
                new AlertDialog.Builder(v.getContext())
                        .setTitle("Mark delivered?")
                        .setMessage("Confirm this order is delivered.")
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton("Delivered", (d, w) -> actionListener.onMarkDelivered(row.key))
                        .show());

        h.btnReject.setOnClickListener(v -> showRejectDialog(v, row.key));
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

    private void showRejectDialog(View anchor, String key) {
        TextInputEditText input = new TextInputEditText(anchor.getContext());
        input.setHint("Rejection reason");
        int pad = (int) (16 * anchor.getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(anchor.getContext())
                .setTitle("Reject order")
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Reject", (d, w) -> {
                    String reason = "";
                    if (input.getText() != null) {
                        reason = input.getText().toString().trim();
                    }
                    if (reason.isEmpty()) {
                        reason = "No reason provided";
                    }
                    actionListener.onReject(key, reason);
                })
                .show();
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
        final TextView deliverySlotLine;
        final TextView customerLine;
        final TextView statusLine;
        final TextView rejectReasonLine;
        final LinearLayout actionRow;
        final MaterialButton btnDelivered;
        final MaterialButton btnReject;

        VH(@NonNull View itemView) {
            super(itemView);
            productImage = itemView.findViewById(R.id.productImage);
            productLine = itemView.findViewById(R.id.productLine);
            pricingLine = itemView.findViewById(R.id.pricingLine);
            deliverySlotLine = itemView.findViewById(R.id.deliverySlotLine);
            customerLine = itemView.findViewById(R.id.customerLine);
            statusLine = itemView.findViewById(R.id.statusLine);
            rejectReasonLine = itemView.findViewById(R.id.rejectReasonLine);
            actionRow = itemView.findViewById(R.id.actionRow);
            btnDelivered = itemView.findViewById(R.id.btnDelivered);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
