package com.dastak.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import com.dastak.app.community.CommunityController;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.Callback;
import com.dastak.app.databinding.ActivityCreateGroupBinding;
import com.dastak.app.model.Group;
import com.dastak.app.model.University;
import com.dastak.app.util.UiUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOUNDARY - Admin Create Group screen.
 * Offers exact city and university names from Firestore's "universities" collection
 * for matchKey so autoJoinDefaultGroups matches student profiles reliably.
 */
public class CreateGroupActivity extends AppCompatActivity {
    private static final String[] TYPE_LABELS = {"City group", "University group", "Interest group"};
    private static final String[] TYPE_VALUES = {Group.TYPE_CITY, Group.TYPE_UNIVERSITY, Group.TYPE_INTEREST};

    private ActivityCreateGroupBinding binding;
    private final AuthController authController = AuthController.getInstance();
    private final CommunityController communityController = CommunityController.getInstance();

    private final List<University> universities = new ArrayList<>();
    private final List<String> cityOptions = new ArrayList<>();
    private final Map<String, String> cityCountries = new LinkedHashMap<>();
    private final List<String> universityOptions = new ArrayList<>();

    private String selectedType = Group.TYPE_CITY;
    private String selectedMatchKey = "";
    private boolean universitiesLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateGroupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.backButton.setOnClickListener(v -> finish());
        binding.retryButton.setOnClickListener(v -> loadUniversities());
        binding.createButton.setOnClickListener(v -> submit());
        binding.createButton.setEnabled(false);

        binding.typeInput.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, TYPE_LABELS));
        binding.typeInput.setText(TYPE_LABELS[0], false);
        binding.typeInput.setOnItemClickListener((parent, view, position, id) -> {
            selectedType = TYPE_VALUES[position];
            selectedMatchKey = "";
            binding.matchKeyInput.setText("", false);
            binding.matchKeyLayout.setError(null);
            updateTypeUi();
        });

        binding.matchKeyInput.setOnItemClickListener((parent, view, position, id) -> {
            binding.matchKeyLayout.setError(null);
            if (Group.TYPE_CITY.equals(selectedType) && position < cityOptions.size()) {
                String city = cityOptions.get(position);
                selectedMatchKey = city;
                binding.locationInput.setText(city);
                String country = cityCountries.get(city);
                if (country != null) binding.countryInput.setText(country);
                if (UiUtils.text(binding.nameInput).isEmpty()) {
                    binding.nameInput.setText(city + " Students");
                }
            } else if (Group.TYPE_UNIVERSITY.equals(selectedType) && position < universities.size()) {
                University u = universities.get(position);
                selectedMatchKey = u.getName();
                binding.locationInput.setText(u.getCity());
                binding.countryInput.setText(u.getCountry());
                if (UiUtils.text(binding.nameInput).isEmpty()) {
                    binding.nameInput.setText(u.getName());
                }
            }
        });

        updateTypeUi();
        loadUniversities();
    }

    private void loadUniversities() {
        binding.progress.setVisibility(View.VISIBLE);
        binding.errorBox.setVisibility(View.GONE);
        binding.emptyText.setVisibility(View.GONE);

        AdminGuard.requireAdmin(this, admin -> {
            binding.createButton.setEnabled(true);
            authController.getUniversities(new Callback<List<University>>() {
                @Override
                public void onSuccess(List<University> result) {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progress.setVisibility(View.GONE);
                    universitiesLoaded = true;
                    universities.clear();
                    cityOptions.clear();
                    cityCountries.clear();
                    universityOptions.clear();

                    if (result != null) {
                        universities.addAll(result);
                        for (University u : result) {
                            if (u.getName() != null && !u.getName().isEmpty()) {
                                universityOptions.add(u.getName());
                            }
                            if (u.getCity() != null && !u.getCity().isEmpty()
                                    && !cityCountries.containsKey(u.getCity())) {
                                cityOptions.add(u.getCity());
                                cityCountries.put(u.getCity(), u.getCountry());
                            }
                        }
                    }
                    updateTypeUi();
                }

                @Override
                public void onError(String message) {
                    if (isFinishing() || isDestroyed()) return;
                    binding.progress.setVisibility(View.GONE);
                    binding.errorText.setText(message);
                    binding.errorBox.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private void updateTypeUi() {
        boolean isInterest = Group.TYPE_INTEREST.equals(selectedType);
        binding.matchKeySection.setVisibility(isInterest ? View.GONE : View.VISIBLE);
        binding.locationInput.setEnabled(isInterest);
        binding.countryInput.setEnabled(isInterest);

        if (Group.TYPE_CITY.equals(selectedType)) {
            binding.matchKeyLabel.setText("Target city (from universities)");
            binding.matchKeyInput.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, cityOptions));
            binding.emptyText.setVisibility(universitiesLoaded && cityOptions.isEmpty() ? View.VISIBLE : View.GONE);
        } else if (Group.TYPE_UNIVERSITY.equals(selectedType)) {
            binding.matchKeyLabel.setText("Target university (from universities)");
            binding.matchKeyInput.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_list_item_1, universityOptions));
            binding.emptyText.setVisibility(universitiesLoaded && universityOptions.isEmpty() ? View.VISIBLE : View.GONE);
        } else {
            binding.emptyText.setVisibility(View.GONE);
        }
    }

    private void submit() {
        binding.matchKeyLayout.setError(null);
        binding.nameLayout.setError(null);
        binding.locationLayout.setError(null);
        binding.countryLayout.setError(null);
        binding.descriptionLayout.setError(null);

        String name = UiUtils.text(binding.nameInput);
        String location = UiUtils.text(binding.locationInput);
        String country = UiUtils.text(binding.countryInput);
        String description = UiUtils.text(binding.descriptionInput);

        boolean valid = true;
        if (!Group.TYPE_INTEREST.equals(selectedType) && selectedMatchKey.isEmpty()) {
            binding.matchKeyLayout.setError("Choose a value from the universities list");
            valid = false;
        }
        if (name.length() < 3) {
            binding.nameLayout.setError("Enter a group name (at least 3 characters)");
            valid = false;
        }
        if (location.isEmpty()) {
            binding.locationLayout.setError("Enter a city or location");
            valid = false;
        }
        if (country.isEmpty()) {
            binding.countryLayout.setError("Enter a country");
            valid = false;
        }
        if (description.length() < 10) {
            binding.descriptionLayout.setError("Enter a short description (at least 10 characters)");
            valid = false;
        }
        if (!valid) return;

        String matchKey = Group.TYPE_INTEREST.equals(selectedType) ? null : selectedMatchKey;
        UiUtils.hideKeyboard(this);
        setLoading(true);
        communityController.createGroup(name, selectedType, description, location, country, matchKey,
                new com.dastak.app.util.Callback<String>() {
                    @Override
                    public void onSuccess(String groupId) {
                        if (isFinishing() || isDestroyed()) return;
                        setLoading(false);
                        UiUtils.toast(CreateGroupActivity.this, "Group created.");
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) return;
                        setLoading(false);
                        UiUtils.toast(CreateGroupActivity.this, message);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.createButton.setEnabled(!loading);
    }
}
