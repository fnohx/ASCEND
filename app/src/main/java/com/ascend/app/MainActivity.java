
package com.ascend.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private ImageView ivSeedling;
    private TextView tvLogo;
    private TextView tvTagline;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Prevent overlap with system bars
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (view, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Connect Java variables with XML elements
        ivSeedling = findViewById(R.id.ivSeedling);
        tvLogo = findViewById(R.id.tvLogo);
        tvTagline = findViewById(R.id.tvTagline);

        // Hide the logo and tagline initially
        tvLogo.setAlpha(0f);
        tvTagline.setAlpha(0f);

        startGrowthAnimation();
    }

    private void startGrowthAnimation() {

        // Stage 1: Seedling
        ivSeedling.setImageResource(R.drawable.ic_seedling);
        ivSeedling.setScaleX(0.4f);
        ivSeedling.setScaleY(0.4f);

        // Stage 2: Sapling after 1 second
        handler.postDelayed(() -> {

            ivSeedling.setImageResource(R.drawable.ic_sapling);

            ivSeedling.animate()
                    .scaleX(0.7f)
                    .scaleY(0.7f)
                    .setDuration(500)
                    .start();

        }, 1000);

        // Stage 3: Mature tree after 2 seconds
        handler.postDelayed(() -> {

            ivSeedling.setImageResource(R.drawable.ic_mature_tree);

            ivSeedling.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(500)
                    .start();

        }, 2000);

        // Stage 4: Reveal brand after 3 seconds
        handler.postDelayed(() -> {

            tvLogo.animate()
                    .alpha(1f)
                    .setDuration(500)
                    .start();

            tvTagline.animate()
                    .alpha(1f)
                    .setDuration(500)
                    .start();

        }, 3000);

        // Stage 5: Check login session after 4 seconds
        handler.postDelayed(() -> {

            SessionManager sessionManager =
                    new SessionManager(MainActivity.this);

            Intent intent;

            if (sessionManager.isLoggedIn()) {

                // Existing session: Open Dashboard
                intent = new Intent(
                        MainActivity.this,
                        DashboardActivity.class
                );

            } else {

                // No session: Open Login
                intent = new Intent(
                        MainActivity.this,
                        LoginActivity.class
                );
            }

            startActivity(intent);
            finish();

        }, 4000);
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        super.onDestroy();
    }
}
