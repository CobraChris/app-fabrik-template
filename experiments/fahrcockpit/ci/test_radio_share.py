#!/usr/bin/env python3
"""Real Android framework smoke test on synthetic emulator, no real data or routes."""
import subprocess, time, re, xml.etree.ElementTree as ET

PKG = "com.cobrachris.fahrcockpit"
ACT = PKG + "/.RadioDiagnosisActivity"
def adb(*args, check=True):
    return subprocess.run(["adb",*args], check=check, capture_output=True, text=True, timeout=30).stdout
def screen():
    adb("shell","uiautomator","dump","/sdcard/radio-ui.xml")
    return ET.fromstring(adb("shell","cat","/sdcard/radio-ui.xml"))
def find_text(text, timeout=45, button_id=None):
    until=time.monotonic()+timeout
    last=[]
    while time.monotonic()<until:
        try:
            nodes=list(screen().iter("node"))
            last=[(n.get("text"),n.get("resource-id"),n.get("package")) for n in nodes if n.get("text")]
            for n in nodes:
                if n.get("package")!=PKG or (n.get("text") or "").casefold()!=text.casefold():
                    continue
                # Native AlertDialog buttons may be rendered in uppercase.
                # Require the exact positive button, never a generic coordinate.
                if button_id is not None and (n.get("resource-id")!=button_id
                    or n.get("clickable")!="true" or n.get("enabled")!="true"):
                    continue
                return n
        except (ET.ParseError, subprocess.SubprocessError):
            pass
        time.sleep(1)
    raise AssertionError("Android UI missing: "+text+"; synthetic screen nodes: "+repr(last))
def tap(text):
    n=find_text(text,button_id="android:id/button1")
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    assert x2>x1 and y2>y1, "confirmation button has no visible bounds"
    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
def saved():
    return adb("shell","run-as",PKG,"cat","shared_prefs/radio_diagnosis_v2.xml",check=False)

# Verify system resolver sees the exact Android bugreport MIME, not only an explicit component.
resolved=adb("shell","cmd","package","query-activities","--brief","-a","android.intent.action.SEND_MULTIPLE","-t","application/vnd.android.bugreport")
assert "RadioDiagnosisActivity" in resolved, resolved
adb("shell","pm","clear",PKG)
adb("shell","am","start","-W","-n","com.cobrachris.radiofixture/.SenderActivity")
find_text("Fehlerbericht lokal auswerten?")
print("PASS: actual Android consent dialog reached",flush=True)
assert "FAST_FORWARD" not in saved(), "parsed before user consent"
tap("Auswerten")
until=time.monotonic()+60
while time.monotonic()<until:
    report=saved()
    if "FAST_FORWARD | UP" in report: break
    time.sleep(1)
else: raise AssertionError("filtered report not committed")
assert "FAST_FORWARD | DOWN" in report
# Parse SharedPreferences XML rather than rely on serializer escaping.
filtered=ET.fromstring(report).find("./string[@name='filtered']")
assert filtered is not None and filtered.text, "missing stored filtered result"
assert "Kanal bestätigt: 2 | nur AVRCP-Signatur (unbestätigt): 0" in filtered.text, filtered.text
assert filtered.text.count("AVCTP-Kanal bestätigt")==2, filtered.text
assert "SYNTHETIC_PRIVATE_MARKER" not in report
assert "content://" not in report
adb("shell","am","force-stop",PKG)
adb("shell","am","start","-W","-n",ACT)
find_text("Auswertung fertig und lokal gespeichert.")
assert saved()==report, "filtered output lost after process restart"
print("PASS: MIME resolver, real cross-app URI grant, consent, parsed events, privacy and process restart persistence")
