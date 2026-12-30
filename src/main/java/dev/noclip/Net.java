package dev.noclip;

import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class Net {
    /** Filled in by the client. */
    public static Consumer<CustomPacketPayload> client = p -> {};
    /** Things that happen on the screen. */
    public static final int GLITCH = 0, FALL = 1, SCARE = 2, SHAKE = 3, HIT = 4, FADE = 5, CALM = 6, NONE = -1;

    public record Fx(int kind, int ticks, float power, String text) implements CustomPacketPayload {
        public static final Type<Fx> TYPE = new Type<>(Noclip.id("fx")); static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fx::kind, ByteBufCodecs.VAR_INT, Fx::ticks, ByteBufCodecs.FLOAT, Fx::power, ByteBufCodecs.STRING_UTF8, Fx::text, Fx::new); @Override public Type<Fx> type() { return TYPE; }
    }
    /** Twice a second. dark: ticks until the lamps come back, chase: 0 calm, 1 near, 2 running */
    public record State(float sanity, int dark, int chase, boolean hiding, float near) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Noclip.id("state")); static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, State::sanity, ByteBufCodecs.VAR_INT, State::dark, ByteBufCodecs.VAR_INT, State::chase, ByteBufCodecs.BOOL, State::hiding, ByteBufCodecs.FLOAT, State::near, State::new); @Override public Type<State> type() { return TYPE; }
    }
    public record Title(String level) implements CustomPacketPayload { public static final Type<Title> TYPE = new Type<>(Noclip.id("title")); static final StreamCodec<RegistryFriendlyByteBuf, Title> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Title::level, Title::new); @Override public Type<Title> type() { return TYPE; } }
    public record Note(int number) implements CustomPacketPayload { public static final Type<Note> TYPE = new Type<>(Noclip.id("note")); static final StreamCodec<RegistryFriendlyByteBuf, Note> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Note::number, Note::new); @Override public Type<Note> type() { return TYPE; } }
    /** Somebody lies on the floor (ticks > 0) or is up again (0). help: 0 to 1 */
    public record Down(int id, int ticks, float help) implements CustomPacketPayload { public static final Type<Down> TYPE = new Type<>(Noclip.id("down")); static final StreamCodec<RegistryFriendlyByteBuf, Down> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Down::id, ByteBufCodecs.VAR_INT, Down::ticks, ByteBufCodecs.FLOAT, Down::help, Down::new); @Override public Type<Down> type() { return TYPE; } }
    /** Lamps around x z go out. */
    public record Out(float x, float z, float r, int ticks) implements CustomPacketPayload { public static final Type<Out> TYPE = new Type<>(Noclip.id("out")); static final StreamCodec<RegistryFriendlyByteBuf, Out> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Out::x, ByteBufCodecs.FLOAT, Out::z, ByteBufCodecs.FLOAT, Out::r, ByteBufCodecs.VAR_INT, Out::ticks, Out::new); @Override public Type<Out> type() { return TYPE; } }
    /** From the client: the flashlight key. */
    public record Key(int what) implements CustomPacketPayload { public static final Type<Key> TYPE = new Type<>(Noclip.id("key")); static final StreamCodec<RegistryFriendlyByteBuf, Key> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Key::what, Key::new); @Override public Type<Key> type() { return TYPE; } }

    /** A payphone, and what is known of the number. */
    public record Dial(String known) implements CustomPacketPayload { public static final Type<Dial> TYPE = new Type<>(Noclip.id("dial")); static final StreamCodec<RegistryFriendlyByteBuf, Dial> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), Dial::known, Dial::new); @Override public Type<Dial> type() { return TYPE; } }
    /** From the client: what somebody has dialled. */
    public record Number(String typed) implements CustomPacketPayload { public static final Type<Number> TYPE = new Type<>(Noclip.id("number")); static final StreamCodec<RegistryFriendlyByteBuf, Number> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8), Number::typed, Number::new); @Override public Type<Number> type() { return TYPE; } }

    /** An ending begins to play: its name, where its stage is, and how long it takes. The client answers with key 5 when it can see the stage, or 4 to skip it. */
    public record Scene(String how, int x, int y, int z, int ticks) implements CustomPacketPayload { public static final Type<Scene> TYPE = new Type<>(Noclip.id("scene")); static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Scene::how, ByteBufCodecs.VAR_INT, Scene::x, ByteBufCodecs.VAR_INT, Scene::y, ByteBufCodecs.VAR_INT, Scene::z, ByteBufCodecs.VAR_INT, Scene::ticks, Scene::new); @Override public Type<Scene> type() { return TYPE; } }

    /** Somebody falls out of the world, see Slip. NOTHING: the spot is gone, SIGN: a spot that is not solid any more, GO: through it. */
    public record Slip(int what, net.minecraft.core.BlockPos at, int face) implements CustomPacketPayload { public static final int NOTHING = 0, SIGN = 1, GO = 2; public static final Type<Slip> TYPE = new Type<>(Noclip.id("slip")); static final StreamCodec<RegistryFriendlyByteBuf, Slip> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Slip::what, net.minecraft.core.BlockPos.STREAM_CODEC, Slip::at, ByteBufCodecs.VAR_INT, Slip::face, Slip::new); @Override public Type<Slip> type() { return TYPE; } }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("7"); r.playToClient(Dial.TYPE, Dial.CODEC, (p, c) -> client.accept(p)); r.playToServer(Number.TYPE, Number.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer s) Finale.dial(s, p.typed); }); r.playToClient(Fx.TYPE, Fx.CODEC, (p, c) -> client.accept(p)); r.playToClient(State.TYPE, State.CODEC, (p, c) -> client.accept(p)); r.playToClient(Title.TYPE, Title.CODEC, (p, c) -> client.accept(p)); r.playToClient(Note.TYPE, Note.CODEC, (p, c) -> client.accept(p));
        r.playToClient(Down.TYPE, Down.CODEC, (p, c) -> client.accept(p)); r.playToClient(Out.TYPE, Out.CODEC, (p, c) -> client.accept(p)); r.playToClient(Scene.TYPE, Scene.CODEC, (p, c) -> client.accept(p)); r.playToClient(Slip.TYPE, Slip.CODEC, (p, c) -> client.accept(p));
        r.playToServer(Key.TYPE, Key.CODEC, (p, c) -> { if (c.player() instanceof ServerPlayer s) Actions.key(s, p.what); });
    }
    public static void send(ServerPlayer p, CustomPacketPayload m) { if (!(p instanceof net.neoforged.neoforge.common.util.FakePlayer)) PacketDistributor.sendToPlayer(p, m); }
    public static void fx(ServerPlayer p, int kind, int ticks, float power) { send(p, new Fx(kind, ticks, power, "")); }
}
