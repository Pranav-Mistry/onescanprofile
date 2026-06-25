package com.example.onescanprofile;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.onescanprofile.databinding.ActivityQrGeneratorBinding;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

import org.json.JSONObject;

import java.io.File;

public class QRGeneratorActivity extends AppCompatActivity {
    private static final String TAG = "QRGeneratorActivity";
    // Using a shorter URL for the web fallback
    private static final String WEB_PAGE_BASE_URL = "https://pranav-mistry.github.io/onescanprofile";
    private static final String APP_DEEP_LINK = "onescanprofile://view";
    
    private ActivityQrGeneratorBinding binding;
    private DatabaseHelper db;
    // WebView removed as it's not being used

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQrGeneratorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Your QR Code");
        }

        db = new DatabaseHelper(this);
        generateQRCode();

        binding.btnShare.setOnClickListener(v -> shareQRCode());
    }

    private void generateQRCode() {
        try (Cursor cursor = db.getUser()) {
            if (cursor != null && cursor.moveToFirst()) {
                // Get user data from cursor using string literals for column names
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                String phone = cursor.getString(cursor.getColumnIndexOrThrow("phone"));
                String github = cursor.getString(cursor.getColumnIndexOrThrow("github"));
                String linkedin = cursor.getString(cursor.getColumnIndexOrThrow("linkedin"));
                String resume = cursor.getString(cursor.getColumnIndexOrThrow("resume"));
                String photoPath = cursor.getString(cursor.getColumnIndexOrThrow("photo_path"));
                
                // Generate a simple profile ID
                String profileId = generateShortId(name);
                
                // Create a URL with all profile data as parameters
                Uri.Builder builder = Uri.parse(WEB_PAGE_BASE_URL).buildUpon()
                    .appendQueryParameter("id", profileId);
                
                // Add all profile data as URL parameters
                // Note: Uri.Builder.appendQueryParameter() already handles URL encoding,
                // so we do NOT manually call URLEncoder.encode() to avoid double-encoding
                if (name != null && !name.isEmpty()) 
                    builder.appendQueryParameter("name", name);
                if (email != null && !email.isEmpty()) 
                    builder.appendQueryParameter("email", email);
                if (phone != null && !phone.isEmpty()) 
                    builder.appendQueryParameter("phone", phone);
                if (github != null && !github.isEmpty()) 
                    builder.appendQueryParameter("github", github);
                if (linkedin != null && !linkedin.isEmpty()) 
                    builder.appendQueryParameter("linkedin", linkedin);
                if (resume != null && !resume.isEmpty()) 
                    builder.appendQueryParameter("resume", resume);
                
                // Handle photo URL - only include web-accessible URLs
                if (photoPath != null && !photoPath.isEmpty()) {
                    if (photoPath.startsWith("http")) {
                        builder.appendQueryParameter("photo", photoPath);
                    } else {
                        // Local files can't be shown on the web page
                        builder.appendQueryParameter("has_photo", "true");
                    }
                }
                
                String finalUrl = builder.build().toString();
                Log.d(TAG, "Generated profile URL: " + finalUrl);
                
                // Store the full profile data in SharedPreferences for the app
                storeProfileData(profileId, name, email, phone, github, linkedin, resume, photoPath);
                Log.d(TAG, "QR Code URL: " + finalUrl);
                
                // Generate QR code with the final URL
                try {
                    generateQR(finalUrl);
                } catch (Exception e) {
                    Log.e(TAG, "Error generating QR code", e);
                    showError("Error generating QR code: " + e.getMessage());
                }
                
                // Also generate a vCard for backward compatibility
                generateVCard(name, email, phone, 
                    github != null ? github : "", 
                    linkedin != null ? linkedin : "", 
                    resume != null ? resume : "");
                
            } else {
                showError("No profile data found!");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading profile data", e);
            showError("Error loading profile data: " + e.getMessage());
        }
    }
    
    private void generateVCard(String name, String email, String phone, String github, String linkedin, String resume) {
        // This method is kept for backward compatibility
        // The vCard data is no longer used in the QR code but can be used elsewhere if needed
        StringBuilder vCardData = new StringBuilder();
        
        // Add email and phone to vCard if available
        if (email != null && !email.isEmpty()) {
            vCardData.append("EMAIL:").append(email).append("\n");
        }
        if (phone != null && !phone.isEmpty()) {
            vCardData.append("TEL:").append(phone).append("\n");
        }
        vCardData.append("BEGIN:VCARD\n");
        vCardData.append("VERSION:3.0\n");
        vCardData.append("FN:").append(name).append("\n");
        
        if (github != null && !github.isEmpty()) {
            String githubUrl = github.startsWith("http") ? github : "https://github.com/" + github;
            vCardData.append("URL;TYPE=github:").append(githubUrl).append("\n");
        }
        if (linkedin != null && !linkedin.isEmpty()) {
            String linkedinUrl = linkedin.startsWith("http") ? linkedin : "https://linkedin.com/in/" + linkedin;
            vCardData.append("URL;TYPE=linkedin:").append(linkedinUrl).append("\n");
        }
        if (resume != null && !resume.isEmpty()) {
            vCardData.append("URL;TYPE=resume:").append(resume).append("\n");
        }
        vCardData.append("END:VCARD");
        
        // You can use vCardData.toString() if needed elsewhere
    }

    private void generateQR(String text) {
        try {
            int size = 800;
            int padding = 60;  // More padding for the border frame
            int borderWidth = 6;
            int borderRadius = 24;
            int borderColor = 0xFF1A1A1A; // Near-black border
            
            // Use high error correction (H = 30% redundancy) so QR still scans with logo overlay
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
            hints.put(EncodeHintType.MARGIN, 1);
            
            QRCodeWriter writer = new QRCodeWriter();
            com.google.zxing.common.BitMatrix bitMatrix = writer.encode(
                text, 
                BarcodeFormat.QR_CODE, 
                size, 
                size,
                hints
            );
            
            // Create bitmap with padding for border
            int totalSize = size + (2 * padding);
            Bitmap bitmap = Bitmap.createBitmap(totalSize, totalSize, Bitmap.Config.ARGB_8888);
            
            // Fill with white background
            Canvas canvas = new Canvas(bitmap);
            canvas.drawColor(0xFFFFFFFF);
            
            // Draw QR code — classic black & white
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    bitmap.setPixel(x + padding, y + padding, 
                        bitMatrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            
            // Overlay app logo in the center
            overlayLogo(bitmap, totalSize);
            
            // Draw rounded-corner border frame around the QR code
            drawBorderFrame(canvas, padding, totalSize, borderWidth, borderRadius, borderColor);
            
            if (binding.qrImage != null) {
                binding.qrImage.setImageBitmap(bitmap);
                if (binding.progressBar != null) {
                    binding.progressBar.setVisibility(View.GONE);
                }
            } else {
                showError("Error displaying QR code");
            }
        } catch (WriterException e) {
            e.printStackTrace();
            showError("Error generating QR code");
        }
    }
    
    /**
     * Draws a rounded-corner rectangular border frame around the QR code.
     */
    private void drawBorderFrame(Canvas canvas, int padding, int totalSize, 
                                  int borderWidth, int borderRadius, int borderColor) {
        // Outer border
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(borderColor);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(borderWidth);
        
        float inset = padding / 2f;
        RectF borderRect = new RectF(inset, inset, totalSize - inset, totalSize - inset);
        canvas.drawRoundRect(borderRect, borderRadius, borderRadius, borderPaint);
    }
    
    /**
     * Overlays the app's launcher icon in the center of the QR code
     * with a white circular background for clean visibility.
     * The logo covers ~15% of the QR area, which is safe with ErrorCorrectionLevel.H (30%).
     */
    private void overlayLogo(Bitmap qrBitmap, int qrSize) {
        try {
            // Get the app launcher icon
            Bitmap logo = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
            if (logo == null) {
                Log.w(TAG, "Could not load app icon for QR overlay");
                return;
            }
            
            // Logo size: ~18% of QR code (safe with H-level error correction)
            int logoSize = (int) (qrSize * 0.18);
            Bitmap scaledLogo = Bitmap.createScaledBitmap(logo, logoSize, logoSize, true);
            
            // Calculate center position
            int centerX = (qrSize - logoSize) / 2;
            int centerY = (qrSize - logoSize) / 2;
            
            // Draw white circular background behind the logo (slightly larger)
            Canvas canvas = new Canvas(qrBitmap);
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setColor(0xFFFFFFFF);
            bgPaint.setStyle(Paint.Style.FILL);
            
            float circleRadius = (logoSize / 2f) + 12; // 12px padding around logo
            float circleCenterX = centerX + (logoSize / 2f);
            float circleCenterY = centerY + (logoSize / 2f);
            canvas.drawCircle(circleCenterX, circleCenterY, circleRadius, bgPaint);
            
            // Draw a subtle blue border around the circle
            Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            borderPaint.setColor(0xFF4A6CF7); // Same blue as QR
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(4);
            canvas.drawCircle(circleCenterX, circleCenterY, circleRadius, borderPaint);
            
            // Draw the logo
            canvas.drawBitmap(scaledLogo, centerX, centerY, null);
            
            // Clean up
            if (!logo.isRecycled()) logo.recycle();
            if (!scaledLogo.isRecycled()) scaledLogo.recycle();
            
        } catch (Exception e) {
            Log.e(TAG, "Error overlaying logo on QR code", e);
        }
    }

    private void shareQRCode() {
        try {
            if (binding.qrImage.getDrawable() == null) {
                showError("No QR code to share");
                return;
            }

            binding.qrImage.setDrawingCacheEnabled(true);
            Bitmap bitmap = Bitmap.createBitmap(binding.qrImage.getDrawingCache());
            binding.qrImage.setDrawingCacheEnabled(false);

            if (bitmap != null) {
                String path = android.provider.MediaStore.Images.Media.insertImage(
                        getContentResolver(), 
                        bitmap, 
                        "Profile_QR_Code_" + System.currentTimeMillis(), 
                        "Scan this QR code to view my profile");

                if (path != null) {
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("image/png");
                    shareIntent.putExtra(Intent.EXTRA_STREAM, Uri.parse(path));
                    
                    // Add the web URL to the share message
                    try (Cursor cursor = db.getUser()) {
                        if (cursor != null && cursor.moveToFirst()) {
                            String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                            String shareText = "Check out " + name + "'s profile: " + getProfileWebUrl();
                            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    
                    startActivity(Intent.createChooser(shareIntent, "Share QR Code via"));
                } else {
                    showError("Error creating shareable QR code");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showError("Error sharing QR code");
        }
    }
    
    private String getProfileWebUrl() {
        try (Cursor cursor = db.getUser()) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                String github = cursor.getString(cursor.getColumnIndexOrThrow("github"));
                String linkedin = cursor.getString(cursor.getColumnIndexOrThrow("linkedin"));
                String resume = cursor.getString(cursor.getColumnIndexOrThrow("resume"));
                
                // Ensure the base URL ends with a single slash
                String baseUrl = WEB_PAGE_BASE_URL.endsWith("/") ? 
                    WEB_PAGE_BASE_URL : WEB_PAGE_BASE_URL + "/";
                    
                // Ensure the base URL has the https:// protocol
                if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
                    baseUrl = "https://" + baseUrl;
                }
                
                // Remove any existing query parameters from the base URL
                baseUrl = baseUrl.split("\\?")[0];
                
                // Build the query parameters
                StringBuilder queryParams = new StringBuilder();
                queryParams.append("name=").append(Uri.encode(name));
                
                if (github != null && !github.isEmpty()) {
                    String githubUrl = github.startsWith("http") ? github : "https://github.com/" + github;
                    queryParams.append("&github=").append(Uri.encode(githubUrl));
                }
                
                if (linkedin != null && !linkedin.isEmpty()) {
                    String linkedinUrl = linkedin.startsWith("http") ? linkedin : "https://linkedin.com/in/" + linkedin;
                    queryParams.append("&linkedin=").append(Uri.encode(linkedinUrl));
                }
                
                if (resume != null && !resume.isEmpty()) {
                    queryParams.append("&resume=").append(Uri.encode(resume));
                }
                
                // Combine base URL and query parameters
                String finalUrl = baseUrl + "?" + queryParams.toString();
                Log.d(TAG, "Generated web URL: " + finalUrl);
                return finalUrl;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error generating web URL", e);
        }
        
        // Fallback to just the base URL if anything goes wrong
        String fallbackUrl = WEB_PAGE_BASE_URL.startsWith("http") ? 
            WEB_PAGE_BASE_URL : "https://" + WEB_PAGE_BASE_URL;
        Log.d(TAG, "Using fallback URL: " + fallbackUrl);
        return fallbackUrl;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    
    /**
     * Generates a short ID from the profile name
     */
    private String generateShortId(String name) {
        if (name == null || name.isEmpty()) {
            return String.valueOf(System.currentTimeMillis() % 10000);
        }
        // Create a simple hash from the name and current time
        String cleanName = name.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        if (cleanName.length() > 10) {
            cleanName = cleanName.substring(0, 10);
        }
        return cleanName + "_" + (System.currentTimeMillis() % 10000);
    }

    /**
     * Stores the profile data in SharedPreferences using the given ID
     */
    private void storeProfileData(String profileId, String name, String email, String phone,
                                String github, String linkedin, String resume, String photoPath) {
        try {
            SharedPreferences prefs = getSharedPreferences("ProfileData", MODE_PRIVATE);
            JSONObject profileJson = new JSONObject();
            profileJson.put("name", name != null ? name : "");
            profileJson.put("email", email != null ? email : "");
            profileJson.put("phone", phone != null ? phone : "");
            profileJson.put("github", github != null ? github : "");
            profileJson.put("linkedin", linkedin != null ? linkedin : "");
            profileJson.put("resume", resume != null ? resume : "");
            
            // Handle photo path - if it's a local file, convert it to a content URI
            if (photoPath != null && !photoPath.isEmpty()) {
                if (photoPath.startsWith("content:")) {
                    // Already a content URI
                    profileJson.put("photo", photoPath);
                } else if (photoPath.startsWith("http") || photoPath.startsWith("https")) {
                    // Already a web URL
                    profileJson.put("photo", photoPath);
                } else {
                    // Local file path, convert to content URI
                    File file = new File(photoPath);
                    if (file.exists()) {
                        Uri photoUri = FileProvider.getUriForFile(this,
                                getApplicationContext().getPackageName() + ".fileprovider",
                                file);
                        profileJson.put("photo", photoUri.toString());
                    }
                }
            }
            
            // Store the JSON string in SharedPreferences
            prefs.edit().putString("profile_" + profileId, profileJson.toString()).apply();
            Log.d(TAG, "Stored profile data for ID: " + profileId);
        } catch (Exception e) {
            Log.e(TAG, "Error storing profile data", e);
        }
    }
}
