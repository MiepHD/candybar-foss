package candybar.lib.adapters;

import android.content.Context;
import android.util.SparseBooleanArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentActivity;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.util.ArrayList;
import java.util.List;

import candybar.lib.R;
import candybar.lib.databases.Database;
import candybar.lib.fragments.dialog.IconPickerDialogFragment;
import candybar.lib.items.CustomIconMapping;
import candybar.lib.utils.CandyBarGlideModule;

public class CustomIconsAdapter extends RecyclerView.Adapter<CustomIconsAdapter.ViewHolder> {

    public interface OnSelectionChangeListener {
        void onSelectionChanged(int count);
    }

    private final Context mContext;
    private final List<CustomIconMapping> mMappings;
    private final SparseBooleanArray mSelectedItems = new SparseBooleanArray();
    private final OnSelectionChangeListener mSelectionListener;

    public CustomIconsAdapter(@NonNull Context context, @NonNull List<CustomIconMapping> mappings,
                              OnSelectionChangeListener selectionListener) {
        mContext = context;
        mMappings = mappings;
        mSelectionListener = selectionListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(
                R.layout.fragment_custom_icons_item_list, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CustomIconMapping item = mMappings.get(position);
        holder.appName.setText(item.getAppName());

        if (CandyBarGlideModule.isValidContextForGlide(mContext)) {
            Glide.with(mContext)
                    .load("package://" + item.getActivity())
                    .override(272)
                    .transition(DrawableTransitionOptions.withCrossFade(300))
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .into(holder.appIcon);
        }

        if (item.getDrawableName() != null && !item.getDrawableName().isEmpty() && item.getDrawableRes() > 0) {
            String label = item.getDrawableTitle() != null ? item.getDrawableTitle() : item.getDrawableName();
            holder.mappedIconName.setText(mContext.getString(R.string.custom_icons_mapped, label));
            holder.mappedIcon.setVisibility(View.VISIBLE);
            if (CandyBarGlideModule.isValidContextForGlide(mContext)) {
                Glide.with(mContext)
                        .load("drawable://" + item.getDrawableRes())
                        .override(272)
                        .transition(DrawableTransitionOptions.withCrossFade(200))
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .into(holder.mappedIcon);
            }
            holder.checkbox.setEnabled(true);
            holder.checkbox.setAlpha(1f);
        } else {
            holder.mappedIconName.setText(R.string.custom_icons_default);
            holder.mappedIcon.setVisibility(View.INVISIBLE);
            holder.checkbox.setEnabled(false);
            holder.checkbox.setAlpha(0.4f);
            mSelectedItems.delete(position);
        }

        holder.checkbox.setChecked(mSelectedItems.get(position, false));

        holder.container.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            IconPickerDialogFragment.showIconPicker(
                    ((AppCompatActivity) mContext).getSupportFragmentManager(),
                    (FragmentActivity) mContext,
                    icon -> {
                        CustomIconMapping current = mMappings.get(pos);
                        current.setMappedIcon(icon.getDrawableName(), icon.getTitle(), icon.getRes());
                        Database.get(mContext).saveCustomIconMapping(
                                current.getActivity(), icon.getDrawableName(), icon.getTitle());
                        mSelectedItems.put(pos, true);
                        notifyItemChanged(pos);
                        if (mSelectionListener != null) {
                            mSelectionListener.onSelectionChanged(getSelectedItemsSize());
                        }
                    });
        });

        holder.checkbox.setOnClickListener(v -> toggleCheck(holder.getBindingAdapterPosition()));
    }

    private void toggleCheck(int pos) {
        if (pos < 0 || pos >= mMappings.size()) return;
        CustomIconMapping item = mMappings.get(pos);
        if (item.getDrawableName() == null || item.getDrawableName().isEmpty()) return;

        if (mSelectedItems.get(pos, false)) {
            mSelectedItems.delete(pos);
        } else {
            mSelectedItems.put(pos, true);
        }
        notifyItemChanged(pos);
        if (mSelectionListener != null) {
            mSelectionListener.onSelectionChanged(getSelectedItemsSize());
        }
    }

    @Override
    public int getItemCount() {
        return mMappings.size();
    }

    public int getSelectedItemsSize() {
        return mSelectedItems.size();
    }

    public List<CustomIconMapping> getSelectedMappings() {
        List<CustomIconMapping> selected = new ArrayList<>();
        for (int i = 0; i < mSelectedItems.size(); i++) {
            int pos = mSelectedItems.keyAt(i);
            if (pos >= 0 && pos < mMappings.size()) {
                CustomIconMapping mapping = mMappings.get(pos);
                if (mapping.getDrawableName() != null && !mapping.getDrawableName().isEmpty()) {
                    selected.add(mapping);
                }
            }
        }
        return selected;
    }

    public void resetSelectedItems() {
        mSelectedItems.clear();
        notifyDataSetChanged();
        if (mSelectionListener != null) {
            mSelectionListener.onSelectionChanged(0);
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout container;
        final ImageView appIcon;
        final TextView appName;
        final TextView mappedIconName;
        final ImageView mappedIcon;
        final CheckBox checkbox;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            container = itemView.findViewById(R.id.container);
            appIcon = itemView.findViewById(R.id.app_icon);
            appName = itemView.findViewById(R.id.app_name);
            mappedIconName = itemView.findViewById(R.id.mapped_icon_name);
            mappedIcon = itemView.findViewById(R.id.mapped_icon);
            checkbox = itemView.findViewById(R.id.checkbox);
            checkbox.setClickable(true);
        }
    }
}

