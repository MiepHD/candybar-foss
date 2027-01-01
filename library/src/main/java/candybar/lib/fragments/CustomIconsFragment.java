package candybar.lib.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.afollestad.materialdialogs.MaterialDialog;
import com.danimahardhika.android.helpers.animation.AnimationHelper;
import com.danimahardhika.android.helpers.core.ColorHelper;
import com.danimahardhika.android.helpers.core.FileHelper;
import com.danimahardhika.android.helpers.core.utils.LogUtil;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.pluscubed.recyclerfastscroll.RecyclerFastScroller;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import candybar.lib.R;
import candybar.lib.adapters.CustomIconsAdapter;
import candybar.lib.databases.Database;
import candybar.lib.helpers.DeviceHelper;
import candybar.lib.helpers.DrawableHelper;
import candybar.lib.helpers.IconsHelper;
import candybar.lib.helpers.LocaleHelper;
import candybar.lib.helpers.RequestHelper;
import candybar.lib.helpers.TypefaceHelper;
import candybar.lib.items.CustomIconMapping;
import candybar.lib.items.Icon;
import candybar.lib.preferences.Preferences;
import candybar.lib.utils.AsyncTaskBase;
import static candybar.lib.helpers.ViewHelper.setFastScrollColor;

public class CustomIconsFragment extends Fragment implements View.OnClickListener {

    private RecyclerView mRecyclerView;
    private FloatingActionButton mFab;
    private RecyclerFastScroller mFastScroll;
    private ProgressBar mProgress;
    private CustomIconsAdapter mAdapter;
    private AsyncTaskBase mAsyncTask;

