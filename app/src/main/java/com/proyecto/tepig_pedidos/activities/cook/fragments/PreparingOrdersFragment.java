package com.proyecto.tepig_pedidos.activities.cook.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.firebase.database.ValueEventListener;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.adapters.OrderAdapter;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.utils.NotificationHelper;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PreparingOrdersFragment extends Fragment implements OrderAdapter.OnOrderActionListener {
    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private List<Order> orderList = new ArrayList<>();
    private List<String> orderKeys = new ArrayList<>();
    private String currentCookId;
    private Map<String, String> itemIdToNameMap = new HashMap<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_preparing_orders, container, false);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            currentCookId = currentUser.getUid();
        } else {
            return view;
        }

        recyclerView = view.findViewById(R.id.recycler_orders);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new OrderAdapter(orderList, itemIdToNameMap, this, OrderAdapter.ViewType.PREPARING);
        recyclerView.setAdapter(adapter);

        loadItems();
        // ** CAMBIO **: Se llama al método unificado loadOrders()
        loadOrders();

        return view;
    }

    private void loadItems() {
        DatabaseReference db = FirebaseDatabase.getInstance().getReference("items");
        db.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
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

    /**
     * ** IMPLEMENTACIÓN SOLICITADA **
     * Carga los pedidos asignados a este cocinero (cookId) que estén en estado 'accepted' o 'preparing'.
     */
    private void loadOrders() {
        if (currentCookId == null) return;

        DatabaseReference db = FirebaseDatabase.getInstance().getReference("orders");
        // 1. Filtrar por su propio ID de cocinero
        db.orderByChild("cookId").equalTo(currentCookId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        orderList.clear();
                        orderKeys.clear();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            Order order = snapshot.getValue(Order.class);
                            if (order != null) {
                                String status = order.getStatus();
                                // 2. Filtrar internamente por estados 'accepted' o 'preparing'
                                if ("accepted".equals(status) || "preparing".equals(status)) {
                                    orderList.add(order);
                                    orderKeys.add(snapshot.getKey());
                                }
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                    @Override
                    public void onCancelled(DatabaseError databaseError) {}
                });
    }

    @Override
    public void onAction(Order order) {
        markAsReady(order);
    }

    private void markAsReady(Order order) {
        if (currentCookId == null) return;

        int index = orderList.indexOf(order);
        if (index != -1) {
            String orderKey = orderKeys.get(index);

            Map<String, Object> updates = new HashMap<>();
            updates.put("status", "ready");
            updates.put("readyAt", new Date().getTime());

            DatabaseReference db = FirebaseDatabase.getInstance().getReference("orders").child(orderKey);
            db.updateChildren(updates)
                    .addOnSuccessListener(aVoid -> {
                        NotificationHelper.showNotification(
                                getContext(),
                                "Pedido Listo",
                                "Tu pedido " + order.getOrderCode() + " está listo para recoger. Código: " + order.getOrderCode(),
                                orderKey.hashCode()
                        );

                        updateCookSales(order.getCookId(), order.getTotalPrice());
                    });
        }
    }

    private void updateCookSales(String cookId, double saleAmount) {
        DatabaseReference cookSalesRef = FirebaseDatabase.getInstance().getReference("sales_by_cook").child(cookId).child("totalSales");

        cookSalesRef.runTransaction(new Transaction.Handler() {
            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                Double currentTotal = currentData.getValue(Double.class);
                if (currentTotal == null) {
                    currentTotal = 0.0;
                }
                currentData.setValue(currentTotal + saleAmount);
                return Transaction.success(currentData);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {
                if (error != null) {
                    // Manejo de errores
                }
            }
        });
    }
}