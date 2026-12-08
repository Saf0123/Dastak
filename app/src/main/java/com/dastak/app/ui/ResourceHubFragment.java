package com.dastak.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.controller.AuthController;
import com.dastak.app.controller.CachingResourceProxy;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ResourceRepository;
import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Student;
import com.dastak.app.model.Topics;
import com.dastak.app.model.User;
import com.dastak.app.util.NavArgs;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BOUNDARY / CLIENT (Proxy pattern) - Screen 12: Resource Hub.
 * Reads country guides through CachingResourceProxy.
 */
public class ResourceHubFragment extends Fragment {
    private static final String ALL_COUNTRIES = "All countries";
    private static final String[] BASE_COUNTRIES = {
            ALL_COUNTRIES, "United Kingdom", "United States", "Canada", "Australia", "Germany", "Ireland"
    };

    private final ResourceRepository repository = CachingResourceProxy.getInstance();
    private final AuthController authController = AuthController.getInstance();

    private EditText searchInput;
    private TextView countryLabel;
    private ProgressBar progress;
    private View errorBox;
    private TextView errorText;
    private TextView emptyText;
    private RecyclerView categoriesList;
    private RecyclerView searchResultsList;
    private ResourceCategoryAdapter categoryAdapter;
    private ResourceArticleAdapter articleAdapter;

    private String selectedCountry = "";
    private boolean defaultCountryLoaded = false;
    private Student currentStudent;
    private List<ResourceArticle> countryArticles = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_resource_hub, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        searchInput = view.findViewById(R.id.et_search);
        countryLabel = view.findViewById(R.id.tv_country);
        progress = view.findViewById(R.id.progress);
        errorBox = view.findViewById(R.id.error_box);
        errorText = view.findViewById(R.id.tv_error);
        emptyText = view.findViewById(R.id.tv_empty);
        categoriesList = view.findViewById(R.id.categories_list);
        searchResultsList = view.findViewById(R.id.search_results_list);

        categoryAdapter = new ResourceCategoryAdapter(item -> {
            Bundle args = new Bundle();
            args.putString(NavArgs.CATEGORY, item.code);
            args.putString(NavArgs.COUNTRY, selectedCountry);
            NavHostFragment.findNavController(this).navigate(R.id.resourceListFragment, args);
        });
        GridLayoutManager gm = new GridLayoutManager(requireContext(), 2);
        gm.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                ResourceCategoryAdapter.CategoryItem item = categoryAdapter.getItem(position);
                return Topics.EMBASSY.equals(item.code) ? 2 : 1;
            }
        });
        categoriesList.setLayoutManager(gm);
        categoriesList.setAdapter(categoryAdapter);

        articleAdapter = new ResourceArticleAdapter(article -> {
            Bundle args = new Bundle();
            args.putString(NavArgs.ARTICLE_ID, article.getArticleId());
            args.putString(NavArgs.CATEGORY, article.getCategory());
            args.putString(NavArgs.COUNTRY, article.getCountry());
            NavHostFragment.findNavController(this).navigate(R.id.articleDetailsFragment, args);
        });
        searchResultsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        searchResultsList.setAdapter(articleAdapter);

        if (defaultCountryLoaded) {
            countryLabel.setText(selectedCountry.isEmpty() ? ALL_COUNTRIES : selectedCountry);
        }

        view.findViewById(R.id.btn_country).setOnClickListener(v -> showCountryPicker());
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> loadGuides());

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                loadGuides();
                return true;
            }
            return false;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (defaultCountryLoaded) updateDisplay();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        authController.loadCurrentUser(new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (!isAdded()) return;
                if (user instanceof Student) {
                    currentStudent = (Student) user;
                    if (!defaultCountryLoaded) {
                        defaultCountryLoaded = true;
                        selectedCountry = currentStudent.getCountry() == null ? "" : currentStudent.getCountry();
                        countryLabel.setText(selectedCountry.isEmpty() ? ALL_COUNTRIES : selectedCountry);
                    }
                } else if (!defaultCountryLoaded) {
                    defaultCountryLoaded = true;
                    countryLabel.setText(ALL_COUNTRIES);
                }
                loadGuides();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (!defaultCountryLoaded) {
                    defaultCountryLoaded = true;
                    countryLabel.setText(ALL_COUNTRIES);
                }
                loadGuides();
            }
        });
    }

    private void showCountryPicker() {
        List<String> options = new ArrayList<>(Arrays.asList(BASE_COUNTRIES));
        if (currentStudent != null && currentStudent.getCountry() != null
                && !currentStudent.getCountry().trim().isEmpty()
                && !options.contains(currentStudent.getCountry())) {
            options.add(1, currentStudent.getCountry());
        }
        final String[] arr = options.toArray(new String[0]);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Country")
                .setItems(arr, (d, which) -> {
                    String choice = arr[which];
                    selectedCountry = ALL_COUNTRIES.equals(choice) ? "" : choice;
                    countryLabel.setText(choice);
                    loadGuides();
                })
                .show();
    }

    private void loadGuides() {
        progress.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);
        emptyText.setVisibility(View.GONE);

        repository.searchArticles("", "", selectedCountry, new Callback<List<ResourceArticle>>() {
            @Override
            public void onSuccess(List<ResourceArticle> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                countryArticles = result;
                updateDisplay();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                errorText.setText(message);
                errorBox.setVisibility(View.VISIBLE);
            }
        });
    }

    private void updateDisplay() {
        String q = searchInput.getText() == null ? "" : searchInput.getText().toString().trim();
        if (q.isEmpty()) {
            categoriesList.setVisibility(View.VISIBLE);
            searchResultsList.setVisibility(View.GONE);
            emptyText.setVisibility(View.GONE);

            Map<String, Integer> counts = new HashMap<>();
            for (ResourceArticle a : countryArticles) {
                String cat = a.getCategory();
                Integer prev = counts.get(cat);
                counts.put(cat, prev == null ? 1 : prev + 1);
            }
            List<ResourceCategoryAdapter.CategoryItem> items = new ArrayList<>();
            for (String cat : Topics.resourceCategories()) {
                Integer c = counts.get(cat);
                items.add(new ResourceCategoryAdapter.CategoryItem(cat, c == null ? 0 : c));
            }
            categoryAdapter.submit(items);
            return;
        }

        categoriesList.setVisibility(View.GONE);
        searchResultsList.setVisibility(View.VISIBLE);
        repository.searchArticles(q, "", selectedCountry, new Callback<List<ResourceArticle>>() {
            @Override
            public void onSuccess(List<ResourceArticle> filtered) {
                if (!isAdded()) return;
                articleAdapter.submit(filtered);
                emptyText.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                errorText.setText(message);
                errorBox.setVisibility(View.VISIBLE);
            }
        });
    }
}
