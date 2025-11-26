package com.proyecto.tepig_pedidos.activities.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.adapters.TableAdapter;
import com.proyecto.tepig_pedidos.models.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class ManageTablesFragment extends Fragment implements TableAdapter.OnTableActionListener {
    private EditText numberEdit, capacityEdit;
    private Button addButton;
    private RecyclerView recyclerView;
    private TableAdapter adapter;
    private List<Table> tableList = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manage_tables, container, false);

        numberEdit = view.findViewById(R.id.table_number_edit);
        capacityEdit = view.findViewById(R.id.table_capacity_edit);
        addButton = view.findViewById(R.id.add_table_button);
        recyclerView = view.findViewById(R.id.recycler_tables);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new TableAdapter(tableList, this);
        recyclerView.setAdapter(adapter);

        addButton.setOnClickListener(v -> addTable());
        loadTables();
        return view;
    }

    private void addTable() {
        String numberString = numberEdit.getText().toString().trim();
        String capacityString = capacityEdit.getText().toString().trim();

        if (numberString.isEmpty() || capacityString.isEmpty()) {
            Toast.makeText(getContext(), "Por favor, completa ambos campos.", Toast.LENGTH_SHORT).show();
            return;
        }

        int number;
        int capacity;
        try {
            number = Integer.parseInt(numberString);
            capacity = Integer.parseInt(capacityString);
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Número de mesa y capacidad deben ser números válidos.", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference db = FirebaseDatabase.getInstance().getReference("tables").push();
        String tableId = db.getKey();
        Table table = new Table(tableId, number, capacity, true);

        db.setValue(table)
                .addOnSuccessListener(aVoid -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Mesa N° " + number + " añadida con éxito.", Toast.LENGTH_SHORT).show();
                        numberEdit.setText("");
                        capacityEdit.setText("");
                    }
                })
                .addOnFailureListener(e -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Error al añadir mesa: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadTables() {
        DatabaseReference db = FirebaseDatabase.getInstance().getReference("tables");
        db.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                new Thread(() -> {
                    List<Table> newTableList = new ArrayList<>();
                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        Table table = snapshot.getValue(Table.class);
                        if (table != null) newTableList.add(table);
                    }

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            tableList.clear();
                            tableList.addAll(newTableList);
                            adapter.notifyDataSetChanged();
                        });
                    }
                }).start();
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Error al cargar mesas: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onAction(Table table) {
        boolean newStatus = !table.isAvailable();
        String action = newStatus ? "liberada" : "ocupada";

        Map<String, Object> updates = new HashMap<>();
        updates.put("available", newStatus);

        DatabaseReference db = FirebaseDatabase.getInstance().getReference("tables").child(table.getId());

        db.updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Mesa N° " + table.getNumber() + " " + action + ".", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "Error al actualizar mesa: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}