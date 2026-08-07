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
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Update an existing product under {@code products/{productKey}}.
 */
public class EditProductActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_KEY = "productKey";

    private String productKey;
    private String farmerId;
    private String existingImageUrl = "";

    private ImageView imagePreview;
    private TextInputEditText nameField;
    private TextInputEditText priceField;
    private TextInputEditText descField;
    private TextView deliveryDateSummary;
    private TextView deliveryTimeSummary;
    private MaterialAutoCompleteTextView categoryDropdown;
    private ProgressBar uploadProgress;
    private MaterialButton btnUpdate;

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
        setContentView(R.layout.activity_edit_product);

        productKey = getIntent().getStringExtra(EXTRA_PRODUCT_KEY);
        if (productKey == null || productKey.isEmpty()) {
            Toast.makeText(this, "Invalid product", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Login required", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        farmerId = user.getUid();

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
        btnUpdate = findViewById(R.id.btnUpdate);

        CloudinaryHelper.ensureInitialized(this);

        String[] categories = getResources().getStringArray(R.array.product_categories);
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                categories);
        categoryDropdown.setAdapter(categoryAdapter);

        findViewById(R.id.btnPickDeliveryDate).setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnPickDeliveryTime).setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btnPickImage).setOnClickListener(v -> openGalleryWithPermission());
        btnUpdate.setOnClickListener(v -> attemptUpdate());

        loadProduct();
    }

    @Override
    protected void onDestroy() {
        dismissUploadDialog();
        super.onDestroy();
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

    private void showDatePicker() {
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    deliveryCalendar.set(year, month, dayOfMonth);
                    if (deliveryDateSummary != null) {
                        deliveryDateSummary.setText(DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                                .format(deliveryCalendar.getTime()));
                    }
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
                    if (deliveryTimeSummary != null) {
                        Calendar t = Calendar.getInstance();
                        t.set(Calendar.HOUR_OF_DAY, deliveryHour);
                        t.set(Calendar.MINUTE, deliveryMinute);
                        t.set(Calendar.SECOND, 0);
                        deliveryTimeSummary.setText(DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                                .format(t.getTime()));
                    }
                },
                deliveryHour,
                deliveryMinute,
                is24h
        ).show();
    }

    private void loadProduct() {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("products").child(productKey);
        ref.get().addOnSuccessListener(snapshot -> {
            try {
                Product p = snapshot.getValue(Product.class);
                if (p == null) {
                    Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                if (p.farmerId == null || !p.farmerId.equals(farmerId)) {
                    Toast.makeText(this, "Not your product", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                nameField.setText(p.name != null ? p.name : "");
                priceField.setText(p.price != null ? p.price : "");
                descField.setText(p.description != null ? p.description : "");
                existingImageUrl = p.imageUrl != null ? p.imageUrl : "";
                if (!existingImageUrl.isEmpty()) {
                    ImageLoader.loadProduct(this, existingImageUrl, imagePreview);
                } else {
                    imagePreview.setImageResource(R.drawable.bg_image_placeholder);
                }
                String normalized = ProductCategory.normalize(p.category);
                selectCategoryDropdown(normalized);

                String dd = p.getDeliveryDate() != null ? p.getDeliveryDate().trim() : "";
                String dt = p.getDeliveryTime() != null ? p.getDeliveryTime().trim() : "";
                if (deliveryDateSummary != null) {
                    if (!dd.isEmpty()) {
                        deliveryDateSummary.setText(dd);
                    } else {
                        deliveryDateSummary.setText(DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                                .format(deliveryCalendar.getTime()));
                    }
                }
                if (deliveryTimeSummary != null) {
                    if (!dt.isEmpty()) {
                        deliveryTimeSummary.setText(dt);
                    } else {
                        Calendar t = Calendar.getInstance();
                        t.set(Calendar.HOUR_OF_DAY, deliveryHour);
                        t.set(Calendar.MINUTE, deliveryMinute);
                        t.set(Calendar.SECOND, 0);
                        deliveryTimeSummary.setText(DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
                                .format(t.getTime()));
                    }
                }
            } catch (Exception e) {
                Toast.makeText(this, "Load failed", Toast.LENGTH_SHORT).show();
                finish();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Load failed", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void selectCategoryDropdown(String category) {
        if (!(categoryDropdown.getAdapter() instanceof ArrayAdapter)) {
            return;
        }
        @SuppressWarnings("unchecked")
        ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) categoryDropdown.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            Object item = adapter.getItem(i);
            if (item != null && ProductCategory.normalize(item.toString())
                    .equalsIgnoreCase(category)) {
                categoryDropdown.setText(item.toString(), false);
                return;
            }
        }
    }

    private void attemptUpdate() {
        String n = getText(nameField);
        String p = getText(priceField);
        String d = getText(descField);
        String delDate = deliveryDateSummary != null && deliveryDateSummary.getText() != null
                ? deliveryDateSummary.getText().toString().trim() : "";
        String delTime = deliveryTimeSummary != null && deliveryTimeSummary.getText() != null
                ? deliveryTimeSummary.getText().toString().trim() : "";
        if (delDate.isEmpty() || delTime.isEmpty()) {
            Toast.makeText(this, "Choose delivery date and time", Toast.LENGTH_SHORT).show();
            return;
        }
        String category = ProductCategory.normalize(
                categoryDropdown.getText() != null
                        ? categoryDropdown.getText().toString()
                        : ProductCategory.VEGETABLES);

        if (n.isEmpty() || d.isEmpty()) {
            Toast.makeText(this, "Fill name and description", Toast.LENGTH_SHORT).show();
            return;
        }

        double unit = PriceUtils.parsePrice(p);
        if (unit <= 0) {
            Toast.makeText(this, "Enter a valid price (numbers only)", Toast.LENGTH_SHORT).show();
            return;
        }

        String storedPrice = PriceUtils.formatForStorage(unit);

        btnUpdate.setEnabled(false);

        if (imageUri != null) {
            final Uri uploadFileUri;
            try {
                uploadFileUri = GalleryImagePreparer.prepareForUpload(this, imageUri);
            } catch (IOException e) {
                btnUpdate.setEnabled(true);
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
                            btnUpdate.setEnabled(true);
                            Toast.makeText(EditProductActivity.this, R.string.toast_upload_failed, Toast.LENGTH_LONG).show();
                            return;
                        }
                        Toast.makeText(EditProductActivity.this, R.string.toast_upload_success, Toast.LENGTH_SHORT).show();
                        applyUpdates(n, storedPrice, d, imageUrl, category, delDate, delTime);
                    });
                }

                @Override
                public void onError(String requestId, ErrorInfo error) {
                    runOnUiThread(() -> {
                        uploadProgress.setVisibility(View.GONE);
                        dismissUploadDialog();
                        btnUpdate.setEnabled(true);
                        String msg = error != null && error.getDescription() != null
                                ? error.getDescription()
                                : getString(R.string.toast_upload_failed);
                        Toast.makeText(EditProductActivity.this,
                                getString(R.string.toast_upload_failed) + ": " + msg,
                                Toast.LENGTH_LONG).show();
                    });
                }

                @Override
                public void onReschedule(String requestId, ErrorInfo error) {
                }
            }).dispatch();
        } else {
            showUploadProgressDialog();
            applyUpdates(n, storedPrice, d, existingImageUrl, category, delDate, delTime);
        }
    }

    private void showUploadProgressDialog() {
        dismissUploadDialog();
        uploadDialog = new ProgressDialog(this);
        uploadDialog.setMessage(getString(R.string.uploading_changes));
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

    private void applyUpdates(String name, String price, String desc, String imageUrl,
                              String category, String deliveryDate, String deliveryTime) {
        try {
            Map<String, Object> map = new HashMap<>();
            map.put("name", name);
            map.put("price", price);
            map.put("description", desc);
            map.put("imageUrl", imageUrl != null ? imageUrl : "");
            map.put("category", category);
            map.put("deliveryDate", deliveryDate != null ? deliveryDate : "");
            map.put("deliveryTime", deliveryTime != null ? deliveryTime : "");

            FirebaseDatabase.getInstance()
                    .getReference("products")
                    .child(productKey)
                    .updateChildren(map)
                    .addOnSuccessListener(aVoid -> {
                        dismissUploadDialog();
                        btnUpdate.setEnabled(true);
                        Toast.makeText(this, "Product updated", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        dismissUploadDialog();
                        btnUpdate.setEnabled(true);
                        Toast.makeText(this,
                                "Update failed: " + (e.getMessage() != null ? e.getMessage() : "error"),
                                Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            dismissUploadDialog();
            btnUpdate.setEnabled(true);
            Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
        }
    }

    private static String getText(TextInputEditText field) {
        if (field == null || field.getText() == null) {
            return "";
        }
        return field.getText().toString().trim();
    }
}
