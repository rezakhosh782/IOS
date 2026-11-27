package com.itamas;
import android.content.Context;
public final class LocalizationTests {
    private static void equal(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("expected=" + expected + " actual=" + actual);
    }
    public static void main(String[] args) {
        Context context = new Context();
        AppLocalization.initialize(context);
        equal("Settings", AppLocalization.t("Settings"));
        AppLocalization.setLanguage(context, "fa");
        equal("تنظیمات", AppLocalization.t("Settings"));
        equal("لغو", AppLocalization.t("Cancel"));
        equal("09123456789", AppLocalization.asciiDigits("۰۹۱۲۳۴۵۶۷۸۹"));
        equal("+123*#", AppLocalization.asciiDigits("+١٢٣*#"));
        equal("payload_opaque", AppLocalization.t("payload_opaque"));
        equal("پایان مهلت تا 02:05", String.format(java.util.Locale.US,
                AppLocalization.t("Expires in %02d:%02d"), 2, 5));
        // A separate context cannot overwrite the original context's persisted choice.
        AppLocalization.setLanguage(new Context(), "en");
        AppLocalization.initialize(context);
        equal("تنظیمات", AppLocalization.t("Settings"));
        AppLocalization.setLanguage(context, "unsupported");
        equal("Settings", AppLocalization.t("Settings"));
        equal("error=[external text] code=42", DebugRedactor.withoutCjk("error=\u9519\u8bef code=42"));
        equal("خطا code=42", DebugRedactor.withoutCjk("خطا code=42"));
        equal("[external text]", DebugRedactor.withoutCjk(new String(Character.toChars(0x20000))));
        equal("token=[redacted]", DebugRedactor.sanitize("token=secret-value"));
        System.out.println("Localization tests passed: catalog, persisted selection, fallback, format placeholders, Persian/Arabic digits, CJK logs and redaction");
    }
}
