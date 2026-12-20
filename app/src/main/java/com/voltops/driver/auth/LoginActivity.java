package com.voltops.driver.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.dashboard.HomeDashboardActivity;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityLoginBinding;
import com.voltops.driver.models.User;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private DriverRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        boolean firebaseLive = repository.isFirebaseConnected();
        binding.tvConnectionBadge.setText(firebaseLive
                ? getString(R.string.mode_firebase_live)
                : getString(R.string.mode_local_demo));
        binding.btnDemoLogin.setVisibility(View.VISIBLE);
        binding.btnDemoLogin.setText(firebaseLive ? "Preview Offline Demo Mode" : getString(R.string.btn_demo_sign_in));
        binding.tvDemoCredentialsHint.setText(firebaseLive
                ? "Synced with Firebase evseva-3f25f • Sign in with Driver ID (DR0001) or Email"
                : "Demo Driver: DR0001 (driver001@fleetev.in)  •  Pass: Driver@123");

        binding.btnSignIn.setOnClickListener(v -> attemptLogin());
        binding.btnDemoLogin.setOnClickListener(v -> {
            setLoading(true);
            repository.signInDemoDriver(authCallback);
        });
        binding.tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void attemptLogin() {
        binding.tvError.setVisibility(View.GONE);
        String identifier = binding.etIdentifier.getText() != null ? binding.etIdentifier.getText().toString() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";
        setLoading(true);
        repository.signIn(identifier, password, authCallback);
    }

    private final DriverRepository.AuthCallback authCallback = new DriverRepository.AuthCallback() {
        @Override
        public void onSuccess(User driver) {
            setLoading(false);
            Toast.makeText(LoginActivity.this, "Welcome, " + driver.name, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, HomeDashboardActivity.class));
            finish();
        }

        @Override
        public void onError(String message) {
            setLoading(false);
            binding.tvError.setText(message);
            binding.tvError.setVisibility(View.VISIBLE);
        }
    };

    private void setLoading(boolean loading) {
        binding.progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSignIn.setEnabled(!loading);
        binding.btnDemoLogin.setEnabled(!loading);
    }

    private void showForgotPasswordDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setHint("driver@voltops.io");
        input.setPadding(48, 32, 48, 32);

        new AlertDialog.Builder(this)
                .setTitle("Reset Driver Password")
                .setMessage("Enter your registered VoltOps email address:")
                .setView(input)
                .setPositiveButton("Send Reset", (d, w) -> {
                    String email = input.getText().toString();
                    repository.sendPasswordReset(email, (ok, msg) ->
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
