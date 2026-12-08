"""Prepara o projeto Android gerado pelo Capacitor.
Uso: python3 ci/patch-android.py <pasta android> <full|noloc>
  full  -> com registo automático por localização
  noloc -> sem localização (para diagnóstico)"""
import pathlib, shutil, sys
base = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else 'android')
mode = sys.argv[2] if len(sys.argv) > 2 else 'full'
root = base / 'app'
src = root / 'src/main/java/com/nm/planner'

if mode == 'full':
    for f in pathlib.Path('ci/android').glob('*.java'):
        shutil.copy(f, src / f.name)
    (src / 'MainActivity.java').write_text('''package com.nm.planner;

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
    m = m.replace('</application>', '''
        <receiver android:name=".GeofenceReceiver" android:exported="false" />
        <receiver android:name=".BootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
            </intent-filter>
        </receiver>
    </application>''', 1)
    man.write_text(m)

g = root / 'build.gradle'
extra = '''
android {
    signingConfigs {
        planner {
            storeFile file("${rootDir}/../ci/release.keystore")
            storePassword 'plannernm'
            keyAlias 'planner'
            keyPassword 'plannernm'
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.planner
            minifyEnabled false
        }
    }
}
'''
if mode == 'full':
    extra += "\ndependencies {\n    implementation 'com.google.android.gms:play-services-location:21.3.0'\n}\n"
g.write_text(g.read_text() + extra)
print('android patched:', base, mode)
