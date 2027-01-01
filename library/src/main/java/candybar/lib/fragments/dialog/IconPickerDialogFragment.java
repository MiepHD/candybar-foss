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
import androidx.fragment.app.FragmentActivity;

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
import candybar.lib.utils.Extras;
import candybar.lib.activities.CandyBarMainActivity;
import candybar.lib.helpers.IconsHelper;
import candybar.lib.helpers.TypefaceHelper;
import candybar.lib.items.Icon;
import candybar.lib.utils.CandyBarGlideModule;

public class IconPickerDialogFragment extends DialogFragment {

    public interface OnIconSelectedListener {
        void onIconSelected(Icon icon);
    }

    public static OnIconSelectedListener sIconSelectedListener;

    public static void showIconPicker(@NonNull FragmentManager fm, @NonNull FragmentActivity activity, @NonNull IconPickerDialogFragment.OnIconSelectedListener listener) {
        if (activity instanceof CandyBarMainActivity) {
            ((CandyBarMainActivity) activity).selectPosition(Extras.Tag.ICONS.idx);
            IconPickerDialogFragment.sIconSelectedListener = listener;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dismiss();
    }
}
