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
add "Élelmiszer" 9 "Három nulla"
shot 01-ho
tap "Nap"; shot 02-nap; tap "Hét"; shot 03-het; tap "Tételek"; shot 04-tetelek-het; tap "Év"; shot 05-tetelek-ev
tap "Naptár és egyedi időszak"; shot 06-naptar; tap "Mindig"; shot 07-mindig; tap "Hó"; tap "Keretek"; shot 08-keretek; tap "Statisztika"; shot 09-statisztika
adb shell wm density 520; sleep 3; shot 10-keskeny; alive "vege"
adb logcat -d -b crash > $O/osszeomlas.txt; adb logcat -d | grep -E "AndroidRuntime|WM-Worker|koltsegvetes" | tail -80 > $O/log.txt
cat $O/naplo.txt; echo "--- crash"; head -40 $O/osszeomlas.txt; true
