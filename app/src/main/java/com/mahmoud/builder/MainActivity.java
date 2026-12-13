package com.mahmoud.builder;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private EditText input;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("ابنِ تطبيقك");
        title.setTextSize(22);
        root.addView(title);

        input = new EditText(this);
        input.setHint("حط الفكرة أو السورس كود هنا");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMinLines(8);
        input.setGravity(Gravity.TOP | Gravity.START);
        root.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button build = new Button(this);
        build.setText("ابني");
        build.setOnClickListener(v -> status.setText("البناء لسه مش موصول. النسخة الأولى بتتبني من الشات."));
        root.addView(build);

        status = new TextView(this);
        status.setText("جاهز.");
        root.addView(status);

        setContentView(root);
    }
}
