package com.example.onescanprofile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.onescanprofile.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        db = new DatabaseHelper(this);

        // Handle Go to Profile button click
        binding.btnLogin.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, ProfileActivity.class));
        });

        // Handle View QR Code button click
        binding.btnViewQR.setOnClickListener(v -> {
            // Check if profile exists
            if (db.getUser().getCount() > 0) {
                startActivity(new Intent(MainActivity.this, QRGeneratorActivity.class));
            } else {
                Toast.makeText(this, "Please create your profile first", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(MainActivity.this, ProfileActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Any refresh logic if needed when returning to this activity
    }
}
