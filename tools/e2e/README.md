# End-to-end test

`EndToEndTest` drives the real app on an emulator: login, lists, details, editing, and autofill of
passwords and one-time codes into another app. It is skipped unless `e2e` is passed.

    cd tools/e2e
    openssl req -x509 -newkey rsa:2048 -nodes -keyout key.pem -out cert.pem -days 30 \
        -subj "/CN=Test server" -addext "subjectAltName=IP:10.0.2.2"
    python3 server.py &
    form/build.sh && adb install form/out/form.apk
    cd ../.. && ./gradlew :app:installDebug :app:installDebugAndroidTest
    adb shell am instrument -w -e e2e true -e class com.hegocre.nextcloudpasswords.EndToEndTest \
        password.shatheitguy.app.debug.test/androidx.test.runner.AndroidJUnitRunner

Start with an emulator where the app is not logged in, and only with this server: the test creates
and deletes entries.

To test end-to-end encryption, install PyNaCl, start the server with `--encrypted` and add
`-e master correct\ horse\ battery` to the last command.

`LocalModeTest` does the same for the app without a server, and saves backups by hand and automatically. It needs the
form app but no server, and an app that was not set up yet (`adb shell pm clear password.shatheitguy.app.debug`):

    adb shell am instrument -w -e local true -e class com.hegocre.nextcloudpasswords.LocalModeTest \
        password.shatheitguy.app.debug.test/androidx.test.runner.AndroidJUnitRunner

It ends with "Process crashed", because its last step deletes everything and the app restarts itself. Then run
`LocalRestoreTest` in the same way, which starts again with the automatic backup.

Another build that is installed as well, like the signed release, is tested with `-e app <its app ID>`.
