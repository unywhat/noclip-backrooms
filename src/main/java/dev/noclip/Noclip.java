package dev.noclip;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.*;
import dev.noclip.content.*;
import dev.noclip.entity.*;
import dev.noclip.gen.BackroomsGenerator;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import org.slf4j.Logger;

@Mod(Noclip.ID)
public class Noclip {
    public static final String ID = "noclip"; public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath(ID, s); }

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID); static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID); static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID); static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID); static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENS = DeferredRegister.create(Registries.CHUNK_GENERATOR, ID); static final DeferredRegister.DataComponents PARTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ID);

    public static final Supplier<DataComponentType<Boolean>> ON = PARTS.registerComponentType("on", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    /** seconds left in the battery */
    public static final Supplier<DataComponentType<Integer>> CHARGE = PARTS.registerComponentType("charge", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final Map<String, DeferredBlock<Block>> MAT = new LinkedHashMap<>(), PROP = new LinkedHashMap<>();
    public static final DeferredBlock<Block> WATER = BLOCKS.register("pool_water", () -> new WaterBlock(BlockBehaviour.Properties.of().noCollission().strength(-1, 1000).noLootTable().replaceable().noOcclusion()));
    static {
        for (Mats.Mat m : Mats.ALL) { var b = BLOCKS.register(m.name(), () -> (Block) new MatBlock(m, BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().sound(sound(m.sound())).isValidSpawn((a, c, d, e) -> false))); MAT.put(m.name(), b); ITEMS.registerSimpleBlockItem(b); }
        for (Props.Prop p : Props.ALL) { boolean stick = p.name.equals("glowstick"); if (Props.ITEMS.contains(p.name) && !stick) continue; var b = BLOCKS.register(p.name, () -> (Block) new PropBlock(p, BlockBehaviour.Properties.of().strength(stick ? 0 : -1, 3600000).noOcclusion().sound(sound(p.name.contains("door") || p.name.contains("wood") || p.name.contains("shel") ? "wood" : p.name.contains("bed") || p.name.contains("sofa") ? "wool" : "metal")).isSuffocating((a, c, d) -> false).isViewBlocking((a, c, d) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY))); PROP.put(p.name, b); if (!stick) ITEMS.registerSimpleBlockItem(b); }
    }
    static SoundType sound(String s) { return switch (s) { case "wool" -> SoundType.WOOL; case "wood" -> SoundType.WOOD; case "metal" -> SoundType.METAL; case "sand" -> SoundType.SAND; case "grass" -> SoundType.GRASS; case "gravel" -> SoundType.GRAVEL; case "glass" -> SoundType.GLASS; default -> SoundType.STONE; }; }

    public static final DeferredItem<Item> FLASHLIGHT = ITEMS.register("flashlight", () -> new LightItem(new Item.Properties().stacksTo(1).component(ON.get(), false).component(CHARGE.get(), 1200), false)), LANTERN = ITEMS.register("lantern_torch", () -> new LightItem(new Item.Properties().stacksTo(1).component(ON.get(), false).component(CHARGE.get(), 1800), true));
    public static final DeferredItem<Item> CAMCORDER = ITEMS.register("camcorder", () -> new LightItem(new Item.Properties().stacksTo(1).component(ON.get(), false).component(CHARGE.get(), 900), false)), BATTERY = ITEMS.registerSimpleItem("battery"), ROOM_KEY = ITEMS.registerSimpleItem("room_key"), QUARTER = ITEMS.registerSimpleItem("quarter"), LEVEL_KEY = ITEMS.register("level_key", () -> new KeyItem(new Item.Properties().stacksTo(1).component(CHARGE.get(), 0))), NOTE = ITEMS.register("torn_note", () -> new NoteItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ALMOND_WATER = ITEMS.register("almond_water", () -> new DrinkItem(new Item.Properties().stacksTo(16), 45, 8)), MEDKIT = ITEMS.register("medkit", () -> new DrinkItem(new Item.Properties().stacksTo(4), 5, 14)), CANNED_FOOD = ITEMS.registerSimpleItem("canned_food", new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(.8F).build()));
    public static final DeferredItem<Item> GLOWSTICK = ITEMS.register("glowstick", () -> new GlowstickItem(PROP.get("glowstick").get(), new Item.Properties()));

    public static final Map<String, Supplier<SoundEvent>> SOUND = new HashMap<>();
    static { for (String s : Sounds.ALL) SOUND.put(s, SOUNDS.register(s, () -> SoundEvent.createVariableRangeEvent(id(s)))); }

    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Creature>>> LIFE = new LinkedHashMap<>();
    static { for (Creature.Kind k : Creature.Kind.values()) LIFE.put(k.id, ENTITIES.register(k.id, () -> EntityType.Builder.<Creature>of((t, l) -> new Creature(t, l, k), MobCategory.MISC).sized(k.width, k.height).eyeHeight(k.height * .9F).clientTrackingRange(8).updateInterval(2).fireImmune().build(k.id))); }

    static { TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.noclip")).icon(() -> new ItemStack(FLASHLIGHT.get())).displayItems((p, o) -> ITEMS.getEntries().forEach(i -> o.accept(i.get()))).build()); GENS.register("backrooms", () -> BackroomsGenerator.CODEC); }

    public Noclip(IEventBus bus, ModContainer mod) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); SOUNDS.register(bus); TABS.register(bus); GENS.register(bus); PARTS.register(bus); Wanderer.PARTS.register(bus); mod.registerConfig(ModConfig.Type.COMMON, Settings.COMMON); mod.registerConfig(ModConfig.Type.CLIENT, Settings.CLIENT);
        bus.addListener(Net::register); bus.addListener((EntityAttributeCreationEvent e) -> LIFE.forEach((n, t) -> e.put(t.get(), Creature.attributes(t.get()).build()))); ServerEvents.register(NeoForge.EVENT_BUS);
    }
}
