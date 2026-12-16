P=hu.koltsegvetes.app.debug; O=/tmp/kepek; mkdir -p $O
shot(){ sleep "${2:-2}"; adb exec-out screencap -p > "$O/$1.png"; }
ui(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb exec-out cat /sdcard/u.xml; }
# koppintás felirat vagy leírás alapján
tap(){ ui > /tmp/u.xml; python3 - "$1" "${2:-0}" > /tmp/xy <<'P'
import re,sys
import xml.etree.ElementTree as E
t,n=sys.argv[1],int(sys.argv[2]); m=[]
for x in E.parse('/tmp/u.xml').iter('node'):
    if t in (x.get('text'),x.get('content-desc')): m.append(x.get('bounds'))
if len(m)>n:
    a=list(map(int,re.findall(r'\d+',m[n]))); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
if [ -s /tmp/xy ]; then adb shell input tap $(cat /tmp/xy); else echo "NINCS: $1" | tee -a $O/naplo.txt; fi; sleep 1.5; }
alive(){ adb shell pidof $P >/dev/null && echo "fut: $1" >> $O/naplo.txt || echo "LEALLT: $1" >> $O/naplo.txt; }
start(){ adb shell am start -W -n $P/hu.koltsegvetes.app.MainActivity >> $O/naplo.txt; sleep 5; }
key(){ for k in "$@"; do tap "$k"; done; }
add(){ tap "Új tétel"; tap "$1"; shift; key "$@"; tap "Mentés"; sleep 1; }
adb logcat -c
adb install /tmp/uj.apk; start; alive "indul"
add "Élelmiszer" 9 "Három nulla"; add "Élelmiszer" 2 5 "Három nulla"; add "Szórakozás" 4 "Három nulla"; add "Egészség" 1 2 "Három nulla"
tap "Tételek"; shot 01-tetelek
tap "Szűrés"; shot 02-panel
tap "Kiadás"; tap "Élelmiszer"; tap "Szórakozás"; shot 03-kategoriak
tap "Legalább"; adb shell input text 5000; sleep 1; shot 04-billentyuzet
adb shell input keyevent 4; sleep 1; tap "Legnagyobb elöl"; shot 05-kitoltve
tap "2 tétel mutatása"; shot 06-szurt; alive "szurt"
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; shot 07-elforgatva 4; adb shell settings put system user_rotation 0; sleep 3
tap "Kategóriák"; tap "Tételek"; shot 08-visszajott
tap "Keresés"; shot 09-kereses; tap "Keresés bezárása"
tap "Szűrő kikapcsolása"; shot 10-kikapcsolva
tap "Statisztika"; tap "Élelmiszer"; shot 11-statisztikabol
adb shell input keyevent 4; shot 12-vissza
adb shell input keyevent 4; shot 13-vissza2
tap "Tételek"; adb shell wm density 520; sleep 4; shot 14-keskeny; tap "Szűrés"; shot 15-keskeny-panel
adb shell wm density reset; adb shell cmd uimode night yes; sleep 4; shot 16-sotet; alive "vege"
adb logcat -d -b crash > $O/osszeomlas.txt; adb logcat -d | grep -E "AndroidRuntime|WM-Worker|koltsegvetes" | tail -80 > $O/log.txt
cat $O/naplo.txt; echo "--- crash"; head -40 $O/osszeomlas.txt; true
