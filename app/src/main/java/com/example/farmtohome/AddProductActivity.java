package com.example.farmtohome;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.ProgressDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import java.io.IOException;
import java.text.DateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;

/**
 * Create a product with gallery image via Cloudinary and Realtime Database save.
 */
public class AddProductActivity extends AppCompatActivity {

    private ImageView imagePreview;
    private TextInputEditText nameField;
    private TextInputEditText priceField;
    private TextInputEditText descField;
    private TextView deliveryDateSummary;
    private TextView deliveryTimeSummary;
    private MaterialAutoCompleteTextView categoryDropdown;
    private ProgressBar uploadProgress;
    private MaterialButton btnSave;

    /** Gallery selection (content URI). Upload uses a cached file copy for reliability. */
    private Uri imageUri;

    private final Calendar deliveryCalendar = Calendar.getInstance();
    private int deliveryHour = 10;
    private int deliveryMinute = 0;

    @Nullable
    private ProgressDialog uploadDialog;

    private final ActivityResultLauncher<String> requestReadImagesPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Boolean.TRUE.equals(granted)) {
                    launchGalleryPicker();
                } else {
                    Toast.makeText(this, R.string.permission_images_rationale, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }
                Uri uri = result.getData().getData();
                if (uri != null) {
                    imageUri = uri;
                    ImageLoader.loadProduct(this, imageUri, imagePreview);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        imagePreview = findViewById(R.id.imagePreview);
        nameField = findViewById(R.id.name);
        priceField = findViewById(R.id.price);
        descField = findViewById(R.id.description);
        deliveryDateSummary = findViewById(R.id.deliveryDateSummary);
        deliveryTimeSummary = findViewById(R.id.deliveryTimeSummary);
        categoryDropdown = findViewById(R.id.categoryDropdown);
        uploadProgress = findViewById(R.id.uploadProgress);
        btnSave = findViewById(R.id.btnSave);

        CloudinaryHelper.ensureInitialized(this);

        String[] categories = getResources().getStringArray(R.array.product_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                categories);
        categoryDropdown.setAdapter(categoryAdapter);
        if (savedInstanceState == null && categories.length > 0) {
            categoryDropdown.setText(categories[0], false);
        }

        refreshDeliveryLabels();

        findViewById(R.id.btnPickDeliveryDate).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnPickDeliveryTime).setOnClickListener(v -> showTimePicker());

        MaterialButton pickBtn = findViewById(R.id.btnPickImage);
        pickBtn.setOnClickListener(v -> openGalleryWithPermission());

        btnSave.setOnClickListener(v -> attemptSave());
    }

    @Override
    protected void onDestroy() {
        dismissUploadDialog();
        super.onDestroy();
    }

    private void refreshDeliveryLabels() {
        if (deliveryDateSummary != null) {
            deliveryDateSummary.setText(DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                    .format(deliveryCalendar.getTime()));
        }
        if (deliveryTimeSummary != null) {
            Calendar t = Calendar.getInstance();
            t.set(Calendar.HOUR_OF_DAY, deliveryHour);
            t.set(Calendar.MINUTE, deliveryMinute);
            t.set(Calendar.SECOND, 0);
            deliveryTimeSummary.setText(DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                    .format(t.getTime()));
        }
    }

    private void showDatePicker() {
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    deliveryCalendar.set(year, month, dayOfMonth);
                    refreshDeliveryLabels();
                },
                deliveryCalendar.get(Calendar.YEAR),
                deliveryCalendar.get(Calendar.MONTH),
                deliveryCalendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void showTimePicker() {
        boolean is24h = android.text.format.DateFormat.is24HourFormat(this);
        new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    deliveryHour = hourOfDay;
                    deliveryMinute = minute;
                    refreshDeliveryLabels();
                },
                deliveryHour,
                deliveryMinute,
                is24h
        ).show();
    }

    private void openGalleryWithPermission() {
        String permission = readImagesPermission();
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            launchGalleryPicker();
        } else {
            requestReadImagesPermission.launch(permission);
        }
    }

    @NonNull
    private static String readImagesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_IMAGES;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private void launchGalleryPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            pickImageLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open gallery", Toast.LENGTH_SHORT).show();
        }
    }

    private String getDeliveryDateStr() {
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                .format(deliveryCalendar.getTime());
    }

    private String getDeliveryTimeStr() {
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, deliveryHour);
        t.set(Calendar.MINUTE, deliveryMinute);
        t.set(Calendar.SECOND, 0);
        return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(t.getTime());
    }

    private void attemptSave() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show();
            return;
        }

        String n = getText(nameField);
        String p = getText(priceField);
        String d = getText(descField);
        String delDate = getDeliveryDateStr();
        String delTime = getDeliveryTimeStr();
        String category = ProductCategory.normalize(
                categoryDropdown.getText() != null
                        ? categoryDropdown.getText().toString()
                        : ProductCategory.VEGETABLES);

        if (n.isEmpty() || d.isEmpty()) {
            Toast.makeText(this, "Fill name and description", Toast.LENGTH_SHORT).show();
            return;
        }
        if (delDate.isEmpty() || delTime.isEmpty()) {
            Toast.makeText(this, "Choose delivery date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        double unit = PriceUtils.parsePrice(p);
        if (unit <= 0) {
            Toast.makeText(this, "Enter a valid price (numbers only)", Toast.LENGTH_SHORT).show();
            return;
        }

        String farmerId = user.getUid();
        String storedPrice = PriceUtils.formatForStorage(unit);

        if (imageUri == null) {
            Toast.makeText(this, R.string.toast_please_select_image, Toast.LENGTH_SHORT).show();
            return;
        }

        btnSave.setEnabled(false);

        final Uri uploadFileUri;
        try {
            uploadFileUri = GalleryImagePreparer.prepareForUpload(this, imageUri);
        } catch (IOException e) {
            btnSave.setEnabled(true);
            Toast.makeText(this,
                    "Could not read image: " + (e.getMessage() != null ? e.getMessage() : "unknown"),
                    Toast.LENGTH_LONG).show();
            return;
        }

        showUploadProgressDialog();
        uploadProgress.setVisibility(View.VISIBLE);
        uploadProgress.setIndeterminate(false);
        uploadProgress.setProgress(0);

        MediaManager.get().upload(uploadFileUri).callback(new UploadCallback() {
            @Override
            public void onStart(String requestId) {
            }

            @Override
            public void onProgress(String requestId, long bytes, long totalBytes) {
                if (totalBytes <= 0) {
                    return;
                }
                int pct = (int) ((100L * bytes) / totalBytes);
                runOnUiThread(() -> uploadProgress.setProgress(Math.min(100, Math.max(0, pct))));
            }

            @Override
            public void onSuccess(String requestId, Map resultData) {
                String imageUrl = CloudinaryHelper.secureUrlFromResult(resultData);
                runOnUiThread(() -> {
                    uploadProgress.setVisibility(View.GONE);
                    if (imageUrl == null || imageUrl.isEmpty()) {
                        dismissUploadDialog();
                        btnSave.setEnabled(true);
                        Toast.makeText(AddProductActivity.this, R.string.toast_upload_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(AddProductActivity.this, R.string.toast_upload_success, Toast.LENGTH_SHORT).show();
                    pushProduct(farmerId, n, storedPrice, d, imageUrl, category, delDate, delTime);
                });
            }

            @Override
            public void onError(String requestId, ErrorInfo error) {
                runOnUiThread(() -> {
                    uploadProgress.setVisibility(View.GONE);
                    dismissUploadDialog();
                    btnSave.setEnabled(true);
                    String msg = error != null && error.getDescription() != null
                            ? error.getDescription()
                            : getString(R.string.toast_upload_failed);
                    Toast.makeText(AddProductActivity.this,
                            getString(R.string.toast_upload_failed) + ": " + msg,
                            Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onReschedule(String requestId, ErrorInfo error) {
            }
        }).dispatch();
    }

    private void showUploadProgressDialog() {
        dismissUploadDialog();
        uploadDialog = new ProgressDialog(this);
        uploadDialog.setMessage(getString(R.string.uploading_product));
        uploadDialog.setCancelable(false);
        uploadDialog.show();
    }

    private void dismissUploadDialog() {
        if (uploadDialog != null) {
            try {
                if (uploadDialog.isShowing() && !isFinishing()) {
                    uploadDialog.dismiss();
                }
            } catch (Exception ignored) {
            }
            uploadDialog = null;
        }
    }

    /**
     * Persists under {@code products/{productId}} with name, category, price, description,
     * deliveryDate, deliveryTime, imageUrl, farmerId.
     */
    private void pushProduct(String farmerId, String name, String price, String desc, String imageUrl,
                             String category, String deliveryDate, String deliveryTime) {
        try {
            Product product = new Product(name, price, desc, imageUrl, farmerId, category, deliveryDate, deliveryTime);

            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("products").push();

            ref.setValue(product)
                    .addOnSuccessListener(aVoid -> {
                        dismissUploadDialog();
                        btnSave.setEnabled(true);
                        Toast.makeText(this, "Product added", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        dismissUploadDialog();
                        btnSave.setEnabled(true);
                        Toast.makeText(this,
                                "Failed: " + (e.getMessage() != null ? e.getMessage() : "error"),
                                Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            dismissUploadDialog();
            btnSave.setEnabled(true);
            Toast.makeText(this, "Could not save product", Toast.LENGTH_SHORT).show();
        }
    }

    private static String getText(TextInputEditText field) {
        if (field == null || field.getText() == null) {
            return "";
        }
        return field.getText().toString().trim();
    }
}
