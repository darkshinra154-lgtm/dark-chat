package com.darkchat.app;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.darkchat.app.databinding.ActivityMainBinding;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * CodeAssist Java 17 + XML entry point mirroring the live Dark Chat architecture.
 * Add your real google-services.json into app/ before building in CodeAssist.
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        binding.statusText.setText(user != null
                ? "Signed in: " + user.getUid()
                : "Sign in required (configure google-services.json)");

        binding.bottomNav.setOnItemSelectedListener(item -> {
            Snackbar.make(binding.getRoot(), item.getTitle(), Snackbar.LENGTH_SHORT).show();
            return true;
        });
    }
}
