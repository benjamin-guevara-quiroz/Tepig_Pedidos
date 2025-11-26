package com.proyecto.tepig_pedidos.activities.user.fragments;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton; // Nuevo Importe
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;
import com.google.zxing.WriterException;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.models.User;
import com.proyecto.tepig_pedidos.models.Table;
import com.proyecto.tepig_pedidos.utils.QRGenerator;

import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class OrderStatusFragment extends Fragment {
    private TextView statusText, cookText, typeText, priceText, timeText, orderCodeText, messageText;
    private ImageView qrImage;
    private MaterialButton newOrderButton; // Nuevo Botón
    private String currentUserId;
    private ValueEventListener orderListener;
    private DatabaseReference dbRef;
    private String activeOrderKey = null; // Guardar la clave del pedido activo

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_order_status, container, false);
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        statusText = view.findViewById(R.id.order_status_text);
        cookText = view.findViewById(R.id.order_cook_text);
        typeText = view.findViewById(R.id.order_type_text);
        priceText = view.findViewById(R.id.order_price_text);
        timeText = view.findViewById(R.id.order_time_text);
        orderCodeText = view.findViewById(R.id.order_code_text);
        qrImage = view.findViewById(R.id.order_qr_image);
        messageText = view.findViewById(R.id.order_message_text);
        newOrderButton = view.findViewById(R.id.btn_new_order); // Inicializar el botón

        newOrderButton.setOnClickListener(v -> markOrderAsCompletedAndClear()); // Listener del botón

        loadActiveOrder();

        return view;
    }

    private void loadActiveOrder() {
        if (currentUserId == null) return;

        dbRef = FirebaseDatabase.getInstance().getReference("orders");
        orderListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Order activeOrder = null;
                activeOrderKey = null;

                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null && currentUserId.equals(order.getUserId()) &&
                            !("completed".equals(order.getStatus()) || "cancelled".equals(order.getStatus()))) {
                        activeOrder = order;
                        activeOrderKey = snapshot.getKey();
                        break;
                    }
                }

                if (activeOrder != null) {
                    displayOrderDetails(activeOrder, activeOrderKey);
                    messageText.setVisibility(View.GONE);
                } else {
                    // Si no hay pedido activo (o si el pedido está 'completed'/'cancelled'), muestra el mensaje
                    clearDisplay();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Error al cargar el pedido: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        };

        dbRef.orderByChild("userId").equalTo(currentUserId).addValueEventListener(orderListener);
    }

    private void displayOrderDetails(Order order, String orderKey) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());

        statusText.setText("Estado: " + order.getStatus().toUpperCase(Locale.getDefault()));
        priceText.setText(String.format(Locale.getDefault(), "Total: $%.2f", order.getTotalPrice()));

        boolean isReady = "ready".equals(order.getStatus());

        // Manejar visibilidad del botón para "limpiar" el estado
        newOrderButton.setVisibility(isReady ? View.VISIBLE : View.GONE);
        if (isReady) {
            newOrderButton.setText("Recogido/Completado - Nuevo Pedido");
        }

        // Mostrar u ocultar el QR
        if (isReady) {
            qrImage.setVisibility(View.VISIBLE);
            try {
                Bitmap bitmap = QRGenerator.generateQR(order.getOrderCode());
                qrImage.setImageBitmap(bitmap);
            } catch (WriterException e) {
                qrImage.setImageBitmap(null);
            }
        } else {
            qrImage.setVisibility(View.VISIBLE); // Mantener visible para los otros estados activos
            try {
                Bitmap bitmap = QRGenerator.generateQR(order.getOrderCode());
                qrImage.setImageBitmap(bitmap);
            } catch (WriterException e) {
                qrImage.setImageBitmap(null);
            }
        }


        if (order.isEatIn()) {
            if (order.getTableId() != null && !order.getTableId().isEmpty()) {
                fetchTableNumber(order.getTableId());
            } else {
                typeText.setText("Tipo: Comer en mesa (Sin asignar)");
            }
        } else {
            typeText.setText("Tipo: Para llevar");
        }

        String timeDisplay = order.getPickupTime() != null ? sdf.format(order.getPickupTime()) : sdf.format(order.getCreatedAt());
        timeText.setText("Hora Pedido/Estimada: " + timeDisplay);

        orderCodeText.setText("Código: " + order.getOrderCode());

        if (order.getCookId() != null && !order.getCookId().isEmpty()) {
            fetchCookName(order.getCookId());
        } else {
            cookText.setText("Cocinero: Asignando...");
        }
    }

    private void clearDisplay() {
        messageText.setVisibility(View.VISIBLE);
        statusText.setText("Sin pedido activo");
        cookText.setText("");
        typeText.setText("");
        priceText.setText("");
        timeText.setText("");
        orderCodeText.setText("");
        qrImage.setImageBitmap(null);
        qrImage.setVisibility(View.GONE);
        newOrderButton.setVisibility(View.GONE); // Ocultar el botón si no hay pedido
    }


    private void markOrderAsCompletedAndClear() {
        if (activeOrderKey == null || getContext() == null) {
            Toast.makeText(getContext(), "Error: No hay pedido listo para completar.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Quitar el listener para evitar actualizaciones innecesarias
        if (dbRef != null && orderListener != null) {
            dbRef.removeEventListener(orderListener);
        }

        // 2. Actualizar el estado del pedido a "completed"
        DatabaseReference orderDb = FirebaseDatabase.getInstance().getReference("orders").child(activeOrderKey);
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "completed");
        orderDb.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Pedido completado. Puedes hacer un nuevo pedido.", Toast.LENGTH_LONG).show();
                    }
                    // 3. Limpiar la UI
                    clearDisplay();
                })
                .addOnFailureListener(e -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Error al completar el pedido: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    // Opcional: Recargar el listener si falla la actualización
                    loadActiveOrder();
                });
    }

    private void fetchTableNumber(String tableId) {
        DatabaseReference tableDb = FirebaseDatabase.getInstance().getReference("tables").child(tableId);
        tableDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Table table = dataSnapshot.getValue(Table.class);
                if (table != null) {
                    typeText.setText("Tipo: Mesa #" + table.getNumber());
                } else {
                    typeText.setText("Tipo: Comer en mesa (Mesa Desconocida)");
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                typeText.setText("Tipo: Comer en mesa (Error al cargar mesa)");
            }
        });
    }

    private void fetchCookName(String cookId) {
        DatabaseReference userDb = FirebaseDatabase.getInstance().getReference("users").child(cookId);
        userDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                User cook = dataSnapshot.getValue(User.class);
                cookText.setText("Cocinero: " + (cook != null ? cook.getName() : "Desconocido"));
            }
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                cookText.setText("Cocinero: Error al cargar");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (dbRef != null && orderListener != null) {
            dbRef.removeEventListener(orderListener);
        }
    }
}