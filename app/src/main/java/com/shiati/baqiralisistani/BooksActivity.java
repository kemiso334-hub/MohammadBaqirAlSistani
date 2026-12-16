package com.shiati.baqiralisistani;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import android.net.Uri;
import android.content.pm.PackageManager;
import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/**
 * مكتبة السيد محمد باقر السيستاني — رفوف مضيئة: كل كتاب بأجزائه في صفٍّ واحد
 * مستقل بتمريره الأفقي الخاص، مع بحث وفلترة فورية، والفتح يكون بقارئ
 * شيعتي PDF المدمج (نفس كود الإصدار المعتمد حرفياً).
 */
public class BooksActivity extends Activity {

    private static class BookItem {
        String title;
        String part;
        String file;
        String cover;
    }

    private final List<BookItem> books = new ArrayList<>();
    private final Map<String, Bitmap> coverCache = new HashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ProgressDialog progress;
    private LinearLayout rowsContainer;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#0B4A36"));
        getWindow().setNavigationBarColor(Color.parseColor("#F3EFE0"));
        loadBooks();
        setContentView(buildUi());
        rebuildShelves("");
    }

    private void loadBooks() {
        try {
            InputStream in = getAssets().open("books.json");
            byte[] buf = new byte[in.available()];
            in.read(buf);
            in.close();
            JSONArray arr = new JSONArray(new String(buf, "UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                BookItem b = new BookItem();
                b.title = o.optString("title");
                b.part = o.optString("part");
                b.file = o.optString("file");
                b.cover = o.optString("cover");
                if (!b.file.isEmpty()) books.add(b);
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذر قراءة فهرس الكتب: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#FBF7EA"), Color.parseColor("#EAF2E4"),
                        Color.parseColor("#F7F1DE")});
        root.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("السيد محمد باقر السيستاني");
        title.setTextColor(Color.parseColor("#0B4A36"));
        title.setTextSize(30);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(26), 0, dp(2));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("المكتبة الخاصة — " + books.size() + " كتاباً");
        subtitle.setTextColor(Color.parseColor("#5F7768"));
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, dp(12));
        root.addView(subtitle);

        View divider = new View(this);
        GradientDrawable divBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, Color.parseColor("#C9A227"), Color.TRANSPARENT});
        divider.setBackground(divBg);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        divLp.setMargins(dp(48), 0, dp(48), dp(14));
        divider.setLayoutParams(divLp);
        root.addView(divider);

        // بحث وفلترة فورية
        EditText search = new EditText(this);
        search.setHint("ابحث عن كتاب ...");
        search.setHintTextColor(Color.parseColor("#8A9A8E"));
        search.setTextColor(Color.parseColor("#14231B"));
        search.setTextSize(16);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setShape(GradientDrawable.RECTANGLE);
        searchBg.setCornerRadius(dp(16));
        searchBg.setColor(Color.WHITE);
        searchBg.setStroke(dp(1), Color.parseColor("#C9A227"));
        search.setBackground(searchBg);
        search.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.setMargins(dp(18), 0, dp(18), dp(14));
        search.setLayoutParams(searchLp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                rebuildShelves(s.toString().trim());
            }
        });
        root.addView(search);

        ScrollView outer = new ScrollView(this);
        rowsContainer = new LinearLayout(this);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        rowsContainer.setPadding(dp(10), dp(2), dp(10), dp(20));
        outer.addView(rowsContainer);
        root.addView(outer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private static String normalize(String s) {
        return s.toLowerCase()
                .replaceAll("[\\u064B-\\u0652\\u0640]", "")
                .replace("إ", "ا").replace("أ", "ا").replace("آ", "ا")
                .replace("ى", "ي").replace("ة", "ه");
    }

    /**
     * إعادة بناء الرفوف: ثلاثة صفوف فقط بالترتيب —
     * أولاً الكتب الكثيرة الأجزاء، ثم الأقل أجزاءً، ثم المفردات التي لا أجزاء لها معاً.
     */
    private void rebuildShelves(String query) {
        if (rowsContainer == null) return;
        rowsContainer.removeAllViews();
        String q = normalize(query == null ? "" : query);

        // عدد أجزاء كل عمل في المكتبة الكاملة (لا يتأثر بالفلترة)
        Map<String, Integer> totals = new HashMap<>();
        for (BookItem b : books) {
            Integer t = totals.get(b.title);
            totals.put(b.title, t == null ? 1 : t + 1);
        }

        List<List<BookItem>> cats = new ArrayList<>();
        for (int i = 0; i < 3; i++) cats.add(new ArrayList<BookItem>());
        for (BookItem b : books) {
            String hay = normalize(b.title + " " + b.part + " السيد محمد باقر السيستاني");
            if (!q.isEmpty() && !hay.contains(q)) continue;
            int total = totals.get(b.title);
            int cat = total >= 10 ? 0 : (total >= 2 ? 1 : 2);
            cats.get(cat).add(b);
        }

        if (cats.get(0).isEmpty() && cats.get(1).isEmpty() && cats.get(2).isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("لا توجد نتائج مطابقة لبحثك");
            empty.setTextColor(Color.parseColor("#5F7768"));
            empty.setTextSize(17);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(60), 0, dp(60));
            rowsContainer.addView(empty);
            return;
        }

        for (int cat = 0; cat < 3; cat++) {
            List<BookItem> items = cats.get(cat);
            if (items.isEmpty()) continue;
            String header = null;
            if (cat == 0 || cat == 1) {
                String t = items.get(0).title;
                header = t + " — " + totals.get(t) + " أجزاء";
            }
            rowsContainer.addView(buildShelf(header, items));
        }
    }

    private View buildShelf(String workTitle, final List<BookItem> items) {
        LinearLayout rowBox = new LinearLayout(this);
        rowBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.setMargins(0, 0, 0, dp(24));
        rowBox.setLayoutParams(rowLp);

        if (workTitle != null) {
            TextView head = new TextView(this);
            head.setText(workTitle);
            head.setTextColor(Color.parseColor("#0B4A36"));
            head.setTextSize(17);
            head.setTypeface(head.getTypeface(), android.graphics.Typeface.BOLD);
            head.setPadding(dp(8), 0, dp(8), dp(8));
            rowBox.addView(head);
        }

        // تمرير أفقي مستقل لهذا الصف وحده
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setFillViewport(false);
        LinearLayout coversRow = new LinearLayout(this);
        coversRow.setOrientation(LinearLayout.HORIZONTAL);
        for (final BookItem book : items) {
            coversRow.addView(buildCard(book));
        }
        hsv.addView(coversRow);
        rowBox.addView(hsv);

        // خط ذهبي ثم لوح رف أخضر غامق تحت الأغلفة
        View goldLine = new View(this);
        goldLine.setBackgroundColor(Color.parseColor("#C9A227"));
        LinearLayout.LayoutParams glLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        glLp.setMargins(dp(6), 0, dp(6), 0);
        goldLine.setLayoutParams(glLp);
        rowBox.addView(goldLine);

        View plank = new View(this);
        GradientDrawable plankBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#0B4A36"), Color.parseColor("#06231A"),
                        Color.parseColor("#14604A"), Color.parseColor("#06231A")});
        plankBg.setCornerRadius(dp(3));
        plank.setBackground(plankBg);
        LinearLayout.LayoutParams plankLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(9));
        plankLp.setMargins(dp(6), 0, dp(6), 0);
        plankLp.setMargins(dp(6), 0, dp(6), 0);
        plank.setLayoutParams(plankLp);
        plank.setElevation(dp(3));
        rowBox.addView(plank);

        return rowBox;
    }

    private View buildCard(final BookItem book) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(dp(158), ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(dp(7), 0, dp(7), 0);
        card.setLayoutParams(cardLp);
        card.setPadding(dp(2), dp(2), dp(2), dp(2));

        FrameLayout stage = new FrameLayout(this);
        stage.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(232)));

        // ظل عميق خلف الغلاف
        View shadow = new View(this);
        GradientDrawable shadowBg = new GradientDrawable();
        shadowBg.setShape(GradientDrawable.RECTANGLE);
        shadowBg.setCornerRadius(dp(3));
        shadowBg.setColor(Color.parseColor("#40000000"));
        shadow.setBackground(shadowBg);
        FrameLayout.LayoutParams shLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        shLp.setMargins(dp(16), dp(10), dp(2), dp(2));
        shadow.setLayoutParams(shLp);
        stage.addView(shadow);

        // حافة الصفحات أسفل الغلاف
        View pages = new View(this);
        GradientDrawable pagesBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#FFFDF5"), Color.parseColor("#E3D5B8")});
        pages.setBackground(pagesBg);
        FrameLayout.LayoutParams pgLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        pgLp.gravity = Gravity.BOTTOM;
        pgLp.setMargins(dp(6), 0, dp(14), dp(4));
        pages.setLayoutParams(pgLp);
        stage.addView(pages);

        final ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.FIT_XY);
        FrameLayout.LayoutParams covLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        covLp.setMargins(dp(4), dp(2), dp(12), dp(10));
        cover.setLayoutParams(covLp);
        Bitmap bmp = getCover(book.cover);
        if (bmp != null) cover.setImageBitmap(bmp);
        stage.addView(cover);

        // خط ذهب أسفل الغلاف
        View spine = new View(this);
        GradientDrawable spineBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.TRANSPARENT, Color.parseColor("#66000000")});
        spine.setBackground(spineBg);
        FrameLayout.LayoutParams spLp = new FrameLayout.LayoutParams(dp(18), ViewGroup.LayoutParams.MATCH_PARENT);
        spLp.gravity = Gravity.RIGHT;
        spLp.setMargins(0, dp(2), dp(12), dp(10));
        spine.setLayoutParams(spLp);
        stage.addView(spine);

        // لمعة ضوئية قطرية على وجه الغلاف
        View sheen = new View(this);
        GradientDrawable sheenBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#26FFFFFF"), Color.TRANSPARENT, Color.TRANSPARENT});
        sheen.setBackground(sheenBg);
        FrameLayout.LayoutParams sheLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        sheLp.setMargins(dp(4), dp(2), dp(12), dp(10));
        sheen.setLayoutParams(sheLp);
        stage.addView(sheen);

        card.addView(stage);

        // إمالة ثلاثية الأبعاد حول كعب الكتاب الأيمن
        cover.post(new Runnable() {
            @Override public void run() {
                cover.setCameraDistance(dp(9000));
                cover.setPivotX(cover.getWidth());
                cover.setPivotY(cover.getHeight() / 2f);
                cover.setRotationY(22f);
                cover.setRotationX(4f);
            }
        });

        TextView label = new TextView(this);
        String text = book.title;
        if (book.part != null && !book.part.isEmpty()) {
            text = text + " — " + book.part;
        }
        label.setText(text);
        label.setTextColor(Color.parseColor("#14402F"));
        label.setTextSize(13);
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(dp(2), dp(8), dp(2), dp(4));
        label.setMinHeight(dp(46));
        card.addView(label);

        View.OnClickListener opener = new View.OnClickListener() {
            @Override public void onClick(View v) {
                openBook(book);
            }
        };
        stage.setOnClickListener(opener);
        label.setOnClickListener(opener);
        return card;
    }

    private Bitmap getCover(String name) {
        Bitmap cached = coverCache.get(name);
        if (cached != null) return cached;
        try {
            InputStream in = getAssets().open("covers/" + name);
            Bitmap bmp = BitmapFactory.decodeStream(in);
            in.close();
            if (bmp != null) {
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, 500, 750, true);
                if (scaled != bmp) bmp.recycle();
                coverCache.put(name, scaled);
                return scaled;
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private void openBook(final BookItem book) {
        progress = ProgressDialog.show(this, null, "جارٍ تجهيز الكتاب...", true, false);
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    File dir = new File(getFilesDir(), "books");
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                    final File dest = new File(dir, book.file);
                    if (!dest.exists() || dest.length() == 0) {
                        InputStream in = getAssets().open("books/" + book.file);
                        FileOutputStream out = new FileOutputStream(dest);
                        byte[] buf = new byte[1024 * 1024];
                        int n;
                        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                        out.flush();
                        out.close();
                        in.close();
                    }
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            try { progress.dismiss(); } catch (Exception ignored) {}
                            Uri pdfUri = FileProvider.getUriForFile(
                                    BooksActivity.this,
                                    getPackageName() + ".fileprovider",
                                    dest);
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(pdfUri, "application/pdf");
                            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            // Check if there's an app to handle PDF
                            PackageManager pm = getPackageManager();
                            if (intent.resolveActivity(pm) != null) {
                                startActivity(intent);
                            } else {
                                Toast.makeText(BooksActivity.this,
                                        "لا يوجد تطبيق لقراءة ملفات PDF", Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            try { progress.dismiss(); } catch (Exception ignored) {}
                            Toast.makeText(BooksActivity.this,
                                    "تعذر فتح الكتاب: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }
}
