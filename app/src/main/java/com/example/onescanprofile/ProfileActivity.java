package com.example.onescanprofile;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.onescanprofile.databinding.ActivityProfileBinding;

public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private DatabaseHelper db;
    private Uri selectedPdfUri;
    private String currentPhotoPath;

    private final ActivityResultLauncher<String> pickPdfLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedPdfUri = uri;
                    String fileName = getFileNameFromUri(uri);
                    binding.tvSelectedFile.setText(fileName);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = new DatabaseHelper(this);
        setupUI();
        loadUserData();
        setupClickListeners();
        
        // Set default profile image
        binding.ivProfile.setImageResource(R.drawable.ic_person);
    }

    private void setupUI() {
        // Set up toolbar back click
        if (binding.toolbar != null) {
            binding.toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Set up radio group listener
        binding.rgResumeType.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbLink) {
                binding.etResumeLink.setVisibility(View.VISIBLE);
                binding.btnUploadPdf.setEnabled(false);
                binding.tvSelectedFile.setVisibility(View.GONE);
            } else {
                binding.etResumeLink.setVisibility(View.GONE);
                binding.btnUploadPdf.setEnabled(true);
                binding.tvSelectedFile.setVisibility(View.VISIBLE);
            }
        });
    }

    private void loadUserData() {
        try {
            Cursor cursor = db.getUser();
            if (cursor != null && cursor.moveToFirst()) {
                // Safely get data from cursor with null checks
                binding.etName.setText(cursor.getString(1) != null ? cursor.getString(1) : "");
                binding.etEmail.setText(cursor.getString(2) != null ? cursor.getString(2) : "");
                binding.etPhone.setText(cursor.getString(3) != null ? cursor.getString(3) : "");
                binding.etGithub.setText(cursor.getString(4) != null ? cursor.getString(4) : "");
                binding.etLinkedin.setText(cursor.getString(5) != null ? cursor.getString(5) : "");
                
                // Handle resume data (link or file path)
                String resumeData = cursor.getString(6);
                if (resumeData != null && !resumeData.isEmpty()) {
                    try {
                        if (resumeData.startsWith("content:")) {
                            // It's a file path
                            binding.rbUpload.setChecked(true);
                            binding.etResumeLink.setVisibility(View.GONE);
                            binding.btnUploadPdf.setEnabled(true);
                            binding.tvSelectedFile.setVisibility(View.VISIBLE);
                            String filePath = resumeData.substring(8); // Remove 'content:' prefix
                            binding.tvSelectedFile.setText(Uri.parse(filePath).getLastPathSegment());
                            selectedPdfUri = Uri.parse(filePath);
                        } else {
                            // It's a link
                            binding.rbLink.setChecked(true);
                            binding.etResumeLink.setText(resumeData);
                        }
                    } catch (Exception e) {
                        // If there's any error, default to link option with empty field
                        binding.rbLink.setChecked(true);
                        binding.etResumeLink.setText("");
                    }
                } else {
                    // If no resume data, default to link option
                    binding.rbLink.setChecked(true);
                }
                
                // Load profile photo URL if exists
                String photoUrl = cursor.getString(7);
                if (photoUrl != null && !photoUrl.isEmpty()) {
                    binding.etPhotoUrl.setText(photoUrl);
                    currentPhotoPath = photoUrl;
                    // Load the image with Glide
                    Glide.with(this)
                         .load(photoUrl)
                         .placeholder(R.drawable.ic_person)
                         .error(R.drawable.ic_person)
                         .into(binding.ivProfile);
                }
            } else {
                // If no data in cursor, set default values
                binding.rbLink.setChecked(true);
            }
            
            if (cursor != null && !cursor.isClosed()) {
                cursor.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
            // Set default values in case of any error
            binding.rbLink.setChecked(true);
        }
    }

    private void setupClickListeners() {
        binding.btnUploadPdf.setOnClickListener(v -> selectPdfFile());
        
        // Add text change listener to update the profile photo when URL changes
        binding.etPhotoUrl.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String url = s.toString().trim();
                if (!url.isEmpty() && (url.startsWith("http") || url.startsWith("https"))) {
                    // Update the current photo path
                    currentPhotoPath = url;
                    
                    // Load the image with Glide
                    Glide.with(ProfileActivity.this)
                         .load(url)
                         .placeholder(R.drawable.ic_person)
                         .error(R.drawable.ic_person)
                         .into(binding.ivProfile);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnSave.setOnClickListener(v -> saveProfile());

        binding.btnGenerateQR.setOnClickListener(v -> 
            startActivity(new Intent(ProfileActivity.this, QRGeneratorActivity.class))
        );
    }

    private void selectPdfFile() {
        pickPdfLauncher.launch("application/pdf");
    }

    private void saveProfile() {
        try {
            String resumeData = "";
            
            // Handle resume data (link or file)
            if (binding.rbLink.isChecked()) {
                // If link is selected, use the link text (can be empty)
                resumeData = binding.etResumeLink.getText().toString().trim();
            } else if (selectedPdfUri != null) {
                // If upload is selected and a file is chosen
                resumeData = "content:" + selectedPdfUri.toString();
            }
            // If neither link nor file is provided, resumeData remains empty

            // Get all fields (all are optional)
            String name = binding.etName.getText() != null ? 
                binding.etName.getText().toString().trim() : "";
                
            String email = binding.etEmail.getText() != null ? 
                binding.etEmail.getText().toString().trim() : "";
                
            String phone = binding.etPhone.getText() != null ? 
                binding.etPhone.getText().toString().trim() : "";
                
            String github = binding.etGithub.getText() != null ? 
                binding.etGithub.getText().toString().trim() : "";
                
            String linkedin = binding.etLinkedin.getText() != null ? 
                binding.etLinkedin.getText().toString().trim() : "";
                
            // Get the photo URL from the input field
            String photoUrl = binding.etPhotoUrl.getText() != null ? 
                binding.etPhotoUrl.getText().toString().trim() : "";
            
            // Validate Google Drive URL format if provided
            if (!photoUrl.isEmpty() && !photoUrl.startsWith("http")) {
                Toast.makeText(this, "Please enter a valid URL starting with http or https", 
                    Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Save the profile with all fields (empty strings are acceptable)
            db.saveUser(name, email, phone, github, linkedin, resumeData, photoUrl);
            
            Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show();
            
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error saving profile: " + e.getMessage(), 
                Toast.LENGTH_LONG).show();
        }
    }

    private String getFileNameFromUri(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }
    
    // Camera and gallery picker functionality removed - using direct URL input only
}
