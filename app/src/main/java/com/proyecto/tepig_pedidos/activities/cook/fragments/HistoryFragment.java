package com.proyecto.tepig_pedidos.activities.cook.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HistoryFragment extends Fragment {

    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private List<Order> orderList = new ArrayList<>();
    private String currentCookId;

    private Map<String, String> itemIdToNameMap = new HashMap<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        // CORRECCIÓN CLAVE: Verificar el usuario antes de obtener el UID
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            currentCookId = currentUser.getUid();
        } else {
            return view;
        }

        recyclerView = view.findViewById(R.id.recycler_orders);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new OrderAdapter(orderList, itemIdToNameMap, null, OrderAdapter.ViewType.HISTORY);
        recyclerView.setAdapter(adapter);

        loadItems();
        loadHistory();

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

    private void loadHistory() {
        if (currentCookId == null) return; // Verificación de nulidad

        DatabaseReference db = FirebaseDatabase.getInstance().getReference("orders");
        db.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                orderList.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null && currentCookId.equals(order.getCookId())
                            && ("ready".equals(order.getStatus()) || "completed".equals(order.getStatus()))) {
                        orderList.add(order);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {}
        });
    }
}