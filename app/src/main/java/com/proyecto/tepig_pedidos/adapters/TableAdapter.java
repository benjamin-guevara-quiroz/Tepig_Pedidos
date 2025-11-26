package com.proyecto.tepig_pedidos.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ImageView; // NUEVO
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.models.Table;
import java.util.List;

public class TableAdapter extends RecyclerView.Adapter<TableAdapter.ViewHolder> {
    private List<Table> tableList;
    private OnTableActionListener listener;

    public interface OnTableActionListener {
        void onAction(Table table);
    }

    public TableAdapter(List<Table> tableList, OnTableActionListener listener) {
        this.tableList = tableList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Asegúrate de usar el R.layout.item_table correcto
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_table, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Table table = tableList.get(position);

        // El número de mesa
        holder.numberText.setText("Mesa N° " + table.getNumber());

        // MODIFICACIÓN: La capacidad se mantiene separada
        holder.capacityText.setText("Capacidad: " + table.getCapacity() + " personas");

        // Lógica del estado y color
        String status = table.isAvailable() ? "Disponible" : "Ocupada";
        holder.statusText.setText(status);

        // Colores en formato ARGB (Alpha, Red, Green, Blue)
        // #00AA00 (Verde) para Disponible, #AA0000 (Rojo) para Ocupada
        int statusColor = table.isAvailable() ? 0xFF00AA00 : 0xFFAA0000;
        holder.statusText.setTextColor(statusColor);

        // Lógica del botón de acción
        if (listener != null) {
            holder.actionButton.setText(table.isAvailable() ? "Ocupar" : "Liberar");
            holder.actionButton.setOnClickListener(v -> listener.onAction(table));
        } else {
            holder.actionButton.setVisibility(View.GONE);
        }

        // OPCIONAL: Cambiar el color del icono basado en el estado
        // holder.iconImage.setColorFilter(statusColor);
    }

    @Override
    public int getItemCount() {
        return tableList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        // MODIFICACIÓN: Re-incluido capacityText
        TextView numberText, capacityText, statusText;
        Button actionButton;
        ImageView iconImage; // Para el icono de la mesa

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            iconImage = itemView.findViewById(R.id.table_icon); // NUEVO: Inicializar ImageView
            numberText = itemView.findViewById(R.id.table_number);
            capacityText = itemView.findViewById(R.id.table_capacity); // MODIFICACIÓN: Re-inicializar
            statusText = itemView.findViewById(R.id.table_status);
            actionButton = itemView.findViewById(R.id.table_action_button);
        }
    }
}