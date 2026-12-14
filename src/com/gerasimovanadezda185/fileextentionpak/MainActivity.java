package com.gerasimovanadezda185.fileextentionpak;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.webkit.MimeTypeMap;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_FILE_REQUEST = 1;
    private static final int BACKGROUND = Color.rgb(13, 20, 38);
    private static final int PANEL = Color.rgb(25, 36, 61);
    private static final int ACCENT = Color.rgb(111, 168, 255);
    private static final int MUTED = Color.rgb(174, 188, 212);

    private TextView fileName;
    private TextView extension;
    private TextView mimeType;
    private TextView fileKind;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setBackgroundColor(BACKGROUND);
        setContentView(createContent());
    }

    private View createContent() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(48), dp(28), dp(48), dp(32));
        scroll.addView(page);

        TextView title = text("File Extention Pak", 32, Color.WHITE, true);
        page.addView(title, matchWrap());

        TextView intro = text("Check a file's extension and the type your device recognizes.", 18, MUTED, false);
        intro.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams introParams = matchWrap();
        introParams.topMargin = dp(8);
        page.addView(intro, introParams);

        Button choose = new Button(this);
        choose.setText("Choose a file");
        choose.setTextSize(18);
        choose.setAllCaps(false);
        choose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openFilePicker();
            }
        });
        choose.setNextFocusDownId(View.NO_ID);
        LinearLayout.LayoutParams buttonParams = wrapWrap();
        buttonParams.topMargin = dp(24);
        page.addView(choose, buttonParams);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(24), dp(20), dp(24), dp(20));
        card.setBackgroundColor(PANEL);
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.topMargin = dp(24);
        page.addView(card, cardParams);

        fileName = addDetail(card, "FILE", "Choose a file to inspect");
        extension = addDetail(card, "EXTENSION", "—");
        mimeType = addDetail(card, "MIME TYPE", "—");
        fileKind = addDetail(card, "FILE FAMILY", "—");

        TextView note = text("Your file is only inspected by name and type. It is not uploaded or changed.", 15, MUTED, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.topMargin = dp(20);
        page.addView(note, noteParams);
        return scroll;
    }

    private TextView addDetail(LinearLayout card, String label, String initialValue) {
        TextView heading = text(label, 12, ACCENT, true);
        LinearLayout.LayoutParams headingParams = matchWrap();
        headingParams.topMargin = dp(8);
        card.addView(heading, headingParams);

        TextView value = text(initialValue, 18, Color.WHITE, false);
        value.setTextIsSelectable(true);
        LinearLayout.LayoutParams valueParams = matchWrap();
        valueParams.topMargin = dp(3);
        valueParams.bottomMargin = dp(8);
        card.addView(value, valueParams);
        return value;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(intent, PICK_FILE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE_REQUEST || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        String name = getDisplayName(uri);
        String suffix = getExtension(name);
        String type = getMimeType(uri, suffix);
        fileName.setText(name);
        extension.setText(suffix.isEmpty() ? "No extension found" : "." + suffix);
        mimeType.setText(type == null ? "Not provided" : type);
        fileKind.setText(describeKind(type, suffix));
    }

    private String getDisplayName(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (column >= 0) {
                        String name = cursor.getString(column);
                        if (name != null && !name.trim().isEmpty()) {
                            return name;
                        }
                    }
                }
            } finally {
                cursor.close();
            }
        }
        String segment = uri.getLastPathSegment();
        return segment == null || segment.trim().isEmpty() ? "Selected file" : segment;
    }

    private String getExtension(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.US);
    }

    private String getMimeType(Uri uri, String suffix) {
        String type = getContentResolver().getType(uri);
        if (type != null && !type.trim().isEmpty()) {
            return type;
        }
        return suffix.isEmpty() ? null : MimeTypeMap.getSingleton().getMimeTypeFromExtension(suffix);
    }

    private String describeKind(String type, String suffix) {
        if (type != null) {
            if (type.startsWith("video/")) return "Video";
            if (type.startsWith("audio/")) return "Audio";
            if (type.startsWith("image/")) return "Image";
            if (type.startsWith("text/")) return "Text";
            if (type.equals("application/pdf")) return "Document";
            if (type.startsWith("application/")) return "Application or document";
        }
        if ("mkv".equals(suffix) || "avi".equals(suffix) || "mp4".equals(suffix)) return "Video";
        if ("mp3".equals(suffix) || "wav".equals(suffix) || "flac".equals(suffix)) return "Audio";
        if ("jpg".equals(suffix) || "jpeg".equals(suffix) || "png".equals(suffix)) return "Image";
        return suffix.isEmpty() ? "Unknown" : "Unrecognized type";
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
