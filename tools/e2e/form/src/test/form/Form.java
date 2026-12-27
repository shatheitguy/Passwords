package test.form;
import android.app.Activity; import android.os.Bundle; import android.text.InputType; import android.view.View;
import android.webkit.WebView; import android.widget.*; import android.view.autofill.AutofillManager;
/** Screens to fill in: --es kind login | otp | otp6 | web */
public class Form extends Activity {
  EditText field(LinearLayout l, String hint, int type, String... autofill) {
    EditText e = new EditText(this); e.setId(View.generateViewId()); e.setHint(hint); e.setInputType(type);
    if (autofill.length > 0) e.setAutofillHints(autofill); l.addView(e, new LinearLayout.LayoutParams(-1, 130)); return e; }
  @Override protected void onCreate(Bundle b) { super.onCreate(b); setTitle("Form");
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(30, 60, 30, 30);
    String k = getIntent().getStringExtra("kind"); if (k == null) k = "login";
    int number = InputType.TYPE_CLASS_NUMBER;
    TextView t = new TextView(this); t.setText("Form " + k); l.addView(t);
    if (k.equals("login")) { field(l, "User name", InputType.TYPE_CLASS_TEXT, View.AUTOFILL_HINT_USERNAME);
      field(l, "Password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, View.AUTOFILL_HINT_PASSWORD); }
    else if (k.equals("otp")) field(l, "Verification code", number);
    else if (k.equals("otp6")) for (int i = 1; i <= 6; i++) field(l, "Digit " + i, number, "one-time-code");
    else if (k.equals("other")) field(l, "Search", InputType.TYPE_CLASS_TEXT);
    else { WebView w = new WebView(this); w.getSettings().setJavaScriptEnabled(true);
      w.loadDataWithBaseURL("https://testbank.example/login", "<meta name=viewport content='width=device-width'><form>"
        + "<input name=user autocomplete=username placeholder=User><br><br><input name=pass type=password autocomplete=current-password placeholder=Pass onchange=\"document.getElementById('o').textContent='pw='+this.value\">"
        + "<p id=o></p><br><input name=code autocomplete=one-time-code placeholder=Code></form>", "text/html", "utf-8", null);
      l.addView(w, new LinearLayout.LayoutParams(-1, -1)); }
    if (k.equals("login")) { Button s = new Button(this); s.setText("Sign in"); l.addView(s);
      s.setOnClickListener(v -> { getSystemService(AutofillManager.class).commit(); finish(); }); }
    setContentView(l); } }
