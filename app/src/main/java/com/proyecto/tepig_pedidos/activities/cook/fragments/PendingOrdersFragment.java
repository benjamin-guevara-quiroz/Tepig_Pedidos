package com.proyecto.tepig_pedidos.activities.cook.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull; // Nuevo Import
import androidx.annotation.Nullable; // Nuevo Import
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.adapters.OrderAdapter;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.utils.NotificationHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PendingOrdersFragment extends Fragment implements OrderAdapter.OnOrderActionListener {
    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private List<Order> orderList = new ArrayList<>();
    private List<String> orderKeys = new ArrayList<>();
    private Map<String, String> itemIdToNameMap = new HashMap<>();
    private String currentCookId;

    // **CLAVE DE LA CORRECCIÓN:** Variables para el Listener
    private DatabaseReference ordersDbRef;
    private ValueEventListener pendingOrdersListener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_pending_orders, container, false);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            currentCookId = currentUser.getUid();
        } else {
            // No hay usuario logueado, se evita el crash.
            return view;
        }

        recyclerView = view.findViewById(R.id.recycler_orders);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new OrderAdapter(orderList, itemIdToNameMap, this, OrderAdapter.ViewType.PENDING);
        recyclerView.setAdapter(adapter);

        // Se inicializa la referencia de la DB
        ordersDbRef = FirebaseDatabase.getInstance().getReference("orders");

        loadItems(); // Carga de ítems (puede ser aquí)

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // La carga de pedidos se inicia solo cuando la vista ha sido creada
        if (currentCookId != null) {
            loadPendingOrders();
        }
    }

    // **CLAVE DE LA CORRECCIÓN:** Eliminar el listener en onDestroyView
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (ordersDbRef != null && pendingOrdersListener != null) {
            ordersDbRef.orderByChild("status").equalTo("pending").removeEventListener(pendingOrdersListener);
        }
    }

    private void loadItems() {
        DatabaseReference db = FirebaseDatabase.getInstance().getReference("items");
        db.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (getContext() == null) return; // Chequeo de seguridad
                itemIdToNameMap.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    String itemId = snapshot.getKey();
                    String itemName = snapshot.child("name").getValue(String.class);
                    if (itemId != null && itemName != null) {
                        itemIdToNameMap.put(itemId, itemName);
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(DatabaseError databaseError) {}
        });
    }

    private void loadPendingOrders() {
        if (currentCookId == null) return;

        // Se crea el listener y se guarda en la variable de instancia
        pendingOrdersListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                // **CLAVE DE LA CORRECCIÓN:** Chequeo de seguridad antes de modificar la UI
                if (getContext() == null) return;

                orderList.clear();
                orderKeys.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null) {
                        orderList.add(order);
                        orderKeys.add(snapshot.getKey());
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(DatabaseError databaseError) {}
        };

        // Se adjunta el listener a la referencia de la DB
        ordersDbRef.orderByChild("status").equalTo("pending").addValueEventListener(pendingOrdersListener);
    }

    @Override
    public void onAction(Order order) {
        acceptOrder(order);
    }

    private void acceptOrder(Order order) {
        if (currentCookId == null || getContext() == null) return; // Chequeo de seguridad

        int index = orderList.indexOf(order);
        if (index != -1) {
            String orderKey = orderKeys.get(index);
            String cookId = currentCookId;

            Map<String, Object> updates = new HashMap<>();
            updates.put("status", "accepted");
            updates.put("cookId", cookId);

            DatabaseReference db = FirebaseDatabase.getInstance().getReference("orders").child(orderKey);
            db.updateChildren(updates)
                    .addOnSuccessListener(aVoid -> {
                        // El chequeo de getContext() en acceptOrder asegura que la notificación se puede mostrar
                        if (getContext() != null) {
                            NotificationHelper.showNotification(
                                    getContext(),
                                    "Pedido Aceptado",
                                    "Tu pedido " + order.getOrderCode() + " está siendo preparado. Código: " + order.getOrderCode(),
                                    orderKey.hashCode()
                            );
                        }
                    });
        }
    }
}