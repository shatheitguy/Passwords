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
        com.example.password.debug.test/androidx.test.runner.AndroidJUnitRunner

Start with an emulator where the app is not logged in, and only with this server: the test creates
and deletes entries.

To test end-to-end encryption, install PyNaCl, start the server with `--encrypted` and add
`-e master correct\ horse\ battery` to the last command.

Another build that is installed as well, like the signed release, is tested with `-e app <its app ID>`.
