package com.itamas;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Animated first-launch onboarding and interactive step-by-step setup wizard
 * with custom iTamas emerald-indigo branding and live status verification.
 */
final class SetupWizardOverlay extends FrameLayout {

    interface Host {
        boolean isDarkMode();
        Typeface regularFont();
        Typeface boldFont();
        boolean isStepDone(int stepIndex);
        void performStepAction(int stepIndex);
        void onLanguageToggled();
        void onWizardFinished();
    }

    private static final int INTRO_COUNT = 3;
    private static final int STEP_COUNT = 5;

    private final Host host;
    private final boolean dark;
    private final int bgTop;
    private final int bgBottom;
    private final int surface;
    private final int accent = Color.rgb(13, 148, 136);      // Emerald Teal
    private final int accentAlt = Color.rgb(79, 70, 229);    // Indigo
    private final int success = Color.rgb(16, 185, 129);     // Mint Green
    private final int textPrimary;
    private final int textMuted;

    // mode: 0 = intro slides, 1 = interactive setup steps, 2 = all set celebration
    private int mode;
    private int index;
    private FrameLayout stage;
    private LinearLayout dotsRow;
    private TextView primaryBtn;
    private TextView secondaryBtn;
    private TextView langBtn;
    private TextView progressLabel;

    SetupWizardOverlay(Context context, Host host, boolean startInSteps) {
        super(context);
        this.host = host;
        this.dark = host.isDarkMode();
        this.bgTop = dark ? Color.rgb(12, 17, 24) : Color.rgb(242, 248, 247);
        this.bgBottom = dark ? Color.rgb(18, 22, 34) : Color.rgb(235, 240, 250);
        this.surface = dark ? Color.rgb(26, 33, 46) : Color.WHITE;
        this.textPrimary = dark ? Color.rgb(241, 245, 249) : Color.rgb(15, 23, 42);
        this.textMuted = dark ? Color.rgb(148, 163, 184) : Color.rgb(71, 85, 105);
        this.mode = startInSteps ? 1 : 0;
        this.index = 0;

        setClickable(true);
        setFocusable(true);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{bgTop, bgBottom});
        setBackground(bg);
        buildLayout();
        renderCurrent(false, 1);
    }

    void refreshLiveState() {
        if (mode == 1) {
            renderCurrent(false, 0);
        }
    }

    private void buildLayout() {
        boolean fa = AppLocalization.isPersian();
        setLayoutDirection(fa ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(42), dp(20), dp(26));

        // Top bar: language pill + progress / close
        LinearLayout topBar = new LinearLayout(getContext());
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        langBtn = new TextView(getContext());
        langBtn.setText(fa ? "English" : "فارسی");
        langBtn.setTextSize(13);
        langBtn.setTextColor(accent);
        langBtn.setTypeface(host.boldFont());
        langBtn.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(dark ? Color.argb(45, 13, 148, 136) : Color.argb(28, 13, 148, 136));
        pillBg.setCornerRadius(dp(18));
        langBtn.setBackground(pillBg);
        langBtn.setOnClickListener(v -> host.onLanguageToggled());
        topBar.addView(langBtn);

        View spacer = new View(getContext());
        topBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));

        progressLabel = new TextView(getContext());
        progressLabel.setTextSize(13);
        progressLabel.setTextColor(textMuted);
        progressLabel.setTypeface(host.boldFont());
        topBar.addView(progressLabel);

        root.addView(topBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Animated stage
        stage = new FrameLayout(getContext());
        root.addView(stage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Dots indicator
        dotsRow = new LinearLayout(getContext());
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams dotsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(22));
        dotsLp.bottomMargin = dp(14);
        root.addView(dotsRow, dotsLp);

        // Primary action button
        primaryBtn = new TextView(getContext());
        primaryBtn.setGravity(Gravity.CENTER);
        primaryBtn.setTextSize(16);
        primaryBtn.setTextColor(Color.WHITE);
        primaryBtn.setTypeface(host.boldFont());
        primaryBtn.setPadding(dp(18), dp(15), dp(18), dp(15));
        GradientDrawable pBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[]{accent, accentAlt});
        pBg.setCornerRadius(dp(20));
        primaryBtn.setBackground(pBg);
        primaryBtn.setElevation(dp(4));
        root.addView(primaryBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Secondary action button
        secondaryBtn = new TextView(getContext());
        secondaryBtn.setGravity(Gravity.CENTER);
        secondaryBtn.setTextSize(14);
        secondaryBtn.setTextColor(textMuted);
        secondaryBtn.setTypeface(host.boldFont());
        secondaryBtn.setPadding(dp(14), dp(12), dp(14), dp(8));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(6);
        root.addView(secondaryBtn, sLp);

        addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void renderCurrent(boolean animate, int direction) {
        boolean fa = AppLocalization.isPersian();
        View nextView = buildPageView(fa);
        if (animate && stage.getChildCount() > 0) {
            View oldView = stage.getChildAt(0);
            float shift = dp(48) * (direction >= 0 ? 1 : -1) * (fa ? -1 : 1);
            nextView.setAlpha(0f);
            nextView.setTranslationX(shift);
            stage.addView(nextView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            PathInterpolator interp = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
            oldView.animate().alpha(0f).translationX(-shift * 0.6f).setDuration(240)
                    .setInterpolator(interp)
                    .withEndAction(() -> stage.removeView(oldView)).start();
            nextView.animate().alpha(1f).translationX(0f).setDuration(300)
                    .setInterpolator(interp).start();
        } else {
            stage.removeAllViews();
            stage.addView(nextView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        renderDots();
        updateButtons(fa);
    }

    private View buildPageView(boolean fa) {
        ScrollView sv = new ScrollView(getContext());
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(4), dp(16), dp(4), dp(12));

        int artKind = mode == 0 ? index : (mode == 1 ? 3 + index : 8);
        WizardHeroArtView art = new WizardHeroArtView(getContext(), artKind, accent, accentAlt, success, dark);
        LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(190), dp(190));
        artLp.topMargin = dp(8);
        artLp.bottomMargin = dp(20);
        box.addView(art, artLp);

        String title;
        String body;
        boolean stepDone = false;

        if (mode == 0) {
            String[] titlesFa = {
                    "سیم‌کارت اندروید روی آیفون",
                    "ارتباط مستقیم و کاملاً امن",
                    "یک‌بار راه‌اندازی، همیشه آماده"
            };
            String[] titlesEn = {
                    "Your Android SIM on iPhone",
                    "Direct & Private Connection",
                    "Set Up Once, Ready Anytime"
            };
            String[] bodiesFa = {
                    "تماس‌ها و پیامک‌های سیم‌کارت این گوشی بدون نیاز به اینترنت و از طریق بلوتوث روی آیفون شما می‌آیند.",
                    "هیچ تماس، پیامک یا مخاطبی به سرور ارسال نمی‌شود. همه‌چیز رمزنگاری‌شده و مستقیم بین دو گوشی شماست.",
                    "در ۵ مرحله کوتاه مجوزها، پل صوتی و جفت‌سازی بلوتوث را انجام می‌دهیم تا گوشی اندروید را در کیف بگذارید."
            };
            String[] bodiesEn = {
                    "Calls and texts from this Android SIM ring right on your iPhone over local Bluetooth, with no internet required.",
                    "No calls, texts, or contacts ever leave your devices. Everything flows directly over an encrypted local link.",
                    "In 5 quick steps we configure permissions, call audio, and Bluetooth pairing so you can keep this phone in your bag."
            };
            title = fa ? titlesFa[index] : titlesEn[index];
            body = fa ? bodiesFa[index] : bodiesEn[index];
        } else if (mode == 1) {
            stepDone = host.isStepDone(index);
            String[] titlesFa = {
                    "۱. مجوزهای تلفن، پیامک و بلوتوث",
                    "۲. اجرای پایدار در پس‌زمینه",
                    "۳. برنامه پیش‌فرض تماس",
                    "۴. راه‌اندازی پل صوتی تماس",
                    "۵. جفت‌سازی با آیفون"
            };
            String[] titlesEn = {
                    "1. Phone, SMS & Bluetooth Permissions",
                    "2. Background Battery Exemption",
                    "3. Default Phone App",
                    "4. Call Audio Bridge",
                    "5. Pair with iPhone"
            };
            String[] bodiesFa = {
                    "برای انتقال تماس، پیامک و نمایش مخاطبین روی آیفون، مجوزهای اصلی اندروید را تأیید کنید.",
                    "محدودیت باتری را برای آی‌تماس بردارید تا وقتی گوشی در کیف است اتصال بلوتوث قطع نشود.",
                    "آی‌تماس را به‌عنوان برنامه پیش‌فرض تلفن انتخاب کنید تا پاسخ‌گویی و مدیریت تماس بدون اختلال انجام شود.",
                    "سرویس پل صوتی را از طریق Wireless Debugging یا Root فعال کنید تا صدای مکالمه دوطرفه روی آیفون منتقل شود.",
                    "در آیفون برنامه آی‌تماس را باز کنید، روی Pair Android Device بزنید و کد ۶ رقمی را تأیید کنید."
            };
            String[] bodiesEn = {
                    "Allow Phone, SMS, Contacts, Notifications, and Nearby Bluetooth permissions so iTamas can bridge your SIM.",
                    "Disable battery optimization so Android keeps the Bluetooth link alive while the screen is off.",
                    "Set iTamas as the default phone app for seamless incoming and outgoing call control.",
                    "Enable the Call Audio Bridge via Wireless Debugging or Root so two-way call voice reaches your iPhone.",
                    "Open iTamas on your iPhone, tap Pair Android Device, and confirm the 6-digit security code."
            };
            title = fa ? titlesFa[index] : titlesEn[index];
            body = fa ? bodiesFa[index] : bodiesEn[index];
        } else {
            title = fa ? "همه‌چیز آماده است!" : "You're All Set!";
            body = fa
                    ? "راه‌اندازی آی‌تماس کامل شد. از این پس تماس‌ها و پیامک‌های سیم‌کارت این گوشی روی آیفون شما در دسترس هستند."
                    : "iTamas is configured and ready. Calls and texts from this Android SIM now bridge directly to your iPhone.";
        }

        TextView titleView = new TextView(getContext());
        titleView.setText(title);
        titleView.setTextSize(23);
        titleView.setTextColor(textPrimary);
        titleView.setTypeface(host.boldFont());
        titleView.setGravity(Gravity.CENTER);
        box.addView(titleView);

        TextView bodyView = new TextView(getContext());
        bodyView.setText(body);
        bodyView.setTextSize(15);
        bodyView.setTextColor(textMuted);
        bodyView.setTypeface(host.regularFont());
        bodyView.setGravity(Gravity.CENTER);
        bodyView.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = dp(12);
        box.addView(bodyView, bodyLp);

        if (mode == 1) {
            TextView badge = new TextView(getContext());
            badge.setText(stepDone
                    ? (fa ? "✓  این مرحله انجام شده است" : "✓  Completed")
                    : (fa ? "○  نیاز به انجام" : "○  Action Needed"));
            badge.setTextSize(13);
            badge.setTypeface(host.boldFont());
            badge.setTextColor(stepDone ? success : accent);
            badge.setPadding(dp(16), dp(8), dp(16), dp(8));
            GradientDrawable bBg = new GradientDrawable();
            bBg.setColor(stepDone
                    ? Color.argb(dark ? 45 : 28, 16, 185, 129)
                    : Color.argb(dark ? 45 : 24, 13, 148, 136));
            bBg.setCornerRadius(dp(16));
            badge.setBackground(bBg);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = dp(18);
            box.addView(badge, bLp);
        }

        sv.addView(box);
        return sv;
    }

    private void renderDots() {
        dotsRow.removeAllViews();
        int total = mode == 0 ? INTRO_COUNT : (mode == 1 ? STEP_COUNT : 1);
        int active = mode == 2 ? 0 : index;
        for (int i = 0; i < total; i++) {
            View dot = new View(getContext());
            boolean isCurrent = i == active;
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(dp(4));
            d.setColor(isCurrent ? accent : (dark ? Color.argb(70, 255, 255, 255) : Color.argb(55, 15, 23, 42)));
            dot.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    isCurrent ? dp(24) : dp(8), dp(8));
            lp.leftMargin = dp(4);
            lp.rightMargin = dp(4);
            dotsRow.addView(dot, lp);
        }
    }

    private void updateButtons(boolean fa) {
        if (mode == 0) {
            progressLabel.setText((index + 1) + " / " + INTRO_COUNT);
            primaryBtn.setText(index < INTRO_COUNT - 1
                    ? (fa ? "ادامه" : "Continue")
                    : (fa ? "شروع راه‌اندازی" : "Start Setup"));
            primaryBtn.setOnClickListener(v -> {
                if (index < INTRO_COUNT - 1) {
                    index++;
                    renderCurrent(true, 1);
                } else {
                    mode = 1;
                    index = 0;
                    renderCurrent(true, 1);
                }
            });
            secondaryBtn.setVisibility(View.VISIBLE);
            secondaryBtn.setText(fa ? "رد کردن و ورود به برنامه" : "Skip for now");
            secondaryBtn.setOnClickListener(v -> finishWithFade());
        } else if (mode == 1) {
            boolean done = host.isStepDone(index);
            progressLabel.setText((fa ? "مرحله " : "Step ") + (index + 1) + " / " + STEP_COUNT);
            if (done) {
                primaryBtn.setText(index < STEP_COUNT - 1
                        ? (fa ? "مرحله بعدی" : "Next Step")
                        : (fa ? "پایان راه‌اندازی" : "Finish Setup"));
                primaryBtn.setOnClickListener(v -> advanceStep());
            } else {
                primaryBtn.setText(fa ? "انجام این مرحله" : "Set Up This Step");
                primaryBtn.setOnClickListener(v -> host.performStepAction(index));
            }
            secondaryBtn.setVisibility(View.VISIBLE);
            secondaryBtn.setText(done
                    ? (fa ? "بستن راهنما" : "Close Guide")
                    : (fa ? "فعلاً رد کن" : "Skip This Step"));
            secondaryBtn.setOnClickListener(v -> {
                if (done) finishWithFade();
                else advanceStep();
            });
        } else {
            progressLabel.setText(fa ? "تکمیل شد" : "Complete");
            primaryBtn.setText(fa ? "ورود به آی‌تماس" : "Open iTamas");
            primaryBtn.setOnClickListener(v -> finishWithFade());
            secondaryBtn.setVisibility(View.GONE);
        }
    }

    private void advanceStep() {
        if (index < STEP_COUNT - 1) {
            index++;
            renderCurrent(true, 1);
        } else {
            mode = 2;
            index = 0;
            renderCurrent(true, 1);
        }
    }

    private void finishWithFade() {
        animate().alpha(0f).scaleX(0.96f).scaleY(0.96f).setDuration(220)
                .withEndAction(host::onWizardFinished).start();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** Custom animated vector hero illustration for each onboarding & setup step. */
    private static final class WizardHeroArtView extends View {
        private final int kind;
        private final int accent;
        private final int accentAlt;
        private final int success;
        private final boolean dark;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase = 0f;
        private ValueAnimator animator;

        WizardHeroArtView(Context context, int kind, int accent, int accentAlt, int success, boolean dark) {
            super(context);
            this.kind = kind;
            this.accent = accent;
            this.accentAlt = accentAlt;
            this.success = success;
            this.dark = dark;
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(2400);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.REVERSE);
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override protected void onDetachedFromWindow() {
            if (animator != null) animator.cancel();
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float r = Math.min(w, h) * 0.44f;

            int primaryColor = kind == 8 ? success : accent;
            int secondaryColor = kind == 8 ? accent : accentAlt;

            // Outer pulsing halo
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(Color.argb((int) (26 + 22 * phase),
                    Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)));
            canvas.drawCircle(cx, cy, r * (0.88f + 0.12f * phase), paint);

            // Inner gradient badge
            paint.setShader(new LinearGradient(cx - r * 0.6f, cy - r * 0.6f, cx + r * 0.6f, cy + r * 0.6f,
                    primaryColor, secondaryColor, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r * 0.62f, paint);
            paint.setShader(null);

            // Center crisp vector glyph
            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(r * 0.085f);

            float s = r * 0.28f;
            if (kind == 8) {
                // Checkmark
                canvas.drawLine(cx - s * 0.8f, cy + s * 0.05f, cx - s * 0.15f, cy + s * 0.7f, paint);
                canvas.drawLine(cx - s * 0.15f, cy + s * 0.7f, cx + s * 0.9f, cy - s * 0.55f, paint);
            } else if (kind == 0 || kind == 7) {
                // Two linked phones + signal arc
                RectF p1 = new RectF(cx - s * 1.1f, cy - s * 0.85f, cx - s * 0.2f, cy + s * 0.85f);
                RectF p2 = new RectF(cx + s * 0.2f, cy - s * 0.85f, cx + s * 1.1f, cy + s * 0.85f);
                canvas.drawRoundRect(p1, s * 0.2f, s * 0.2f, paint);
                canvas.drawRoundRect(p2, s * 0.2f, s * 0.2f, paint);
            } else if (kind == 1) {
                // Shield lock
                RectF sh = new RectF(cx - s * 0.75f, cy - s * 0.85f, cx + s * 0.75f, cy + s * 0.85f);
                canvas.drawRoundRect(sh, s * 0.35f, s * 0.35f, paint);
                canvas.drawCircle(cx, cy, s * 0.22f, paint);
            } else {
                // Waves / Audio / Setup rings
                canvas.drawCircle(cx, cy, s * 0.32f, paint);
                paint.setAlpha((int) (140 + 115 * phase));
                canvas.drawCircle(cx, cy, s * (0.72f + 0.14f * phase), paint);
                paint.setAlpha(255);
            }
        }
    }
}
