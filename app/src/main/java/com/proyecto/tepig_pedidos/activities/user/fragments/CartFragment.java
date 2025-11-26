package com.proyecto.tepig_pedidos.activities.user.fragments;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;
import com.google.zxing.WriterException;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.adapters.CartAdapter;
import com.proyecto.tepig_pedidos.models.Item;
import com.proyecto.tepig_pedidos.models.Order;
import com.proyecto.tepig_pedidos.models.Table;
import com.proyecto.tepig_pedidos.models.User;
import com.proyecto.tepig_pedidos.utils.CartManager;
import com.proyecto.tepig_pedidos.utils.OrderCodeGenerator;
import com.proyecto.tepig_pedidos.utils.QRGenerator;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CartFragment extends Fragment implements CartAdapter.OnCartActionListener {

    private RecyclerView recyclerView;
    private CartAdapter adapter;
    private CartManager cartManager = CartManager.getInstance();
    private TextView totalText;
    private MaterialButton checkoutButton;
    private CheckBox eatInCheckbox;
    private TextInputLayout tableNumberLayout;
    private AutoCompleteTextView tableNumberEdit;

    private MaterialButton cardPaymentButton;
    private MaterialButton cashPaymentButton;
    private TextView paymentStatusText;

    private String selectedPaymentMethod = null;
    private boolean isQrScannedAndValid = false;
    private static final String VALID_QR_CODE = "APROBADO";

    private String currentUserId;
    private String currentUserName;
    private Map<String, String> itemIdToNameMap = new HashMap<>();
    private Map<String, Double> itemIdToPriceMap = new HashMap<>();
    private Map<String, String> itemIdToImageUrlMap = new HashMap<>();
    private Map<String, Item> itemMap = new HashMap<>();
    private Map<String, String> tableNumberToIdMap = new HashMap<>();
    private Map<String, Integer> tableNumberToCapacityMap = new HashMap<>();
    private List<Table> availableTables = new ArrayList<>();

    private ValueEventListener itemsListener;
    private ValueEventListener tablesListener;
    private DatabaseReference itemsDbRef;
    private DatabaseReference tablesDbRef;


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_cart, container, false);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            currentUserId = user.getUid();
        } else {
            if (getContext() != null) Toast.makeText(getContext(), "Error de autenticación.", Toast.LENGTH_LONG).show();
            return view;
        }


        recyclerView = view.findViewById(R.id.recycler_cart);
        totalText = view.findViewById(R.id.cart_total_text);
        checkoutButton = view.findViewById(R.id.checkout_button);
        eatInCheckbox = view.findViewById(R.id.eat_in_checkbox);
        tableNumberLayout = view.findViewById(R.id.table_number_input_layout);
        tableNumberEdit = view.findViewById(R.id.table_number_edit);

        cardPaymentButton = view.findViewById(R.id.btn_tarjeta);
        cashPaymentButton = view.findViewById(R.id.btn_efectivo);
        paymentStatusText = view.findViewById(R.id.payment_status_text);

        checkoutButton.setEnabled(false);
        if (paymentStatusText != null) {
            paymentStatusText.setText("Selecciona el método de pago.");
        }


        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        adapter = new CartAdapter(cartManager.getCartItems(), itemIdToNameMap, itemIdToPriceMap, itemIdToImageUrlMap, cartManager, this);
        recyclerView.setAdapter(adapter);

        loadUserData();
        loadItems();
        loadAvailableTables();

        eatInCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!isAdded()) return;
            tableNumberLayout.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        if (cashPaymentButton != null) cashPaymentButton.setOnClickListener(v -> handleCashPayment());
        if (cardPaymentButton != null) cardPaymentButton.setOnClickListener(v -> handleCardPayment());
        checkoutButton.setOnClickListener(v -> attemptPlaceOrder());

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (itemsDbRef != null && itemsListener != null) {
            itemsDbRef.removeEventListener(itemsListener);
        }

        if (tablesDbRef != null && tablesListener != null) {
            tablesDbRef.removeEventListener(tablesListener);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // ESTA ES LA CLAVE DE SINCRONIZACIÓN:
        // Fuerza al adaptador a verificar si la lista de CartManager ha cambiado.
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        updateTotal();
    }


    private void handleCashPayment() {
        if (!isAdded() || getContext() == null) return;
        if (cartManager.getCartItems().isEmpty()) {
            Toast.makeText(getContext(), "El carrito está vacío.", Toast.LENGTH_SHORT).show();
            return;
        }
        selectedPaymentMethod = "Efectivo";
        isQrScannedAndValid = true;
        checkoutButton.setEnabled(true);
        if (paymentStatusText != null) paymentStatusText.setText("Método: Efectivo seleccionado. Haz clic en 'Realizar Pedido'.");
    }

    private void handleCardPayment() {
        if (!isAdded() || getContext() == null) return;
        if (cartManager.getCartItems().isEmpty()) {
            Toast.makeText(getContext(), "El carrito está vacío.", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedPaymentMethod = "Tarjeta/QR";
        isQrScannedAndValid = false;
        checkoutButton.setEnabled(false);
        if (paymentStatusText != null) paymentStatusText.setText("Método: Tarjeta/QR. Abriendo escáner...");

        try {
            IntentIntegrator integrator = IntentIntegrator.forSupportFragment(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Escanea el código QR de pago");
            integrator.initiateScan();
        } catch (Exception e) {
            if (getContext() != null) Toast.makeText(getContext(), "Error al iniciar el escáner. Asegúrate de tener la librería ZXing instalada y el permiso de cámara.", Toast.LENGTH_LONG).show();
            if (paymentStatusText != null) paymentStatusText.setText("Error: Escáner no disponible.");
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (!isAdded()) return;
            String scannedContent = result.getContents();
            if (scannedContent != null) {
                if (scannedContent.equals(VALID_QR_CODE)) {
                    isQrScannedAndValid = true;
                    checkoutButton.setEnabled(true);
                    if (paymentStatusText != null) paymentStatusText.setText("Método: Tarjeta/QR. QR válido. Haz clic en 'Realizar Pedido'.");
                    if (getContext() != null) Toast.makeText(getContext(), "QR escaneado con éxito.", Toast.LENGTH_SHORT).show();
                } else {
                    isQrScannedAndValid = false;
                    checkoutButton.setEnabled(false);
                    if (paymentStatusText != null) paymentStatusText.setText("Método: Tarjeta/QR. QR Inválido. Intente de nuevo.");
                    if (getContext() != null) Toast.makeText(getContext(), "Error: El QR no coincidió. Esperado: APROBADO.", Toast.LENGTH_LONG).show();
                }
            } else {
                isQrScannedAndValid = false;
                checkoutButton.setEnabled(false);
                if (paymentStatusText != null) paymentStatusText.setText("Método: Tarjeta/QR. Escaneo cancelado.");
                if (getContext() != null) Toast.makeText(getContext(), "Escaneo cancelado.", Toast.LENGTH_SHORT).show();
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }


    private void loadUserData() {
        DatabaseReference db = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);
        db.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    currentUserName = user.getName();
                } else {
                    currentUserName = "Usuario Desconocido";
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                currentUserName = "Usuario Desconocido";
            }
        });
    }

    private void loadItems() {
        itemsDbRef = FirebaseDatabase.getInstance().getReference("items");
        itemsListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (!isAdded() || getContext() == null) return;

                itemIdToNameMap.clear();
                itemIdToPriceMap.clear();
                itemIdToImageUrlMap.clear();
                itemMap.clear();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    String itemId = snapshot.getKey();
                    Item item = snapshot.getValue(Item.class);
                    if (item != null && itemId != null) {
                        itemIdToNameMap.put(itemId, item.getName());
                        itemIdToPriceMap.put(itemId, item.getPrice());
                        itemIdToImageUrlMap.put(itemId, item.getImageUrl());
                        itemMap.put(itemId, item);
                    }
                }

                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
                updateTotal();
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), "Error al cargar ítems del carrito: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        itemsDbRef.addValueEventListener(itemsListener);
    }

    private void loadAvailableTables() {
        tablesDbRef = FirebaseDatabase.getInstance().getReference("tables");
        tablesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || getContext() == null) return;
                availableTables.clear();
                tableNumberToIdMap.clear();
                tableNumberToCapacityMap.clear();
                List<String> tableNumbers = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Table table = dataSnapshot.getValue(Table.class);
                    if (table != null && table.isAvailable()) {
                        availableTables.add(table);
                        String tableNumber = String.valueOf(table.getNumber());
                        tableNumbers.add(tableNumber);
                        tableNumberToIdMap.put(tableNumber, table.getId());
                        tableNumberToCapacityMap.put(tableNumber, table.getCapacity());
                    }
                }

                if (getContext() != null) {
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, tableNumbers);
                    tableNumberEdit.setAdapter(adapter);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), "Error al cargar mesas: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        tablesDbRef.addValueEventListener(tablesListener);
    }

    private void updateTotal() {
        if (!isAdded()) return;
        double total = cartManager.calculateTotal(itemMap);
        totalText.setText(String.format("Total: S/ %.2f", total));
    }

    @Override
    public void onQuantityChange(String itemId, int newQuantity) {
        if (!isAdded()) return;
        cartManager.updateItemQuantity(itemId, newQuantity, (success, actualQuantityOrMaxStock) -> {
            if (!isAdded() || getContext() == null) return;

            if (success) {
                if (newQuantity == 0) {
                    Toast.makeText(getContext(), "Ítem eliminado del carrito.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Cantidad actualizada a " + actualQuantityOrMaxStock, Toast.LENGTH_SHORT).show();
                }
            } else {
                if (actualQuantityOrMaxStock == 0) {
                    Toast.makeText(getContext(), "El ítem está agotado.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Stock máximo es " + actualQuantityOrMaxStock + ". No se puede añadir más.", Toast.LENGTH_LONG).show();
                }
            }
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            updateTotal();
        });
    }

    private void markTableOccupied(String tableId) {
        if (tableId == null) return;
        DatabaseReference db = FirebaseDatabase.getInstance().getReference("tables").child(tableId);
        Map<String, Object> updates = new HashMap<>();
        updates.put("available", false);
        db.updateChildren(updates);
    }

    private void updateStockAfterOrder() {
        for (Order.OrderItem cartItem : cartManager.getCartItems()) {
            if (cartItem == null || cartItem.getItemId() == null) continue;

            String itemId = cartItem.getItemId();
            int quantityOrdered = cartItem.getQuantity();

            if (!itemMap.containsKey(itemId)) continue;

            DatabaseReference stockRef = FirebaseDatabase.getInstance().getReference("items").child(itemId).child("stock");

            stockRef.runTransaction(new Transaction.Handler() {
                @NonNull
                @Override
                public Transaction.Result doTransaction(@NonNull MutableData currentData) {
                    Integer currentStock = currentData.getValue(Integer.class);
                    if (currentStock == null) {
                        return Transaction.success(currentData);
                    }

                    int newStock = currentStock - quantityOrdered;
                    if (newStock < 0) {
                        newStock = 0;
                    }

                    currentData.setValue(newStock);
                    return Transaction.success(currentData);
                }

                @Override
                public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot currentData) {

                }
            });
        }
    }

    private void displayQrDialog(String qrData) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_qr_code, null);

        ImageView qrImage = view.findViewById(R.id.qr_image_view);
        TextView qrText = view.findViewById(R.id.dialog_order_code_text);

        try {
            Bitmap bitmap = QRGenerator.generateQR(qrData);
            qrImage.setImageBitmap(bitmap);
        } catch (WriterException e) {
            e.printStackTrace();
            if (getContext() != null) Toast.makeText(getContext(), "Error al generar código QR.", Toast.LENGTH_SHORT).show();
            return;
        }

        qrText.setText("Código: " + qrData);

        builder.setView(view);
        builder.setPositiveButton("Aceptar", (d, w) -> d.dismiss());
        builder.create().show();
    }

    private void attemptPlaceOrder() {
        if (!isAdded() || getContext() == null) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        if (cartManager.getCartItems().isEmpty()) {
            Toast.makeText(getContext(), "El carrito está vacío.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedPaymentMethod == null) {
            Toast.makeText(getContext(), "Debes seleccionar 'Efectivo' o 'Tarjeta' primero.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedPaymentMethod.equals("Tarjeta/QR") && !isQrScannedAndValid) {
            Toast.makeText(getContext(), "Para pagar con Tarjeta, el QR debe ser escaneado y verificado correctamente.", Toast.LENGTH_LONG).show();
            return;
        }

        String tableNumberStr = tableNumberEdit != null ? tableNumberEdit.getText().toString().trim() : "";
        String paymentMethod = selectedPaymentMethod;
        boolean eatIn = eatInCheckbox != null && eatInCheckbox.isChecked();

        if (eatIn && tableNumberStr.isEmpty()) {
            Toast.makeText(getContext(), "Selecciona una mesa para comer en el lugar.", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = user.getUid();

        DatabaseReference ordersDb = FirebaseDatabase.getInstance().getReference("orders");
        ordersDb.orderByChild("userId").equalTo(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (!isAdded()) return;

                boolean activeOrderFound = false;
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Order order = snapshot.getValue(Order.class);
                    if (order != null) {
                        String status = order.getStatus();
                        if ("pending".equals(status) || "accepted".equals(status) || "preparing".equals(status)) {
                            activeOrderFound = true;
                            break;
                        }
                    }
                }

                if (activeOrderFound) {
                    Toast.makeText(getContext(), "Solo puedes realizar un pedido a la vez. Espera a que tu pedido actual esté 'Listo' o 'Completado'.", Toast.LENGTH_LONG).show();
                } else {
                    checkTableAndPlaceOrder(currentUserId, eatIn, tableNumberStr, paymentMethod);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "Error al verificar pedidos activos: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void checkTableAndPlaceOrder(String userId, boolean eatIn, String tableNumberStr, String paymentMethod) {
        if (!isAdded()) return;
        if (eatIn) {
            String selectedTableId = tableNumberToIdMap.get(tableNumberStr);

            if (selectedTableId != null) {
                DatabaseReference tableDb = FirebaseDatabase.getInstance().getReference("tables").child(selectedTableId);
                tableDb.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!isAdded()) return;
                        Table table = snapshot.getValue(Table.class);
                        if (table != null && table.isAvailable()) {
                            fetchUserNameAndPlaceOrder(userId, eatIn, selectedTableId, paymentMethod);
                        } else {
                            if (getContext() != null) Toast.makeText(getContext(), "La mesa seleccionada no está disponible o no existe.", Toast.LENGTH_LONG).show();
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        if (isAdded() && getContext() != null) Toast.makeText(getContext(), "Error al verificar la mesa: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                if (getContext() != null) Toast.makeText(getContext(), "Mesa no encontrada o número incorrecto.", Toast.LENGTH_SHORT).show();
            }
        } else {
            fetchUserNameAndPlaceOrder(userId, false, null, paymentMethod);
        }
    }

    private void fetchUserNameAndPlaceOrder(String userId, boolean eatIn, String tableId, String paymentMethod) {
        if (currentUserName != null && !currentUserName.isEmpty()) {
            placeOrder(userId, currentUserName, eatIn, tableId, paymentMethod);
        } else {
            if (getContext() != null) Toast.makeText(getContext(), "No se pudo obtener el nombre de usuario. Intenta de nuevo.", Toast.LENGTH_LONG).show();
        }
    }


    private void placeOrder(String userId, String userName, boolean eatIn, String tableId, String paymentMethod) {
        if (!isAdded() || cartManager.getCartItems().isEmpty() || getContext() == null) {
            if (getContext() != null) Toast.makeText(getContext(), "El carrito está vacío (Error interno).", Toast.LENGTH_SHORT).show();
            return;
        }

        double total = cartManager.calculateTotal(itemMap);
        String orderCode = OrderCodeGenerator.generateCode();
        Date createdAt = new Date();

        Order newOrder = new Order(
                userId,
                userName,
                new ArrayList<>(cartManager.getCartItems()),
                total,
                orderCode,
                null,
                eatIn,
                tableId,
                "pending",
                paymentMethod,
                null,
                createdAt,
                null
        );

        DatabaseReference db = FirebaseDatabase.getInstance().getReference("orders").push();
        db.setValue(newOrder)
                .addOnSuccessListener(aVoid -> {
                    if (!isAdded() || getContext() == null) return;

                    Toast.makeText(getContext(), "Pedido " + orderCode + " realizado con éxito. Método de pago: " + paymentMethod, Toast.LENGTH_LONG).show();
                    updateStockAfterOrder();
                    if (tableId != null) {
                        markTableOccupied(tableId);
                    }
                    cartManager.clearCart();
                    updateTotal();
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                    displayQrDialog(orderCode);

                    selectedPaymentMethod = null;
                    isQrScannedAndValid = false;
                    checkoutButton.setEnabled(false);
                    if (paymentStatusText != null) paymentStatusText.setText("Selecciona el método de pago.");
                })
                .addOnFailureListener(e -> {
                    if (!isAdded() || getContext() == null) return;
                    Toast.makeText(getContext(), "Error al realizar el pedido: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}