package com.hegocre.nextcloudpasswords.ui.activities

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.IntentCompat
import com.hegocre.nextcloudpasswords.services.autofill.AutofillData
import com.hegocre.nextcloudpasswords.services.autofill.NCPAutofillService

/**
 * The app as opened from the autofill suggestions, where the picked login is returned to be filled
 * in. It is not exported, so only the autofill service of this app can start it.
 */
@RequiresApi(Build.VERSION_CODES.O)
class AutofillActivity : MainActivity() {
    override fun readAutofillData(): AutofillData? = try {
        intent.setExtrasClassLoader(AutofillData::class.java.classLoader)
        IntentCompat.getParcelableExtra(intent, NCPAutofillService.AUTOFILL_DATA, AutofillData::class.java)
    } catch (_: RuntimeException) {
        null
    }
}
