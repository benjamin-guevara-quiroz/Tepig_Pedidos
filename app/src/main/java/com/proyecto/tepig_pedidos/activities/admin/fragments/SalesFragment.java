package com.proyecto.tepig_pedidos.activities.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.adapters.SalesAdapter;
import com.proyecto.tepig_pedidos.models.Item;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.models.Sales;
import com.proyecto.tepig_pedidos.models.User;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import android.app.AlertDialog;

public class SalesFragment extends Fragment implements SalesAdapter.OnDetailsClickListener {
    private RecyclerView recyclerView;
    private SalesAdapter adapter;
    private List<Sales> salesList = new ArrayList<>();

    private Spinner cookFilterSpinner;
    private List<User> cookList = new ArrayList<>();
    private Map<String, String> cookIdToNameMap = new HashMap<>();
    private String selectedCookId = null;

    private List<Order> allCompletedOrders = new ArrayList<>();
    private Map<String, Item> itemMap = new HashMap<>();

    public static class SalesCountWithCook extends Sales {
        private String cookId;
        private String cookName;
        private int orderCount;
        private List<Order> completedOrders;

        public SalesCountWithCook(String cookId, String cookName, int orderCount, List<Order> completedOrders) {
            super(0.0);
            this.cookId = cookId;
            this.cookName = cookName;
            this.orderCount = orderCount;
            this.completedOrders = completedOrders;
        }

        public String getCookId() {
            return cookId;
        }

        public String getCookName() {
            return cookName;
        }

        public int getOrderCount() {
            return orderCount;
        }

        public List<Order> getCompletedOrders() {
            return completedOrders;
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sales, container, false);

        recyclerView = view.findViewById(R.id.recycler_sales);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new SalesAdapter(salesList, this);
        recyclerView.setAdapter(adapter);

        cookFilterSpinner = view.findViewById(R.id.cook_filter_spinner);

        loadCooks();
        loadAllCompletedOrders();
        loadItems();

        cookFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) {
                    selectedCookId = null;
                } else {
                    selectedCookId = cookList.get(position - 1).getUid();
                }
                updateSalesCount();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCookId = null;
                updateSalesCount();
            }
        });

        return view;
    }

    private void loadCooks() {
        DatabaseReference usersDb = FirebaseDatabase.getInstance().getReference("users");
        usersDb.orderByChild("role").equalTo("cocinero").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (!isAdded()) return;

                cookList.clear();
                cookIdToNameMap.clear();
                List<String> cookNames = new ArrayList<>();
                cookNames.add("Todos los Cocineros");

                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    User cook = snapshot.getValue(User.class);
                    if (cook != null) {
                        cook.setUid(snapshot.getKey());

                        cookList.add(cook);
                        cookIdToNameMap.put(cook.getUid(), cook.getName());
                        cookNames.add(cook.getName());
                    }
                }

                if (getContext() != null) {
                    ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(getContext(),
                            android.R.layout.simple_spinner_dropdown_item, cookNames);
                    cookFilterSpinner.setAdapter(spinnerAdapter);
                }

                if (selectedCookId != null && cookIdToNameMap.containsKey(selectedCookId)) {
                    int index = cookNames.indexOf(cookIdToNameMap.get(selectedCookId));
                    if (index != -1) {
                        cookFilterSpinner.setSelection(index);
                    }
                } else {
                    cookFilterSpinner.setSelection(0);
                }

                if (selectedCookId == null) {
                    updateSalesCount();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Error al cargar cocineros: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void loadItems() {
        DatabaseReference itemsDb = FirebaseDatabase.getInstance().getReference("items");
        itemsDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                itemMap.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Item item = snapshot.getValue(Item.class);
                    String itemId = snapshot.getKey();
                    if (item != null && itemId != null) {
                        itemMap.put(itemId, item);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                if (isAdded() && getContext() != null) {
                    Toast.makeText(getContext(), "Error al cargar ítems: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void loadAllCompletedOrders() {
        DatabaseReference ordersDb = FirebaseDatabase.getInstance().getReference("orders");
        ordersDb.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                allCompletedOrders.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null && order.getCookId() != null && !order.getCookId().isEmpty() &&
                            ("ready".equals(order.getStatus()) || "completed".equals(order.getStatus()))) {
                        allCompletedOrders.add(order);
                    }
                }
                updateSalesCount();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Error al cargar pedidos: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateSalesCount() {
        if (!isAdded()) return;

        Map<String, List<Order>> ordersByCook = allCompletedOrders.stream()
                .filter(order -> order.getCookId() != null)
                .collect(Collectors.groupingBy(Order::getCookId));

        List<Sales> tempSalesList = new ArrayList<>();

        for (Map.Entry<String, List<Order>> entry : ordersByCook.entrySet()) {
            String cookId = entry.getKey();
            List<Order> orders = entry.getValue();

            if (selectedCookId == null || selectedCookId.equals(cookId)) {
                String cookName = cookIdToNameMap.getOrDefault(cookId, "Cocinero Desconocido");

                tempSalesList.add(new SalesCountWithCook(
                        cookId,
                        cookName,
                        orders.size(),
                        orders
                ));
            }
        }

        Collections.sort(tempSalesList, (s1, s2) -> {
            int count1 = s1 instanceof SalesCountWithCook ? ((SalesCountWithCook) s1).getOrderCount() : 0;
            int count2 = s2 instanceof SalesCountWithCook ? ((SalesCountWithCook) s2).getOrderCount() : 0;
            return Integer.compare(count2, count1);
        });


        salesList.clear();
        salesList.addAll(tempSalesList);
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onDetailsClick(Sales salesItem) {
        if (getContext() != null && salesItem instanceof SalesCountWithCook) {
            SalesCountWithCook cookSales = (SalesCountWithCook) salesItem;

            StringBuilder details = new StringBuilder();
            details.append("Pedidos realizados por: ").append(cookSales.getCookName()).append(" (").append(cookSales.getOrderCount()).append(" pedidos)\n\n");

            for (Order order : cookSales.getCompletedOrders()) {
                details.append("Usuario: ").append(order.getUserName()).append("\n");

                if (order.getItems() != null && !order.getItems().isEmpty()) {
                    details.append("  Pedido (Cod: ").append(order.getOrderCode()).append("):\n");
                    for (Order.OrderItem item : order.getItems()) {
                        String productName = itemMap.containsKey(item.getItemId())
                                ? itemMap.get(item.getItemId()).getName()
                                : "Producto Desconocido (ID: " + item.getItemId() + ")";

                        details.append(String.format("    - %d x %s\n", item.getQuantity(), productName));
                    }
                } else {
                    details.append("  Pedido vacío\n");
                }

                details.append(String.format(java.util.Locale.getDefault(), "\n  TOTAL: $%.2f\n\n", order.getTotalPrice()));
            }

            new AlertDialog.Builder(getContext())
                    .setTitle("Detalle de Pedidos de " + cookSales.getCookName())
                    .setMessage(details.toString())
                    .setPositiveButton("Cerrar", null)
                    .show();
        }
    }
}