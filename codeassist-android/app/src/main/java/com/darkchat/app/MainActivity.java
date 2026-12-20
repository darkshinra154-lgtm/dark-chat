package com.darkchat.app;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.darkchat.app.data.DarkChatFirestoreRepository;
import com.darkchat.app.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;

/**
 * CodeAssist-ready Java 17 entry activity for Dark Chat (Firebase Edition).
 * Full Kotlin + Jetpack Compose runnable implementation lives in the root /app module.
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private DarkChatFirestoreRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new DarkChatFirestoreRepository(
            "ai-studio-android-darkchat-34bc5513-499d-4259-b76c-cb5fb7a43dfd"
        );
        boolean signedIn = FirebaseAuth.getInstance().getCurrentUser() != null;
        binding.statusText.setText(
            signedIn
                ? "Dark Chat — Firebase Connected"
                : "Dark Chat — Sign in with Google to connect to Firestore"
        );
    }
}
