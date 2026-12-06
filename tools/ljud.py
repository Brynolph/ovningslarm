# Skapar appens larmsignaler (WAV) vid bygget. Körs av GitHub Actions före Gradle.
import math, struct, wave, os
SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "raw")

def tone(sec, f1, f2=None, vol=0.8, square=0.35):
    n = int(SR * sec); out = []; ph = 0.0
    for i in range(n):
        t = i / SR
        f = f1 if f2 is None else f1 + (f2 - f1) * (0.5 - 0.5 * math.cos(2 * math.pi * t / sec))
        ph += 2 * math.pi * f / SR
        s = (1 - square) * math.sin(ph) + square * (1 if math.sin(ph) >= 0 else -1)
        env = min(1.0, t / 0.02, (sec - t) / 0.02)
        out.append(s * env * vol)
    return out

def tyst(sec): return [0.0] * int(SR * sec)

def spara(namn, s):
    os.makedirs(OUT, exist_ok=True)
    with wave.open(os.path.join(OUT, namn + ".wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, x)) * 32000)) for x in s))

# Flyglarm: svepande siren, 2 s ljud / 2 s tyst
spara("ljud_flyglarm", (tone(2, 520, 820) + tyst(2)) * 2)
# Viktigt meddelande: stadig ton 3 s, paus 2 s
spara("ljud_viktigt", tone(3, 600, vol=0.75, square=0.2) + tyst(2))
# Faran över: lång stadig ton
spara("ljud_faran", tone(6, 560, vol=0.7, square=0.15) + tyst(1))
# Evakuering: snabb hög-låg
ev = []
for _ in range(8): ev += tone(0.25, 950) + tone(0.25, 650)
spara("ljud_evakuera", ev + tyst(1))
# Skadad: pulserande fallande ton
sk = []
for _ in range(4): sk += tone(0.5, 900, 500, square=0.1) + tyst(0.25)
spara("ljud_skadad", sk + tyst(1))
# Zonbyte: tvåtonsgong
z = []
for _ in range(2): z += tone(0.4, 784, square=0.0) + tone(0.6, 523, square=0.0) + tyst(0.4)
spara("ljud_zon", z + tyst(1))
# Pip: drönare, observationer, meddelanden
p = []
for _ in range(3): p += tone(0.15, 1200) + tyst(0.12)
spara("ljud_pip", p + tyst(1.5))
print("ljud skapade")
