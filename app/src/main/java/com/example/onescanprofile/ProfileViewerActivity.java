package com.example.onescanprofile;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import com.example.onescanprofile.databinding.ActivityProfileViewerBinding;

import java.util.HashMap;
import java.util.Map;

public class ProfileViewerActivity extends AppCompatActivity {
    private static final String TAG = "ProfileViewer";
    
    private ActivityProfileViewerBinding binding;
    private ProgressBar progressBar;
    private DatabaseHelper db;
    private WebView webView;
    private FrameLayout webViewContainer;
    private NestedScrollView nativeProfileView;
    private boolean isFromDeepLink = false;
    private Map<String, String> profileData = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileViewerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize views
        webViewContainer = findViewById(R.id.webViewContainer);
        nativeProfileView = findViewById(R.id.nativeProfileView);
        webView = findViewById(R.id.webView);
        
        // Configure WebView
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Handle URL loading within WebView
                view.loadUrl(request.getUrl().toString());
                return true;
            }
        });
        
        // Setup toolbar
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        progressBar = binding.progressBar;
        db = new DatabaseHelper(this);
        
        // Check if opened from a deep link
        handleIntent(getIntent());
    }
    
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }
    
    private void handleIntent(Intent intent) {
        String action = intent.getAction();
        Uri data = intent.getData();
        
        if (Intent.ACTION_VIEW.equals(action) && data != null) {
            isFromDeepLink = true;
            // Extract data from the deep link
            extractProfileDataFromUri(data);
            displayProfileFromDeepLink();
        } else {
            // Load local profile data
            loadProfileData();
        }
    }
    
    private void extractProfileDataFromUri(Uri uri) {
        try {
            // Handle both custom scheme and http/https URLs
            if ("onescan".equals(uri.getScheme()) && "profile".equals(uri.getHost())) {
                // Custom scheme: onescan://profile?name=Pranav&github=...
                for (String param : uri.getQueryParameterNames()) {
                    profileData.put(param, uri.getQueryParameter(param));
                }
            } else if (uri.getHost() != null && uri.getHost().contains("github.io")) {
                // GitHub Pages URL: https://username.github.io/onescanprofile?name=Pranav&github=...
                for (String param : uri.getQueryParameterNames()) {
                    profileData.put(param, uri.getQueryParameter(param));
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing deep link data", e);
        }
    }

    private void loadProfileData() {
        progressBar.setVisibility(View.VISIBLE);
        
        try (Cursor cursor = db.getUser()) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(1) != null ? cursor.getString(1) : "";
                String github = cursor.getString(2) != null ? cursor.getString(2) : "";
                String linkedin = cursor.getString(3) != null ? cursor.getString(3) : "";
                String resume = cursor.getString(4) != null ? cursor.getString(4) : "";

                // Show the native UI and hide the WebView
                binding.nativeProfileView.setVisibility(View.VISIBLE);
                if (binding.webView != null) {
                    binding.webView.setVisibility(View.GONE);
                }
                
                // Set profile data to views
                binding.tvName.setText(name);
                
                // Set GitHub
                if (!github.isEmpty()) {
                    binding.tvGithub.setText(extractUsernameFromUrl(github, "github.com"));
                    binding.layoutGithub.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(github, "https://github.com/" + github)));
                    binding.layoutGithub.setVisibility(View.VISIBLE);
                } else {
                    binding.layoutGithub.setVisibility(View.GONE);
                }

                // Set LinkedIn
                if (!linkedin.isEmpty()) {
                    binding.tvLinkedin.setText(extractUsernameFromUrl(linkedin, "linkedin.com/in/"));
                    binding.layoutLinkedin.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(linkedin, "https://linkedin.com/in/" + linkedin)));
                    binding.layoutLinkedin.setVisibility(View.VISIBLE);
                } else {
                    binding.layoutLinkedin.setVisibility(View.GONE);
                }

                // Set Resume
                if (!resume.isEmpty()) {
                    if (resume.startsWith("content:")) {
                        binding.layoutResume.setOnClickListener(v -> {
                            try {
                                String cleanUriString = resume.substring(8);
                                Uri pdfUri = Uri.parse(cleanUriString);
                                Intent intent = new Intent(Intent.ACTION_VIEW);
                                intent.setDataAndType(pdfUri, "application/pdf");
                                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                startActivity(intent);
                            } catch (Exception e) {
                                Toast.makeText(ProfileViewerActivity.this, "Could not open PDF file", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        binding.layoutResume.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(resume, resume)));
                    }
                    binding.layoutResume.setVisibility(View.VISIBLE);
                } else {
                    binding.layoutResume.setVisibility(View.GONE);
                }
                
                // Set title
                if (getSupportActionBar() != null) {
                    getSupportActionBar().setTitle(name.isEmpty() ? "Profile" : name);
                }
            } else {
                Toast.makeText(this, "No profile data found", Toast.LENGTH_SHORT).show();
                finish();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error loading profile", Toast.LENGTH_SHORT).show();
            finish();
        } finally {
            progressBar.setVisibility(View.GONE);
        }
    }
    
    private void displayProfileFromDeepLink() {
        if (profileData.isEmpty()) {
            // If no data in the deep link, try to load the URL directly in WebView
            Uri data = getIntent().getData();
            if (data != null) {
                showWebView(data.toString());
            } else {
                Toast.makeText(this, "No profile data found in the link", Toast.LENGTH_SHORT).show();
                finish();
            }
            return;
        }

        // For custom scheme with profile data
        String name = profileData.getOrDefault("name", "");
        String github = profileData.getOrDefault("github", "");
        String linkedin = profileData.getOrDefault("linkedin", "");
        String resume = profileData.getOrDefault("resume", "");
        
        // Update UI with profile data
        binding.tvName.setText(name);
        
        // Set GitHub
        if (github != null && !github.isEmpty()) {
            binding.tvGithub.setText(extractUsernameFromUrl(github, "github.com"));
            binding.layoutGithub.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(github, "https://github.com/" + github)));
            binding.layoutGithub.setVisibility(View.VISIBLE);
        } else {
            binding.layoutGithub.setVisibility(View.GONE);
        }

        // Set LinkedIn
        if (linkedin != null && !linkedin.isEmpty()) {
            binding.tvLinkedin.setText(extractUsernameFromUrl(linkedin, "linkedin.com/in/"));
            binding.layoutLinkedin.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(linkedin, "https://linkedin.com/in/" + linkedin)));
            binding.layoutLinkedin.setVisibility(View.VISIBLE);
        } else {
            binding.layoutLinkedin.setVisibility(View.GONE);
        }

        // Set Resume
        if (resume != null && !resume.isEmpty()) {
            if (resume.startsWith("content:")) {
                // If it's a local content URI from someone else's phone, it won't work on this phone.
                binding.layoutResume.setOnClickListener(v -> {
                    Toast.makeText(this, "Scanned profile has a local resume file that is not accessible online.", Toast.LENGTH_LONG).show();
                });
            } else {
                binding.layoutResume.setOnClickListener(v -> openUrl(ensureUrlHasProtocol(resume, resume)));
            }
            binding.layoutResume.setVisibility(View.VISIBLE);
        } else {
            binding.layoutResume.setVisibility(View.GONE);
        }
        
        // Show native UI by default
        showNativeUI();
        
        // Set title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(!name.isEmpty() ? name : "Profile");
        }
    }
    
    private String extractUsernameFromUrl(String url, String prefix) {
        if (url == null || url.isEmpty()) return "";
        
        // If it's already a username, return it
        if (!url.contains("/") && !url.contains("\\") && !url.contains(" ")) {
            return url;
        }
        
        // Try to extract username from URL
        try {
            if (url.startsWith("http")) {
                Uri uri = Uri.parse(url);
                String path = uri.getPath();
                if (path != null && !path.isEmpty()) {
                    // Remove leading slash if present
                    if (path.startsWith("/")) {
                        path = path.substring(1);
                    }
                    // Remove trailing slash if present
                    if (path.endsWith("/")) {
                        path = path.substring(0, path.length() - 1);
                    }
                    return path;
                }
            } else if (url.startsWith("@")) {
                return url.substring(1);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error extracting username from URL", e);
        }
        
        return url;
    }
    
    private String ensureUrlHasProtocol(String url, String defaultUrl) {
        if (url == null || url.isEmpty()) return "";
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return defaultUrl;
    }

    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not open link", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) {
            db.close();
        }
    }
    
    private void showWebView(String url) {
        webViewContainer.setVisibility(View.VISIBLE);
        nativeProfileView.setVisibility(View.GONE);
        webView.loadUrl(url);
        progressBar.setVisibility(View.GONE);
    }
    
    private void showNativeUI() {
        webViewContainer.setVisibility(View.GONE);
        nativeProfileView.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.GONE);
    }
    
    private String generateHtmlProfile(String name, String github, String linkedin, String resume) {
        return String.format(
            "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
            "    <style>\n" +
            "        body { font-family: Arial, sans-serif; padding: 20px; }\n" +
            "        .profile { max-width: 600px; margin: 0 auto; }\n" +
            "        .name { font-size: 24px; font-weight: bold; margin-bottom: 20px; }\n" +
            "        .link { margin: 10px 0; }\n" +
            "        a { color: #0066cc; text-decoration: none; }\n" +
            "        a:hover { text-decoration: underline; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"profile\">\n" +
            "        <div class=\"name\">%s</div>\n" +
            (github.isEmpty() ? "" : "        <div class=\"link\">GitHub: <a href='" + ensureUrlHasProtocol(github, "https://github.com/") + "' target='_blank'>" + github + "</a></div>\n") +
            (linkedin.isEmpty() ? "" : "        <div class=\"link\">LinkedIn: <a href='" + ensureUrlHasProtocol(linkedin, "https://linkedin.com/in/") + "' target='_blank'>" + linkedin + "</a></div>\n") +
            (resume.isEmpty() ? "" : "        <div class=\"link\">Resume: <a href='" + ensureUrlHasProtocol(resume, "") + "' target='_blank'>View Resume</a></div>\n") +
            "    </div>\n" +
            "</body>\n" +
            "</html>",
            name
        );
    }
}
