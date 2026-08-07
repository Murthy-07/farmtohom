package com.example.farmtohome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    RadioGroup roleGroup;
    FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        roleGroup = findViewById(R.id.roleGroup);

        auth = FirebaseAuth.getInstance();
    }

    // 🔐 REGISTER
    public void registerUser(View view) {

        String e = email.getText().toString().trim();
        String p = password.getText().toString().trim();

        if (e.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "Enter Email & Password", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedId = roleGroup.getCheckedRadioButtonId();

        if (selectedId == -1) {
            Toast.makeText(this, "Select Role", Toast.LENGTH_SHORT).show();
            return;
        }

        RadioButton selectedRole = findViewById(selectedId);
        String role = selectedRole.getText().toString().toLowerCase().trim();

        auth.createUserWithEmailAndPassword(e, p)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        if (auth.getCurrentUser() == null) {
                            Toast.makeText(this, "Registration incomplete", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String userId = auth.getCurrentUser().getUid();

                        // ✅ Save role in Firebase
                        FirebaseDatabase.getInstance()
                                .getReference("users")
                                .child(userId)
                                .child("role")
                                .setValue(role)
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(this,
                                                "Registered as " + role,
                                                Toast.LENGTH_SHORT).show()
                                )
                                .addOnFailureListener(e1 ->
                                        Toast.makeText(this,
                                                "Role save failed",
                                                Toast.LENGTH_SHORT).show()
                                );

                    } else {
                        Exception ex = task.getException();
                        Toast.makeText(this,
                                ex != null ? ex.getMessage() : "Registration failed",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    // 🔓 LOGIN
    public void loginUser(View view) {

        String e = email.getText().toString().trim();
        String p = password.getText().toString().trim();

        if (e.isEmpty() || p.isEmpty()) {
            Toast.makeText(this, "Enter Email & Password", Toast.LENGTH_SHORT).show();
            return;
        }

        auth.signInWithEmailAndPassword(e, p)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        if (auth.getCurrentUser() == null) {
                            Toast.makeText(this, "Login incomplete", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String userId = auth.getCurrentUser().getUid();

                        DatabaseReference ref = FirebaseDatabase.getInstance()
                                .getReference("users")
                                .child(userId);

                        ref.get().addOnSuccessListener(snapshot -> {

                            if (!snapshot.exists()) {
                                Toast.makeText(this, "User data not found", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            String role = snapshot.child("role").getValue(String.class);

                            if (role == null) {
                                Toast.makeText(this, "Role not assigned", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            if (role.equalsIgnoreCase("farmer")) {
                                startActivity(new Intent(this, FarmerActivity.class));
                            } else if (role.equalsIgnoreCase("customer")) {
                                startActivity(new Intent(this, CustomerActivity.class));
                            } else {
                                Toast.makeText(this, "Invalid role", Toast.LENGTH_SHORT).show();
                            }

                            finish();
                        }).addOnFailureListener(err ->
                                Toast.makeText(this,
                                        "Could not load profile",
                                        Toast.LENGTH_SHORT).show());

                    } else {
                        Exception ex = task.getException();
                        Toast.makeText(this,
                                ex != null ? ex.getMessage() : "Login failed",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}

