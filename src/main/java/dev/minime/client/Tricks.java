package dev.minime.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Zeit wird in Ticks inklusive tickDelta (ageInTicks) gemessen. */
public final class Tricks {
    public enum Trick {
        BACKFLIP(20), WAVE(50), SPIN(20), CHEER(30);

        final int duration;

        Trick(int duration) {
            this.duration = duration;
        }
    }

    public record Frame(Trick trick, float progress) {}

    private static final class Timer {
        Trick trick;
        float start;
        float next = -1;
        boolean requested;
    }

    private static final Map<UUID, Timer> TIMERS = new HashMap<>();

    public static void request(UUID id) {
        TIMERS.computeIfAbsent(id, k -> new Timer()).requested = true;
    }

    public static void clear() {
        TIMERS.clear();
    }

    public static Frame update(UUID id, float age, boolean enabled) {
        Timer t = TIMERS.computeIfAbsent(id, k -> new Timer());
        // nach Respawn oder Weltwechsel beginnt age wieder bei 0
        if (t.next < 0 || t.next - age > 600) t.next = age + delay();
        if (t.trick != null && (age < t.start || age >= t.start + t.trick.duration)) t.trick = null;
        if (t.requested || (enabled && t.trick == null && age >= t.next)) {
            Trick[] all = Trick.values();
            t.trick = all[ThreadLocalRandom.current().nextInt(all.length)];
            t.start = age;
            t.next = age + delay();
            t.requested = false;
        }
        if (t.trick == null) return new Frame(null, 0);
        return new Frame(t.trick, (age - t.start) / t.trick.duration);
    }

    private static int delay() {
        return ThreadLocalRandom.current().nextInt(300, 601); // 15 bis 30 s
    }
}
