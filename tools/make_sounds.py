"""Cuts, loops and layers downloaded recordings (all CC0, from the FSD50K collection). Nothing is synthesized.
Usage: make_sounds.py <assets-src/snd> <resources>"""
import sys, os, re, subprocess, wave, json, numpy as np, concurrent.futures as cf
from scipy import signal as sg
SRC, RES = sys.argv[1], sys.argv[2]; SR = 44100; OUT = f'{RES}/assets/noclip/sounds'; os.makedirs(OUT, exist_ok=True)
def load(i):
    w = wave.open(f'{SRC}/{i}.wav'); a = np.frombuffer(w.readframes(w.getnframes()), '<i2').astype(float)/32768; a = a.reshape(-1, w.getnchannels()).mean(1); r = w.getframerate(); return a if r == SR else sg.resample_poly(a, SR, r)
def flt(x, lo=None, hi=None):
    if lo: x = sg.sosfiltfilt(sg.butter(2, lo, 'hp', fs=SR, output='sos'), x)
    if hi: x = sg.sosfiltfilt(sg.butter(2, hi, 'lp', fs=SR, output='sos'), x)
    return x
def level(x, w=.02): n = int(w*SR); return np.sqrt(np.convolve(x*x, np.ones(n)/n, 'same')+1e-12)
def fade(x, a=.004, b=.05): x = x.copy(); a = min(int(a*SR), len(x)//2); b = min(int(b*SR), len(x)//2); x[:a] *= np.linspace(0, 1, a); x[len(x)-b:] *= np.linspace(1, 0, b)**1.5; return x
def slow(x, p):  # p < 1: deeper and longer, like a tape
    return np.interp(np.arange(0, len(x)-1, p), np.arange(len(x)), x)
def events(x, gap=.12, th=.10, least=.004):  # the separate noises of a recording
    e = level(x); on = e > e.max()*th; g = int(gap*SR); ix = np.flatnonzero(on); cut = np.flatnonzero(np.diff(ix) > g); a = np.r_[ix[0], ix[cut+1]]; b = np.r_[ix[cut], ix[-1]]; o = []
    for s, t in zip(a, b):
        if t-s > least*SR: o.append(x[max(0, s-int(.012*SR)):min(len(x), t+int(.12*SR))])
    return o
def norm(x, rms=None, p=.92):
    x = x-x.mean(); pk = np.abs(x).max()+1e-9
    if rms is None: return x/pk*p
    a = level(x, .05); g = rms/np.sqrt((x[a > a.max()*.1]**2).mean()+1e-12); return np.tanh(x*g*1.0/p)*p
def ogg(name, x, ch=1): subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', str(ch), '-i', '-', '-c:a', 'libvorbis', '-q:a', '4', f'{OUT}/{name}.ogg'], input=x.astype('<f4').tobytes(), check=True)
USED = {}; NOW = [None]
def clip(i, p=1, lo=45, hi=None, a=0, b=None, trim=True):
    USED.setdefault(NOW[0], set()).add(i); x = load(i); x = x[int(a*SR):None if b is None else int(b*SR)]; x = flt(x, lo, hi if p == 1 else None)
    if trim: e = level(x); k = np.flatnonzero(e > e.max()*.05); x = x[max(0, k[0]-200):k[-1]+int(.1*SR)]
    if p != 1: x = slow(x, p); x = flt(x, None, hi) if hi else x
    return x
def nth(i, n, p=1, **k): NOW_ = clip(i, **k); e = sorted(events(NOW_), key=lambda s: -np.abs(s).max()); return slow(e[n % len(e)], p)
def mix(*L):  # (sound, volume, second)
    n = max(int((q[2] if len(q) > 2 else 0)*SR)+len(q[0]) for q in L); y = np.zeros(n)
    for q in L: s = int((q[2] if len(q) > 2 else 0)*SR); y[s:s+len(q[0])] += norm(q[0], p=1)*q[1]
    return y
def ring(x, sec, seed):  # an endless piece out of a short one: overlapping parts of it, taken from different places
    rng = np.random.default_rng(seed); n = int(sec*SR); L = min(len(x), int(6*SR)); L = max(L, int(1.2*SR)) if len(x) > 1.2*SR else len(x); f = min(L//3, int(1.0*SR)); y = np.zeros(n); w = np.ones(L); r = np.linspace(0, 1, f); w[:f] = np.sin(r*np.pi/2); w[L-f:] = np.cos(r*np.pi/2); k = max(1, round(n/(L-f))); h = n/k
    for j in range(k):
        s = int(rng.integers(0, len(x)-L+1)); ix = (int(j*h)+np.arange(L)) % n; y[ix] += x[s:s+L]*w
    return y
D = 26; R = {}
def snd(f): R[f.__name__] = f; return f
def bed(name, rms, *L):  # stereo loop; every layer: clip, volume
    o = []
    for side in (0, 1):
        y = np.zeros(int(D*SR))
        for j, (x, v) in enumerate(L): q = ring(x, D, side*50+j); y += q/np.sqrt((q*q).mean()+1e-12)*v
        o.append(y)
    y = np.stack(o, 1); y = np.tanh(y/np.sqrt((y*y).mean())*rms/.92)*.92; ogg(name, y, 2)
def one(name, x, rms=None, p=.92): ogg(name, fade(norm(x, rms, p)))
def many(name, L, rms=None, p=.92):
    for i, x in enumerate(L): one(f'{name}_{i}', x, rms, p)
@snd
def rooms1(): bed('hum_lobby', .16, (clip(434344, lo=80), 1), (clip(394731, hi=1500), .35), (clip(232935), .3)); bed('hum_garage', .11, (clip(119067, .55, hi=900), 1), (clip(136251, .5, hi=500), .4), (clip(392668, .8), .12)); bed('hum_pipes', .13, (clip(395883, .7, hi=1400), 1), (clip(234782, .8, hi=6000), .10), (clip(406110, .5, hi=400), .7), (clip(249806), .12))
@snd
def rooms2(): bed('hum_electric', .13, (clip(394731), 1), (clip(367175, .5, hi=700), .6), (clip(341612, hi=9000), .10)); bed('hum_office', .09, (clip(371244, hi=2500), 1), (clip(232935), .25)); bed('hum_hotel', .08, (clip(232794, .6, hi=700, a=3, b=8), 1), (clip(371583), .22), (clip(238498, .6, hi=1600), .10))
@snd
def rooms3(): bed('hum_dark', .12, (clip(275290, .42, hi=500), 1), (clip(410369, .6), .5)); bed('hum_ocean', .15, (clip(190918, .38, hi=700), 1), (clip(190915, .3, hi=300), .8), (clip(380156, .28, hi=500), .10)); bed('hum_cave', .09, (clip(26189, .55, hi=700), 1), (clip(343741), .55), (clip(249806, .8), .25))
@snd
def rooms4(): bed('hum_suburbs', .08, (clip(424871), .6), (clip(159727, hi=5000), .35), (clip(336652, .7, hi=900), .6)); bed('hum_field', .11, (clip(424740), 1), (clip(336652), .6)); bed('hum_city', .11, (clip(256862, .8), 1), (clip(113176, .8), .4)); bed('hum_pool', .08, (clip(364694, .75, hi=2200), .7), (clip(371244, .8, hi=900), .6), (clip(34269, .9), .35))
@snd
def rooms5():
    bed('hum_party', .12, (clip(431453, .85), 1), (clip(371583), .15), (clip(434344), .12)); bed('hum_alarm', .16, (clip(405592), 1), (clip(405585, .5, hi=900), .5)); b = clip(429539, .84); d = clip(275289, .75, hi=1100); m = clip(392055, .6, hi=4500); o = []
    for s in (0, 1): n = len(b)*5; y = np.tile(norm(b, p=1), 5)+ring(d, n/SR, s)[:n]*.75+ring(m, n/SR, 9+s)[:n]*.9; o.append(y)
    y = np.stack(o, 1); y = np.tanh(y/np.sqrt((y*y).mean())*.20); ogg('chase_loop', y, 2); bed('near_loop', .12, (clip(275290, .5, hi=700), 1), (clip(410369, .8), .5), (clip(319532, .35, hi=3000), .12))
@snd
def things1():
    t = clip(346694, .55, hi=180); t = t[:int(.35*SR)]; one('heartbeat', mix((fade(t, b=.15), 1), (fade(t, b=.15), .7, .24))); one('breath', clip(434549), .12); one('click', nth(366897, 0), None, .6); one('door_open', clip(216881), .13); one('door_locked', clip(364682), .15); one('door_slam', nth(372901, 0), None); many('knock', [clip(347609), clip(336391, .9), clip(254981)], .16); one('breaker', mix((nth(262510, 0), 1), (clip(48980, .8), .5)), None)
@snd
def things2():
    v = clip(395881, .9); one('power_down', v[-int(5*SR):], .14); one('power_up', clip(262510)[:int(5*SR)], .13); one('elevator_ding', clip(18768), .13); one('locker', clip(209656), None, .8); one('glitch', clip(50700)[:int(.8*SR)], .16); one('fall', mix((clip(60011, .22), 1), (fade(clip(256862, 1.2)[:int(3*SR)], .3, .4), .8), (clip(60002, .3), .7, 1.2)), .16)
    e = clip(50725, hi=1100); many('step_far', [e[int(a*SR):int((a+3.2)*SR)] for a in (1, 6, 12)]+[clip(389659, .85, hi=1100)[:int(3*SR)]], .08); many('whisper', [clip(234044), clip(223412), clip(316797)[:int(6*SR)], clip(179661)[:int(6*SR)]], .10); many('drip', [nth(249806, 0), nth(34269, 0), nth(34268, 0)], None, .6); many('creak', [clip(248258), clip(273466, .8), clip(164494), clip(323563, .7)], .10)
@snd
def things3():
    one('bang', nth(345042, 0), None); many('distant_howl', [clip(398430, .7, hi=1300), clip(369589, .7, hi=1200)[:int(7*SR)], clip(380156, .75, hi=1200)[:int(7*SR)]], .09); many('metal_drag', [clip(391752, .6, hi=4000)[:int(5*SR)], clip(83507, .7, hi=3500)[:int(5*SR)]], .10); one('phone', clip(332073), .13); one('tape_static', mix((clip(102696), 1), (clip(371583), .8))[:int(4*SR)], .10); one('search', clip(383157)[:int(3*SR)], .12)
@snd
def life1():
    many('howler_idle', [clip(377337, .72)[int(a*SR):int((a+3.4)*SR)] for a in (0, 6, 12)], .12); one('howler_scream', mix((clip(433735, .62)[:int(2.6*SR)], 1), (clip(410343, .8)[:int(2.6*SR)], .8)), .28); many('howler_step', [nth(371017, i, .7, hi=1800) for i in range(4)], None, .8)
    many('hound_growl', [clip(372537, .62), clip(372536, .62), clip(372533, .62)], .14); g = clip(434049, .8); many('hound_bark', [nth(425662, i, .74) for i in range(2)]+[clip(270590, .62)], None); many('hound_step', [nth(260808, i) for i in range(4)], None, .55)
@snd
def life2():
    many('smiler_idle', [clip(202102, 1.25)[int(a*SR):int((a+1.8)*SR)] for a in (0, 2)]+[clip(145363)], None, .5); one('smiler_attack', mix((clip(340940), 1), (clip(196128, 1.1)[:int(2.5*SR)], .5)), .26); one('stealer_reveal', mix((clip(160828)[:int(2.4*SR)], .8), (clip(234237)[:int(2.4*SR)], .7), (clip(402861, .8), .9, .8)), .2); one('stealer_attack', mix((clip(222589, .9), 1), (clip(402861), .8)), .26); b = clip(426229); many('stealer_breath', [b[:int(2.6*SR)], b[int(3.2*SR):int(6*SR)], clip(396048)], .09)
@snd
def life3():
    h = clip(183565, .82, hi=2500); many('faceling_hum', [h[int(a*SR):int((a+5)*SR)] for a in (0, 8, 15)], .09); one('faceling_attack', mix((clip(343897, .8, hi=1500), 1), (clip(178313, .8, hi=1100)[:int(3*SR)], .8)), .2); m = clip(234237, .75); many('clump_idle', [m[int(a*SR):int((a+2.6)*SR)] for a in (0, 5, 11)], .11); one('clump_drop', mix((clip(187136, .7), 1), (clip(361030, .8), .8, .02), (clip(355052, .8), .6, .05), (clip(196128)[:int(1*SR)], .5)), None); g = clip(328816, .9); many('clump_roll', [mix((g[int(a*SR):int((a+.9)*SR)], .6), (nth(50725, int(a), .7, hi=1200), .8, .1)) for a in (1, 4, 8)], None, .75)
@snd
def life4():
    many('wretch_moan', [clip(196723, .9), clip(196721, .9), clip(377737, .85)[:int(4*SR)], clip(135154, .9)[:int(4*SR)]], .12); many('wretch_scream', [clip(406088, .85), clip(400183, .82)], .24); d = clip(62303, .8); many('wretch_step', [fade(d[int(a*SR):int((a+.38)*SR)], .06, .2) for a in (1, 3, 5)], None, .5)
    many('party_laugh', [clip(219778, .82), clip(203528, .8), clip(263708, .85)], .11); one('party_attack', mix((clip(243022, .85), 1), (clip(315936, .9)[:int(2.6*SR)], .7)), .24); many('party_step', [nth(62474, i) for i in range(3)], None, .5); many('leviathan_call', [clip(380156, .30, hi=900)[int(a*SR):int((a+9)*SR)] for a in (0, 28)], .2); one('leviathan_attack', clip(185069, .55, hi=2200)[:int(3.5*SR)], .28); one('caught', mix((clip(381951), 1), (clip(430977), .9)), .32); one('sting', mix((clip(430977), 1), (clip(273059, .6), .5)), .2)
@snd
def life5():
    many('patient_step', [nth(62474, i, .72, hi=2600) for i in range(3)], None, .7); b = clip(434549, .62, hi=3800); many('patient_breath', [b[:int(4*SR)], clip(396048, .7, hi=3000)], .10); one('patient_gone', mix((clip(60002, .55), .5), (clip(196128, .7)[:int(1.6*SR)], .7), (nth(48980, 0, .7), .8)), .17); one('patient_rush', mix((clip(430977, .75), 1), (clip(430712, .7)[:int(2.6*SR)], .6), (clip(319532, .8)[:int(2.6*SR)], .5)), .26); many('lamp_out', [mix((nth(366897, 0, .8), .8), (nth(262510, 0, 1.2), .5)), mix((nth(366897, 0, .7), .9), (clip(48980, 1.1), .5))], None, .6)
@snd
def local1():
    c = clip(340608, .55, hi=2600); many('plaster_scrape', [c[:int(1.9*SR)], clip(340608, .42, hi=1800)[:int(2.4*SR)]], .11); one('plaster_break', mix((clip(132929, .9)[int(.1*SR):int(2.4*SR)], .8), (nth(345042, 0, .8), .9)), None); r = clip(329356, .8); many('snare_rattle', [r[:int(1.6*SR)], r[int(1.4*SR):int(3*SR)]], .10); one('snare_hook', mix((clip(433611, .9), 1), (clip(329356, .9)[:int(1.1*SR)], .7, .12)), None); one('snare_snap', mix((clip(394099, .85), 1), (clip(329356, 1.1)[:int(.7*SR)], .35, .3)), None)
    w = clip(191245, .55, lo=70); many('moth_wing', [w[int(a*SR):int((a+1.5)*SR)] for a in (2, 9, 18)], .13); many('pane_tap', [clip(235497, .8), clip(235496, .75)], None, .7); g = clip(344712, .55, hi=5000); one('pane_take', mix((g[int(4*SR):int(6.6*SR)], .8), (clip(430977, .85), .9), (clip(235496, .5), .8)), .26)
@snd
def local2():
    one('host_bell', nth(221515, 0), None, .8); many('host_step', [nth(62474, i, .92, hi=5200) for i in range(3)], None, .6); one('host_offend', mix((clip(365844, .5, hi=2600)[:int(2.4*SR)], .8), (clip(372537, .45)[:int(2.4*SR)], .8), (nth(221515, 0, .45), .7)), .24); one('borer_rumble', mix((clip(431390, .7, hi=900), 1), (clip(132929, .4, hi=700)[:int(3.6*SR)], .7)), .24); one('borer_burst', mix((clip(132929, .75)[:int(3*SR)], 1), (clip(380156, .5, hi=1500)[:int(3*SR)], .8), (nth(345042, 0, .6), .8)), .32)
    many('watch_turn', [clip(248258, .6), clip(273466, .55)], .11); one('watch_siren', clip(262278, .92)[int(2*SR):int(11*SR)], .22); one('phone_up', nth(269379, 0), None, .7); one('dial_tone', clip(188694)[:int(3.5*SR)], .08); one('call_ring', flt(clip(332073)[:int(2.2*SR)], 350, 2600), .06); q = clip(178820); one('call_busy', np.tile(np.r_[q[:int(.5*SR)], np.zeros(int(.5*SR))], 4), .09); one('eat', clip(365844, .85)[int(2*SR):int(4.6*SR)], .10); one('sign', clip(214854, .9)[:int(1.6*SR)], .09)
@snd
def voices():
    def far(x): return flt(x, 140, 4200)
    many('voice_hey', [far(nth(156510, 0, .95)), far(clip(170786)[:int(1.3*SR)])], .15); many('voice_help', [far(clip(316648, .92)), far(clip(351598)[:int(4*SR)])], .14); w = [q for q in events(clip(332129, .95), .35) if len(q) > .7*SR]; many('voice_wait', [far(w[0]), far(w[2]), far(events(clip(331907, .95), .35)[0])], .13); many('voice_here', [far(clip(192172)), far(clip(219766, .95))], .13); many('voice_who', [far(clip(123346, .93)), far(clip(399638, .95))], .13); many('voice_come', [far(clip(242647, .93)), far(clip(179661)[:int(5*SR)])], .12)
@snd
def levels2():
    bed('hum_white', .05, (clip(434344, .5, hi=900), 1), (clip(232935, .5, hi=1200), .5)); bed('hum_flats', .08, (clip(371244, .8, hi=1400), 1), (clip(232935), .4), (clip(371583, .8), .10)); bed('hum_night', .09, (clip(202749), .7), (clip(188295, .8, hi=2600), .5), (clip(395222, .8), .25)); bed('hum_attic', .09, (clip(327771, .7, hi=1600), 1), (clip(256862, .6, hi=900), .6))
@snd
def levels3():
    bed('hum_ruin', .10, (clip(26189, .5, hi=600), 1), (clip(249806, .8), .30), (clip(113175, .6, hi=900), .6)); bed('hum_moon', .08, (clip(410369, .4), .6), (clip(113173, .45, hi=700), 1)); bed('hum_arcade', .10, (clip(242138, .85, hi=3500), .6), (clip(394731, hi=1200), .8), (clip(371244), .5)); bed('hum_mall', .08, (clip(371244, .7, hi=1200), 1), (clip(188295, .6, hi=1500), .35), (clip(232935), .3)); bed('hum_court', .05, (clip(113173, .7, hi=900), 1), (clip(232935, .7), .3))
@snd
def local3():
    one('coin', clip(186391), None, .7); one('game_on', clip(404763, .8), .10); one('choir', clip(126543, .7, hi=4000)[:int(7*SR)], .14)
def go(n): NOW[0] = n; R[n](); return n, sorted(USED.get(n, []))
if __name__ == '__main__':
    ids = set()
    with cf.ProcessPoolExecutor(6) as ex:
        for n, u in ex.map(go, sys.argv[3:] or list(R)): ids |= set(u); print('ok', n)
    if not sys.argv[3:]: json.dump(sorted(ids), open(f'{SRC}/used.json', 'w'))
