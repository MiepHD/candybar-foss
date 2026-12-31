package candybar.lib.fragments.dialog;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.afollestad.materialdialogs.MaterialDialog;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import candybar.lib.R;
import candybar.lib.activities.CandyBarMainActivity;
import candybar.lib.helpers.IconsHelper;
import candybar.lib.helpers.TypefaceHelper;
import candybar.lib.items.Icon;
import candybar.lib.utils.CandyBarGlideModule;

public class IconPickerDialogFragment extends DialogFragment {

    public interface OnIconSelectedListener {
        void onIconSelected(Icon icon);
    }

    private OnIconSelectedListener mListener;
    private List<Icon> mAllIcons = new ArrayList<>();
    private List<Icon> mFilteredIcons = new ArrayList<>();
    private IconPickerAdapter mAdapter;

    public static final String TAG = "candybar.dialog.icon.picker";

    public static void showIconPicker(@NonNull FragmentManager fm, @NonNull OnIconSelectedListener listener) {
        FragmentTransaction ft = fm.beginTransaction();
        Fragment prev = fm.findFragmentByTag(TAG);
        if (prev != null) {
            ft.remove(prev);
        }

        try {
            IconPickerDialogFragment dialog = new IconPickerDialogFragment();
            dialog.setOnIconSelectedListener(listener);
            dialog.show(ft, TAG);
        } catch (IllegalArgumentException | IllegalStateException ignored) {
        }
    }

    public void setOnIconSelectedListener(OnIconSelectedListener listener) {
        mListener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        MaterialDialog dialog = new MaterialDialog.Builder(requireActivity())
                .title(R.string.custom_icons_select_icon)
                .customView(R.layout.fragment_icon_chooser_dialog, false)
                .typeface(TypefaceHelper.getMedium(requireActivity()), TypefaceHelper.getRegular(requireActivity()))
                .negativeText(R.string.close)
                .build();

        View customView = dialog.getCustomView();
        if (customView != null) {
            EditText searchInput = customView.findViewById(R.id.search_input);
            RecyclerView recyclerView = customView.findViewById(R.id.icon_grid);
            recyclerView.setLayoutManager(new GridLayoutManager(requireActivity(), 4));

            loadIcons();
            mAdapter = new IconPickerAdapter(requireActivity(), mFilteredIcons, icon -> {
                if (mListener != null) {
                    mListener.onIconSelected(icon);
                }
                dialog.dismiss();
            });
            recyclerView.setAdapter(mAdapter);

            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterIcons(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        return dialog;
    }

    private void loadIcons() {
        try {
            IconsHelper.loadIcons(requireActivity(), true);
            if (CandyBarMainActivity.sSections != null) {
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (Icon section : CandyBarMainActivity.sSections) {
                    for (Icon icon : section.getIcons()) {
                        if (seen.add(icon.getDrawableName())) {
                            mAllIcons.add(icon);
                        }
                    }
                }
            }
            mFilteredIcons.addAll(mAllIcons);
        } catch (Exception ignored) {
        }
    }

    private void filterIcons(String query) {
        mFilteredIcons.clear();
        if (query.trim().isEmpty()) {
            mFilteredIcons.addAll(mAllIcons);
        } else {
            String lower = query.toLowerCase(Locale.getDefault());
            for (Icon icon : mAllIcons) {
                String title = icon.getTitle() != null ? icon.getTitle() : icon.getDrawableName();
                if (title.toLowerCase(Locale.getDefault()).contains(lower)
                        || icon.getDrawableName().toLowerCase(Locale.getDefault()).contains(lower)) {
                    mFilteredIcons.add(icon);
                }
            }
        }
        if (mAdapter != null) {
            mAdapter.notifyDataSetChanged();
        }
    }

    private static class IconPickerAdapter extends RecyclerView.Adapter<IconPickerAdapter.ViewHolder> {

        private final Context mContext;
        private final List<Icon> mIcons;
        private final OnIconSelectedListener mListener;

        IconPickerAdapter(Context context, List<Icon> icons, OnIconSelectedListener listener) {
            mContext = context;
            mIcons = icons;
            mListener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(mContext).inflate(R.layout.fragment_icons_item_grid, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Icon icon = mIcons.get(position);
            holder.name.setText(icon.getTitle() != null ? icon.getTitle() : icon.getDrawableName());
            if (CandyBarGlideModule.isValidContextForGlide(mContext)) {
                Glide.with(mContext)
                        .load("drawable://" + icon.getRes())
                        .transition(DrawableTransitionOptions.withCrossFade(200))
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .into(holder.icon);
            }
            holder.container.setOnClickListener(v -> {
                if (mListener != null) {
                    mListener.onIconSelected(icon);
                }
            });
        }

        @Override
        public int getItemCount() {
            return mIcons.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final View container;
            final ImageView icon;
            final TextView name;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                container = itemView.findViewById(R.id.container);
                icon = itemView.findViewById(R.id.icon);
                name = itemView.findViewById(R.id.name);
            }
        }
    }
}

