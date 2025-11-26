package com.proyecto.tepig_pedidos.adapters;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.zxing.WriterException;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.utils.QRGenerator;

import java.util.List;
import java.util.Map;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    private List<Order> orderList;
    private Map<String, String> itemIdToNameMap;
    private OnOrderActionListener listener;
    private ViewType viewType;

    public enum ViewType {
        PENDING,
        PREPARING,
        HISTORY
    }

    public interface OnOrderActionListener {
        void onAction(Order order);
    }

    public OrderAdapter(List<Order> orderList, Map<String, String> itemIdToNameMap, OnOrderActionListener listener, ViewType viewType) {
        this.orderList = orderList;
        this.itemIdToNameMap = itemIdToNameMap;
        this.listener = listener;
        this.viewType = viewType;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Order order = orderList.get(position);

        holder.userNameText.setText("Pedido de: " + order.getUserName());

        try {
            Bitmap bitmap = QRGenerator.generateQR(order.getOrderCode());
            holder.qrImage.setImageBitmap(bitmap);
        } catch (WriterException e) {
            holder.qrImage.setImageResource(R.drawable.ic_error);
        }

        StringBuilder itemsBuilder = new StringBuilder();
        for (Order.OrderItem cartItem : order.getItems()) {
            String itemName = itemIdToNameMap.getOrDefault(cartItem.getItemId(), "Ítem desconocido");
            itemsBuilder.append(cartItem.getQuantity())
                    .append(" x ")
                    .append(itemName);
            if (order.getItems().indexOf(cartItem) < order.getItems().size() - 1) {
                itemsBuilder.append("\n");
            }
        }
        holder.itemsListText.setText("Pedido:\n" + itemsBuilder.toString());

        // Configuración del botón de acción basada en el ViewType
        switch (viewType) {
            case PENDING:
                if (listener != null) {
                    holder.actionButton.setVisibility(View.VISIBLE);
                    holder.actionButton.setText("Aceptar");
                    holder.actionButton.setOnClickListener(v -> listener.onAction(order));
                } else {
                    holder.actionButton.setVisibility(View.GONE);
                }
                break;
            case PREPARING:
                if (listener != null) {
                    holder.actionButton.setVisibility(View.VISIBLE);
                    holder.actionButton.setText("Listo");
                    holder.actionButton.setOnClickListener(v -> listener.onAction(order));
                } else {
                    holder.actionButton.setVisibility(View.GONE);
                }
                break;
            case HISTORY:
            default:
                holder.actionButton.setVisibility(View.GONE);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView userNameText, itemsListText;
        ImageView qrImage;
        Button actionButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            userNameText = itemView.findViewById(R.id.order_user_name);
            itemsListText = itemView.findViewById(R.id.order_items_list);
            qrImage = itemView.findViewById(R.id.order_qr_image);
            actionButton = itemView.findViewById(R.id.order_action_button);
        }
    }
}