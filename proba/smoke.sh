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
adb install /tmp/regi.apk; start; alive "regi"
add "Élelmiszer" 9 "Három nulla"; add "Élelmiszer" 9 "Három nulla"; add "Szórakozás" 4 5 "Három nulla"
shot 01-regi-1.5.0
adb shell am force-stop $P
adb install -r /tmp/uj.apk; start; alive "frissites utan"
shot 02-kezdolap
tap "Új tétel"; shot 03-gyakori
tap "Élelmiszer" 0; shot 04-felveve 1; alive "gyakori"
tap "Tételek"; shot 05-tetelek
tap "Keretek"; shot 06-keretek
tap "Statisztika"; shot 07-statisztika
tap "Kategóriák"
tap "Új tétel"; tap "Szórakozás"; key 1 2 5 "Három nulla" Összeadás 3 4 "Három nulla"; shot 08-szamologep
adb shell input keyevent BACK; sleep 1
tap "További műveletek"; shot 09-menu 1
tap "Kategóriák szerkesztése"; tap "Sorrend módosítása"; shot 10-sorrend
ui > /tmp/u.xml; python3 - > /tmp/xy <<'P'
import re
import xml.etree.ElementTree as E
h=[list(map(int,re.findall(r'\d+',x.get('bounds')))) for x in E.parse('/tmp/u.xml').iter('node') if (x.get('content-desc') or '').endswith('áthelyezése')]
c=lambda b:((b[0]+b[2])//2,(b[1]+b[3])//2)
if len(h)>3: print(*c(h[3]),*c(h[0]),1200)
P
adb shell input swipe $(cat /tmp/xy); shot 11-athuzva; alive "sorrend"
adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK; shot 12-kezdolap-uj-sorrend
tap "További műveletek"; tap "Színek és témák"; shot 13-temak; adb shell input keyevent BACK; sleep 1
tap "További műveletek"; tap "Zár és automatikus mentés"; shot 14-beallitasok-zar-nelkul
adb shell mkdir -p /sdcard/Documents/Mentes
tap "Mappa kiválasztása"; shot 15-valaszto 3
tap "Show roots"; shot 16-gyokerek
tap "sdk_gphone64_x86_64"; tap "Documents"; tap "Mentes"; shot 17-mappa
tap "USE THIS FOLDER"; tap "Use this folder"; tap "ALLOW"; tap "Allow"; shot 18-mentes-kesz 4; alive "mentes"
adb shell ls -l /sdcard/Documents/Mentes >> $O/naplo.txt; adb shell cat /sdcard/Documents/Mentes/*.csv > $O/mentes.csv
tap "Mentés most"; sleep 2; adb shell ls -l /sdcard/Documents/Mentes >> $O/naplo.txt
adb shell locksettings set-pin 1234 >> $O/naplo.txt 2>&1; adb shell input keyevent BACK; sleep 1
tap "További műveletek"; tap "Zár és automatikus mentés"
ui > /tmp/u.xml; python3 - > /tmp/xy <<'P'
import re
import xml.etree.ElementTree as E
for x in E.parse('/tmp/u.xml').iter('node'):
    if x.get('checkable')=='true':
        a=list(map(int,re.findall(r'\d+',x.get('bounds')))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
adb shell input tap $(cat /tmp/xy); sleep 3
adb shell input text 1234; adb shell input keyevent ENTER; shot 19-zar-bekapcsolva 3; alive "zar"
adb shell am force-stop $P; start
adb shell input keyevent BACK; sleep 1; adb shell input keyevent BACK; shot 20-zarkepernyo 2
tap "Feloldás"; sleep 2; adb shell input text 1234; adb shell input keyevent ENTER; shot 21-feloldva 4; alive "feloldas"
adb logcat -d -b crash > $O/osszeomlas.txt; adb logcat -d | grep -E "AndroidRuntime|WM-Worker|koltsegvetes" | tail -80 > $O/log.txt
cat $O/naplo.txt; echo "--- crash"; head -40 $O/osszeomlas.txt; true
