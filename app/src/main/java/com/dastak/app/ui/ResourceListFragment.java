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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dastak.app.R;
import com.dastak.app.controller.CachingResourceProxy;
import com.dastak.app.controller.Callback;
import com.dastak.app.controller.ResourceRepository;
import com.dastak.app.model.ResourceArticle;
import com.dastak.app.model.Topics;
import com.dastak.app.util.NavArgs;

import java.util.List;

/** BOUNDARY / CLIENT (Proxy pattern) - Screen 13: Resource List filtered by category & country. */
public class ResourceListFragment extends Fragment {
    private final ResourceRepository repository = CachingResourceProxy.getInstance();

    private String category;
    private String country;

    private TextView categoryTitle;
    private TextView subtitle;
    private EditText searchInput;
    private ProgressBar progress;
    private View errorBox;
    private TextView errorText;
    private TextView emptyText;
    private ResourceArticleAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_resource_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = getArguments();
        category = args == null ? Topics.GENERAL : args.getString(NavArgs.CATEGORY, Topics.GENERAL);
        country = args == null ? "" : args.getString(NavArgs.COUNTRY, "");

        categoryTitle = view.findViewById(R.id.tv_category_title);
        subtitle = view.findViewById(R.id.tv_subtitle);
        searchInput = view.findViewById(R.id.et_search);
        progress = view.findViewById(R.id.progress);
        errorBox = view.findViewById(R.id.error_box);
        errorText = view.findViewById(R.id.tv_error);
        emptyText = view.findViewById(R.id.tv_empty);

        String label = Topics.categoryLabel(category);
        categoryTitle.setText(label);
        searchInput.setHint("Search in " + label);
        subtitle.setText(country.isEmpty() ? "All countries" : country);

        adapter = new ResourceArticleAdapter(article -> {
            Bundle nav = new Bundle();
            nav.putString(NavArgs.ARTICLE_ID, article.getArticleId());
            nav.putString(NavArgs.CATEGORY, category);
            nav.putString(NavArgs.COUNTRY, country);
            NavHostFragment.findNavController(this).navigate(R.id.articleDetailsFragment, nav);
        });
        RecyclerView list = view.findViewById(R.id.articles_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        view.findViewById(R.id.btn_back).setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        view.findViewById(R.id.btn_retry).setOnClickListener(v -> loadArticles());

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                loadArticles();
                return true;
            }
            return false;
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { loadArticles(); }
        });

        loadArticles();
    }

    private void loadArticles() {
        progress.setVisibility(View.VISIBLE);
        errorBox.setVisibility(View.GONE);
        emptyText.setVisibility(View.GONE);
        String q = searchInput.getText() == null ? "" : searchInput.getText().toString().trim();

        repository.searchArticles(q, category, country, new Callback<List<ResourceArticle>>() {
            @Override
            public void onSuccess(List<ResourceArticle> result) {
                if (!isAdded()) return;
                progress.setVisibility(View.GONE);
                adapter.submit(result);
                String cLabel = country.isEmpty() ? "All countries" : country;
                subtitle.setText(cLabel + " \u00b7 " + result.size()
                        + (result.size() == 1 ? " guide" : " guides"));
                emptyText.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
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
}
