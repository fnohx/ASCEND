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

        ivSeedling = findViewById(R.id.ivSeedling);
        tvLogo = findViewById(R.id.tvLogo);
        tvTagline = findViewById(R.id.tvTagline);

        ivSeedling.setImageResource(R.drawable.ic_seedling);
        ivSeedling.setScaleX(0.25f);
        ivSeedling.setScaleY(0.25f);
        ivSeedling.setAlpha(0f);

        tvLogo.setAlpha(0f);
        tvTagline.setAlpha(0f);

        tvLogo.setTranslationY(12f);
        tvTagline.setTranslationY(12f);

        startGrowthAnimation();
    }

    private void startGrowthAnimation() {

        ivSeedling.animate()
                .alpha(1f)
                .scaleX(0.40f)
                .scaleY(0.40f)
                .setDuration(900)
                .withEndAction(() -> {

                    handler.postDelayed(() -> {

                        growTo(
                                R.drawable.ic_sapling,
                                0.68f,
                                () -> handler.postDelayed(() -> {

                                    growTo(
                                            R.drawable.ic_mature_tree,
                                            1.0f,
                                            this::revealBrand
                                    );

                                }, 400)
                        );

                    }, 500);
                })
                .start();
    }

    private void growTo(
            int drawable,
            float finalScale,
            Runnable onComplete
    ) {

        ivSeedling.animate()
                .alpha(0f)
                .scaleX(finalScale * 0.75f)
                .scaleY(finalScale * 0.75f)
                .setDuration(350)
                .withEndAction(() -> {

                    ivSeedling.setImageResource(drawable);

                    ivSeedling.animate()
                            .alpha(1f)
                            .scaleX(finalScale)
                            .scaleY(finalScale)
                            .setDuration(850)
                            .withEndAction(onComplete)
                            .start();
                })
                .start();
    }

    private void revealBrand() {

        tvLogo.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(900)
                .withEndAction(() -> {

                    tvTagline.animate()
                            .alpha(1f)
                            .translationY(0f)
                            .setDuration(900)
                            .withEndAction(() -> {

                                handler.postDelayed(() -> {
                                    startActivity(new Intent(
                                            MainActivity.this,
                                            DashboardActivity.class
                                    ));

                                    finish();

                                }, 700);
                            })
                            .start();
                })
                .start();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}