package com.pmdeveloper.loanwise;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final String PRIVACY_URL = "https://gist.github.com/motza007";

    private SatinTheme theme;
    private ProEntitlementManager billing;
    private AdMobRewardedManager admob;
    private boolean thai;

    private LoanViews.AuroraView aurora;
    private LoanViews.LoanSplitBar splitBar;
    private TextView heroBigTv, subMetricsTv, extraLabelTv, tablePreviewTv, badgeTv, footerTv;
    private Button btnMortgage, btnFlatApr;
    private EditText etPrincipal, etRate, etYears;
    private SeekBar extraSeek;
    private View extraWrap;

    private boolean flatMode = false;
    private double extraMonthly = 5000.0;
    private LoanMathCore.LoanSummary lastSummary;
    private Dialog unlockDialog;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) getWindow().setDecorFitsSystemWindows(false);
        thai = AppLang.isThai(this);
        theme = new SatinTheme(AppLang.isDark(this));
        admob = new AdMobRewardedManager(this);
        admob.initAndRequestConsent(this);
        billing = new ProEntitlementManager(this, (pro, price, msg) -> runOnUiThread(() -> {
            if (pro) dismissUnlockDialog();
            if (msg != null && !msg.isEmpty()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshHeader();
        }));
        buildUi();
        setMode(false);
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        aurora = new LoanViews.AuroraView(this, theme);
        root.addView(aurora, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        wrap.setPadding(p, dp(36), p, dp(22));
        root.addView(wrap, new FrameLayout.LayoutParams(-1, -1));

        // Top Bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        top.addView(logo, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, 0, 0);
        TextView titleTv = new TextView(this);
        titleTv.setText("LoanWise");
        titleTv.setTextColor(theme.ink); titleTv.setTextSize(19f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badgeTv = new TextView(this);
        badgeTv.setTextColor(theme.muted); badgeTv.setTextSize(11.5f);
        titles.addView(titleTv); titles.addView(badgeTv);
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageButton menuBtn = new ImageButton(this);
        menuBtn.setImageResource(R.drawable.ic_menu);
        menuBtn.setColorFilter(theme.ink);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        menuBtn.setMinimumWidth(dp(48)); menuBtn.setMinimumHeight(dp(48));
        menuBtn.setOnClickListener(v -> showMenuSheet());
        top.addView(menuBtn, new LinearLayout.LayoutParams(dp(48), dp(48)));
        wrap.addView(top);

        // Mode Tabs (Mortgage / Payoff vs Car Flat-Rate Truth)
        LinearLayout modes = new LinearLayout(this); modes.setOrientation(LinearLayout.HORIZONTAL);
        btnMortgage = new Button(this); btnMortgage.setAllCaps(false); btnMortgage.setText(t("กู้บ้าน / โปะหนี้", "Mortgage & Prepay"));
        btnFlatApr = new Button(this); btnFlatApr.setAllCaps(false); btnFlatApr.setText(t("เช็กดอกรถ (Flat->APR)", "Flat Rate -> True APR"));
        btnMortgage.setOnClickListener(v -> setMode(false));
        btnFlatApr.setOnClickListener(v -> setMode(true));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, dp(42), 1f); mp.setMargins(dp(3), dp(8), dp(3), dp(4));
        modes.addView(btnMortgage, mp); modes.addView(btnFlatApr, new LinearLayout.LayoutParams(mp));
        wrap.addView(modes);

        // Hero Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setBackground(theme.cardDrawable(this, 20f));
        hero.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2); hLp.topMargin = dp(6);
        wrap.addView(hero, hLp);

        heroBigTv = new TextView(this);
        heroBigTv.setTextColor(theme.accentStart); heroBigTv.setTextSize(28f);
        heroBigTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        heroBigTv.setGravity(Gravity.CENTER);
        hero.addView(heroBigTv);

        subMetricsTv = new TextView(this);
        subMetricsTv.setTextColor(theme.muted); subMetricsTv.setTextSize(12.5f); subMetricsTv.setGravity(Gravity.CENTER);
        subMetricsTv.setLineSpacing(0f, 1.25f);
        hero.addView(subMetricsTv);

        splitBar = new LoanViews.LoanSplitBar(this, theme);
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(-1, dp(10)); sbLp.topMargin = dp(8);
        hero.addView(splitBar, sbLp);

        // Input Card
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackground(theme.cardDrawable(this, 20f));
        form.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(-1, 0, 1f); fLp.topMargin = dp(8);
        wrap.addView(form, fLp);

        etPrincipal = makeNumInput("3000000");
        etRate = makeNumInput("4.2");
        etYears = makeNumInput("30");
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, -2, 1f); ep.setMargins(dp(3), dp(2), dp(3), dp(2));
        row.addView(labeled(t("วงเงินกู้", "Principal"), etPrincipal), ep);
        row.addView(labeled(t("ดอกเบี้ย %/ปี", "Rate %/yr"), etRate), new LinearLayout.LayoutParams(ep));
        row.addView(labeled(t("ระยะเวลา (ปี)", "Years"), etYears), new LinearLayout.LayoutParams(ep));
        form.addView(row);

        LinearLayout exCol = new LinearLayout(this); exCol.setOrientation(LinearLayout.VERTICAL);
        extraLabelTv = new TextView(this); extraLabelTv.setTextColor(theme.ink); extraLabelTv.setTextSize(12f);
        extraLabelTv.setPadding(0, dp(8), 0, dp(2));
        extraSeek = new SeekBar(this);
        extraSeek.setMax(30); // 0 .. 30,000 in 1,000 steps
        extraSeek.setProgress(5);
        extraSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int pVal, boolean u) { extraMonthly = pVal * 1000.0; recalc(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        exCol.addView(extraLabelTv); exCol.addView(extraSeek);
        extraWrap = exCol;
        form.addView(exCol);

        tablePreviewTv = new TextView(this);
        tablePreviewTv.setTextColor(theme.muted); tablePreviewTv.setTextSize(11.8f); tablePreviewTv.setLineSpacing(0f, 1.3f);
        tablePreviewTv.setPadding(dp(4), dp(8), dp(4), dp(4));
        form.addView(tablePreviewTv);

        // Action Buttons
        LinearLayout expBtn = theme.buildSatinButton(this, R.drawable.ic_share, t("ส่งออกตารางผ่อน 360 งวด .xlsx", "Export Amortization .xlsx"), true);
        expBtn.setOnClickListener(v -> exportXlsx());
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, dp(48)); bLp.topMargin = dp(8);
        wrap.addView(expBtn, bLp);

        footerTv = new TextView(this);
        footerTv.setTextColor(theme.muted); footerTv.setTextSize(11.5f); footerTv.setGravity(Gravity.CENTER);
        footerTv.setPadding(0, dp(6), 0, 0);
        wrap.addView(footerTv);

        setContentView(root);
        refreshHeader();
    }

    private LinearLayout labeled(String title, EditText et) {
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this); tv.setText(title); tv.setTextColor(theme.muted); tv.setTextSize(11.5f);
        col.addView(tv);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
        elp.topMargin = dp(4);
        col.addView(et, elp);
        return col;
    }

    private EditText makeNumInput(String def) {
        EditText et = new EditText(this);
        et.setText(def);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setTextColor(theme.ink); et.setTextSize(13.5f); et.setSingleLine(true);
        et.setBackground(theme.inputBoxDrawable(this));
        et.setPadding(dp(10), dp(9), dp(10), dp(9));
        et.setMinimumHeight(dp(42));
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { recalc(); }
        });
        return et;
    }

    private void setMode(boolean flat) {
        this.flatMode = flat;
        btnMortgage.setBackground(theme.pillDrawable(this, !flat)); btnMortgage.setTextColor(!flat ? Color.WHITE : theme.ink);
        btnFlatApr.setBackground(theme.pillDrawable(this, flat)); btnFlatApr.setTextColor(flat ? Color.WHITE : theme.ink);
        extraWrap.setVisibility(flat ? View.GONE : View.VISIBLE);
        if (flat && parse(etPrincipal, 0) > 1500000) { etPrincipal.setText("600000"); etRate.setText("2.99"); etYears.setText("5"); }
        else if (!flat && parse(etYears, 0) <= 7) { etPrincipal.setText("3000000"); etRate.setText("4.2"); etYears.setText("30"); }
        recalc();
    }

    private double parse(EditText et, double fallback) {
        try { return Double.parseDouble(et.getText().toString().trim()); }
        catch (Exception e) { return fallback; }
    }

    private void recalc() {
        double p = Math.max(1000.0, parse(etPrincipal, 1000000.0));
        double rate = Math.max(0.0, parse(etRate, 3.5));
        int yrs = Math.max(1, Math.min(40, (int) Math.round(parse(etYears, 20))));
        String cur = t("฿", "$");

        if (flatMode) {
            double effApr = LoanMathCore.solveEffectiveAprFromFlat(p, rate, yrs);
            double flatIntr = p * (rate / 100.0) * yrs;
            double mPmt = (p + flatIntr) / (yrs * 12.0);
            lastSummary = LoanMathCore.simulateMortgage(p, effApr, yrs, 0.0);
            heroBigTv.setText(String.format(Locale.US, "%.2f%% APR", effApr));
            subMetricsTv.setText(String.format(Locale.US,
                t("Flat %.2f%% เทียบเท่าลดต้นลดดอก %.2f%%  •  ผ่อน %s%,.0f/ด.\nดอกเบี้ยรวม %s%,.0f (รถ/สินเชื่อเงินด่วน)",
                  "Quoted %.2f%% Flat = %.2f%% True APR  •  %s%,.0f/mo\nTotal Interest: %s%,.0f"),
                rate, effApr, cur, mPmt, cur, flatIntr));
            splitBar.setSplit(p, flatIntr, 0);
            tablePreviewTv.setText(t("คำเตือน: ดอกเบี้ยคงที่ (Flat) คิดจากเงินต้นเต็มทุกเดือน ทำให้แพงกว่าลดต้นลดดอกเกือบ 1.9 เท่า",
                "Note: Flat-rate loans charge interest on initial principal every month (~1.85x higher than reducing APR)."));
        } else {
            LoanMathCore.LoanSummary sum = LoanMathCore.simulateMortgage(p, rate, yrs, extraMonthly);
            lastSummary = sum;
            double yearsSaved = (sum.baseMonths - sum.prepayMonths) / 12.0;
            heroBigTv.setText(String.format(Locale.US, "%s%,.0f / %s", cur, sum.baseMonthlyPayment, t("เดือน", "mo")));
            subMetricsTv.setText(String.format(Locale.US,
                t("โปะเพิ่มประหยัดดอก %s%,.0f  •  หมดหนี้ไวขึ้น %.1f ปี\nปิดบัญชีใน %d งวด (จาก %d งวด)",
                  "Interest Saved %s%,.0f  •  Payoff %.1f yrs faster\nFinished in %d mos (was %d mos)"),
                cur, sum.interestSaved, yearsSaved, sum.prepayMonths, sum.baseMonths));
            extraLabelTv.setText(t("จำลองโปะเพิ่ม/เดือน: +", "Monthly Extra Payoff: +") + cur + String.format(Locale.US, "%,.0f", extraMonthly));
            splitBar.setSplit(p, sum.prepayTotalInterest, sum.interestSaved);

            StringBuilder sb = new StringBuilder();
            int show = Math.min(4, sum.schedule.size());
            for (int i = 0; i < show; i++) {
                LoanMathCore.AmortRow r = sum.schedule.get(i);
                sb.append(String.format(Locale.US, "#%d  P:%s%,.0f  I:%s%,.0f  Bal:%s%,.0f\n", r.month, cur, r.principal, cur, r.interest, cur, r.balance));
            }
            tablePreviewTv.setText(sb.toString().trim());
        }
    }

    private void exportXlsx() {
        if (lastSummary == null) return;
        if (!billing.hasProAccess()) { showUnlockDialog(); return; }
        try {
            List<List<String>> rows = new ArrayList<>();
            rows.add(Arrays.asList("Month", "Payment", "Principal", "Interest", "Remaining Balance"));
            for (LoanMathCore.AmortRow r : lastSummary.schedule) {
                rows.add(Arrays.asList(String.valueOf(r.month), String.format(Locale.US, "%.2f", r.payment),
                    String.format(Locale.US, "%.2f", r.principal), String.format(Locale.US, "%.2f", r.interest),
                    String.format(Locale.US, "%.2f", r.balance)));
            }
            File out = new File(AppShareProvider.getExportsDir(this), "LoanWise_Schedule.xlsx");
            OoxmlWriter.writeWorkbook(out, "Amortization", rows);
            Uri uri = AppShareProvider.buildUri("LoanWise_Schedule.xlsx");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, t("ส่งออกตารางผ่อน .xlsx", "Export Payoff .xlsx")));
        } catch (Exception ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshHeader() {
        boolean pro = billing.hasProAccess();
        String tier = billing.isPro() ? t("Pro ถาวร", "Pro Lifetime") : (pro ? t("ปลดล็อก 24 ชม.", "24h Pass") : t("รุ่นฟรี", "Free"));
        badgeTv.setText(tier + "  •  " + t("ดอกแท้จริง & ตารางโปะหนี้", "True APR & Payoff Planner"));
        footerTv.setText(t("แตะ ≡ เพื่อสลับภาษา EN/TH โหมดมืด หรืออัปเกรด Pro", "Tap ≡ Menu for EN/TH, Theme or Pro"));
    }

    private void dismissUnlockDialog() { if (unlockDialog != null && unlockDialog.isShowing()) unlockDialog.dismiss(); unlockDialog = null; }

    private void showUnlockDialog() {
        dismissUnlockDialog();
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView h = new TextView(this); h.setText(t("ปลดล็อกส่งออกตารางผ่อน .xlsx", "Unlock Amortization .xlsx"));
        h.setTextColor(theme.ink); h.setTextSize(17.5f); h.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        TextView sub = new TextView(this); sub.setText(t("ดูโฆษณาเพื่อปลดล็อกฟรี 24 ชม. หรืออัปเกรดถาวร ", "Watch ad for 24h unlock or lifetime Pro ") + billing.getPriceLabel(thai));
        sub.setTextColor(theme.muted); sub.setTextSize(13f); sub.setPadding(0, dp(8), 0, dp(14));

        LinearLayout adBtn = theme.buildSatinButton(this, R.drawable.ic_play, t("ดูโฆษณา ปลดล็อก 24 ชม.", "Watch Ad • 24h Pass"), true);
        adBtn.setOnClickListener(v -> admob.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
            @Override public void onRewardGranted() { billing.grant24hPass(); runOnUiThread(() -> { dismissUnlockDialog(); refreshHeader(); exportXlsx(); }); }
            @Override public void onAdUnavailable() { runOnUiThread(() -> Toast.makeText(MainActivity.this, t("โฆษณายังไม่พร้อม", "Ad not ready yet"), Toast.LENGTH_SHORT).show()); }
        }));
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด Pro ถาวร ", "Upgrade Pro ") + billing.getPriceLabel(thai), false);
        proBtn.setOnClickListener(v -> { dismissUnlockDialog(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout closeBtn = theme.buildSatinButton(this, R.drawable.ic_close, t("ปิด", "Close"), false);
        closeBtn.setOnClickListener(v -> dismissUnlockDialog());
        box.addView(h); box.addView(sub);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(adBtn, lp); box.addView(proBtn, lp); box.addView(closeBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        unlockDialog = d; d.show();
    }

    private void showMenuSheet() {
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.cardDrawable(this, 22f)); box.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout langBtn = theme.buildSatinButton(this, R.drawable.ic_language, t("สลับเป็น English", "Switch to ไทย"), false);
        langBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleLang(this); recreate(); });
        LinearLayout darkBtn = theme.buildSatinButton(this, R.drawable.ic_theme_moon, t("สลับโหมด สว่าง / มืด", "Toggle Light / Dark"), false);
        darkBtn.setOnClickListener(v -> { d.dismiss(); AppLang.toggleDark(this); recreate(); });
        LinearLayout proBtn = theme.buildSatinButton(this, R.drawable.ic_crown, t("อัปเกรด LoanWise Pro ", "Upgrade Pro ") + billing.getPriceLabel(thai), true);
        proBtn.setOnClickListener(v -> { d.dismiss(); billing.launchPurchaseFlow(this, thai); });
        LinearLayout restBtn = theme.buildSatinButton(this, R.drawable.ic_check, t("กู้คืนการซื้อ Pro", "Restore Purchase"), false);
        restBtn.setOnClickListener(v -> { d.dismiss(); billing.restorePurchases(true); });
        LinearLayout privBtn = theme.buildSatinButton(this, R.drawable.ic_shield, t("นโยบายความเป็นส่วนตัว", "Privacy Policy"), false);
        privBtn.setOnClickListener(v -> { d.dismiss(); startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48)); lp.bottomMargin = dp(8);
        box.addView(langBtn, lp); box.addView(darkBtn, lp); box.addView(proBtn, lp); box.addView(restBtn, lp);
        box.addView(privBtn, new LinearLayout.LayoutParams(-1, dp(48)));
        d.setContentView(box);
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        d.show();
    }

    private int dp(float v) { return SatinTheme.dp(this, v); }
    private String t(String th, String en) { return AppLang.t(thai, th, en); }
}
