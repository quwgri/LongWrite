package app.splitkb;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.Spanned;
import android.text.SpannableStringBuilder;
import android.text.style.LineHeightSpan;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.PopupMenu;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    static final String[] LEFT_MAIN = {"й ц у к е н", "ф ы в а п р", "SHIFT я ч с м и", "SYM GEAR LANG SPACE*3"};
    static final String[] RIGHT_MAIN = {"г ш щ з х ъ", "о л д ж э BKSP", "т ь б ю , ENTER", "SPACE*3 . - \""};
    static final String[] LEFT_SYM = {"1 2 3 4 5 6", "@ # PAGE & * +", "( ) « » \" :", "ABC GEAR LANG SPACE*3"};
    static final String[] RIGHT_SYM = {"7 8 9 0 - —", "; ' _ € $ BKSP", "/ < > № , ENTER", "SPACE*3 . - \""};
    static final String[] LEFT_SYM2 = {"← → ↑ ↓ ⇒ ™", "© ® PAGE ° ± §", "„ “ ” ‘ ’ •", "ABC GEAR LANG SPACE*3"};
    static final String[] RIGHT_SYM2 = {"[ ] { } = ≠", "| ~ ^ ` % BKSP", "× ÷ ≤ ≥ ≈ ENTER", "SPACE*3 . - \""};
    static final HashMap<String, String> DIGITS = new HashMap<String, String>();

    static {
        String[] ru = {"й", "ц", "у", "к", "н", "г", "ш", "щ", "з", "х"};
        String[] rd = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
        for (int i = 0; i < ru.length; i++) DIGITS.put(ru[i], rd[i]);
        String en = "qwertyuiop";
        for (int i = 0; i < en.length(); i++) DIGITS.put(String.valueOf(en.charAt(i)), String.valueOf((i + 1) % 10));
    }

    static final String[] POP = {"…", ":", ";", "!", "?", "«", "»", "(", ")", "%", "/", "\\", "—", "_", "#"};
    static final String[] LEFT_EN = {"q w e r t :", "a s d f g ;", "SHIFT z x c v b", "SYM GEAR LANG SPACE*3"};
    static final String[] RIGHT_EN = {"y u i o p '", "h j k l @ BKSP", "n m ! ? , ENTER", "SPACE*3 . - \""};
    static final int RQ_SAVE = 1, RQ_OPEN = 2;
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    // settings
    int kw = 28, kh = 46, gap = 4, edge = 8, vpos = 50, tfs = 14, hold = 200;
    boolean autocap = true, haptic = true, immersive = false;
    int lang = 0, rot = 0;
    String saveFmt = "txt", pendingFmt = "txt", lastBase = "note";
    TextView bRot, bOpen;
    View bRecent, bFind, bFull, bSave;
    boolean fs = false, fsPortrait = false;
    TextView bFsRot;
    long fsDownT = 0;
    float fsDownX, fsDownY;
    boolean fsMoved, fsMulti, fsLongShown;
    final Runnable fsLong = new Runnable() {
        public void run() {
            fsLongShown = true;
            showFsRot();
        }
    };
    final Runnable hideFsRot = new Runnable() {
        public void run() {
            if (bFsRot != null) bFsRot.setVisibility(View.GONE);
        }
    };
    LinearLayout tbL, tbR;
    boolean paraOn = true, paraDirty = false;
    int paraDp = 10, fontW = 353, tb = 69;
    ParaSpan paraSpan = null;
    boolean blink = true;
    SteadyEditText sed;
    ArrayList<SteadyEditText> steadyList = new ArrayList<SteadyEditText>();
    boolean blinkAtCreate = true;

    SharedPreferences sp;
    Handler handler = new Handler(Looper.getMainLooper());
    int cBg, cKey, cLine, cInk, cDim, cPress, cSvc, cPanel, cAcc;

    FrameLayout root, center;
    LinearLayout base, colL, colR, findPanel;
    KeyView left, right;
    PopupOverlay overlay;
    ThumbView thumb;
    EditText editor, findF, replF, target;
    ScrollView settings;
    View scrim;

    int shift = 0, layer = 0;
    boolean autoOff = false;
    long lastShift = 0, lastTouchMs = 0;
    int mS = -1, mE = -1;
    int findPos = -1;
    boolean matchCase = false;
    boolean dashAuto = true;
    boolean mono = false, dotsAuto = false;
    CheckBox cbCase;
    TextView bRepl, bAll;
    BackgroundColorSpan hl = new BackgroundColorSpan(0x66FFC107);
    String pendingOpen = null;

    final Runnable saver = new Runnable() {
        public void run() {
            saveAuto();
        }
    };

    interface IntSetter {
        void set(int v);
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("skb", MODE_PRIVATE);
        installCrashHandler();
        try {
            init();
        } catch (Throwable t) {
            showFatal(t);
            return;
        }
        String c = sp.getString("crash", null);
        if (c != null) {
            sp.edit().remove("crash").apply();
            showCrash(c);
        }
    }

    void installCrashHandler() {
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    sp.edit().putString("crash", sw.toString()).commit();
                } catch (Throwable x) {
                }
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
    }

    void showFatal(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText("Ошибка запуска. Сделайте скриншот этого экрана:\n\n" + sw.toString());
        tv.setPadding(dp(16), dp(16), dp(16), dp(16));
        tv.setTextIsSelectable(true);
        sv.addView(tv);
        setContentView(sv);
    }

    void showCrash(final String c) {
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(c);
        tv.setTextSize(11);
        tv.setPadding(dp(12), dp(12), dp(12), dp(12));
        tv.setTextIsSelectable(true);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("Прошлый запуск завершился ошибкой")
                .setView(sv)
                .setPositiveButton("Закрыть", null)
                .setNeutralButton("Копировать", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("trace", c));
                    }
                }).show();
    }

    void init() {
        if (getActionBar() != null) getActionBar().hide();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        loadPrefs();
        loadRecent();
        applyOrientation();
        initPalette();
        buildUi();
        loadAuto();
        computeDirtyAtStart();
        new File(getFilesDir(), "scratch.txt").delete();
        String curU = sp.getString("uri", null);
        if (curU != null) {
            boolean known = false;
            for (String[] r : recent) if (r[0].equals(curU)) known = true;
            if (!known) addRecent(Uri.parse(curU));
        }
        applyLayout();
        applySettings();
        updateLabels();
        editor.requestFocus();
        target = editor;
    }

    void initPalette() {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (dark) {
            cBg = 0xFF17191B; cKey = 0xFF2A2E32; cLine = 0xFF454B51; cInk = 0xFFECEBE7; cDim = 0xFF9A9890;
            cPress = 0xFF2F6B5A; cSvc = 0xFF202327; cPanel = 0xFF202327; cAcc = 0xFF6FCFB2;
        } else {
            cBg = 0xFFF2F0EC; cKey = 0xFFFFFFFF; cLine = 0xFFB8B2A8; cInk = 0xFF1C1A17; cDim = 0xFF6F6A62;
            cPress = 0xFFBFE0D4; cSvc = 0xFFE4E0D9; cPanel = 0xFFFFFDF9; cAcc = 0xFF1F6F5C;
        }
    }

    void loadPrefs() {
        kw = sp.getInt("kw", kw);
        kh = sp.getInt("kh", kh);
        gap = sp.getInt("gap", gap);
        edge = sp.getInt("edge", edge);
        vpos = sp.getInt("vpos", vpos);
        tfs = sp.getInt("tfs", tfs);
        hold = sp.getInt("hold", hold);
        autocap = sp.getBoolean("autocap", autocap);
        haptic = sp.getBoolean("haptic", haptic);
        immersive = sp.getBoolean("immersive", immersive);
        rot = sp.getInt("rot", 0);
        lastBase = sp.getString("lastBase", "note");
        paraOn = sp.getBoolean("paraOn", true);
        paraDp = sp.getInt("paraDp", 10);
        fontW = sp.getInt("fontW", 353);
        tb = sp.getInt("tb", 69);
        blink = sp.getBoolean("blink", true);
        matchCase = sp.getBoolean("mcase", false);
        dashAuto = sp.getBoolean("dash", true);
        mono = sp.getBoolean("mono", false);
        dotsAuto = sp.getBoolean("dots", false);
        saveFmt = sp.getString("fmt", "txt");
        if (sp.contains("lang")) {
            lang = sp.getInt("lang", 0);
        } else {
            lang = detectLang();
            sp.edit().putInt("lang", lang).apply();
        }
    }

    void savePrefs() {
        sp.edit().putInt("kw", kw).putInt("kh", kh).putInt("gap", gap).putInt("edge", edge)
                .putInt("vpos", vpos).putInt("tfs", tfs).putInt("hold", hold)
                .putBoolean("autocap", autocap).putBoolean("haptic", haptic)
                .putBoolean("immersive", immersive).putInt("lang", lang).putInt("rot", rot)
                .putBoolean("paraOn", paraOn).putInt("paraDp", paraDp).putInt("fontW", fontW).putInt("tb", tb).putBoolean("blink", blink).putBoolean("mcase", matchCase).putBoolean("dash", dashAuto).putBoolean("mono", mono).putBoolean("dots", dotsAuto)
                .putString("fmt", saveFmt).apply();
    }

    @Override
    public void onBackPressed() {
        if (fs) {
            exitFullscreen();
            return;
        }
        if (settings != null && settings.getVisibility() == View.VISIBLE) {
            closeSettings();
            return;
        }
        if (findPanel != null && findPanel.getVisibility() == View.VISIBLE) {
            closeFind();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (editor != null) saveAuto();
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) applyImmersive();
    }

    @SuppressWarnings("deprecation")
    void applyImmersive() {
        int f = 0;
        if (immersive || fs) {
            f = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        }
        getWindow().getDecorView().setSystemUiVisibility(f);
    }

    // ------------------------------------------------------------ UI

    TextView makeBtn(String text, final Runnable r) {
        FitText t = new FitText(this, 12f, 8f);
        t.setText(text);
        t.setTextColor(cInk);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(cSvc);
        g.setStroke(1, cLine);
        g.setCornerRadius(dp(8));
        t.setBackground(g);
        t.setPadding(dp(4), 0, dp(4), 0);
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                r.run();
            }
        });
        return t;
    }

    LinearLayout toolbar(TextView a, TextView b) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pa = new LinearLayout.LayoutParams(0, MATCH, 1f);
        pa.rightMargin = dp(4);
        row.addView(a, pa);
        row.addView(b, new LinearLayout.LayoutParams(0, MATCH, 1f));
        return row;
    }

    LinearLayout column(LinearLayout tb, KeyView kv) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(MATCH, dp(34));
        tp.bottomMargin = dp(6);
        c.addView(tb, tp);
        c.addView(kv, new LinearLayout.LayoutParams(WRAP, WRAP));
        return c;
    }

    void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(cBg);
        base = new LinearLayout(this);
        base.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(base, new FrameLayout.LayoutParams(MATCH, MATCH));

        left = new KeyView(this);
        right = new KeyView(this);

        bRecent = makeIconBtn(0, new Runnable() { public void run() { showRecentMenu(); } });
        bRot = makeBtn("↻", new Runnable() { public void run() { toggleRot(); } });
        bOpen = makeBtn("Открыть", new Runnable() { public void run() { openFile(); } });
        bFind = makeIconBtn(1, new Runnable() { public void run() { openFind(false); } });
        bFull = makeIconBtn(2, new Runnable() { public void run() { enterFullscreen(); } });
        bSave = makeIconBtn(3, new Runnable() { public void run() { showSaveMenu(); } });

        colL = new LinearLayout(this);
        colL.setOrientation(LinearLayout.VERTICAL);
        colL.addView(left, new LinearLayout.LayoutParams(WRAP, WRAP));
        colR = new LinearLayout(this);
        colR.setOrientation(LinearLayout.VERTICAL);
        colR.addView(right, new LinearLayout.LayoutParams(WRAP, WRAP));
        base.addView(colL, new LinearLayout.LayoutParams(WRAP, WRAP));

        center = new FrameLayout(this);
        base.addView(center, new LinearLayout.LayoutParams(0, MATCH, 1f));
        base.addView(colR, new LinearLayout.LayoutParams(WRAP, WRAP));

        tbL = new LinearLayout(this);
        tbL.setOrientation(LinearLayout.HORIZONTAL);
        addTb(tbL, bRecent, 1f);
        addTb(tbL, bRot, 1f);
        addTb(tbL, bOpen, 2f);
        tbR = new LinearLayout(this);
        tbR.setOrientation(LinearLayout.HORIZONTAL);
        addTb(tbR, bFind, 1f);
        addTb(tbR, bFull, 1f);
        addTb(tbR, bSave, 2f);
        root.addView(tbL, new FrameLayout.LayoutParams(dp(188), dp(34), Gravity.TOP | Gravity.START));
        root.addView(tbR, new FrameLayout.LayoutParams(dp(188), dp(34), Gravity.TOP | Gravity.END));

        buildEditor();
        buildFindPanel();

        thumb = new ThumbView(this);
        thumb.setAlpha(0f);
        center.addView(thumb, new FrameLayout.LayoutParams(dp(28), MATCH, Gravity.END));

        overlay = new PopupOverlay(this);
        root.addView(overlay, new FrameLayout.LayoutParams(MATCH, MATCH));

        bFsRot = new TextView(this);
        bFsRot.setText("↺");
        bFsRot.setTextSize(20);
        bFsRot.setTextColor(cInk);
        bFsRot.setGravity(Gravity.CENTER);
        GradientDrawable og = new GradientDrawable();
        og.setShape(GradientDrawable.OVAL);
        og.setColor(0xCC000000 | (cSvc & 0x00FFFFFF));
        og.setStroke(1, cLine);
        bFsRot.setBackground(og);
        bFsRot.setClickable(true);
        bFsRot.setVisibility(View.GONE);
        bFsRot.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toggleFsRot();
            }
        });
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(dp(40), dp(40), Gravity.TOP | Gravity.END);
        rlp.setMargins(0, dp(10), dp(10), 0);
        root.addView(bFsRot, rlp);

        buildSettings();

        base.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                positionColumns();
            }
        });
        setContentView(root);
    }

    void buildEditor() {
        blinkAtCreate = blink;
        sed = new SteadyEditText(cursorCtx());
        editor = sed;
        steadyList.add(sed);
        editor.setBackground(null);
        editor.setTextColor(cInk);
        editor.setHintTextColor(cDim);
        editor.setHint("Печатайте здесь");
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setShowSoftInputOnFocus(false);
        editor.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        editor.setVerticalScrollBarEnabled(false);
        editor.setPadding(dp(10), dp(8), dp(10), dp(8));
        center.addView(editor, new FrameLayout.LayoutParams(MATCH, MATCH));

        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                if (histOff || inUndo) return;
                long now = SystemClock.uptimeMillis();
                int kind = after > count ? 1 : (after < count ? 2 : 3);
                if (undoStack.isEmpty() || now - lastEditT > 1200 || kind != lastKind || count > 1 || after > 1) {
                    pushUndo(s.toString(), editor.getSelectionStart(), editor.getSelectionEnd());
                }
                if (!redoStack.isEmpty()) redoStack.clear();
                lastEditT = now;
                lastKind = kind;
            }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) {
                if (!histOff) dirty = true;
                handler.removeCallbacks(saver);
                handler.postDelayed(saver, 1000);
                if (paraOn && paraDp > 0 && paraSpan != null && e.length() > 0 && e.getSpanStart(paraSpan) < 0) {
                    e.setSpan(paraSpan, 0, e.length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);
                }
                refreshKeys();
            }
        });
        editor.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            public void onFocusChange(View v, boolean f) {
                if (f) { target = editor; findPos = -1; }
                refreshKeys();
            }
        });
        editor.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (fs) fsTouch(e);
                if (a == MotionEvent.ACTION_MOVE || a == MotionEvent.ACTION_UP) lastTouchMs = System.currentTimeMillis();
                if (a == MotionEvent.ACTION_UP) {
                    autoOff = false;
                    handler.postDelayed(new Runnable() { public void run() { refreshKeys(); } }, 80);
                }
                return false;
            }
        });
        editor.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            public void onScrollChange(View v, int sx, int sy, int ox, int oy) {
                if (System.currentTimeMillis() - lastTouchMs < 2500 && thumb.maxScroll() > 0) thumb.show();
                else thumb.invalidate();
            }
        });

        ActionMode.Callback cb = new ActionMode.Callback() {
            public boolean onCreateActionMode(ActionMode m, Menu menu) {
                menu.add(0, 903, 2, t("Отменить", "Undo"));
                menu.add(0, 904, 3, t("Повторить", "Redo"));
                menu.add(0, 905, 20, t("Выделить до начала", "Select to start"));
                menu.add(0, 906, 21, t("Выделить до конца", "Select to end"));
                menu.add(0, 901, 100, t("Найти", "Find"));
                menu.add(0, 902, 101, t("Заменить", "Replace"));
                return true;
            }
            public boolean onPrepareActionMode(ActionMode m, Menu menu) {
                boolean changed = false;
                for (int i = menu.size() - 1; i >= 0; i--) {
                    if (i >= menu.size()) continue;
                    int id = menu.getItem(i).getItemId();
                    if (id != android.R.id.cut && id != android.R.id.copy && id != android.R.id.paste
                            && id != android.R.id.pasteAsPlainText && id != android.R.id.selectAll
                            && id != 901 && id != 902 && id != 903 && id != 904 && id != 905 && id != 906) {
                        menu.removeItem(id);
                        changed = true;
                    }
                }
                MenuItem un = menu.findItem(903);
                if (un != null) un.setVisible(!undoStack.isEmpty());
                MenuItem re = menu.findItem(904);
                if (re != null) re.setVisible(!redoStack.isEmpty());
                int selA = Math.min(editor.getSelectionStart(), editor.getSelectionEnd());
                int selB = Math.max(editor.getSelectionStart(), editor.getSelectionEnd());
                MenuItem ts = menu.findItem(905);
                if (ts != null) ts.setVisible(selA > 0);
                MenuItem te = menu.findItem(906);
                if (te != null) te.setVisible(selB >= 0 && selB < editor.getText().length());
                return true;
            }
            public boolean onActionItemClicked(ActionMode m, MenuItem it) {
                if (it.getItemId() == 905 || it.getItemId() == 906) {
                    int a = Math.min(editor.getSelectionStart(), editor.getSelectionEnd());
                    int b = Math.max(editor.getSelectionStart(), editor.getSelectionEnd());
                    int n = editor.getText().length();
                    if (it.getItemId() == 905) {
                        if (b > 0) editor.setSelection(0, b);
                    } else {
                        if (a < n) editor.setSelection(a, n);
                    }
                    return true;
                }
                if (it.getItemId() == 903) {
                    undo();
                    m.finish();
                    return true;
                }
                if (it.getItemId() == 904) {
                    redo();
                    m.finish();
                    return true;
                }
                if (it.getItemId() == 901 || it.getItemId() == 902) {
                    openFind(it.getItemId() == 902);
                    m.finish();
                    return true;
                }
                return false;
            }
            public void onDestroyActionMode(ActionMode m) { }
        };
        editor.setCustomSelectionActionModeCallback(cb);
        editor.setCustomInsertionActionModeCallback(cb);
    }

    EditText smallField(String hint) {
        final SteadyEditText f = new SteadyEditText(cursorCtx());
        steadyList.add(f);
        f.setHint(hint);
        f.setSingleLine(true);
        f.setMinHeight(dp(40));
        f.setPadding(dp(8), dp(4), dp(8), dp(4));
        f.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        f.setTextColor(cInk);
        f.setHintTextColor(cDim);
        f.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        f.setShowSoftInputOnFocus(false);
        f.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        f.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            public void onFocusChange(View v, boolean has) {
                if (has) target = f;
            }
        });
        return f;
    }

    void buildFindPanel() {
        findPanel = new LinearLayout(this);
        findPanel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(cPanel);
        g.setStroke(1, cLine);
        g.setCornerRadius(dp(10));
        findPanel.setBackground(g);
        findPanel.setPadding(dp(8), dp(6), dp(8), dp(6));
        findF = smallField("Найти");
        replF = smallField("Заменить на");
        findPanel.addView(findF, new LinearLayout.LayoutParams(MATCH, WRAP));
        findPanel.addView(replF, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"◀", "▶", t("Заменить", "Replace"), t("Все", "All"), "✕"};
        float[] ws = {1f, 1f, 2.4f, 1.4f, 1f};
        Runnable[] acts = {
                new Runnable() { public void run() { findNext(false); } },
                new Runnable() { public void run() { findNext(true); } },
                new Runnable() { public void run() { replaceCurrent(); } },
                new Runnable() { public void run() { replaceAll(); } },
                new Runnable() { public void run() { closeFind(); } }
        };
        for (int i = 0; i < names.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), ws[i]);
            lp.rightMargin = dp(3);
            TextView fb = makeBtn(names[i], acts[i]);
            if (i == 2) bRepl = fb;
            if (i == 3) bAll = fb;
            row.addView(fb, lp);
        }
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(MATCH, WRAP);
        rp.topMargin = dp(4);
        findPanel.addView(row, rp);

        cbCase = new CheckBox(this);
        cbCase.setText("Учитывать регистр");
        cbCase.setTextColor(cInk);
        cbCase.setTextSize(13);
        cbCase.setChecked(matchCase);
        cbCase.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton bt, boolean c) {
                matchCase = c;
                savePrefs();
            }
        });
        findPanel.addView(cbCase, new LinearLayout.LayoutParams(MATCH, WRAP));

        findPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM);
        lp.setMargins(dp(6), 0, dp(6), dp(6));
        center.addView(findPanel, lp);
    }

    void placeFindPanel(boolean bottom) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) findPanel.getLayoutParams();
        int gr = bottom ? Gravity.BOTTOM : Gravity.TOP;
        if (lp.gravity != gr) {
            lp.gravity = gr;
            lp.setMargins(dp(6), bottom ? 0 : dp(6), dp(6), bottom ? dp(6) : 0);
            findPanel.setLayoutParams(lp);
        }
    }

    void addSeek(LinearLayout parent, final String name, final int min, int max, int cur, final IntSetter s) {
        final TextView lab = new TextView(this);
        lab.setTextColor(cInk);
        lab.setTextSize(14);
        lab.setText(name + ": " + cur);
        parent.addView(lab, new LinearLayout.LayoutParams(MATCH, WRAP));
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(cur - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int p, boolean fromUser) {
                int v = min + p;
                lab.setText(name + ": " + v);
                if (fromUser) {
                    s.set(v);
                    applySettings();
                    savePrefs();
                }
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) {
                if (paraDirty) {
                    paraDirty = false;
                    applyParaSpacing();
                }
            }
        });
        parent.addView(sb, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    CheckBox addCheck(LinearLayout parent, String name, boolean cur, final CompoundButton.OnCheckedChangeListener l) {
        CheckBox c = new CheckBox(this);
        c.setText(name);
        c.setTextColor(cInk);
        c.setChecked(cur);
        c.setOnCheckedChangeListener(l);
        parent.addView(c, new LinearLayout.LayoutParams(MATCH, WRAP));
        return c;
    }

    void buildSettings() {
        settings = new ScrollView(this);
        GradientDrawable g = new GradientDrawable();
        g.setColor(cPanel);
        g.setStroke(1, cLine);
        g.setCornerRadius(dp(12));
        settings.setBackground(g);
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(14), dp(10), dp(14), dp(12));
        settings.addView(p);

        addSeek(p, t("Ширина клавиш", "Key width"), 28, 90, kw, new IntSetter() { public void set(int v) { kw = v; } });
        addSeek(p, t("Высота клавиш", "Key height"), 28, 90, kh, new IntSetter() { public void set(int v) { kh = v; } });
        addSeek(p, t("Зазор", "Key gap"), 1, 10, gap, new IntSetter() { public void set(int v) { gap = v; } });
        addSeek(p, t("Отступ от края", "Edge margin"), 0, 40, edge, new IntSetter() { public void set(int v) { edge = v; } });
        addSeek(p, t("Положение по высоте, %", "Vertical position, %"), 0, 100, vpos, new IntSetter() { public void set(int v) { vpos = v; } });
        addSeek(p, t("Шрифт в окне", "Editor font size"), 14, 40, tfs, new IntSetter() { public void set(int v) { tfs = v; } });
        addSeek(p, t("Насыщенность шрифта (400 = обычный)", "Font weight (400 = normal)"), 200, 700, fontW, new IntSetter() { public void set(int v) { fontW = v; } });
        addSeek(p, t("Яркость текста, %", "Text brightness, %"), 30, 100, tb, new IntSetter() { public void set(int v) { tb = v; } });
        addSeek(p, t("Отступ между абзацами, dp", "Paragraph spacing, dp"), 0, 24, paraDp, new IntSetter() { public void set(int v) { paraDp = v; paraDirty = true; } });
        addSeek(p, t("Долгий тап, мс", "Long press, ms"), 200, 900, hold, new IntSetter() { public void set(int v) { hold = v; } });

        addCheck(p, t("Увеличенный отступ между абзацами", "Extra paragraph spacing"), paraOn, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { paraOn = c; savePrefs(); applyParaSpacing(); }
        });
        addCheck(p, t("Мигающий курсор", "Blinking cursor"), blink, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { blink = c; savePrefs(); cursorModeChanged(); }
        });
        addCheck(p, t("«--» превращать в тире «—»", "Turn «--» into a dash «—»"), dashAuto, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { dashAuto = c; savePrefs(); }
        });
        addCheck(p, t("Моноширинный шрифт", "Monospaced font"), mono, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { mono = c; savePrefs(); applySettings(); }
        });
        addCheck(p, t("Три точки подряд заменять на «…»", "Replace three dots with «…»"), dotsAuto, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { dotsAuto = c; savePrefs(); }
        });
        addCheck(p, t("Заглавная в начале предложения", "Capitalize start of sentence"), autocap, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { autocap = c; savePrefs(); refreshKeys(); }
        });
        addCheck(p, t("Тактильный отклик", "Haptic feedback"), haptic, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { haptic = c; savePrefs(); }
        });
        addCheck(p, t("Скрывать панель навигации", "Hide navigation bar"), immersive, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean c) { immersive = c; savePrefs(); applyImmersive(); }
        });

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(MATCH, dp(40));
        bp.topMargin = dp(8);
        p.addView(makeBtn(t("Сохранить как…", "Save as…"), new Runnable() { public void run() { saveAs("txt"); } }), bp);
        LinearLayout.LayoutParams bpr = new LinearLayout.LayoutParams(MATCH, dp(40));
        bpr.topMargin = dp(6);
        p.addView(makeBtn(t("Сбросить настройки", "Reset settings"), new Runnable() { public void run() { confirmReset(); } }), bpr);
        LinearLayout.LayoutParams bp2 = new LinearLayout.LayoutParams(MATCH, dp(40));
        bp2.topMargin = dp(6);
        p.addView(makeBtn(t("Очистить текст", "Clear text"), new Runnable() { public void run() { confirmClear(); } }), bp2);
        LinearLayout.LayoutParams bp3 = new LinearLayout.LayoutParams(MATCH, dp(40));
        bp3.topMargin = dp(6);
        p.addView(makeBtn(t("Закрыть", "Close"), new Runnable() { public void run() { closeSettings(); } }), bp3);

        scrim = new View(this);
        scrim.setVisibility(View.GONE);
        scrim.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) closeSettings();
                return true;
            }
        });
        root.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));
        settings.setVisibility(View.GONE);
        root.addView(settings, new FrameLayout.LayoutParams(dp(340), MATCH, Gravity.CENTER));
    }

    void toggleSettings() {
        if (settings.getVisibility() == View.VISIBLE) {
            closeSettings();
        } else {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) settings.getLayoutParams();
            lp.width = Math.min(dp(340), root.getWidth() - dp(24));
            lp.height = Math.max(dp(120), root.getHeight() - dp(24));
            lp.gravity = Gravity.CENTER;
            settings.setLayoutParams(lp);
            scrim.setVisibility(View.VISIBLE);
            settings.setVisibility(View.VISIBLE);
        }
    }

    void closeSettings() {
        settings.setVisibility(View.GONE);
        scrim.setVisibility(View.GONE);
    }

    void applyLayout() {
        left.rows = layer == 1 ? LEFT_SYM : (layer == 2 ? LEFT_SYM2 : (lang == 0 ? LEFT_MAIN : LEFT_EN));
        right.rows = layer == 1 ? RIGHT_SYM : (layer == 2 ? RIGHT_SYM2 : (lang == 0 ? RIGHT_MAIN : RIGHT_EN));
        left.rebuild();
        right.rebuild();
        left.requestLayout();
        right.requestLayout();
        refreshKeys();
    }

    void applySettings() {
        editor.setTextSize(TypedValue.COMPLEX_UNIT_SP, tfs);
        editor.setTypeface(Typeface.create(mono ? Typeface.MONOSPACE : Typeface.DEFAULT, fontW, false));
        editor.setTextColor(blend(cBg, cInk, tb));
        applyCursor();
        LinearLayout.LayoutParams pl = (LinearLayout.LayoutParams) colL.getLayoutParams();
        pl.leftMargin = dp(edge);
        colL.setLayoutParams(pl);
        LinearLayout.LayoutParams pr = (LinearLayout.LayoutParams) colR.getLayoutParams();
        pr.rightMargin = dp(edge);
        colR.setLayoutParams(pr);
        int halfW = 6 * dp(kw) + 5 * dp(gap);
        FrameLayout.LayoutParams tl = (FrameLayout.LayoutParams) tbL.getLayoutParams();
        tl.width = halfW;
        tl.leftMargin = dp(edge);
        tl.topMargin = dp(4);
        tbL.setLayoutParams(tl);
        FrameLayout.LayoutParams tr = (FrameLayout.LayoutParams) tbR.getLayoutParams();
        tr.width = halfW;
        tr.rightMargin = dp(edge);
        tr.topMargin = dp(4);
        tbR.setLayoutParams(tr);
        left.rebuild();
        right.rebuild();
        left.requestLayout();
        right.requestLayout();
        positionColumns();
        applyImmersive();
        refreshKeys();
    }

    void positionColumns() {
        if (base == null || colL == null || fs) return;
        int bar = dp(44);
        int free = base.getHeight() - colL.getHeight() - bar;
        if (free < 0) free = 0;
        int top = bar + free * vpos / 100;
        LinearLayout.LayoutParams pl = (LinearLayout.LayoutParams) colL.getLayoutParams();
        LinearLayout.LayoutParams pr = (LinearLayout.LayoutParams) colR.getLayoutParams();
        if (pl.topMargin != top || pr.topMargin != top) {
            pl.topMargin = top;
            pr.topMargin = top;
            colL.setLayoutParams(pl);
            colR.setLayoutParams(pr);
        }
    }

    void refreshKeys() {
        if (left != null) left.invalidate();
        if (right != null) right.invalidate();
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    int blend(int bg, int fg, int pct) {
        int r = (Color.red(bg) * (100 - pct) + Color.red(fg) * pct) / 100;
        int g = (Color.green(bg) * (100 - pct) + Color.green(fg) * pct) / 100;
        int b = (Color.blue(bg) * (100 - pct) + Color.blue(fg) * pct) / 100;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    android.content.Context cursorCtx() {
        if (blink) return this;
        int id = getResources().getIdentifier("SteadyCursor", "style", getPackageName());
        return id != 0 ? new ContextThemeWrapper(this, id) : this;
    }

    void applyCursor() {
        for (SteadyEditText f : steadyList) {
            f.steady = !blink;
            f.invalidate();
        }
    }

    void cursorModeChanged() {
        if (blink != blinkAtCreate) {
            saveAuto();
            recreate();
        }
    }

    String t(String ru, String en) {
        return lang == 1 ? en : ru;
    }

    void addTb(LinearLayout row, View v, float w) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, MATCH, w);
        lp.rightMargin = dp(4);
        row.addView(v, lp);
    }

    int detectLang() {
        boolean ru = false, en = false;
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            List<InputMethodInfo> list = imm.getEnabledInputMethodList();
            for (InputMethodInfo info : list) {
                List<InputMethodSubtype> subs = imm.getEnabledInputMethodSubtypeList(info, true);
                for (InputMethodSubtype st : subs) {
                    String loc = st.getLanguageTag();
                    if (loc == null || loc.length() == 0) loc = st.getLocale();
                    if (loc == null) continue;
                    loc = loc.toLowerCase();
                    if (loc.startsWith("ru")) ru = true;
                    if (loc.startsWith("en")) en = true;
                }
            }
        } catch (Throwable x) {
        }
        if (ru) return 0;
        if (en) return 1;
        return java.util.Locale.getDefault().getLanguage().equals("en") ? 1 : 0;
    }

    void toggleLang() {
        lang = 1 - lang;
        savePrefs();
        applyLayout();
        updateLabels();
        rebuildSettings();
    }

    void confirmReset() {
        new AlertDialog.Builder(this)
                .setMessage(t("Вернуть все настройки к значениям по умолчанию? Язык, поворот экрана и сам текст не изменятся.",
                        "Reset all settings to their defaults? Language, screen rotation and your text will not change."))
                .setPositiveButton(t("Сбросить", "Reset"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { resetSettings(); }
                })
                .setNegativeButton(t("Отмена", "Cancel"), null).show();
    }

    void resetSettings() {
        kw = 28; kh = 46; gap = 4; edge = 8; vpos = 50; tfs = 14; hold = 200;
        fontW = 353; tb = 69; paraOn = true; paraDp = 10;
        autocap = true; haptic = true; immersive = false; blink = true; matchCase = false; dashAuto = true; mono = false; dotsAuto = false;
        savePrefs();
        applyParaSpacing();
        applySettings();
        if (cbCase != null) cbCase.setChecked(false);
        rebuildSettings();
        toggleSettings();
        cursorModeChanged();
    }

    void rebuildSettings() {
        if (settings != null) root.removeView(settings);
        if (scrim != null) root.removeView(scrim);
        buildSettings();
    }

    void toggleRot() {
        rot = 1 - rot;
        savePrefs();
        applyOrientation();
    }

    void applyOrientation() {
        setRequestedOrientation(rot == 0 ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE);
    }

    void updateLabels() {
        bOpen.setText(t("Открыть", "Open"));
        bFind.setContentDescription(t("Найти", "Find"));
        bFull.setContentDescription(t("Полноэкранный просмотр", "Fullscreen view"));
        bRecent.setContentDescription(t("Недавние файлы", "Recent files"));
        bSave.setContentDescription(t("Сохранить", "Save"));
        editor.setHint(t("Печатайте здесь", "Type here"));
        findF.setHint(t("Найти", "Find"));
        replF.setHint(t("Заменить на", "Replace with"));
        if (cbCase != null) cbCase.setText(t("Учитывать регистр", "Match case"));
        if (bRepl != null) bRepl.setText(t("Заменить", "Replace"));
        if (bAll != null) bAll.setText(t("Все", "All"));
    }

    void showSaveMenu() {
        PopupMenu pm = new PopupMenu(this, bSave);
        Menu m = pm.getMenu();
        m.add(0, 1, 0, t("Сохранить", "Save"));
        m.add(0, 2, 1, t("Сохранить как txt…", "Save as txt…"));
        m.add(0, 3, 2, t("Сохранить как md…", "Save as md…"));
        m.add(0, 4, 3, t("Сохранить как html…", "Save as html…"));
        m.add(0, 5, 4, t("Поделиться…", "Share…"));
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem it) {
                switch (it.getItemId()) {
                    case 1: save(); break;
                    case 2: saveAs("txt"); break;
                    case 3: saveAs("md"); break;
                    case 4: saveAs("html"); break;
                    case 5: share(); break;
                }
                return true;
            }
        });
        pm.show();
    }

    static class ParaSpan implements LineHeightSpan {
        final int extra;

        ParaSpan(int e) {
            extra = e;
        }

        public void chooseHeight(CharSequence text, int start, int end, int spanstartv, int lineHeight,
                                 Paint.FontMetricsInt fm) {
            if (end > start && end <= text.length() && text.charAt(end - 1) == '\n') {
                fm.descent += extra;
                fm.bottom += extra;
            }
        }
    }

    void setEditorText(CharSequence src) {
        SpannableStringBuilder sb = new SpannableStringBuilder(src);
        paraSpan = null;
        if (paraOn && paraDp > 0) {
            paraSpan = new ParaSpan(dp(paraDp));
            sb.setSpan(paraSpan, 0, sb.length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        }
        editor.setText(sb);
    }

    void applyParaSpacing() {
        int a = Math.max(0, editor.getSelectionStart()), b = Math.max(0, editor.getSelectionEnd());
        int sy = editor.getScrollY();
        String cur = editor.getText().toString();
        mS = -1;
        mE = -1;
        histOff = true;
        setEditorText(cur);
        histOff = false;
        int n = editor.getText().length();
        editor.setSelection(Math.min(a, n), Math.min(b, n));
        editor.scrollTo(0, sy);
    }

    // ------------------------------------------------------------ text operations

    void insert(String s) {
        autoOff = false;
        EditText t = target != null ? target : editor;
        Editable e = t.getText();
        int a = Math.max(0, t.getSelectionStart()), b = Math.max(0, t.getSelectionEnd());
        int s0 = Math.min(a, b), e0 = Math.max(a, b);
        e.replace(s0, e0, s);
        t.setSelection(Math.min(e.length(), s0 + s.length()));
    }

    void backspace() {
        autoOff = false;
        EditText t = target != null ? target : editor;
        Editable e = t.getText();
        int a = Math.max(0, t.getSelectionStart()), b = Math.max(0, t.getSelectionEnd());
        int s0 = Math.min(a, b), e0 = Math.max(a, b);
        if (s0 != e0) {
            e.delete(s0, e0);
        } else if (s0 > 0) {
            int n = 1;
            if (s0 > 1 && Character.isLowSurrogate(e.charAt(s0 - 1)) && Character.isHighSurrogate(e.charAt(s0 - 2))) n = 2;
            e.delete(s0 - n, s0);
        }
    }

    boolean dotsMerge() {
        EditText t = target;
        if (t != editor) return false;
        int a = t.getSelectionStart(), b = t.getSelectionEnd();
        if (a != b || a < 2) return false;
        Editable e = t.getText();
        if (e.charAt(a - 1) != '.' || e.charAt(a - 2) != '.') return false;
        if (a >= 3 && e.charAt(a - 3) == '.') return false;
        e.replace(a - 2, a, "…");
        t.setSelection(a - 1);
        return true;
    }

    boolean dashMerge() {
        EditText t = target;
        if (t != editor) return false;
        int a = t.getSelectionStart(), b = t.getSelectionEnd();
        if (a != b || a < 1) return false;
        Editable e = t.getText();
        if (e.charAt(a - 1) != '-') return false;
        e.replace(a - 1, a, "—");
        t.setSelection(a);
        return true;
    }

    static boolean isOpener(char c) {
        return c == '"' || c == '«' || c == '„' || c == '“' || c == '‘' || c == '\'' || c == '(' || c == '[' || c == '{';
    }

    static boolean isCloser(char c) {
        return c == '"' || c == '»' || c == '”' || c == '’' || c == '\'' || c == ')' || c == ']' || c == '}';
    }

    boolean sentenceStart() {
        if (editor == null || target != editor) return false;
        CharSequence c = editor.getText();
        int p = Math.min(editor.getSelectionStart(), editor.getSelectionEnd());
        int i = p - 1;
        while (i >= 0 && isOpener(c.charAt(i))) i--;
        if (i < 0) return true;
        char ch = c.charAt(i);
        if (ch == '\n') return true;
        if (Character.isWhitespace(ch)) {
            int j = i;
            while (j >= 0 && Character.isWhitespace(c.charAt(j)) && c.charAt(j) != '\n') j--;
            if (j < 0) return true;
            if (c.charAt(j) == '\n') return true;
            while (j >= 0 && isCloser(c.charAt(j))) j--;
            if (j < 0) return true;
            char q = c.charAt(j);
            if (q == '.' || q == '!' || q == '?' || q == '\n') return true;
        }
        return false;
    }

    boolean isUp() {
        return shift > 0 || (autocap && !autoOff && sentenceStart());
    }

    void doShift() {
        long n = System.currentTimeMillis();
        if (n - lastShift < 350) {
            shift = 2;
            autoOff = false;
        } else if (shift != 0) {
            shift = 0;
        } else if (autoOff) {
            autoOff = false;
        } else if (autocap && sentenceStart()) {
            autoOff = true;
        } else {
            shift = 1;
        }
        lastShift = n;
        refreshKeys();
    }

    // ------------------------------------------------------------ key presses

    class Key {
        String id;
        int span = 1;
        int down = 0;
        RectF r = new RectF();
    }

    class Press {
        Key key;
        KeyView view;
        boolean popup, deferred, flushed;
        int endPos = -1;
        String ch;
        Runnable lp, rep;
    }

    static boolean isSvc(String id) {
        return id.equals("SHIFT") || id.equals("SYM") || id.equals("ABC") || id.equals("GEAR")
                || id.equals("SPACE") || id.equals("BKSP") || id.equals("ENTER") || id.equals("LANG") || id.equals("PAGE");
    }

    void feedback(View v, int type) {
        if (haptic) v.performHapticFeedback(type);
    }

    void pressDown(final Press p) {
        String id = p.key.id;
        feedback(p.view, HapticFeedbackConstants.KEYBOARD_TAP);
        if (id.equals("SHIFT")) { doShift(); return; }
        if (id.equals("SYM") || id.equals("ABC")) {
            layer = id.equals("SYM") ? 1 : 0;
            applyLayout();
            return;
        }
        if (id.equals("GEAR")) { toggleSettings(); return; }
        if (id.equals("LANG")) { toggleLang(); return; }
        if (id.equals("PAGE")) { layer = (layer == 1) ? 2 : 1; applyLayout(); return; }
        if (id.equals("BKSP")) {
            backspace();
            p.rep = new Runnable() {
                public void run() {
                    backspace();
                    handler.postDelayed(this, 55);
                }
            };
            handler.postDelayed(p.rep, 420);
            return;
        }
        if (id.equals("ENTER")) {
            if (target == editor) insert("\n");
            else findNext(true);
            return;
        }
        if (id.equals("SPACE")) { insert(" "); return; }

        String ch = id;
        boolean letter = ch.length() == 1 && Character.isLetter(ch.charAt(0));
        if (letter) {
            if (isUp()) ch = ch.toUpperCase();
            if (shift == 1) shift = 0;
        }
        if (ch.equals("-") && dashAuto && dashMerge()) {
            refreshKeys();
            return;
        }
        if (ch.equals(".") && dotsAuto && dotsMerge()) {
            refreshKeys();
            return;
        }
        insert(ch);
        p.ch = ch;
        p.endPos = target.getSelectionStart();
        refreshKeys();

        if (id.equals("е")) {
            p.lp = new Runnable() {
                public void run() {
                    p.lp = null;
                    EditText t = target;
                    if (t.getSelectionStart() == p.endPos && t.getSelectionEnd() == p.endPos && p.endPos > 0) {
                        Editable e = t.getText();
                        if (e.charAt(p.endPos - 1) == p.ch.charAt(0)) {
                            e.replace(p.endPos - 1, p.endPos, p.ch.equals("Е") ? "Ё" : "ё");
                            t.setSelection(p.endPos);
                            feedback(p.view, HapticFeedbackConstants.LONG_PRESS);
                        }
                    }
                }
            };
            handler.postDelayed(p.lp, hold);
        } else if (DIGITS.containsKey(id)) {
            final String dg = DIGITS.get(id);
            p.lp = new Runnable() {
                public void run() {
                    p.lp = null;
                    EditText t = target;
                    if (t.getSelectionStart() == p.endPos && t.getSelectionEnd() == p.endPos && p.endPos > 0) {
                        Editable e = t.getText();
                        if (e.charAt(p.endPos - 1) == p.ch.charAt(0)) {
                            e.replace(p.endPos - 1, p.endPos, dg);
                            t.setSelection(p.endPos);
                            feedback(p.view, HapticFeedbackConstants.LONG_PRESS);
                        }
                    }
                }
            };
            handler.postDelayed(p.lp, hold);
        } else if (id.equals(".")) {
            p.lp = new Runnable() {
                public void run() {
                    p.lp = null;
                    if (target.getSelectionStart() == p.endPos) {
                        p.popup = true;
                        int[] loc = new int[2];
                        p.view.getLocationOnScreen(loc);
                        RectF a = new RectF(p.key.r);
                        a.offset(loc[0], loc[1]);
                        overlay.show(POP, a);
                        feedback(p.view, HapticFeedbackConstants.LONG_PRESS);
                    }
                }
            };
            handler.postDelayed(p.lp, hold);
        }
    }

    void pressUp(Press p) {
        if (p.lp != null) handler.removeCallbacks(p.lp);
        if (p.rep != null) handler.removeCallbacks(p.rep);
        if (p.popup) {
            p.popup = false;
            String sel = overlay.hide();
            EditText t = target;
            if (sel != null && p.endPos > 0 && t.getSelectionStart() == p.endPos
                    && t.getText().charAt(p.endPos - 1) == '.') {
                t.getText().replace(p.endPos - 1, p.endPos, sel);
                t.setSelection(p.endPos - 1 + sel.length());
            }
        }
    }

    // ------------------------------------------------------------ views

    class KeyView extends View {
        String[] rows = LEFT_MAIN;
        ArrayList<Key> keys = new ArrayList<Key>();
        HashMap<Integer, Press> presses = new HashMap<Integer, Press>();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path = new Path();

        KeyView(android.content.Context c) {
            super(c);
        }

        void rebuild() {
            keys.clear();
            float kwp = dp(kw), khp = dp(kh), g = dp(gap);
            for (int r = 0; r < rows.length; r++) {
                float x = 0;
                String[] toks = rows[r].split(" ");
                for (String t : toks) {
                    int span = 1;
                    int i = t.indexOf('*');
                    if (i > 0) {
                        span = Integer.parseInt(t.substring(i + 1));
                        t = t.substring(0, i);
                    }
                    Key k = new Key();
                    k.id = t;
                    k.span = span;
                    float w = span * kwp + (span - 1) * g;
                    float top = r * (khp + g);
                    k.r.set(x, top, x + w, top + khp);
                    x += w + g;
                    keys.add(k);
                }
            }
            invalidate();
        }

        @Override
        protected void onMeasure(int wm, int hm) {
            float w = 6 * dp(kw) + 5 * dp(gap);
            float h = 4 * dp(kh) + 3 * dp(gap);
            setMeasuredDimension((int) Math.ceil(w), (int) Math.ceil(h));
        }

        Key hit(float x, float y) {
            Key best = null;
            float bd = Float.MAX_VALUE;
            for (Key k : keys) {
                float dx = Math.max(Math.max(k.r.left - x, 0), x - k.r.right);
                float dy = Math.max(Math.max(k.r.top - y, 0), y - k.r.bottom);
                float d = (float) Math.hypot(dx, dy);
                if (d < bd) { bd = d; best = k; }
            }
            return bd <= dp(gap + 8) ? best : null;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (fs) return true;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex();
                int id = e.getPointerId(i);
                Key k = hit(e.getX(i), e.getY(i));
                if (k != null) {
                    Press pr = new Press();
                    pr.key = k;
                    pr.view = this;
                    presses.put(id, pr);
                    k.down++;
                    pressDown(pr);
                    invalidate();
                }
                return true;
            }
            if (a == MotionEvent.ACTION_MOVE) {
                int[] loc = new int[2];
                getLocationOnScreen(loc);
                for (int i = 0; i < e.getPointerCount(); i++) {
                    Press pr = presses.get(e.getPointerId(i));
                    if (pr != null && pr.popup) overlay.hover(e.getX(i) + loc[0], e.getY(i) + loc[1]);
                }
                return true;
            }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
                int i = e.getActionIndex();
                Press pr = presses.remove(e.getPointerId(i));
                if (pr != null) {
                    pr.key.down = Math.max(0, pr.key.down - 1);
                    pressUp(pr);
                }
                invalidate();
                return true;
            }
            if (a == MotionEvent.ACTION_CANCEL) {
                for (Map.Entry<Integer, Press> en : presses.entrySet()) {
                    en.getValue().key.down = 0;
                    pressUp(en.getValue());
                }
                presses.clear();
                invalidate();
                return true;
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            float rad = dp(8);
            boolean up = isUp();
            float base = Math.min(dp(kw), dp(kh)) * 0.5f;
            for (Key k : keys) {
                boolean svc = isSvc(k.id);
                boolean shiftOn = k.id.equals("SHIFT") && shift > 0;
                p.setStyle(Paint.Style.FILL);
                p.setColor(shiftOn ? cAcc : (k.down > 0 ? cPress : (svc ? cSvc : cKey)));
                c.drawRoundRect(k.r, rad, rad, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, dp(1)));
                p.setColor(cLine);
                c.drawRoundRect(k.r, rad, rad, p);

                int ink = shiftOn ? cBg : (svc ? cDim : cInk);
                if (k.id.equals("SHIFT") || k.id.equals("BKSP") || k.id.equals("ENTER") || k.id.equals("GEAR")) {
                    drawIcon(c, k, ink);
                    continue;
                }
                String label;
                if (k.id.equals("SPACE")) label = lang == 1 ? "space" : "пробел";
                else if (k.id.equals("SYM")) label = "?123";
                else if (k.id.equals("ABC")) label = lang == 1 ? "abc" : "абв";
                else if (k.id.equals("LANG")) label = lang == 0 ? "RU" : "EN";
                else if (k.id.equals("PAGE")) label = layer == 2 ? "2/2" : "1/2";
                else label = (up && k.id.length() == 1 && Character.isLetter(k.id.charAt(0))) ? k.id.toUpperCase() : k.id;
                p.setStyle(Paint.Style.FILL);
                p.setColor(ink);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(label.length() > 1 ? (k.id.equals("LANG") ? base * 0.82f : base * 0.7f) : base);
                p.setTextScaleX(k.id.equals("LANG") ? 0.85f : 1f);
                float y = k.r.centerY() - (p.descent() + p.ascent()) / 2f;
                c.drawText(label, k.r.centerX(), y, p);
                String hint = k.id.equals("е") ? (up ? "Ё" : "ё") : DIGITS.get(k.id);
                if (hint != null) {
                    p.setColor(cDim);
                    p.setTextSize(base * 0.55f);
                    p.setTextAlign(Paint.Align.RIGHT);
                    c.drawText(hint, k.r.right - dp(4), k.r.top + base * 0.6f, p);
                }
            }
        }

        void drawIcon(Canvas c, Key k, int ink) {
            float cx = k.r.centerX(), cy = k.r.centerY();
            float s = Math.min(k.r.width(), k.r.height()) * 0.26f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.8f));
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(ink);
            path.reset();
            if (k.id.equals("SHIFT")) {
                path.moveTo(cx, cy - s);
                path.lineTo(cx + s, cy);
                path.lineTo(cx + s * 0.45f, cy);
                path.lineTo(cx + s * 0.45f, cy + s);
                path.lineTo(cx - s * 0.45f, cy + s);
                path.lineTo(cx - s * 0.45f, cy);
                path.lineTo(cx - s, cy);
                path.close();
                if (shift == 2) p.setStyle(Paint.Style.FILL_AND_STROKE);
                c.drawPath(path, p);
            } else if (k.id.equals("BKSP")) {
                path.moveTo(cx - s * 1.2f, cy);
                path.lineTo(cx - s * 0.5f, cy - s * 0.8f);
                path.lineTo(cx + s * 1.1f, cy - s * 0.8f);
                path.lineTo(cx + s * 1.1f, cy + s * 0.8f);
                path.lineTo(cx - s * 0.5f, cy + s * 0.8f);
                path.close();
                c.drawPath(path, p);
                c.drawLine(cx - s * 0.1f, cy - s * 0.35f, cx + s * 0.6f, cy + s * 0.35f, p);
                c.drawLine(cx - s * 0.1f, cy + s * 0.35f, cx + s * 0.6f, cy - s * 0.35f, p);
            } else if (k.id.equals("ENTER")) {
                path.moveTo(cx + s, cy - s * 0.9f);
                path.lineTo(cx + s, cy + s * 0.3f);
                path.lineTo(cx - s, cy + s * 0.3f);
                c.drawPath(path, p);
                c.drawLine(cx - s, cy + s * 0.3f, cx - s * 0.35f, cy - s * 0.3f, p);
                c.drawLine(cx - s, cy + s * 0.3f, cx - s * 0.35f, cy + s * 0.9f, p);
            } else {
                c.drawCircle(cx, cy, s * 0.55f, p);
                c.drawCircle(cx, cy, s * 0.2f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                    c.drawLine(cx + ca * s * 0.75f, cy + sa * s * 0.75f, cx + ca * s * 1.05f, cy + sa * s * 1.05f, p);
                }
            }
        }
    }

    class PopupOverlay extends View {
        String[] items = POP;
        RectF anchor = new RectF();
        RectF box = new RectF();
        boolean on = false;
        int hi = -1;
        int cols = 5;
        float cell, g, pad;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        PopupOverlay(android.content.Context c) {
            super(c);
        }

        void layoutBox() {
            cell = Math.max(dp(kw), dp(38));
            g = dp(3);
            pad = dp(6);
            int rows = (items.length + cols - 1) / cols;
            float w = cols * cell + (cols - 1) * g + 2 * pad;
            float h = rows * cell + (rows - 1) * g + 2 * pad;
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            float ax = anchor.right - loc[0], at = anchor.top - loc[1];
            float l = Math.max(dp(4), getWidth() - w - dp(4));
            float t = Math.max(dp(4), at - h - dp(8));
            box.set(l, t, l + w, t + h);
        }

        RectF itemRect(int i) {
            int r = i / cols, c = i % cols;
            float x = box.left + pad + c * (cell + g);
            float y = box.top + pad + r * (cell + g);
            return new RectF(x, y, x + cell, y + cell);
        }

        void show(String[] it, RectF a) {
            items = it;
            anchor.set(a);
            hi = -1;
            on = true;
            layoutBox();
            invalidate();
        }

        void hover(float rx, float ry) {
            if (!on) return;
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            float x = rx - loc[0], y = ry - loc[1];
            int found = -1;
            for (int i = 0; i < items.length; i++) {
                if (itemRect(i).contains(x, y)) { found = i; break; }
            }
            if (found != hi) { hi = found; invalidate(); }
        }

        String hide() {
            String s = (on && hi >= 0) ? items[hi] : null;
            on = false;
            hi = -1;
            invalidate();
            return s;
        }

        @Override
        protected void onDraw(Canvas c) {
            if (!on) return;
            p.setStyle(Paint.Style.FILL);
            p.setColor(cPanel);
            c.drawRoundRect(box, dp(12), dp(12), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(cLine);
            c.drawRoundRect(box, dp(12), dp(12), p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(cell * 0.45f);
            for (int i = 0; i < items.length; i++) {
                RectF r = itemRect(i);
                p.setStyle(Paint.Style.FILL);
                p.setColor(i == hi ? cAcc : cKey);
                c.drawRoundRect(r, dp(8), dp(8), p);
                p.setColor(i == hi ? cBg : cInk);
                float y = r.centerY() - (p.descent() + p.ascent()) / 2f;
                c.drawText(items[i], r.centerX(), y, p);
            }
        }
    }

    class SteadyEditText extends EditText {
        boolean steady = false;
        Paint cp = new Paint();

        SteadyEditText(android.content.Context c) {
            super(c);
        }

        @Override
        protected void onSelectionChanged(int a, int b) {
            super.onSelectionChanged(a, b);
            invalidate();
        }


        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (fs || !steady || !isFocused()) return;
            int a = getSelectionStart(), b = getSelectionEnd();
            Layout l = getLayout();
            if (l == null || a < 0 || a != b) return;
            int line = l.getLineForOffset(a);
            int voff = 0;
            int gv = getGravity() & Gravity.VERTICAL_GRAVITY_MASK;
            if (gv != Gravity.TOP) {
                int boxH = getHeight() - getExtendedPaddingTop() - getExtendedPaddingBottom();
                int textH = l.getHeight();
                if (boxH > textH) voff = (gv == Gravity.BOTTOM) ? boxH - textH : (boxH - textH) >> 1;
            }
            float x = getCompoundPaddingLeft() + l.getPrimaryHorizontal(a);
            float top = getExtendedPaddingTop() + voff + l.getLineTop(line);
            float bot = getExtendedPaddingTop() + voff + l.getLineBottom(line);
            if (paraSpan != null) {
                int ls = l.getLineStart(line), le = l.getLineEnd(line);
                if (le > ls && getText().charAt(le - 1) == '\n') bot -= paraSpan.extra;
            }
            cp.setColor(cAcc);
            c.drawRect(x, top, x + dp(2), bot, cp);
        }
    }

    class ThumbView extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Runnable hideR = new Runnable() {
            public void run() {
                animate().alpha(0f).setDuration(250).start();
            }
        };

        ThumbView(android.content.Context c) {
            super(c);
        }

        int maxScroll() {
            Layout l = editor.getLayout();
            if (l == null) return 0;
            return Math.max(0, l.getHeight() + editor.getTotalPaddingTop() + editor.getTotalPaddingBottom()
                    - editor.getHeight());
        }

        float thumbH() {
            float h = getHeight();
            int range = maxScroll();
            return Math.max(dp(40), h * h / (h + range));
        }

        void show() {
            animate().cancel();
            setAlpha(1f);
            invalidate();
            handler.removeCallbacks(hideR);
            handler.postDelayed(hideR, 1500);
        }

        @Override
        protected void onDraw(Canvas c) {
            int range = maxScroll();
            if (range <= 0) return;
            float h = getHeight(), th = thumbH();
            float top = (h - th) * editor.getScrollY() / range;
            p.setStyle(Paint.Style.FILL);
            p.setColor((cAcc & 0x00FFFFFF) | 0xCC000000);
            c.drawRoundRect(new RectF(getWidth() - dp(10), top, getWidth() - dp(4), top + th), dp(3), dp(3), p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (getAlpha() < 0.1f) return false;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                getParent().requestDisallowInterceptTouchEvent(true);
                handler.removeCallbacks(hideR);
                int range = maxScroll();
                float h = getHeight(), th = thumbH();
                float f = (e.getY() - th / 2f) / Math.max(1f, (h - th));
                f = Math.max(0f, Math.min(1f, f));
                editor.scrollTo(0, (int) (f * range));
                invalidate();
                return true;
            }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                handler.postDelayed(hideR, 1500);
                return true;
            }
            return true;
        }
    }

    // ------------------------------------------------------------ find / replace

    void openFind(boolean replace) {
        placeFindPanel(true);
        findPanel.setVisibility(View.VISIBLE);
        int a = Math.min(editor.getSelectionStart(), editor.getSelectionEnd());
        int b = Math.max(editor.getSelectionStart(), editor.getSelectionEnd());
        if (b > a && b - a < 120) {
            String s = editor.getText().subSequence(a, b).toString();
            if (s.indexOf('\n') < 0) {
                findF.setText(s);
                findF.setSelection(s.length());
            }
        }
        (replace ? replF : findF).requestFocus();
        target = replace ? replF : findF;
    }

    void closeFind() {
        int keep = findPos;
        clearHl();
        findPanel.setVisibility(View.GONE);
        if (keep >= 0) {
            editor.setSelection(Math.min(keep, editor.getText().length()));
        }
        editor.requestFocus();
        target = editor;
        refreshKeys();
    }

    void clearHl() {
        editor.getText().removeSpan(hl);
        mS = -1;
        mE = -1;
    }

    boolean regionIC(CharSequence t, int i, String q) {
        for (int j = 0; j < q.length(); j++) {
            char a = t.charAt(i + j), b = q.charAt(j);
            if (a != b && (matchCase || Character.toLowerCase(a) != Character.toLowerCase(b))) return false;
        }
        return true;
    }

    int indexOfIC(CharSequence t, String q, int from) {
        int n = t.length(), m = q.length();
        for (int i = Math.max(0, from); i <= n - m; i++) {
            if (regionIC(t, i, q)) return i;
        }
        return -1;
    }

    int lastIndexOfIC(CharSequence t, String q, int from) {
        int n = t.length(), m = q.length();
        for (int i = Math.min(from, n - m); i >= 0; i--) {
            if (regionIC(t, i, q)) return i;
        }
        return -1;
    }

    void showMatch(int i, int len) {
        Editable e = editor.getText();
        e.removeSpan(hl);
        e.setSpan(hl, i, i + len, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        mS = i;
        mE = i + len;
        findPos = i + len;
        editor.setSelection(Math.min(i + len, e.length()));
        Layout l = editor.getLayout();
        if (l != null) {
            int line = l.getLineForOffset(i);
            int y = l.getLineTop(line) - editor.getHeight() / 4;
            int max = Math.max(0, l.getHeight() + editor.getTotalPaddingTop() + editor.getTotalPaddingBottom()
                    - editor.getHeight());
            int sy = Math.max(0, Math.min(max, y));
            editor.scrollTo(0, sy);
            int vBottom = l.getLineBottom(line) + editor.getExtendedPaddingTop() - sy;
            int ph = Math.max(findPanel.getHeight(), dp(170));
            placeFindPanel(vBottom + dp(10) <= editor.getHeight() - ph);
        }
    }

    void findNext(boolean fwd) {
        String q = findF.getText().toString();
        if (q.length() == 0) { toast(t("Введите, что искать", "Enter text to find")); return; }
        Editable t = editor.getText();
        int cur = mS >= 0 ? (fwd ? mE : mS - 1)
                : (fwd ? Math.max(editor.getSelectionStart(), editor.getSelectionEnd())
                : Math.min(editor.getSelectionStart(), editor.getSelectionEnd()) - 1);
        int i;
        if (fwd) {
            i = indexOfIC(t, q, cur);
            if (i < 0) i = indexOfIC(t, q, 0);
        } else {
            i = cur < 0 ? -1 : lastIndexOfIC(t, q, cur);
            if (i < 0) i = lastIndexOfIC(t, q, t.length());
        }
        if (i < 0) { toast(t("Не найдено", "Not found")); return; }
        showMatch(i, q.length());
    }

    void replaceCurrent() {
        String q = findF.getText().toString();
        String r = replF.getText().toString();
        Editable e = editor.getText();
        if (mS >= 0 && mE <= e.length() && mE - mS == q.length() && regionIC(e, mS, q)) {
            int pos = mS + r.length();
            e.removeSpan(hl);
            e.replace(mS, mE, r);
            findPos = pos;
            editor.setSelection(Math.min(pos, e.length()));
            mS = -1;
            mE = pos;
            mS = -1;
            int i = indexOfIC(e, q, pos);
            if (i < 0) i = indexOfIC(e, q, 0);
            if (i >= 0) showMatch(i, q.length());
            else { mE = -1; toast(t("Больше нет совпадений", "No more matches")); }
        } else {
            findNext(true);
        }
    }

    void replaceAll() {
        String q = findF.getText().toString();
        String r = replF.getText().toString();
        if (q.length() == 0) { toast(t("Введите, что искать", "Enter text to find")); return; }
        Editable e = editor.getText();
        StringBuilder sb = new StringBuilder();
        int i = 0, n = 0, len = e.length();
        while (true) {
            int j = indexOfIC(e, q, i);
            if (j < 0) break;
            sb.append(e, i, j).append(r);
            i = j + q.length();
            n++;
        }
        sb.append(e, i, len);
        if (n > 0) {
            clearHl();
            setEditorText(sb.toString());
            editor.setSelection(0);
            findPos = -1;
        }
        toast(t("Заменено: ", "Replaced: ") + n);
    }

    // ------------------------------------------------------------ files

    void saveAuto() {
        try {
            FileOutputStream o = new FileOutputStream(new File(getFilesDir(), "text.txt"));
            try {
                o.write(editor.getText().toString().getBytes("UTF-8"));
            } finally {
                o.close();
            }
        } catch (Exception e) {
        }
    }

    void loadAuto() {
        try {
            File f = new File(getFilesDir(), "text.txt");
            if (f.exists()) {
                FileInputStream in = new FileInputStream(f);
                String s;
                try {
                    s = readAll(in);
                } finally {
                    in.close();
                }
                histOff = true;
                setEditorText(s);
                histOff = false;
                editor.setSelection(editor.getText().length());
            }
        } catch (Exception e) {
        }
    }

    String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return new String(bo.toByteArray(), "UTF-8");
    }

    void saveAs(String fmt) {
        pendingFmt = fmt;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(fmt.equals("html") ? "text/html" : (fmt.equals("md") ? "text/markdown" : "text/plain"));
        i.putExtra(Intent.EXTRA_TITLE, fmt.equals("md") ? lastBase + ".md" : lastBase);
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(i, RQ_SAVE);
        } catch (Exception e) {
            toast(t("Не удалось открыть выбор файла", "Could not open the file picker"));
        }
    }

    void save() {
        String u = sp.getString("uri", null);
        if (u == null) { saveAs("txt"); return; }
        if (!writeUri(Uri.parse(u), saveFmt)) saveAs(saveFmt);
    }

    String render(String fmt) {
        String s = editor.getText().toString();
        if (!fmt.equals("html")) return s;
        s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<!doctype html>\n<html><head><meta charset=\"utf-8\"><title>note</title></head>\n"
                + "<body><pre style=\"white-space:pre-wrap;font-family:inherit\">" + s + "</pre></body></html>\n";
    }

    boolean writeUri(Uri u, String fmt) {
        try {
            byte[] data = render(fmt).getBytes("UTF-8");
            try {
                android.os.ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(u, "wt");
                if (pfd == null) throw new Exception("no descriptor");
                android.os.ParcelFileDescriptor.AutoCloseOutputStream o =
                        new android.os.ParcelFileDescriptor.AutoCloseOutputStream(pfd);
                try {
                    o.write(data);
                    o.flush();
                    try {
                        o.getFD().sync();
                    } catch (Exception ignore) {
                    }
                } finally {
                    o.close();
                }
            } catch (Exception first) {
                OutputStream o2 = getContentResolver().openOutputStream(u, "wt");
                try {
                    o2.write(data);
                } finally {
                    o2.close();
                }
            }
            String dn = displayName(u);
            toast(t("Сохранено", "Saved") + (dn != null ? ": " + dn : "") + " (" + sizeStr(data.length) + ")");
            dirty = false;
            return true;
        } catch (Exception e) {
            toast(t("Не удалось записать файл", "Could not write the file"));
            return false;
        }
    }

    String sizeStr(int n) {
        if (n < 1024) return n + t(" байт", " bytes");
        return String.format(java.util.Locale.getDefault(), "%.1f", n / 1024.0) + t(" КБ", " KB");
    }

    String displayName(Uri u) {
        Cursor c = null;
        try {
            c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception e) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    void rememberName(Uri u) {
        String dn = displayName(u);
        if (dn == null) return;
        String b = dn;
        int dot = b.lastIndexOf('.');
        if (dot > 0) {
            String ext = b.substring(dot + 1).toLowerCase();
            if (ext.equals("txt") || ext.equals("md") || ext.equals("html") || ext.equals("htm")) b = b.substring(0, dot);
        }
        b = b.replaceAll("\\s\\(\\d+\\)$", "");
        if (b.length() > 0) {
            lastBase = b;
            sp.edit().putString("lastBase", b).apply();
        }
    }

    void openFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(i, RQ_OPEN);
        } catch (Exception e) {
            toast(t("Не удалось открыть выбор файла", "Could not open the file picker"));
        }
    }

    @Override
    protected void onActivityResult(int rq, int rc, Intent data) {
        super.onActivityResult(rq, rc, data);
        if (rc != RESULT_OK || data == null || data.getData() == null) {
            afterSave = null;
            return;
        }
        final Uri u = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(u,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
            try {
                getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception e2) {
            }
        }
        if (rq == RQ_SAVE) {
            if (writeUri(u, pendingFmt)) {
                saveFmt = pendingFmt;
                rememberName(u);
                addRecent(u);
                sp.edit().putString("uri", u.toString()).putString("fmt", saveFmt).apply();
                if (afterSave != null) {
                    Runnable r = afterSave;
                    afterSave = null;
                    r.run();
                }
            } else {
                afterSave = null;
            }
        } else if (rq == RQ_OPEN) {
            openUri(u);
        }
    }

    void share() {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, editor.getText().toString());
            startActivity(Intent.createChooser(i, t("Поделиться", "Share")));
        } catch (Throwable t) {
            toast(t("Текст слишком длинный для отправки. Сохраните его в txt.", "Text is too long to share. Save it as txt."));
        }
    }

    void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(t("Очистить весь текст? Это можно отменить командой «Отменить» в меню по долгому нажатию.",
                        "Clear all text? You can undo this with the Undo command in the long-press menu."))
                .setPositiveButton(t("Очистить", "Clear"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        clearHl();
                        setEditorText("");
                        sp.edit().remove("uri").apply();
                    }
                })
                .setNegativeButton(t("Отмена", "Cancel"), null).show();
    }

    // ------------------------------------------------------------ fullscreen view

    void enterFullscreen() {
        if (fs) return;
        for (KeyView v : new KeyView[]{left, right}) {
            for (Press p : v.presses.values()) {
                if (p.lp != null) handler.removeCallbacks(p.lp);
                if (p.rep != null) handler.removeCallbacks(p.rep);
            }
            for (Key k : v.keys) k.down = 0;
            v.presses.clear();
        }
        overlay.hide();
        closeSettings();
        if (findPanel.getVisibility() == View.VISIBLE) closeFind();
        fs = true;
        fsPortrait = false;
        colL.setVisibility(View.GONE);
        colR.setVisibility(View.GONE);
        tbL.setVisibility(View.GONE);
        tbR.setVisibility(View.GONE);
        editor.setLongClickable(false);
        editor.setCursorVisible(false);
        target = editor;
        applyImmersive();
        refreshKeys();
        editor.invalidate();
        editor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    }

    void exitFullscreen() {
        if (!fs) return;
        fs = false;
        fsPortrait = false;
        handler.removeCallbacks(fsLong);
        handler.removeCallbacks(hideFsRot);
        bFsRot.setVisibility(View.GONE);
        colL.setVisibility(View.VISIBLE);
        colR.setVisibility(View.VISIBLE);
        tbL.setVisibility(View.VISIBLE);
        tbR.setVisibility(View.VISIBLE);
        editor.setLongClickable(true);
        editor.setCursorVisible(true);
        applyOrientation();
        applyImmersive();
        positionColumns();
        refreshKeys();
        editor.invalidate();
    }

    void showFsRot() {
        bFsRot.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideFsRot);
        handler.postDelayed(hideFsRot, 4000);
    }

    void toggleFsRot() {
        fsPortrait = !fsPortrait;
        if (fsPortrait) {
            setRequestedOrientation(rot == 0 ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    : ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT);
        } else {
            applyOrientation();
        }
        showFsRot();
    }

    void fsTouch(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            fsDownT = SystemClock.uptimeMillis();
            fsDownX = e.getX();
            fsDownY = e.getY();
            fsMoved = false;
            fsMulti = false;
            fsLongShown = false;
            handler.removeCallbacks(fsLong);
            handler.postDelayed(fsLong, 500);
        } else if (a == MotionEvent.ACTION_POINTER_DOWN) {
            fsMulti = true;
            handler.removeCallbacks(fsLong);
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (!fsMoved) {
                float slop = ViewConfiguration.get(this).getScaledTouchSlop();
                if (Math.hypot(e.getX() - fsDownX, e.getY() - fsDownY) > slop) {
                    fsMoved = true;
                    handler.removeCallbacks(fsLong);
                    showFsRot();
                }
            }
        } else if (a == MotionEvent.ACTION_UP) {
            handler.removeCallbacks(fsLong);
            long dur = SystemClock.uptimeMillis() - fsDownT;
            if (fsMoved) showFsRot();
            if (!fsMoved && !fsMulti && !fsLongShown && dur < 400) {
                handler.post(new Runnable() { public void run() { exitFullscreen(); } });
            }
        } else if (a == MotionEvent.ACTION_CANCEL) {
            handler.removeCallbacks(fsLong);
        }
    }

    // ------------------------------------------------------------ recent files

    static final int MAX_RECENT = 12;
    ArrayList<String[]> recent = new ArrayList<String[]>();
    Runnable afterSave = null;

    class Snap {
        String t;
        int a, b;

        Snap(String t, int a, int b) {
            this.t = t;
            this.a = a;
            this.b = b;
        }
    }

    static final int MAX_UNDO = 50;
    static final long MAX_UNDO_CHARS = 2000000L;
    ArrayList<Snap> undoStack = new ArrayList<Snap>();
    ArrayList<Snap> redoStack = new ArrayList<Snap>();
    long histChars = 0, lastEditT = 0;
    int lastKind = 0;
    boolean histOff = false, inUndo = false, dirty = false;

    void loadRecent() {
        recent.clear();
        String raw = sp.getString("recent", "");
        if (raw.length() == 0) return;
        for (String line : raw.split("\n")) {
            int tab = line.indexOf('\t');
            if (tab > 0) recent.add(new String[]{line.substring(0, tab), line.substring(tab + 1)});
        }
    }

    void saveRecent() {
        StringBuilder sb = new StringBuilder();
        for (String[] r : recent) sb.append(r[0]).append('\t').append(r[1]).append('\n');
        sp.edit().putString("recent", sb.toString()).apply();
    }

    void releasePerm(String u) {
        try {
            getContentResolver().releasePersistableUriPermission(Uri.parse(u),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception e) {
        }
    }

    void addRecent(Uri u) {
        String us = u.toString();
        String nm = displayName(u);
        if (nm == null || nm.length() == 0) nm = "file";
        nm = nm.replace('\t', ' ').replace('\n', ' ');
        for (int i = recent.size() - 1; i >= 0; i--) {
            if (recent.get(i)[0].equals(us)) recent.remove(i);
        }
        recent.add(0, new String[]{us, nm});
        while (recent.size() > MAX_RECENT) {
            String[] r = recent.remove(recent.size() - 1);
            releasePerm(r[0]);
        }
        saveRecent();
    }

    void removeRecent(Uri u) {
        String us = u.toString();
        for (int i = recent.size() - 1; i >= 0; i--) {
            if (recent.get(i)[0].equals(us)) recent.remove(i);
        }
        releasePerm(us);
        saveRecent();
    }

    void computeDirtyAtStart() {
        dirty = false;
        String u = sp.getString("uri", null);
        if (u == null) return;
        String fileText = readUri(Uri.parse(u));
        dirty = fileText == null || !fileText.equals(editor.getText().toString());
    }

    String readUri(Uri u) {
        try {
            InputStream in = getContentResolver().openInputStream(u);
            try {
                return readAll(in);
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return null;
        }
    }

    boolean hasUnsaved() {
        String u = sp.getString("uri", null);
        if (u == null) return editor.getText().length() > 0;
        return dirty;
    }

    void confirmLeave(final Runnable proceed) {
        if (!hasUnsaved()) {
            proceed.run();
            return;
        }
        final String u = sp.getString("uri", null);
        String msg;
        if (u == null) {
            msg = t("Текст не сохранён в файл. Сохранить его перед переходом?",
                    "The text is not saved to a file. Save it before switching?");
        } else {
            String nm = displayName(Uri.parse(u));
            if (nm == null) nm = "…";
            msg = t("В файле «" + nm + "» есть несохранённые изменения. Сохранить их перед переходом?",
                    "The file \"" + nm + "\" has unsaved changes. Save them before switching?");
        }
        new AlertDialog.Builder(this)
                .setMessage(msg)
                .setPositiveButton(t("Сохранить", "Save"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (u == null) {
                            afterSave = proceed;
                            saveAs("txt");
                        } else if (writeUri(Uri.parse(u), saveFmt)) {
                            proceed.run();
                        }
                    }
                })
                .setNegativeButton(t("Не сохранять", "Don't save"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { proceed.run(); }
                })
                .setNeutralButton(t("Отмена", "Cancel"), null)
                .show();
    }

    void loadDoc(Uri u, String s) {
        clearHl();
        histOff = true;
        setEditorText(s);
        histOff = false;
        clearHistory();
        editor.setSelection(0);
        editor.scrollTo(0, 0);
        saveFmt = "txt";
        dirty = false;
        findPos = -1;
        sp.edit().putString("uri", u.toString()).putString("fmt", "txt").apply();
        rememberName(u);
        addRecent(u);
    }

    void newDraft() {
        clearHl();
        histOff = true;
        setEditorText("");
        histOff = false;
        clearHistory();
        editor.setSelection(0);
        editor.scrollTo(0, 0);
        saveFmt = "txt";
        dirty = false;
        findPos = -1;
        sp.edit().remove("uri").apply();
    }

    void openUri(final Uri u) {
        final String s = readUri(u);
        if (s == null) {
            toast(t("Не удалось открыть файл: возможно, он удалён или недоступен.",
                    "Could not open the file: it may be deleted or unavailable."));
            removeRecent(u);
            return;
        }
        confirmLeave(new Runnable() {
            public void run() {
                loadDoc(u, s);
            }
        });
    }

    void showRecentMenu() {
        PopupMenu pm = new PopupMenu(this, bRecent);
        Menu m = pm.getMenu();
        String curUri = sp.getString("uri", null);
        m.add(0, 1000, 0, (curUri == null ? "✓ " : "") + t("[черновик]", "[draft]"));
        for (int i = 0; i < recent.size(); i++) {
            String[] r = recent.get(i);
            m.add(0, 2000 + i, 1 + i, (r[0].equals(curUri) ? "✓ " : "") + r[1]);
        }
        m.add(0, 3000, 100, t("Очистить список недавних…", "Clear recent files…"));
        m.findItem(3000).setEnabled(!recent.isEmpty() || curUri != null);
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem it) {
                int id = it.getItemId();
                if (id == 1000) {
                    if (sp.getString("uri", null) == null && editor.getText().length() == 0) return true;
                    confirmLeave(new Runnable() {
                        public void run() {
                            newDraft();
                        }
                    });
                } else if (id == 3000) {
                    confirmClearRecent();
                } else if (id >= 2000 && id < 3000) {
                    int i = id - 2000;
                    if (i < recent.size()) {
                        String u = recent.get(i)[0];
                        if (!u.equals(sp.getString("uri", null))) openUri(Uri.parse(u));
                    }
                }
                return true;
            }
        });
        pm.show();
    }

    void confirmClearRecent() {
        new AlertDialog.Builder(this)
                .setMessage(t("Очистить список недавних файлов? Сами файлы и их содержимое не удаляются, но приложение забудет пути к ним, а текущий текст перестанет быть привязан к файлу.",
                        "Clear the recent files list? The files themselves are not deleted, but the app will forget their paths and the current text will no longer be linked to a file."))
                .setPositiveButton(t("Очистить", "Clear"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { clearRecent(); }
                })
                .setNegativeButton(t("Отмена", "Cancel"), null).show();
    }

    void clearRecent() {
        for (String[] r : recent) releasePerm(r[0]);
        recent.clear();
        saveRecent();
        sp.edit().remove("uri").remove("lastBase").apply();
        lastBase = "note";
        toast(t("Список недавних файлов очищен", "Recent files list cleared"));
    }

    // ------------------------------------------------------------ undo / redo

    void pushUndo(String text, int a, int b) {
        undoStack.add(new Snap(text, Math.max(0, a), Math.max(0, b)));
        histChars += text.length();
        while (undoStack.size() > MAX_UNDO || histChars > MAX_UNDO_CHARS) {
            if (undoStack.isEmpty()) break;
            histChars -= undoStack.remove(0).t.length();
        }
    }

    void clearHistory() {
        undoStack.clear();
        redoStack.clear();
        histChars = 0;
        lastEditT = 0;
    }

    void applySnap(Snap sn) {
        inUndo = true;
        mS = -1;
        mE = -1;
        findPos = -1;
        setEditorText(sn.t);
        int n = editor.getText().length();
        editor.setSelection(Math.min(sn.a, n), Math.min(sn.b, n));
        inUndo = false;
        lastEditT = 0;
    }

    void undo() {
        if (undoStack.isEmpty()) {
            toast(t("Нечего отменять", "Nothing to undo"));
            return;
        }
        Snap prev = undoStack.remove(undoStack.size() - 1);
        histChars -= prev.t.length();
        redoStack.add(new Snap(editor.getText().toString(), Math.max(0, editor.getSelectionStart()),
                Math.max(0, editor.getSelectionEnd())));
        while (redoStack.size() > MAX_UNDO) redoStack.remove(0);
        applySnap(prev);
    }

    void redo() {
        if (redoStack.isEmpty()) {
            toast(t("Нечего повторять", "Nothing to redo"));
            return;
        }
        Snap next = redoStack.remove(redoStack.size() - 1);
        undoStack.add(new Snap(editor.getText().toString(), Math.max(0, editor.getSelectionStart()),
                Math.max(0, editor.getSelectionEnd())));
        histChars += undoStack.get(undoStack.size() - 1).t.length();
        applySnap(next);
    }

    // ------------------------------------------------------------ icon button

    class FitText extends TextView {
        float maxPx = 0, minPx = 0;

        FitText(android.content.Context c, float maxSp, float minSp) {
            super(c);
            maxPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, maxSp, getResources().getDisplayMetrics());
            minPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, minSp, getResources().getDisplayMetrics());
            setTextSize(TypedValue.COMPLEX_UNIT_PX, maxPx);
        }

        void fit() {
            if (maxPx <= 0) return;
            int avail = getWidth() - getPaddingLeft() - getPaddingRight();
            CharSequence tx = getText();
            if (avail <= 0 || tx == null || tx.length() == 0) return;
            Paint tp = new Paint(getPaint());
            float size = maxPx;
            while (size > minPx) {
                tp.setTextSize(size);
                if (tp.measureText(tx, 0, tx.length()) <= avail) break;
                size -= 0.5f;
            }
            if (size < minPx) size = minPx;
            if (Math.abs(getTextSize() - size) > 0.1f) setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            fit();
        }

        @Override
        protected void onTextChanged(CharSequence text, int start, int before, int after) {
            super.onTextChanged(text, start, before, after);
            fit();
        }
    }

    class IconBtn extends View {
        Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG);
        int type = 0;

        IconBtn(android.content.Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            ip.setStyle(Paint.Style.STROKE);
            ip.setStrokeCap(Paint.Cap.ROUND);
            ip.setStrokeJoin(Paint.Join.ROUND);
            ip.setStrokeWidth(dp(1.6f));
            ip.setColor(cInk);
            if (type == 0) {
                float iw = Math.min(w * 0.5f, dp(18)), ih = Math.min(h * 0.5f, dp(14));
                float x0 = (w - iw) / 2f, y0 = (h - ih) / 2f;
                float[] fr = {1f, 0.72f, 0.88f, 0.56f, 0.8f};
                for (int i = 0; i < 5; i++) {
                    float y = y0 + ih * i / 4f;
                    c.drawLine(x0, y, x0 + iw * fr[i], y, ip);
                }
            } else if (type == 1) {
                float s = Math.min(w * 0.5f, h * 0.55f);
                float cx = w / 2f - s * 0.12f, cy = h / 2f - s * 0.12f, r = s * 0.34f;
                c.drawCircle(cx, cy, r, ip);
                float d = r * 0.72f;
                c.drawLine(cx + d, cy + d, cx + d + s * 0.3f, cy + d + s * 0.3f, ip);
            } else if (type == 3) {
                float sc = Math.min(w * 0.56f / 24f, h * 0.5f / 14f);
                float x0 = (w - 24f * sc) / 2f, y0 = (h - 14f * sc) / 2f;
                Path pth = new Path();
                pth.moveTo(x0, y0 + 14f * sc);
                pth.lineTo(x0, y0 + 1f * sc);
                pth.lineTo(x0 + 5.5f * sc, y0 + 1f * sc);
                pth.lineTo(x0 + 7f * sc, y0 + 3f * sc);
                pth.lineTo(x0 + 15f * sc, y0 + 3f * sc);
                pth.lineTo(x0 + 15f * sc, y0 + 14f * sc);
                pth.close();
                c.drawPath(pth, ip);
                float ay = y0 + 8.5f * sc;
                c.drawLine(x0 + 17.5f * sc, ay, x0 + 24f * sc, ay, ip);
                c.drawLine(x0 + 21.5f * sc, ay - 2.5f * sc, x0 + 24f * sc, ay, ip);
                c.drawLine(x0 + 21.5f * sc, ay + 2.5f * sc, x0 + 24f * sc, ay, ip);
            } else {
                float s = Math.min(w * 0.2f, h * 0.27f);
                float cx = w / 2f, cy = h / 2f;
                float a = s * 0.55f;
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        float ex = cx + sx * s, ey = cy + sy * s;
                        c.drawLine(cx + sx * s * 0.2f, cy + sy * s * 0.2f, ex, ey, ip);
                        c.drawLine(ex, ey, ex - sx * a, ey, ip);
                        c.drawLine(ex, ey, ex, ey - sy * a, ip);
                    }
                }
            }
        }
    }

    View makeIconBtn(int type, final Runnable r) {
        IconBtn v = new IconBtn(this);
        v.type = type;
        GradientDrawable g = new GradientDrawable();
        g.setColor(cSvc);
        g.setStroke(1, cLine);
        g.setCornerRadius(dp(8));
        v.setBackground(g);
        v.setClickable(true);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                r.run();
            }
        });
        return v;
    }
}
