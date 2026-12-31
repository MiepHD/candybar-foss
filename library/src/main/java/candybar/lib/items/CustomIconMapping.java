package candybar.lib.items;

public class CustomIconMapping {

    private final String mAppName;
    private final String mPackageName;
    private final String mActivity;
    private String mDrawableName;
    private String mDrawableTitle;
    private int mDrawableRes;

    public CustomIconMapping(String appName, String packageName, String activity,
                             String drawableName, String drawableTitle, int drawableRes) {
        mAppName = appName;
        mPackageName = packageName;
        mActivity = activity;
        mDrawableName = drawableName;
        mDrawableTitle = drawableTitle;
        mDrawableRes = drawableRes;
    }

    public String getAppName() {
        return mAppName;
    }

    public String getPackageName() {
        return mPackageName;
    }

    public String getActivity() {
        return mActivity;
    }

    public String getDrawableName() {
        return mDrawableName;
    }

    public String getDrawableTitle() {
        return mDrawableTitle;
    }

    public int getDrawableRes() {
        return mDrawableRes;
    }

    public void setMappedIcon(String drawableName, String drawableTitle, int drawableRes) {
        mDrawableName = drawableName;
        mDrawableTitle = drawableTitle;
        mDrawableRes = drawableRes;
    }
}
