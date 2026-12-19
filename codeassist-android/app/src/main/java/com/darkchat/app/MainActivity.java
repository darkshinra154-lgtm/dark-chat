package com.darkchat.app;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.darkchat.app.data.DarkChatSupabaseRepository;
import com.darkchat.app.databinding.ActivityMainBinding;

/**
 * CodeAssist-ready Java 17 entry activity for Dark Chat (Supabase Edition).
 * Full Kotlin + Jetpack Compose runnable implementation lives in the root /app module.
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private DarkChatSupabaseRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new DarkChatSupabaseRepository();
        binding.statusText.setText(
            repository.isConfigured()
                ? "Dark Chat — Supabase Ready"
                : "Configure SUPABASE_URL & SUPABASE_ANON_KEY in app/build.gradle"
        );
    }
}
