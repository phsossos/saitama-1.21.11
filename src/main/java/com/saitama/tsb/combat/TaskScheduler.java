package com.saitama.tsb.combat;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.function.IntConsumer;

/** Server-side tick scheduler for ability phases. Tasks are dropped on death/disconnect. */
public final class TaskScheduler {
    private static final class Task {
        int ticks; float factor = 1f; final Runnable run; final ServerPlayer owner;
        Task(int t, Runnable r, ServerPlayer o) { ticks = t; run = r; owner = o; }
    }
    private static final Map<UUID, List<Task>> TASKS = new HashMap<>();

    private static float stretch = 1f;

    /** Runs an ability with every delay scheduled by it (and by its tasks) multiplied by factor. */
    public static void stretched(float factor, Runnable r) {
        float before = stretch;
        stretch = factor;
        try { r.run(); } finally { stretch = before; }
    }

    public static int scaled(int ticks) { return Math.round(ticks * stretch); }

    /** Every real tick for a stretched span (holds must not leave gaps). The argument is in unstretched ticks. */
    public static void everyTick(ServerPlayer p, int from, int length, java.util.function.IntConsumer c) {
        float k = stretch;
        stretched(1f, () -> repeat(p, Math.round(from * k), 1, Math.round(length * k), i -> c.accept((int) (i / k))));
    }

    public static void later(ServerPlayer p, int delay, Runnable r) {
        TASKS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(with(new Task(Math.max(0, scaled(delay)), r, p)));
    }

    private static Task with(Task t) { t.factor = stretch; return t; }

    public static void repeat(ServerPlayer p, int start, int interval, int count, IntConsumer c) {
        for (int i = 0; i < count; i++) {
            final int idx = i;
            later(p, start + i * interval, () -> c.accept(idx));
        }
    }

    public static void cancel(UUID id) { TASKS.remove(id); }

    public static void tick() {
        for (UUID id : new ArrayList<>(TASKS.keySet())) {
            List<Task> list = TASKS.get(id);
            if (list == null) continue;
            List<Task> due = new ArrayList<>();
            for (Iterator<Task> it = list.iterator(); it.hasNext(); ) {
                Task t = it.next();
                if (t.owner.isRemoved() || !t.owner.isAlive()) { it.remove(); continue; }
                if (t.ticks-- <= 0) { due.add(t); it.remove(); }
            }
            if (list.isEmpty()) TASKS.remove(id);
            for (Task t : due) {
                if (t.owner.isRemoved() || !t.owner.isAlive()) continue;
                try { stretched(t.factor, t.run); } catch (Throwable e) { SaitamaTSB.LOGGER.error("Ability task failed", e); }
            }
        }
    }
}
