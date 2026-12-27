package test.form;
import android.app.Activity; import android.content.*; import android.os.Bundle; import android.widget.TextView;
/** Acts as a hostile app that tries to open the password picker and receive the answer. */
public class Attack extends Activity { TextView t;
  @Override protected void onCreate(Bundle b) { super.onCreate(b); t = new TextView(this); setContentView(t);
    String target = getIntent().getStringExtra("target");
    try { startActivityForResult(new Intent().setClassName(getIntent().getStringExtra("app"), "com.hegocre.nextcloudpasswords.ui.activities." + target), 1); t.setText("started " + target); }
    catch (SecurityException e) { t.setText("refused " + target); } } }
