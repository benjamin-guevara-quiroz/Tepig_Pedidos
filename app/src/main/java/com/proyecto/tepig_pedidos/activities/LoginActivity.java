package com.proyecto.tepig_pedidos.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.proyecto.tepig_pedidos.R;
import com.proyecto.tepig_pedidos.activities.admin.AdminActivity;
import com.proyecto.tepig_pedidos.activities.cook.CookActivity;
import com.proyecto.tepig_pedidos.activities.user.UserActivity;
import com.proyecto.tepig_pedidos.models.User;
import com.proyecto.tepig_pedidos.utils.NotificationHelper;

public class LoginActivity extends AppCompatActivity {
    private FirebaseAuth mAuth;
    private DatabaseReference db;
    private EditText emailEdit, passwordEdit;
    private TextView registerLink;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        NotificationHelper.createNotificationChannel(this);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseDatabase.getInstance().getReference();

        emailEdit = findViewById(R.id.login_email_edit);
        passwordEdit = findViewById(R.id.login_password_edit);
        Button loginButton = findViewById(R.id.login_button);
        registerLink = findViewById(R.id.register_button);

        loginButton.setOnClickListener(v -> attemptLogin());
        registerLink.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));

        // === MODIFICACIÓN CLAVE: Se comenta o elimina esta lógica ===
        // Esto fuerza al usuario a usar el botón 'loginButton' para proceder, incluso si ya está autenticado.
        /*
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && currentUser.isEmailVerified()) {
            checkUserRoleAndRedirect(currentUser.getUid());
        }
        */
    }

    private void attemptLogin() {
        String email = emailEdit.getText().toString().trim();
        String password = passwordEdit.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor, completa ambos campos", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            if (user.isEmailVerified()) {
                                checkUserRoleAndRedirect(user.getUid());
                            } else {
                                Toast.makeText(LoginActivity.this, "Por favor, verifica tu correo electrónico para iniciar sesión.", Toast.LENGTH_LONG).show();
                                mAuth.signOut();
                            }
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, "Fallo de autenticación: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkUserRoleAndRedirect(String uid) {
        db.child("users").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                User user = dataSnapshot.getValue(User.class);
                if (user != null && user.getRole() != null) {
                    redirectBasedOnRole(user.getRole());
                } else {
                    Toast.makeText(LoginActivity.this, "Error al obtener rol", Toast.LENGTH_LONG).show();
                    mAuth.signOut();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(LoginActivity.this, "Error de conexión", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void redirectBasedOnRole(String role) {
        Intent intent;
        if ("admin".equals(role)) {
            intent = new Intent(this, AdminActivity.class);
        } else if ("cocinero".equals(role)) {
            intent = new Intent(this, CookActivity.class);
        } else {
            intent = new Intent(this, UserActivity.class);
        }
        startActivity(intent);
        finish();
    }
}