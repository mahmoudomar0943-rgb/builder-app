package com.mahmoud.builder;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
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
        + "- Output ONLY the raw Java source. No markdown fences, no explanation, no text before or after.\n\n"
        + "The app should do this: ";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private EditText idea;
    private EditText appName;
    private String builtName = "";
    private TextView status;
    private TextView log;
    private TextView link;
    private Button build;
    private Button retry;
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

        log = new TextView(this);
        log.setTextSize(11);
        log.setTypeface(Typeface.MONOSPACE);
        log.setTextColor(Color.rgb(120, 40, 40));
        log.setPadding(0, gap, 0, 0);
        root.addView(log);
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

    private void startBuild() {
        final String text = idea.getText().toString().trim();
        if (text.length() < 3) {
            status.setText("اكتب الفكرة الأول.");
            return;
        }
        builtName = resolveName(text);
        attempt = attempt + 1;
        build.setEnabled(false);
        setRetry(false);
        ui.post(new Runnable() { public void run() { link.setVisibility(TextView.GONE); } });
        setLog("");

        new Thread(new Runnable() {
            public void run() {
                try {
                    setStatus("بجهز الكود... (محاولة " + attempt + ")");
                    String prompt = RULES + text;
                    if (!TextUtils.isEmpty(lastErrorText)) {
                        prompt = prompt + "\n\nThe previous attempt failed to compile. Fix this error:\n" + lastErrorText;
                    }
                    String code = cleanCode(askGemini(prompt));
                    if (!code.contains("class MainActivity")) {
                        throw new Exception("الموديل رجع كود غير صالح");
                    }

                    setStatus("ببني «" + builtName + "» على جيت هب...");
                    long baseline = latestRunId();
                    dispatch(builtName, code);

                    setStatus("جاري البناء...");
                    JSONObject run = waitForRun(baseline);
                    String conclusion = run.optString("conclusion", "");
                    int number = run.optInt("run_number", 0);
                    long runId = run.optLong("id", 0);

                    if ("success".equals(conclusion)) {
                        String url = "https://github.com/" + OWNER + "/" + REPO
                                + "/releases/download/app-" + number + "/app-debug.apk";
                        lastErrorText = "";
                        setStatus("خلص. «" + builtName + "» اتبنى بنجاح، وهتلاقيه جنب البرنامج ده في شاشة التطبيقات.");
                        setLink(url);
                    } else {
                        lastErrorText = fetchLog(runId);
                        setStatus("البناء فشل. الخطأ تحت، وزر حاول تاني هيبعته للموديل تاني.");
                        setLog(lastErrorText);
                        setRetry(true);
                    }
                } catch (Exception e) {
                    String m = e.getMessage();
                    setStatus("حصل خطأ: " + (m == null ? e.toString() : m));
                    setRetry(true);
                } finally {
                    ui.post(new Runnable() { public void run() { build.setEnabled(true); } });
                }
            }
        }).start();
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

    private void dispatch(String title, String code) throws Exception {
        HttpURLConnection c = gh("/repos/" + OWNER + "/" + REPO + "/actions/workflows/"
                + WORKFLOW + "/dispatches");
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        JSONObject inputs = new JSONObject().put("title", title).put("code", code);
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
            setStatus("جاري البناء... " + ((i + 1) * 6) + " ثانية");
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
