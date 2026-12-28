package dev.noclip.compat;

import de.maxhenkel.voicechat.api.*;
import de.maxhenkel.voicechat.api.audiochannel.*;
import de.maxhenkel.voicechat.api.events.*;
import de.maxhenkel.voicechat.api.opus.*;
import dev.noclip.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.server.level.*;

/** Loaded by Simple Voice Chat only. Remembers the last few sentences of every player, in memory, never on disk. */
@ForgeVoicechatPlugin
public class VoicePlugin implements VoicechatPlugin, Voices.Engine {
    private static final int FRAME = 960, SHORTEST = 30, LONGEST = 250, KEEP = 10; // one frame is 20 ms
    private static final class Memory { List<byte[]> now = new ArrayList<>(); long last; final Deque<List<byte[]>> clips = new ArrayDeque<>(); }
    private final Map<UUID, Memory> memory = new ConcurrentHashMap<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "noclip-voices"); t.setDaemon(true); return t; });
    private volatile VoicechatServerApi api;

    @Override public String getPluginId() { return Noclip.ID; }
    @Override public void registerEvents(EventRegistration r) {
        r.registerEvent(VoicechatServerStartedEvent.class, e -> { api = e.getVoicechat(); Voices.engine = this; });
        r.registerEvent(VoicechatServerStoppedEvent.class, e -> { Voices.engine = null; api = null; memory.clear(); ears.values().forEach(d -> { synchronized (d) { d.close(); } }); ears.clear(); });
        r.registerEvent(MicrophonePacketEvent.class, e -> { if (e.getSenderConnection() != null && !e.isCancelled()) heard(e.getSenderConnection().getPlayer().getUuid(), e.getPacket().getOpusEncodedData()); });
    }

    /** One frame from a microphone. An empty one means that the player stopped talking. */
    void heard(UUID who, byte[] data) {
        if (!Settings.VOICES.get()) { memory.clear(); return; }
        if (data.length > 0) listen(who, data);
        Memory m = memory.computeIfAbsent(who, u -> new Memory());
        synchronized (m) {
            long t = System.nanoTime(); if (data.length == 0 || t - m.last > 400_000_000L || m.now.size() >= LONGEST) finish(m);
            m.last = t; if (data.length > 0) m.now.add(data.clone());
        }
    }
    /** How loud somebody talks. Whispering is safe, shouting is not. */
    private final Map<UUID, OpusDecoder> ears = new ConcurrentHashMap<>();
    private void listen(UUID who, byte[] data) {
        VoicechatServerApi a = api; if (a == null) return; OpusDecoder d = ears.computeIfAbsent(who, u -> a.createDecoder()); short[] s; synchronized (d) { if (d.isClosed()) return; s = d.decode(data); } if (s == null || s.length == 0) return; double e = 0; for (short v : s) e += (double) v * v; float loud = (float) Math.min(1.3, Math.sqrt(e / s.length) / 32768 * 9);
        var c = a.getConnectionOf(who); if (c != null && c.getPlayer().getPlayer() instanceof net.minecraft.server.level.ServerPlayer p) p.server.execute(() -> { Wanderer w = Wanderer.of(p); /* a friend out of the speakers is not the one who sits in front of them */ for (var q : p.server.getPlayerList().getPlayers()) if (q != p && q.level() == p.level() && Wanderer.of(q).talk > loud * 2) return; w.talk = Math.max(w.talk, loud); w.voice = Math.max(w.voice, loud); });
    }
    private static void finish(Memory m) { if (m.now.size() >= SHORTEST) { m.clips.addLast(m.now); if (m.clips.size() > KEEP) m.clips.removeFirst(); } m.now = new ArrayList<>(); }

    @Override public boolean knows(UUID who) { Memory m = memory.get(who); if (m == null) return false; synchronized (m) { if (System.nanoTime() - m.last > 1_000_000_000L) finish(m); return !m.clips.isEmpty(); } }
    @Override public void forget(UUID who) { memory.remove(who); OpusDecoder d = ears.remove(who); if (d != null) synchronized (d) { d.close(); } }

    @Override
    public boolean say(UUID who, net.minecraft.world.entity.Entity from, boolean wrong) {
        VoicechatServerApi a = api; if (a == null || !knows(who)) return false; List<byte[]> clip; Memory m = memory.get(who); if (m == null) return false;
        synchronized (m) { List<List<byte[]>> all = new ArrayList<>(m.clips); clip = all.get(ThreadLocalRandom.current().nextInt(all.size())); }
        AudioChannel c = entity(a, from, who);
        if (c == null) return false;
        worker.execute(() -> {
            short[] pcm = decode(a, clip); if (wrong) pcm = slower(pcm, .86); if (pcm.length == 0) return;
            OpusEncoder enc = a.createEncoder(); AudioPlayer pl = a.createAudioPlayer(c, enc, pcm); pl.setOnStopped(() -> { if (!enc.isClosed()) enc.close(); }); pl.startPlaying();
        });
        return true;
    }

    private static EntityAudioChannel entity(VoicechatServerApi a, net.minecraft.world.entity.Entity from, UUID who) {
        EntityAudioChannel e = a.createEntityAudioChannel(UUID.randomUUID(), a.fromEntity(from)); if (e != null) { e.setDistance(36); hide(e, who, (net.minecraft.server.level.ServerLevel) from.level()); } return e;
    }
    /** Nobody hears an echo of themselves, except somebody who plays alone. */
    private static void hide(AudioChannel c, UUID who, net.minecraft.server.level.ServerLevel l) { boolean alone = l.getServer().getPlayerCount() < 2; c.setFilter(p -> alone || !p.getUuid().equals(who)); }

    private static short[] decode(VoicechatApi a, List<byte[]> clip) {
        OpusDecoder d = a.createDecoder(); short[] out = new short[clip.size() * FRAME]; int n = 0;
        try { for (byte[] f : clip) { short[] s = d.decode(f); if (s == null) continue; int k = Math.min(s.length, out.length - n); System.arraycopy(s, 0, out, n, k); n += k; } } finally { d.close(); }
        out = Arrays.copyOf(out, n); for (int i = 0, k = Math.min(n / 2, 1200); i < k; i++) { out[i] = (short) (out[i] * i / k); out[n - 1 - i] = (short) (out[n - 1 - i] * i / k); } return out;
    }
    /** Lower and slower, not quite the person any more. */
    private static short[] slower(short[] in, double rate) { short[] out = new short[(int) (in.length / rate)]; for (int i = 0; i < out.length; i++) { double q = i * rate; int k = (int) q; if (k + 1 < in.length) out[i] = (short) (in[k] + (in[k + 1] - in[k]) * (q - k)); } return out; }
}
