package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.dastak.app.R;
import com.dastak.app.databinding.ActivityMainBinding;
import com.dastak.app.util.UiUtils;

/**
 * BOUNDARY - Student Home shell with 5-tab bottom navigation
 * (Home, Groups, Chats, Q&A, Resources).
 */
public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (host == null) return;

        NavController navController = host.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.homeFragment) {
                if (!navController.popBackStack(R.id.homeFragment, false)) {
                    return NavigationUI.onNavDestinationSelected(item, navController);
                }
                return true;
            }
            return NavigationUI.onNavDestinationSelected(item, navController);
        });
        binding.bottomNav.setOnItemReselectedListener(item -> {
            if (!navController.popBackStack(item.getItemId(), false)) {
                NavigationUI.onNavDestinationSelected(item, navController);
            }
        });

        navController.addOnDestinationChangedListener((controller, destination, args) -> {
            boolean hideBar = destination.getId() == R.id.chatFragment;
            binding.bottomNav.setVisibility(hideBar ? View.GONE : View.VISIBLE);
        });
    }
}
