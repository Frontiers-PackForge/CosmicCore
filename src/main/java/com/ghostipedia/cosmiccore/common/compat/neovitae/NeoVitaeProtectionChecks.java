package com.ghostipedia.cosmiccore.common.compat.neovitae;

import net.neoforged.bus.api.Event;

import java.util.function.Supplier;

public final class NeoVitaeProtectionChecks {

    private static final ThreadLocal<Event> ACTIVE = new ThreadLocal<>();

    private NeoVitaeProtectionChecks() {}

    public static boolean isCheck(Event event) {
        return ACTIVE.get() == event;
    }

    public static Event post(Event event, Supplier<Event> dispatch) {
        Event previous = ACTIVE.get();
        ACTIVE.set(event);
        try {
            return dispatch.get();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }
}
