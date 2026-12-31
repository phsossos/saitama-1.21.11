package com.saitama.tsb.combat;

import com.saitama.tsb.item.ModItems;
import com.saitama.tsb.particle.SaitamaParticleManager;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Giant fists: one item display each, showing a sculpted and textured 3D model. The entity stays at the
 * impact point; the fall is transformation interpolation, rendered smoothly every frame.
 * Ticked independently of the caster, so a death or logout cannot orphan them.
 */
public final class GiantFistManager {
    public static final String TAG = "saitama_vfx";
    /** Ticks (before stretching) from spawn until the knuckles hit the ground. */
    public static final int FALL_TICKS = 14;

    public enum Season {
        SPRING(0xFF7AC8), SUMMER(0x6CFF4A), AUTUMN(0xFF8A20), WINTER(0x55C8FF), FIFTH(0xFF2A2A);
        public final int glow;
        Season(int glow) { this.glow = glow; }
    }

    private static final class Fist {
        Display.ItemDisplay entity; ServerLevel level; Vec3 ground; Vector3f from; Quaternionf rot;
        float scale, stretch; Season season; int age;
        int at(int tick) { return Math.round(tick * stretch); }
    }
    private static final List<Fist> ACTIVE = new ArrayList<>();

    public static void drop(ServerLevel w, Vec3 ground, Vec3 casterDir, Season season, float scale, float stretch) {
        Display.ItemDisplay e = EntityType.ITEM_DISPLAY.create(w);
        if (e == null) return;
        Fist f = new Fist();
        f.entity = e; f.level = w; f.ground = ground; f.scale = scale; f.season = season; f.stretch = stretch;
        float yaw = (float) Math.atan2(casterDir.x, casterDir.z);
        f.rot = new Quaternionf().rotateY(yaw).rotateX(0.30f);      // leans as it comes over the caster's shoulder
        f.from = new Vector3f((float) -casterDir.x * 12f, 30f, (float) -casterDir.z * 12f);

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, w.registryAccess());
        e.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        tag.put("item", new ItemStack(ModItems.FISTS.get(season.ordinal())).save(w.registryAccess()));
        tag.putString("item_display", "none");
        CompoundTag bright = new CompoundTag();
        bright.putInt("sky", 15);
        bright.putInt("block", 15);
        tag.put("brightness", bright);
        tag.putFloat("view_range", 4f);
        tag.putInt("glow_color_override", season.glow);
        tag.putBoolean("Glowing", true);                             // coloured anime outline
        tag.put("transformation", transform(f, f.from, 0.1f));
        e.load(TagValueInput.create(ProblemReporter.DISCARDING, w.registryAccess(), tag));
        e.moveTo(ground.x, ground.y, ground.z, 0, 0);
        e.addTag(TAG);
        w.addFreshEntity(e);
        ACTIVE.add(f);
        portal(f);
    }

    /** The rift in the sky the fist comes out of. */
    private static void portal(Fist f) {
        Vec3 sky = f.ground.add(f.from.x, f.from.y + f.scale * 1.2, f.from.z);
        DustParticleOptions dust = dust(f.season, 4f);
        for (int ring = 1; ring <= 3; ring++)
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI / 14 + ring * 0.2, r = f.scale * 0.35 * ring;
                SaitamaParticleManager.burst(f.level, dust, sky.add(Math.cos(a) * r, ring * 0.2, Math.sin(a) * r), 1, 0, 0, 0, 0);
            }
    }

    private static DustParticleOptions dust(Season s, float size) {
        return new DustParticleOptions(new Vector3f((s.glow >> 16 & 255) / 255f, (s.glow >> 8 & 255) / 255f,
                (s.glow & 255) / 255f), size);
    }

    private static CompoundTag transform(Fist f, Vector3f offset, float size) {
        float s = f.scale * size;
        // the model's knuckles are 1.5 blocks (at scale 1) below its centre
        Vector3f t = f.rot.transform(new Vector3f(0, 1.5f * s, 0)).add(offset);
        CompoundTag c = new CompoundTag();
        c.put("translation", floats(t.x, t.y, t.z));
        c.put("left_rotation", floats(f.rot.x, f.rot.y, f.rot.z, f.rot.w));
        c.put("scale", floats(s, s, s));
        c.put("right_rotation", floats(0, 0, 0, 1));
        return c;
    }

    private static void animate(Fist f, Vector3f offset, float size, int duration) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, f.level.registryAccess());
        f.entity.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        tag.putInt("interpolation_duration", duration);
        tag.putInt("start_interpolation", 0);
        tag.put("transformation", transform(f, offset, size));
        f.entity.load(TagValueInput.create(ProblemReporter.DISCARDING, f.level.registryAccess(), tag));
    }

    private static ListTag floats(float... v) {
        ListTag list = new ListTag();
        for (float x : v) list.add(FloatTag.valueOf(x));
        return list;
    }

    public static void tick() {
        for (Iterator<Fist> it = ACTIVE.iterator(); it.hasNext(); ) {
            Fist f = it.next();
            int a = ++f.age, wind = f.at(10), hit = f.at(FALL_TICKS), fade = hit + f.at(14), end = fade + f.at(6);
            if (a == 2) animate(f, new Vector3f(f.from).mul(0.62f), 1f, wind - 2);        // slow-motion emergence
            if (a == wind) animate(f, new Vector3f(), 1f, Math.max(2, hit - wind));        // slam
            if (a == fade) animate(f, new Vector3f(0, -f.scale, 0), 0.6f, end - fade);     // sinks into the ground
            if (a > 2 && a < hit) {                                                        // flaming trail
                double k = a < wind ? 1 - 0.38 * (a - 2) / (double) (wind - 2) : 0.62 * (hit - a) / (double) (hit - wind);
                Vec3 at = f.ground.add(f.from.x * k, f.from.y * k + f.scale * 2.6, f.from.z * k);
                SaitamaParticleManager.burst(f.level, dust(f.season, 4f), at, 30, f.scale * 0.3, f.scale * 0.5, f.scale * 0.3, 0.02);
                SaitamaParticleManager.burst(f.level, ParticleTypes.END_ROD, at, 5, f.scale * 0.35, f.scale * 0.6, f.scale * 0.35, 0.05);
            }
            if (a > end) {
                f.entity.discard();
                it.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.forEach(f -> f.entity.discard());
        ACTIVE.clear();
    }
}