    private static int sSavedScrollPosition = -1;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_custom_icons, container, false);
        mRecyclerView = view.findViewById(R.id.custom_icons_list);
        mFab = view.findViewById(R.id.fab);
        mFastScroll = view.findViewById(R.id.fastscroll);
        mProgress = view.findViewById(R.id.progress);

        ViewCompat.setOnApplyWindowInsetsListener(mFab, (v, insets) -> {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            params.bottomMargin = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom + 50;
            return WindowInsetsCompat.CONSUMED;
        });

        if (!Preferences.get(requireActivity()).isToolbarShadowEnabled()) {
            View shadow = view.findViewById(R.id.shadow);
            if (shadow != null) shadow.setVisibility(View.GONE);
        }
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mProgress.getIndeterminateDrawable().setColorFilter(
                ColorHelper.getAttributeColor(getActivity(), com.google.android.material.R.attr.colorSecondary),
                PorterDuff.Mode.SRC_IN);

        int color = ColorHelper.getTitleTextColor(ColorHelper
                .getAttributeColor(getActivity(), com.google.android.material.R.attr.colorSecondary));
        Drawable tintedDrawable = ResourcesCompat.getDrawable(requireActivity().getResources(), R.drawable.ic_fab_send, null);
        if (tintedDrawable != null) {
            tintedDrawable.mutate().setColorFilter(color, PorterDuff.Mode.SRC_IN);
            mFab.setImageDrawable(tintedDrawable);
        }
        mFab.setOnClickListener(this);

        if (!Preferences.get(requireActivity()).isFabShadowEnabled()) {
            mFab.setCompatElevation(0f);
        }

        mRecyclerView.setItemAnimator(new DefaultItemAnimator());
        mRecyclerView.setLayoutManager(new LinearLayoutManager(requireActivity()));
        setFastScrollColor(mFastScroll);
        mFastScroll.attachRecyclerView(mRecyclerView);

        mAsyncTask = new InstalledAppsLoader().execute();
    }

    @Override
    public void onClick(View v) {
        if (v.getId() == R.id.fab) {
            if (mAdapter == null) return;
            List<CustomIconMapping> selected = mAdapter.getSelectedMappings();
            if (selected.isEmpty()) {
                Toast.makeText(getActivity(), R.string.custom_icons_not_selected, Toast.LENGTH_LONG).show();
                return;
            }
            new CustomIconRequestBuilder().executeOnThreadPool();
        }
    }

    private class InstalledAppsLoader extends AsyncTaskBase {
        private List<CustomIconMapping> mappings = new ArrayList<>();

        @Override
        protected void preRun() {
            mProgress.setVisibility(View.VISIBLE);
        }

        @Override
        protected boolean run() {
            try {
                PackageManager pm = requireActivity().getPackageManager();
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> installedApps = pm.queryIntentActivities(intent, PackageManager.GET_RESOLVED_FILTER);
                try {
                    Collections.sort(installedApps, new ResolveInfo.DisplayNameComparator(pm));
                } catch (Exception ignored) {}

                Map<String, String[]> savedMappings = Database.get(requireActivity()).getCustomIconMappings();

                for (ResolveInfo app : installedApps) {
                    String pkg = app.activityInfo.packageName;
                    String activity = pkg + "/" + app.activityInfo.name;
                    String name = LocaleHelper.getOtherAppLocaleName(requireActivity(), new Locale("en"), activity);
                    if (name == null) {
                        name = app.activityInfo.loadLabel(pm).toString();
                    }

                    String drawableName = "";
                    String drawableTitle = "";
                    int drawableRes = 0;

                    if (savedMappings.containsKey(activity)) {
                        String[] data = savedMappings.get(activity);
                        if (data != null && data.length > 0) {
                            drawableName = data[0];
                            drawableTitle = data.length > 1 ? data[1] : "";
                            drawableRes = DrawableHelper.getDrawableId(drawableName);
                        }
                    }

                    mappings.add(new CustomIconMapping(name, pkg, activity, drawableName, drawableTitle, drawableRes));
                }
                return true;
            } catch (Exception e) {
                LogUtil.e(Log.getStackTraceString(e));
                return false;
            }
        }

        @Override
        protected void postRun(boolean ok) {
            if (getActivity() == null || getActivity().isFinishing()) return;
            mAsyncTask = null;
            mProgress.setVisibility(View.GONE);
            if (ok) {
                mAdapter = new CustomIconsAdapter(getActivity(), mappings, count -> {
                    if (count > 0) {
                        AnimationHelper.show(mFab).interpolator(new LinearOutSlowInInterpolator()).start();
                    } else {
                        AnimationHelper.hide(mFab).interpolator(new LinearOutSlowInInterpolator()).start();
                    }
                });
                mRecyclerView.setAdapter(mAdapter);
            } else {
                Toast.makeText(getActivity(), R.string.request_build_failed, Toast.LENGTH_LONG).show();
            }
        }
    }

    private class CustomIconRequestBuilder extends AsyncTaskBase {
        private MaterialDialog dialog;
        private File zipFile;

        @Override
        protected void preRun() {
            dialog = new MaterialDialog.Builder(requireActivity())
                    .typeface(TypefaceHelper.getMedium(requireActivity()), TypefaceHelper.getRegular(requireActivity()))
                    .content(R.string.custom_icons_building)
                    .cancelable(false)
                    .progress(true, 0)
                    .progressIndeterminateStyle(true)
                    .build();
            dialog.show();
        }

        @Override
        protected boolean run() {
            try {
                List<CustomIconMapping> selected = mAdapter.getSelectedMappings();
                File directory = requireActivity().getCacheDir();
                List<String> files = new ArrayList<>();

                StringBuilder xmlBuilder = new StringBuilder();
                xmlBuilder.append("<resources>\n\n");

                for (CustomIconMapping mapping : selected) {
                    xmlBuilder.append("\t<!-- ").append(mapping.getAppName()).append(" -->\n");
                    xmlBuilder.append("\t<item component=\"ComponentInfo{").append(mapping.getActivity()).append("}\" drawable=\"").append(mapping.getDrawableName()).append("\"/>\n\n");

                    Drawable drawable = DrawableHelper.getPackageIcon(requireActivity(), mapping.getActivity());
                    if (drawable != null) {
                        String iconPath = IconsHelper.saveIcon(files, directory, drawable, RequestHelper.fixNameForRequest(mapping.getAppName()), name -> {});
                        if (iconPath != null) files.add(iconPath);
                    }
                }
                xmlBuilder.append("</resources>");

                File xmlFile = new File(directory, "custom_appfilter.xml");
                Writer writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(xmlFile), "UTF8"));
                writer.write(xmlBuilder.toString());
                writer.flush();
                writer.close();
                files.add(xmlFile.toString());

                String zipPath = FileHelper.createZip(files, new File(directory, RequestHelper.getGeneratedZipName(RequestHelper.ZIP)));
                if (zipPath != null) {
                    zipFile = new File(zipPath);
                }

                return true;
            } catch (Exception e) {
                LogUtil.e(Log.getStackTraceString(e));
                return false;
            }
        }

        @Override
        protected void postRun(boolean ok) {
            if (getActivity() == null || getActivity().isFinishing()) return;
            dialog.dismiss();
            if (ok && zipFile != null) {
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("application/zip");
                Uri uri = FileHelper.getUriFromFile(getActivity(), getActivity().getPackageName(), zipFile);
                if (uri == null) uri = Uri.fromFile(zipFile);
                intent.putExtra(Intent.EXTRA_STREAM, uri);
                intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                String emailAddress = getResources().getString(R.string.regular_request_email);
                if (emailAddress.isEmpty()) emailAddress = getResources().getString(R.string.premium_request_email);
                intent.putExtra(Intent.EXTRA_EMAIL, new String[]{emailAddress});
                intent.putExtra(Intent.EXTRA_SUBJECT, getResources().getString(R.string.app_name) + " Custom Icon Suggestion");

                String deviceInfo = DeviceHelper.getDeviceInfo(getActivity());
                intent.putExtra(Intent.EXTRA_TEXT, "Custom Icon Suggestion\n\n" + deviceInfo);

                try {
                    startActivity(Intent.createChooser(intent, getResources().getString(R.string.app_client)));
                } catch (Exception e) {
                    Toast.makeText(getActivity(), R.string.no_email_app, Toast.LENGTH_LONG).show();
                }
                mAdapter.resetSelectedItems();
            } else {
                Toast.makeText(getActivity(), R.string.request_build_failed, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mRecyclerView != null && mRecyclerView.getLayoutManager() != null) {
            sSavedScrollPosition = ((LinearLayoutManager) mRecyclerView.getLayoutManager()).findFirstVisibleItemPosition();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mRecyclerView != null && mRecyclerView.getLayoutManager() != null && sSavedScrollPosition != -1) {
            ((LinearLayoutManager) mRecyclerView.getLayoutManager()).scrollToPositionWithOffset(sSavedScrollPosition, 0);
            sSavedScrollPosition = -1;
        }
    }
}

