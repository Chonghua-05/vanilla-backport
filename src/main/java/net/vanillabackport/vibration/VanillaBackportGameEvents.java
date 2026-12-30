package net.vanillabackport.vibration;

import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.VanillaBackport;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Registers 1.20 {@link GameEvent} entries missing from 1.17.1 under the
 * {@code minecraft:} namespace.
 *
 * <p>All newly registered events are appended after vanilla 1.17.1 entries and
 * tracked in {@link #VIRTUAL_GAME_EVENTS} so {@code TagFilter} strips their
 * raw ids from {@code SynchronizeTagsS2CPacket} sent to non-mod clients.
 */
public final class VanillaBackportGameEvents {
    private static final Set<GameEvent> VIRTUAL_GAME_EVENTS = Collections.newSetFromMap(new IdentityHashMap<>());

    public static final GameEvent NOTE_BLOCK_PLAY = create("note_block_play");
    public static final GameEvent TELEPORT = create("teleport");
    public static final GameEvent ITEM_INTERACT_START = create("item_interact_start");
    public static final GameEvent ITEM_INTERACT_FINISH = create("item_interact_finish");
    public static final GameEvent INSTRUMENT_PLAY = create("instrument_play");
    public static final GameEvent ENTITY_MOUNT = create("entity_mount");
    public static final GameEvent ENTITY_DISMOUNT = create("entity_dismount");
    public static final GameEvent SCULK_SENSOR_TENDRILS_CLICKING = create("sculk_sensor_tendrils_clicking");

    public static final GameEvent RESONATE_1 = create("resonate_1");
    public static final GameEvent RESONATE_2 = create("resonate_2");
    public static final GameEvent RESONATE_3 = create("resonate_3");
    public static final GameEvent RESONATE_4 = create("resonate_4");
    public static final GameEvent RESONATE_5 = create("resonate_5");
    public static final GameEvent RESONATE_6 = create("resonate_6");
    public static final GameEvent RESONATE_7 = create("resonate_7");
    public static final GameEvent RESONATE_8 = create("resonate_8");
    public static final GameEvent RESONATE_9 = create("resonate_9");
    public static final GameEvent RESONATE_10 = create("resonate_10");
    public static final GameEvent RESONATE_11 = create("resonate_11");
    public static final GameEvent RESONATE_12 = create("resonate_12");
    public static final GameEvent RESONATE_13 = create("resonate_13");
    public static final GameEvent RESONATE_14 = create("resonate_14");
    public static final GameEvent RESONATE_15 = create("resonate_15");

    public static final GameEvent[] RESONANCE_EVENTS = new GameEvent[]{
            RESONATE_1, RESONATE_2, RESONATE_3, RESONATE_4, RESONATE_5,
            RESONATE_6, RESONATE_7, RESONATE_8, RESONATE_9, RESONATE_10,
            RESONATE_11, RESONATE_12, RESONATE_13, RESONATE_14, RESONATE_15
    };

    private static boolean registered = false;

    private VanillaBackportGameEvents() {
    }

    private static GameEvent create(String path) {
        return new GameEvent(path, GameEvent.DEFAULT_RANGE);
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        // Ensure vanilla GameEvent static init completes first so vanilla raw ids never shift.
        GameEvent.STEP.getRange();

        registerEvent(NOTE_BLOCK_PLAY);
        registerEvent(TELEPORT);
        registerEvent(ITEM_INTERACT_START);
        registerEvent(ITEM_INTERACT_FINISH);
        registerEvent(INSTRUMENT_PLAY);
        registerEvent(ENTITY_MOUNT);
        registerEvent(ENTITY_DISMOUNT);
        registerEvent(SCULK_SENSOR_TENDRILS_CLICKING);
        for (GameEvent event : RESONANCE_EVENTS) {
            registerEvent(event);
        }
        VanillaBackport.LOGGER.info("Registered {} backported 1.20 GameEvents", VIRTUAL_GAME_EVENTS.size());
    }

    private static void registerEvent(GameEvent event) {
        Identifier id = new Identifier("minecraft", event.getId());
        Registry.register(Registry.GAME_EVENT, id, event);
        VIRTUAL_GAME_EVENTS.add(event);
    }

    public static boolean isVirtual(GameEvent event) {
        return event != null && VIRTUAL_GAME_EVENTS.contains(event);
    }
}
