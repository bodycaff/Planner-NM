"""Junta à app Android gerada pelo Capacitor o registo automático por localização."""
import pathlib, re, shutil
root = pathlib.Path('android/app')
src = root / 'src/main/java/com/nm/planner'
for f in pathlib.Path('ci/android').glob('*.java'):
    shutil.copy(f, src / f.name)

main = src / 'MainActivity.java'
main.write_text('''package com.nm.planner;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(GeofencePlugin.class);
        super.onCreate(savedInstanceState);
    }
}
''')

man = root / 'src/main/AndroidManifest.xml'
m = man.read_text()
perms = ''.join(f'    <uses-permission android:name="android.permission.{p}" />\n' for p in [
    'ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION', 'ACCESS_BACKGROUND_LOCATION',
    'ACCESS_WIFI_STATE', 'RECEIVE_BOOT_COMPLETED', 'POST_NOTIFICATIONS'])
m = m.replace('<application', perms + '\n    <application', 1)
recv = '''
        <receiver android:name=".GeofenceReceiver" android:exported="false" />
        <receiver android:name=".BootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
            </intent-filter>
        </receiver>
    </application>'''
m = m.replace('</application>', recv, 1)
man.write_text(m)

g = root / 'build.gradle'
g.write_text(g.read_text() + "\ndependencies {\n    implementation 'com.google.android.gms:play-services-location:21.3.0'\n}\n")
print('android patched')
