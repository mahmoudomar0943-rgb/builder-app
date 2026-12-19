package com.mahmoud.builder;

import android.app.Activity;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final String GEMINI_KEY = Secrets.GEMINI_KEY;
    private static final String GEMINI_MODEL = "gemini-3.1-flash-lite";
    private static final String GH_TOKEN = Secrets.GH_TOKEN;
    private static final String OWNER = "mahmoudomar0943-rgb";
    private static final String REPO = "builder-app";
    private static final String WORKFLOW = "build-apk.yml";
    private static final String PKG = "com.mahmoud.builder";
    private static final String CERT = "4F91DC13FCEB3B7B029FF727DE2977B97AF76FC6";

    private static final String RULES =
        "You write ONE Java file for an Android app. Rules, all mandatory:\n"
        + "- package com.mahmoud.builder;\n"
        + "- public class MainActivity extends android.app.Activity with a protected void onCreate(Bundle)\n"
        + "- build the whole UI in code (LinearLayout, TextView, Button, EditText, ScrollView). No XML layouts, no findViewById.\n"
        + "- no AndroidX, no Compose, no Kotlin, no third party libraries.\n"
        + "- import only android.*, java.* and org.json classes.\n"
        + "- compileSdk 36, minSdk 26, Java 17. Do not use APIs newer than API 26 without a version check.\n"
        + "- Arabic text in the UI is fine.\n"
        + "- If the app must remember something after it is closed (a count, a name, a list), use the class Store. It is already in the project and needs no setup: Store.putInt(\"count\", n) and Store.getInt(\"count\", 0); Store.putString(\"name\", s) and Store.getString(\"name\", \"\"); Store.putBool(\"on\", b) and Store.getBool(\"on\", false); Store.putList(\"items\", list) and Store.getList(\"items\") which returns a List<String>. Load the values in onCreate and save the value the moment it changes. Never use SharedPreferences, files or databases directly.\n"
        + "- Output ONLY the raw Java source. No markdown fences, no explanation, no text before or after.\n\n"
        + "- Your answer must start with exactly one line in this form: ICON: <one emoji> <#RRGGBB colour> <two English words about the app>. Example: ICON: \ud83e\uddee #1E88E5 calculator math. Pick an emoji that still reads clearly when tiny, and a colour that suits it. Only if this app is really about a picture rather than a symbol, add the word PICTURE at the end of that line; otherwise do not. Then write the Java code on the following lines.\n\n"
        + "The app should do this: ";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private EditText idea;
    private EditText appName;
    private EditText codeInput;
    private EditText iconWordsInput;
    private Button modeBtn;
    private TextView ideasLabel;
    private HorizontalScrollView ideasRow;
    private boolean codeMode = false;
    private String builtName = "";
    private TextView status;
    private TextView log;
    private TextView link;
    private Button build;
    private Button retry;
    private Button installBtn;
    private Uri lastApkUri = null;
    private ProgressBar bar;
    private Button codeBtn;
    private TextView codeView;
    private TextView quotaView;
    private String lastCode = "";
    private String iconEmoji = "";
    private String iconColor = "";
    private String iconWords = "";
    private String iconPicture = "";
    private long buildStart = 0;
    private SharedPreferences prefs;
    private String lastApkUrl = "";
    private String lastErrorText = "";
    private int attempt = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (20 * d);
        int gap = (int) (12 * d);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("ابنِ تطبيقك");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.rgb(17, 17, 17));
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("اكتب فكرتك تحت بالتفصيل، وبعدين اكبس ابني.");
        sub.setTextSize(15);
        sub.setTextColor(Color.rgb(90, 90, 90));
        sub.setPadding(0, (int) (6 * d), 0, gap);
        root.addView(sub);

        idea = new EditText(this);
        idea.setHint("مثال: تطبيق يحسب البقشيش، فيه خانة للفاتورة وزراير ١٠٪ و١٥٪ و٢٠٪ ويطلع الإجمالي");
        idea.setHintTextColor(Color.rgb(150, 150, 150));
        idea.setTextSize(16);
        idea.setTextColor(Color.rgb(20, 20, 20));
        idea.setGravity(Gravity.TOP | Gravity.START);
        idea.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        idea.setMinLines(8);
        idea.setBackgroundColor(Color.rgb(242, 243, 245));
        idea.setPadding(pad, pad, pad, pad);
        quotaView = new TextView(this);
        quotaView.setTextSize(12);
        quotaView.setTextColor(Color.rgb(120, 120, 120));
        quotaView.setPadding(0, 0, 0, (int) (6 * d));
        root.addView(quotaView);

        root.addView(idea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        appName = new EditText(this);
        appName.setHint("اسم التطبيق (لو سيبته فاضي هسميه من الفكرة)");
        appName.setHintTextColor(Color.rgb(150, 150, 150));
        appName.setTextSize(16);
        appName.setTextColor(Color.rgb(20, 20, 20));
        appName.setSingleLine(true);
        appName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        appName.setBackgroundColor(Color.rgb(242, 243, 245));
        appName.setPadding(pad, (int) (14 * d), pad, (int) (14 * d));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = gap;
        root.addView(appName, np);

        modeBtn = new Button(this);
        modeBtn.setText("\u0639\u0646\u062f\u064a \u0643\u0648\u062f \u062c\u0627\u0647\u0632");
        modeBtn.setTextSize(14);
        modeBtn.setAllCaps(false);
        modeBtn.setBackgroundColor(Color.rgb(232, 240, 254));
        modeBtn.setTextColor(Color.rgb(26, 115, 232));
        modeBtn.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                codeMode = !codeMode;
                if (codeMode) {
                    idea.setVisibility(EditText.GONE);
                    ideasLabel.setVisibility(TextView.GONE);
                    ideasRow.setVisibility(HorizontalScrollView.GONE);
                    codeInput.setVisibility(EditText.VISIBLE);
                    iconWordsInput.setVisibility(EditText.VISIBLE);
                    modeBtn.setText("\u0627\u0631\u062c\u0639 \u0644\u062e\u0627\u0646\u0629 \u0627\u0644\u0641\u0643\u0631\u0629");
                    build.setText("\u0627\u0628\u0646\u064a \u0645\u0646 \u0627\u0644\u0643\u0648\u062f");
                    status.setText("\u0627\u0644\u0635\u0642 \u0627\u0644\u0643\u0648\u062f \u0643\u0627\u0645\u0644\u060c \u0648\u0627\u0643\u0628\u0633 \u00ab\u0627\u0628\u0646\u064a \u0645\u0646 \u0627\u0644\u0643\u0648\u062f\u00bb. \u0645\u0641\u064a\u0634 \u0645\u0648\u062f\u064a\u0644 \u0648\u0645\u0641\u064a\u0634 \u0631\u0635\u064a\u062f.");
                } else {
                    idea.setVisibility(EditText.VISIBLE);
                    ideasLabel.setVisibility(TextView.VISIBLE);
                    ideasRow.setVisibility(HorizontalScrollView.VISIBLE);
                    codeInput.setVisibility(EditText.GONE);
                    iconWordsInput.setVisibility(EditText.GONE);
                    modeBtn.setText("\u0639\u0646\u062f\u064a \u0643\u0648\u062f \u062c\u0627\u0647\u0632");
                    build.setText("\u0627\u0628\u0646\u064a");
                    status.setText("\u062c\u0627\u0647\u0632. \u0627\u0643\u062a\u0628 \u0627\u0644\u0641\u0643\u0631\u0629 \u0648\u0627\u0643\u0628\u0633 \u00ab\u0627\u0628\u0646\u064a\u00bb.");
                }
            }
        });
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.topMargin = gap;
        root.addView(modeBtn, mp);

        iconWordsInput = new EditText(this);
        iconWordsInput.setHint("\u0643\u0644\u0645\u0627\u062a \u0627\u0644\u0623\u064a\u0642\u0648\u0646\u0629 \u0628\u0627\u0644\u0625\u0646\u062c\u0644\u064a\u0632\u064a (\u0627\u062e\u062a\u064a\u0627\u0631\u064a) \u2014 \u0645\u062b\u0627\u0644: calculator math");
        iconWordsInput.setHintTextColor(Color.rgb(150, 150, 150));
        iconWordsInput.setTextSize(14);
        iconWordsInput.setSingleLine(true);
        iconWordsInput.setInputType(InputType.TYPE_CLASS_TEXT);
        iconWordsInput.setBackgroundColor(Color.rgb(242, 243, 245));
        iconWordsInput.setPadding(pad, (int) (12 * d), pad, (int) (12 * d));
        iconWordsInput.setVisibility(EditText.GONE);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wp.topMargin = gap;
        root.addView(iconWordsInput, wp);

        codeInput = new EditText(this);
        codeInput.setHint("package com.mahmoud.builder;\n\npublic class MainActivity extends android.app.Activity {\n    ... \u0627\u0644\u0643\u0648\u062f \u0643\u0627\u0645\u0644 \u0647\u0646\u0627\n}");
        codeInput.setHintTextColor(Color.rgb(150, 150, 150));
        codeInput.setTextSize(12);
        codeInput.setTypeface(Typeface.MONOSPACE);
        codeInput.setTextColor(Color.rgb(20, 20, 20));
        codeInput.setGravity(Gravity.TOP | Gravity.START);
        codeInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        codeInput.setMinLines(10);
        codeInput.setBackgroundColor(Color.rgb(242, 243, 245));
        codeInput.setPadding(pad, pad, pad, pad);
        codeInput.setVisibility(EditText.GONE);
        root.addView(codeInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ideasLabel = new TextView(this);
        ideasLabel.setText("أفكار جاهزة، اكبس واحدة تتحط في الخانة:");
        ideasLabel.setTextSize(13);
        ideasLabel.setTextColor(Color.rgb(90, 90, 90));
        ideasLabel.setPadding(0, gap, 0, (int) (4 * d));
        root.addView(ideasLabel);

        ideasRow = new HorizontalScrollView(this);
        ideasRow.setHorizontalScrollBarEnabled(false);
        LinearLayout ideasInner = new LinearLayout(this);
        ideasInner.setOrientation(LinearLayout.HORIZONTAL);
        ideasRow.addView(ideasInner);
        String[][] presets = new String[][] {
                { "حاسبة بقشيش",
                  "تطبيق يحسب البقشيش: خانة للفاتورة وزراير ١٠٪ و١٥٪ و٢٠٪ ويطلع مبلغ البقشيش والإجمالي" },
                { "عدّاد تسبيح",
                  "تطبيق عدّاد: رقم كبير في نص الشاشة، وزر كبير يزوّد الرقم، وزر يرجّعه صفر" },
                { "محول وحدات",
                  "تطبيق يحوّل المتر لكيلومتر وللسنتيمتر: خانة للرقم وزر يحسب ويطلع النتيجة في سطرين" },
                { "عداد نقاط",
                  "تطبيق عداد نقاط لفريقين: زرين يزوّدوا النقطة لفريق أ وفريق ب، وأزرار تصفير" }
        };
        for (int i = 0; i < presets.length; i++) {
            final String presetName = presets[i][0];
            final String presetIdea = presets[i][1];
            Button chip = new Button(this);
            chip.setText(presetName);
            chip.setTextSize(13);
            chip.setAllCaps(false);
            chip.setBackgroundColor(Color.rgb(232, 240, 254));
            chip.setTextColor(Color.rgb(26, 115, 232));
            chip.setOnClickListener(new android.view.View.OnClickListener() {
                public void onClick(android.view.View v) {
                    idea.setText(presetIdea);
                    appName.setText(presetName);
                    status.setText("جاهز. اكبس «ابني».");
                }
            });
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.rightMargin = (int) (8 * d);
            ideasInner.addView(chip, cp);
        }
        root.addView(ideasRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        build = new Button(this);
        build.setText("ابني");
        build.setTextSize(20);
        build.setTextColor(Color.WHITE);
        build.setBackgroundColor(Color.rgb(26, 115, 232));
        build.setEnabled(true);
        build.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                startBuild();
            }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (56 * d));
        bp.topMargin = gap;
        root.addView(build, bp);

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(0);
        bar.setVisibility(ProgressBar.GONE);
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (10 * d));
        brp.topMargin = (int) (10 * d);
        root.addView(bar, brp);

        status = new TextView(this);
        status.setText("جاهز.");
        status.setTextSize(16);
        status.setTextColor(Color.rgb(30, 30, 30));
        status.setPadding(0, gap, 0, 0);
        root.addView(status);

        link = new TextView(this);
        link.setTextSize(17);
        link.setTextColor(Color.rgb(26, 115, 232));
        link.setTypeface(Typeface.DEFAULT_BOLD);
        link.setPadding(0, gap, 0, 0);
        link.setVisibility(TextView.GONE);
        link.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                openUrl();
            }
        });
        root.addView(link);

        installBtn = new Button(this);
        installBtn.setText("ثبّت التطبيق");
        installBtn.setTextSize(18);
        installBtn.setTextColor(Color.WHITE);
        installBtn.setBackgroundColor(Color.rgb(15, 157, 88));
        installBtn.setVisibility(Button.GONE);
        installBtn.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                fireInstall();
            }
        });
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (52 * d));
        ip.topMargin = gap;
        root.addView(installBtn, ip);

        retry = new Button(this);
        retry.setText("حاول تاني");
        retry.setTextSize(17);
        retry.setVisibility(Button.GONE);
        retry.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                startBuild();
            }
        });
        root.addView(retry);

        codeBtn = new Button(this);
        codeBtn.setText("شوف الكود اللي اتكتب");
        codeBtn.setTextSize(14);
        codeBtn.setAllCaps(false);
        codeBtn.setBackgroundColor(Color.rgb(242, 243, 245));
        codeBtn.setTextColor(Color.rgb(60, 60, 60));
        codeBtn.setVisibility(Button.GONE);
        codeBtn.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                if (codeView.getVisibility() == TextView.VISIBLE) {
                    codeView.setVisibility(TextView.GONE);
                    codeBtn.setText("شوف الكود اللي اتكتب");
                } else {
                    codeView.setText(lastCode);
                    codeView.setVisibility(TextView.VISIBLE);
                    codeBtn.setText("اخفي الكود");
                }
            }
        });
        root.addView(codeBtn);

        codeView = new TextView(this);
        codeView.setTextSize(10);
        codeView.setTypeface(Typeface.MONOSPACE);
        codeView.setTextColor(Color.rgb(40, 40, 40));
        codeView.setBackgroundColor(Color.rgb(247, 247, 247));
        codeView.setPadding(pad, pad, pad, pad);
        codeView.setVisibility(TextView.GONE);
        codeView.setTextIsSelectable(true);
        root.addView(codeView);

        log = new TextView(this);
        log.setTextSize(11);
        log.setTypeface(Typeface.MONOSPACE);
        log.setTextColor(Color.rgb(120, 40, 40));
        log.setPadding(0, gap, 0, 0);
        root.addView(log);

        prefs = getSharedPreferences("builder", MODE_PRIVATE);
        if (!today().equals(prefs.getString("day", ""))) {
            prefs.edit().putString("day", today()).putInt("count", 0).apply();
        }
        idea.setText(prefs.getString("last_idea", ""));
        appName.setText(prefs.getString("last_name", ""));
        codeInput.setText(prefs.getString("last_code", ""));
        iconWordsInput.setText(prefs.getString("last_words", ""));
        updateQuota();
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private void bumpCount() {
        if (!today().equals(prefs.getString("day", ""))) {
            prefs.edit().putString("day", today()).putInt("count", 0).apply();
        }
        prefs.edit().putInt("count", prefs.getInt("count", 0) + 1).apply();
        updateQuota();
    }

    private void updateQuota() {
        final int used = prefs == null ? 0 : prefs.getInt("count", 0);
        ui.post(new Runnable() { public void run() {
            quotaView.setText("طلبات الموديل النهاردة: " + used + " من ٥٠٠");
        } });
    }

    private void setBar(final int p) {
        ui.post(new Runnable() { public void run() {
            bar.setVisibility(ProgressBar.VISIBLE);
            bar.setProgress(p);
        } });
    }

    private void hideBar() {
        ui.post(new Runnable() { public void run() { bar.setVisibility(ProgressBar.GONE); } });
    }

    private void openUrl() {
        if (!TextUtils.isEmpty(lastApkUrl)) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(lastApkUrl)));
        }
    }

    private void setStatus(final String s) {
        ui.post(new Runnable() { public void run() { status.setText(s); } });
    }

    private void setLog(final String s) {
        ui.post(new Runnable() { public void run() { log.setText(s); } });
    }

    private void setRetry(final boolean show) {
        ui.post(new Runnable() { public void run() {
            retry.setVisibility(show ? Button.VISIBLE : Button.GONE);
        } });
    }

    private void setLink(final String url) {
        ui.post(new Runnable() { public void run() {
            lastApkUrl = url;
            link.setText("«" + builtName + "» جاهز، اكبس هنا عشان تنزّله");
            link.setVisibility(TextView.VISIBLE);
        } });
    }

    private void startBuildFromCode() {
        final String code = codeInput.getText().toString().trim();
        if (code.length() < 40 || !code.contains("class MainActivity")) {
            status.setText("\u0627\u0644\u0643\u0648\u062f \u0644\u0627\u0632\u0645 \u064a\u0643\u0648\u0646 \u0641\u064a\u0647 class MainActivity. \u0627\u0644\u0635\u0642\u0647 \u0643\u0627\u0645\u0644.");
            return;
        }
        builtName = resolveName(appName.getText().toString().trim());
        lastApkUri = null;
        hideInstall();
        build.setEnabled(false);
        setRetry(false);
        ui.post(new Runnable() { public void run() { link.setVisibility(TextView.GONE); } });
        setLog("");
        lastCode = code;
        buildStart = System.currentTimeMillis();
        prefs.edit().putString("last_code", code)
                .putString("last_words", iconWordsInput.getText().toString().trim()).apply();
        setBar(20);

        new Thread(new Runnable() {
            public void run() {
                try {
                    String words = iconWordsInput.getText().toString().trim();
                    setStatus("\u0628\u0628\u0646\u064a \u00ab" + builtName + "\u00bb \u0645\u0646 \u0627\u0644\u0643\u0648\u062f \u0639\u0644\u0649 \u062c\u064a\u062a \u0647\u0628...");
                    long baseline = latestRunId();
                    dispatch(builtName, code, "", "", words);
                    setBar(45);
                    JSONObject run = waitForRun(baseline);
                    String conclusion = run.optString("conclusion", "");
                    int number = run.optInt("run_number", 0);
                    long runId = run.optLong("id", 0);
                    if ("success".equals(conclusion)) {
                        String url = "https://github.com/" + OWNER + "/" + REPO
                                + "/releases/download/app-" + number + "/app-debug.apk";
                        lastErrorText = "";
                        setBar(100);
                        setStatus("\u062e\u0644\u0635. \u00ab" + builtName + "\u00bb \u0627\u062a\u0628\u0646\u0649 \u0645\u0646 \u0627\u0644\u0643\u0648\u062f.");
                        setLink(url);
                        startInstall(url);
                    } else {
                        lastErrorText = fetchLog(runId);
                        setLog(lastErrorText);
                        setStatus("\u0627\u0644\u0628\u0646\u0627\u0621 \u0641\u0634\u0644. \u0627\u0644\u062e\u0637\u0623 \u062a\u062d\u062a\u060c \u0635\u0644\u062d\u0647 \u0648\u0627\u0643\u0628\u0633 \u062a\u0627\u0646\u064a.");
                        setRetry(true);
                        hideBar();
                    }
                } catch (Exception e) {
                    String m = e.getMessage();
                    setStatus("\u062d\u0635\u0644 \u062e\u0637\u0623: " + (m == null ? e.toString() : m));
                    setRetry(true);
                    hideBar();
                }
                ui.post(new Runnable() { public void run() { build.setEnabled(true); } });
            }
        }).start();
    }

    private void startBuild() {
        if (codeMode) {
            startBuildFromCode();
            return;
        }
        final String text = idea.getText().toString().trim();
        if (text.length() < 3) {
            status.setText("اكتب الفكرة الأول.");
            return;
        }
        builtName = resolveName(text);
        lastApkUri = null;
        hideInstall();
        build.setEnabled(false);
        setRetry(false);
        ui.post(new Runnable() { public void run() { link.setVisibility(TextView.GONE); } });
        setLog("");
        buildStart = System.currentTimeMillis();
        lastCode = "";
        ui.post(new Runnable() { public void run() {
            codeBtn.setVisibility(Button.GONE);
            codeView.setVisibility(TextView.GONE);
            codeBtn.setText("شوف الكود اللي اتكتب");
        } });
        setBar(8);
        prefs.edit().putString("last_idea", text)
                .putString("last_name", appName.getText().toString().trim()).apply();

        new Thread(new Runnable() {
            public void run() {
                boolean done = false;
                for (int tries = 1; tries <= 2 && !done; tries++) {
                    try {
                        attempt = attempt + 1;
                        setStatus("بجهز الكود... (محاولة " + attempt + ")");
                        String prompt = RULES + text;
                        if (!TextUtils.isEmpty(lastErrorText)) {
                            prompt = prompt + "\n\nThe previous attempt failed to compile. Fix this error:\n" + lastErrorText;
                        }
                        String raw = askGemini(prompt);
                        parseIconLine(raw, text);
                        String code = cleanCode(raw);
                        if (!code.contains("class MainActivity")) {
                            throw new Exception("الموديل رجع كود غير صالح");
                        }
                        lastCode = code;
                        setBar(30);

                        setStatus("ببني «" + builtName + "» على جيت هب...");
                        long baseline = latestRunId();
                        dispatch(builtName, code, iconEmoji, iconColor, iconWords);
                        setBar(45);

                        setStatus("جاري البناء...");
                        JSONObject run = waitForRun(baseline);
                        String conclusion = run.optString("conclusion", "");
                        int number = run.optInt("run_number", 0);
                        long runId = run.optLong("id", 0);

                        if ("success".equals(conclusion)) {
                            String url = "https://github.com/" + OWNER + "/" + REPO
                                    + "/releases/download/app-" + number + "/app-debug.apk";
                            lastErrorText = "";
                            setBar(100);
                            setStatus("خلص. «" + builtName + "» اتبنى بنجاح.");
                            setLink(url);
                            ui.post(new Runnable() { public void run() { codeBtn.setVisibility(Button.VISIBLE); } });
                            startInstall(url);
                            done = true;
                        } else {
                            lastErrorText = fetchLog(runId);
                            setLog(lastErrorText);
                            if (tries == 1) {
                                setStatus("الكود فيه مشكلة، بصلحها وأعيد البناء لوحدي...");
                            } else {
                                setStatus("البناء فشل مرتين. الخطأ تحت، وزر «حاول تاني» هيبعته للموديل تاني.");
                                setRetry(true);
                                hideBar();
                            }
                        }
                    } catch (Exception e) {
                        String m = e.getMessage();
                        setStatus("حصل خطأ: " + (m == null ? e.toString() : m));
                        setRetry(true);
                        hideBar();
                        break;
                    }
                }
                ui.post(new Runnable() { public void run() { build.setEnabled(true); } });
            }
        }).start();
    }

    private void startInstall(final String url) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    setStatus("بنزّل «" + builtName + "» على التليفون...");
                    byte[] data = httpGetBytes(url);
                    if (Build.VERSION.SDK_INT < 29) {
                        setStatus("التطبيق جاهز. اكبس اللينك عشان تنزّله وتثبته.");
                        return;
                    }
                    hideBar();
                    lastApkUri = saveApk(builtName + ".apk", data);
                    ui.post(new Runnable() { public void run() { installBtn.setVisibility(Button.VISIBLE); } });
                    if (getPackageManager().canRequestPackageInstalls()) {
                        setStatus("نزّل. اكبس الزر الأخضر عشان تفتح شاشة التثبيت.");
                        fireInstall();
                    } else {
                        setStatus("محتاج تسمح للباني بتثبيت التطبيقات مرة واحدة. هفتحلك الإعدادات، فعّل الخيار وارجع اكبس الزر الأخضر.");
                        openInstallSettings();
                    }
                } catch (Exception e) {
                    setStatus("التطبيق اتبنى، بس التنزيل التلقائي فشل. اكبس اللينك اللي فوق.");
                }
            }
        }).start();
    }

    private byte[] httpGetBytes(String url) throws Exception {
        Exception last = null;
        for (int i = 0; i < 3; i++) {
            try {
                return httpGetBytesOnce(url);
            } catch (Exception e) {
                last = e;
                Thread.sleep(4000);
            }
        }
        throw last == null ? new Exception("download failed") : last;
    }

    private byte[] httpGetBytesOnce(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(30000);
        c.setReadTimeout(120000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "builder-app");
        int code = c.getResponseCode();
        if (code >= 400) throw new Exception("download " + code);
        InputStream in = c.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return bos.toByteArray();
    }

    private Uri saveApk(String fileName, byte[] data) throws Exception {
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        cv.put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive");
        cv.put(MediaStore.Downloads.IS_PENDING, 1);
        Uri item = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (item == null) throw new Exception("مش قادر أحفظ الملف");
        OutputStream os = getContentResolver().openOutputStream(item);
        os.write(data);
        os.close();
        ContentValues ready = new ContentValues();
        ready.put(MediaStore.Downloads.IS_PENDING, 0);
        getContentResolver().update(item, ready, null, null);
        return item;
    }

    private void fireInstall() {
        if (lastApkUri == null) return;
        ui.post(new Runnable() { public void run() {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(lastApkUri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(i);
            } catch (Exception e) {
                setStatus("مش قادر أفتح شاشة التثبيت. اكبس اللينك اللي فوق.");
            }
        } });
    }

    private void openInstallSettings() {
        ui.post(new Runnable() { public void run() {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                i.setData(Uri.parse("package:" + getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES));
                } catch (Exception e2) {
                    setStatus("افتح الإعدادات، التطبيقات، الباني، واسمح بتثبيت التطبيقات.");
                }
            }
        } });
    }

    private void hideInstall() {
        ui.post(new Runnable() { public void run() { installBtn.setVisibility(Button.GONE); } });
    }

    private void parseIconLine(String raw, String ideaText) {
        iconEmoji = "";
        iconColor = "";
        iconWords = "";
        iconPicture = "";
        int idx = raw == null ? -1 : raw.indexOf("ICON:");
        if (idx >= 0) {
            int end = raw.indexOf('\n', idx);
            String line = end < 0 ? raw.substring(idx) : raw.substring(idx, end);
            String[] parts = line.substring(5).trim().split("\\s+");
            StringBuilder words = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].trim();
                if (part.length() == 0) continue;
                if (part.startsWith("#") && part.length() == 7) {
                    iconColor = part;
                } else if (iconEmoji.length() == 0 && !part.startsWith("#")
                        && Character.codePointAt(part, 0) > 0x2000) {
                    iconEmoji = part;
                } else if (part.equalsIgnoreCase("picture")) {
                    iconPicture = "1";
                } else if (part.matches("[A-Za-z][A-Za-z0-9\\-]{1,20}")) {
                    if (words.length() > 0) words.append(' ');
                    words.append(part.toLowerCase());
                }
            }
            iconWords = words.toString();
        }
        if (iconWords.length() > 60) iconWords = iconWords.substring(0, 60).trim();
        if (iconWords.length() == 0) iconWords = guessWords(ideaText);
    }

    private String guessWords(String idea) {
        String t = idea == null ? "" : idea;
        if (t.contains("بقشيش") || t.contains("فاتورة") || t.contains("حساب")) return "calculator";
        if (t.contains("تسبيح") || t.contains("ذكر") || t.contains("عدّاد") || t.contains("عداد")) return "counter";
        if (t.contains("مشتريات") || t.contains("سوبر") || t.contains("قائمة")) return "shopping list";
        if (t.contains("ملاحظات") || t.contains("مفكرة") || t.contains("مذكرات")) return "notebook";
        if (t.contains("مؤقت") || t.contains("منبه") || t.contains("وقت")) return "clock";
        if (t.contains("لعبة") || t.contains("نقاط")) return "game";
        if (t.contains("فلوس") || t.contains("ميزانية") || t.contains("مصروف")) return "money";
        if (t.contains("وزن") || t.contains("رياضة") || t.contains("تمرين")) return "fitness";
        if (t.contains("تاريخ") || t.contains("مواعيد") || t.contains("تقويم")) return "calendar";
        if (t.contains("تحويل") || t.contains("وحدات") || t.contains("متر")) return "ruler";
        return "";
    }

    private String resolveName(String text) {
        String typed = appName.getText().toString().trim();
        if (typed.length() > 0) {
            return typed.length() > 40 ? typed.substring(0, 40).trim() : typed;
        }
        String cleaned = text.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        String[] words = cleaned.split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length && i < 4; i++) {
            if (words[i].length() == 0) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(words[i]);
        }
        String name = sb.toString().trim();
        if (name.length() > 30) name = name.substring(0, 30).trim();
        if (name.length() == 0) name = "\u062a\u0637\u0628\u064a\u0642\u064a";
        return name;
    }

    private String askGemini(String prompt) throws Exception {
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/"
                + GEMINI_MODEL + ":generateContent");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(30000);
        c.setReadTimeout(120000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("X-Android-Package", PKG);
        c.setRequestProperty("X-Android-Cert", CERT);
        c.setRequestProperty("x-goog-api-key", GEMINI_KEY);

        JSONObject part = new JSONObject().put("text", prompt);
        JSONArray parts = new JSONArray().put(part);
        JSONObject content = new JSONObject().put("parts", parts);
        JSONArray contents = new JSONArray().put(content);
        JSONObject gen = new JSONObject().put("temperature", 0.2).put("maxOutputTokens", 8192);
        JSONObject body = new JSONObject().put("contents", contents).put("generationConfig", gen);

        OutputStream os = c.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.close();

        int code = c.getResponseCode();
        if (code < 400) bumpCount();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = readAll(in);
        if (code >= 400) {
            throw new Exception("جيميني رفض الطلب (" + code + ")");
        }
        JSONObject res = new JSONObject(text);
        JSONArray cands = res.optJSONArray("candidates");
        if (cands == null || cands.length() == 0) throw new Exception("رد فاضي من الموديل");
        JSONArray ps = cands.getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ps.length(); i++) {
            sb.append(ps.getJSONObject(i).optString("text", ""));
        }
        return sb.toString();
    }

    private String cleanCode(String s) {
        String t = s.trim();
        int fence = t.indexOf("```");
        if (fence >= 0) {
            int nl = t.indexOf('\n', fence);
            int end = t.lastIndexOf("```");
            if (nl > 0 && end > nl) t = t.substring(nl + 1, end).trim();
        }
        int pkg = t.indexOf("package ");
        if (pkg > 0) t = t.substring(pkg).trim();
        return t;
    }

    private HttpURLConnection gh(String path) throws Exception {
        URL url = new URL("https://api.github.com" + path);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(30000);
        c.setReadTimeout(60000);
        c.setRequestProperty("Authorization", "Bearer " + GH_TOKEN);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        c.setRequestProperty("User-Agent", "builder-app");
        return c;
    }

    private long latestRunId() throws Exception {
        HttpURLConnection c = gh("/repos/" + OWNER + "/" + REPO + "/actions/runs?per_page=1");
        String text = readAll(c.getInputStream());
        JSONArray runs = new JSONObject(text).optJSONArray("workflow_runs");
        if (runs == null || runs.length() == 0) return 0;
        return runs.getJSONObject(0).optLong("id", 0);
    }

    private void dispatch(String title, String code, String emoji, String color, String words) throws Exception {
        HttpURLConnection c = gh("/repos/" + OWNER + "/" + REPO + "/actions/workflows/"
                + WORKFLOW + "/dispatches");
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        JSONObject inputs = new JSONObject().put("title", title).put("code", code)
                .put("emoji", emoji == null ? "" : emoji)
                .put("color", color == null ? "" : color)
                .put("keywords", words == null ? "" : words)
                .put("picture", iconPicture);
        JSONObject body = new JSONObject().put("ref", "main").put("inputs", inputs);
        OutputStream os = c.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.close();
        int rc = c.getResponseCode();
        if (rc >= 300) {
            String err = readAll(c.getErrorStream());
            throw new Exception("جيت هب رفض التشغيل (" + rc + ")");
        }
    }

    private JSONObject waitForRun(long baseline) throws Exception {
        for (int i = 0; i < 60; i++) {
            Thread.sleep(6000);
            HttpURLConnection c = gh("/repos/" + OWNER + "/" + REPO + "/actions/runs?per_page=5");
            String text = readAll(c.getInputStream());
            JSONArray runs = new JSONObject(text).optJSONArray("workflow_runs");
            if (runs == null) continue;
            for (int j = 0; j < runs.length(); j++) {
                JSONObject r = runs.getJSONObject(j);
                if (r.optLong("id", 0) > baseline && "completed".equals(r.optString("status"))) {
                    return r;
                }
            }
            long el = (System.currentTimeMillis() - buildStart) / 1000;
            setStatus("جاري البناء... " + el + " ثانية");
            setBar((int) Math.min(88, 45 + el));
        }
        throw new Exception("البناء خد وقت أطول من المتوقع");
    }

    private String fetchLog(long runId) {
        try {
            HttpURLConnection c = gh("/repos/" + OWNER + "/" + REPO + "/actions/runs/" + runId + "/jobs");
            String text = readAll(c.getInputStream());
            JSONArray jobs = new JSONObject(text).optJSONArray("jobs");
            if (jobs == null || jobs.length() == 0) return "مفيش تفاصيل عن الخطأ.";
            long jobId = jobs.getJSONObject(0).optLong("id", 0);
            HttpURLConnection lc = gh("/repos/" + OWNER + "/" + REPO + "/actions/jobs/" + jobId + "/logs");
            lc.setInstanceFollowRedirects(true);
            String logs = readAll(lc.getInputStream());
            String[] lines = logs.split("\n");
            StringBuilder sb = new StringBuilder();
            int from = Math.max(0, lines.length - 40);
            for (int i = from; i < lines.length; i++) sb.append(lines[i]).append("\n");
            return sb.toString();
        } catch (Exception e) {
            return "مش قادر أجيب تفاصيل الخطأ: " + e.getMessage();
        }
    }

    private String readAll(InputStream in) throws Exception {
        if (in == null) return "";
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line).append("\n");
        r.close();
        return sb.toString();
    }
}
