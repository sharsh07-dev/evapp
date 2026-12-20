package com.voltops.driver.deliveries;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityDeliveryDetailsBinding;
import com.voltops.driver.models.Delivery;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;
import com.voltops.driver.utils.NavigationHelper;
import com.voltops.driver.utils.UiUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class DeliveryDetailsActivity extends AppCompatActivity {
    private ActivityDeliveryDetailsBinding binding;
    private DriverRepository repository;
    private String deliveryId;
    private Delivery currentDelivery;
    private String localPhotoPath;
    private Uri pendingCameraUri;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Camera permission denied. You can choose a photo from gallery.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingCameraUri != null) {
                    showPhotoPreview(localPhotoPath);
                }
            });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    copyUriToLocalPodFile(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDeliveryDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        deliveryId = getIntent().getStringExtra(Constants.EXTRA_DELIVERY_ID);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnCapturePod.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });
        binding.btnPickPodGallery.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        binding.btnNavigateStop.setOnClickListener(v -> {
            if (currentDelivery != null) {
                NavigationHelper.openTurnByTurnNavigation(this,
                        currentDelivery.latitude, currentDelivery.longitude, currentDelivery.customerName);
            }
        });

        binding.btnCallCustomer.setOnClickListener(v -> {
            if (currentDelivery != null && currentDelivery.phoneAuthorized) {
                NavigationHelper.dialPhone(this, currentDelivery.customerPhone);
            }
        });

        binding.btnMarkArrived.setOnClickListener(v -> submitStatus(Constants.DELIVERY_ARRIVED, null));
        binding.btnMarkDelivered.setOnClickListener(v -> submitStatus(Constants.DELIVERY_DELIVERED, null));
        binding.btnReportFailed.setOnClickListener(v -> showFailureReasonDialog());

        repository.getAssignmentsLive().observe(this, list -> bindDelivery());
        bindDelivery();
    }

    private void bindDelivery() {
        currentDelivery = repository.getDeliveryById(deliveryId);
        if (currentDelivery == null) {
            binding.tvOrderTitle.setText("Delivery Not Found");
            return;
        }
        binding.tvOrderTitle.setText(currentDelivery.orderId);
        UiUtils.applyStatusPill(binding.tvDeliveryStatusBadge, currentDelivery.status);
        binding.tvSyncStatus.setText(FormatUtils.formatStatusLabel(
                currentDelivery.syncState != null ? currentDelivery.syncState : Constants.SYNC_SYNCED));

        binding.tvCustomerName.setText(currentDelivery.customerName);
        binding.tvCustomerAddress.setText(currentDelivery.deliveryAddress);
        binding.tvEtaTime.setText("ETA: " + currentDelivery.etaText);
        binding.tvPackageInfo.setText("Package: " + currentDelivery.packageInfo);
        binding.tvInstructions.setText("Instructions: " + currentDelivery.deliveryInstructions);

        if (currentDelivery.phoneAuthorized) {
            binding.tvCustomerPhone.setText("Phone: " + currentDelivery.customerPhone);
            binding.btnCallCustomer.setVisibility(View.VISIBLE);
        } else {
            binding.tvCustomerPhone.setText("Phone: Protected (contact via dispatcher)");
            binding.btnCallCustomer.setVisibility(View.GONE);
        }

        binding.tilOtp.setVisibility(currentDelivery.otpRequired ? View.VISIBLE : View.GONE);
        if (currentDelivery.otpRequired && !repository.isLiveFirebaseSession()) {
            binding.tvOtpHint.setVisibility(View.VISIBLE);
            binding.tvOtpHint.setText("Demo Mode OTP for customer verification: " + currentDelivery.expectedOtp);
        } else {
            binding.tvOtpHint.setVisibility(View.GONE);
        }

        if (currentDelivery.localPhotoPath != null && !currentDelivery.localPhotoPath.isEmpty()) {
            localPhotoPath = currentDelivery.localPhotoPath;
            showPhotoPreview(localPhotoPath);
        }

        boolean finalized = Constants.DELIVERY_DELIVERED.equals(currentDelivery.status)
                || Constants.DELIVERY_FAILED.equals(currentDelivery.status);
        binding.btnMarkArrived.setVisibility(finalized ? View.GONE : View.VISIBLE);
        binding.btnMarkDelivered.setVisibility(finalized ? View.GONE : View.VISIBLE);
        binding.btnReportFailed.setVisibility(finalized ? View.GONE : View.VISIBLE);
        binding.btnCapturePod.setEnabled(!finalized);
        binding.btnPickPodGallery.setEnabled(!finalized);
        binding.etOtp.setEnabled(!finalized);

        if (finalized) {
            binding.tvCompletionMeta.setVisibility(View.VISIBLE);
            String note = Constants.DELIVERY_FAILED.equals(currentDelivery.status)
                    ? "Failed reason: " + currentDelivery.failureReason
                    : String.format(Locale.getDefault(), "Delivered at %s (%.4f, %.4f)",
                    FormatUtils.formatTime(currentDelivery.deliveryTimestamp),
                    currentDelivery.deliveryLatitude, currentDelivery.deliveryLongitude);
            binding.tvCompletionMeta.setText(note);
        } else {
            binding.tvCompletionMeta.setVisibility(View.GONE);
        }
    }

    private void submitStatus(String status, String failureReason) {
        if (currentDelivery == null) return;
        LiveLocation loc = repository.getLocationLive().getValue();
        double lat = loc != null && loc.latitude != 0 ? loc.latitude : currentDelivery.latitude;
        double lng = loc != null && loc.longitude != 0 ? loc.longitude : currentDelivery.longitude;
        String otp = binding.etOtp.getText() != null ? binding.etOtp.getText().toString() : "";

        repository.updateDeliveryStatus(
                currentDelivery.deliveryId,
                status,
                otp,
                localPhotoPath,
                lat,
                lng,
                failureReason,
                (ok, message) -> {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    if (ok && (Constants.DELIVERY_DELIVERED.equals(status) || Constants.DELIVERY_FAILED.equals(status))) {
                        finish();
                    }
                }
        );
    }

    private void showFailureReasonDialog() {
        final String[] reasons = {
                "Customer unavailable",
                "Incorrect address",
                "Customer rejected package",
                "Premises closed / access restricted",
                "Other"
        };
        final int[] selected = {0};
        final EditText extraNotes = new EditText(this);
        extraNotes.setHint("Additional notes (optional)");
        extraNotes.setPadding(48, 24, 48, 24);

        new AlertDialog.Builder(this)
                .setTitle("Report Delivery Failed")
                .setSingleChoiceItems(reasons, 0, (d, which) -> selected[0] = which)
                .setPositiveButton("Submit Failure", (d, w) -> submitStatus(Constants.DELIVERY_FAILED, reasons[selected[0]]))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void launchCamera() {
        File dir = new File(getFilesDir(), "pod_images");
        if (!dir.exists()) dir.mkdirs();
        File photoFile = new File(dir, "POD_" + deliveryId + "_" + System.currentTimeMillis() + ".jpg");
        localPhotoPath = photoFile.getAbsolutePath();
        pendingCameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
        takePictureLauncher.launch(pendingCameraUri);
    }

    private void copyUriToLocalPodFile(Uri sourceUri) {
        try {
            File dir = new File(getFilesDir(), "pod_images");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, "POD_" + deliveryId + "_" + System.currentTimeMillis() + ".jpg");
            try (InputStream in = getContentResolver().openInputStream(sourceUri);
                 FileOutputStream out = new FileOutputStream(dest)) {
                if (in == null) return;
                byte[] buf = new byte[4096];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            localPhotoPath = dest.getAbsolutePath();
            showPhotoPreview(localPhotoPath);
        } catch (Exception e) {
            Toast.makeText(this, "Could not load selected image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showPhotoPreview(String path) {
        binding.ivPodPreview.setVisibility(View.VISIBLE);
        Glide.with(this).load(new File(path)).into(binding.ivPodPreview);
    }
}
