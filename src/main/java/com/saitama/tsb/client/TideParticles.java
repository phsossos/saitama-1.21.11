package com.saitama.tsb.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.saitama.tsb.particle.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import org.joml.Vector3f;

/** Client side of the water particles: droplets, foam, and oriented quads (rings, waves, trails, arcs). */
public final class TideParticles {
    private TideParticles() {}

    public static void register() {
        ParticleFactoryRegistry registry = ParticleFactoryRegistry.getInstance();
        registry.register(ModParticles.SPLASH, sprites -> (t, w, x, y, z, a, b, c) -> new Drop(w, x, y, z, a, b, c, sprites, false));
        registry.register(ModParticles.FOAM, sprites -> (t, w, x, y, z, a, b, c) -> new Drop(w, x, y, z, a, b, c, sprites, true));
        registry.register(ModParticles.CRESCENT, sprites -> (t, w, x, y, z, a, b, c) -> new Shape(w, x, y, z, a, b, c, sprites, Kind.CRESCENT));
        registry.register(ModParticles.RIPPLE, sprites -> (t, w, x, y, z, a, b, c) -> new Shape(w, x, y, z, a, b, c, sprites, Kind.RIPPLE));
        registry.register(ModParticles.HALO, sprites -> (t, w, x, y, z, a, b, c) -> new Shape(w, x, y, z, a, b, c, sprites, Kind.HALO));
        registry.register(ModParticles.WAVE, sprites -> (t, w, x, y, z, a, b, c) -> new Shape(w, x, y, z, a, b, c, sprites, Kind.WAVE));
        registry.register(ModParticles.STREAK, sprites -> (t, w, x, y, z, a, b, c) -> new Shape(w, x, y, z, a, b, c, sprites, Kind.STREAK));
    }

    private static final class Drop extends TextureSheetParticle {
        private final boolean foam;

        Drop(ClientLevel w, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, boolean foam) {
            super(w, x, y, z);
            this.foam = foam;
            pickSprite(sprites);
            xd = dx;
            yd = dy + (foam ? 0 : 0.06);
            zd = dz;
            gravity = foam ? 0f : 0.75f;
            friction = foam ? 0.82f : 0.95f;
            lifetime = foam ? 9 + random.nextInt(8) : 11 + random.nextInt(10);
            quadSize = foam ? 0.2f + random.nextFloat() * 0.22f : 0.06f + random.nextFloat() * 0.09f;
        }

        @Override public void tick() {
            super.tick();
            float f = age / (float) lifetime;
            alpha = Math.max(0f, 1f - f * f);
            if (foam) quadSize *= 1.045f;
        }

        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    private enum Kind { RIPPLE, HALO, WAVE, STREAK, CRESCENT }

    private static final class Shape extends TextureSheetParticle {
        private final Kind kind;
        private final Vector3f v;
        private final float size;

        Shape(ClientLevel w, double x, double y, double z, double a, double b, double c, SpriteSet sprites, Kind kind) {
            super(w, x, y, z);
            this.kind = kind;
            pickSprite(sprites);
            v = new Vector3f((float) a, (float) b, (float) c);
            hasPhysics = false;
            switch (kind) {
                case RIPPLE -> { lifetime = 14; size = (float) b; }
                case HALO -> { lifetime = 8; size = v.length(); }
                case WAVE -> {
                    lifetime = 12;
                    size = (float) b;
                    Vector3f h = new Vector3f((float) a, 0, (float) c).normalize();
                    xd = h.x * 0.6;
                    zd = h.z * 0.6;
                }
                case STREAK -> { lifetime = 7; size = v.length(); }
                default -> { lifetime = 5; size = (float) a; }
            }
            widenBounds();
        }

        private void widenBounds() {          // otherwise a big ring vanishes when its centre leaves the screen
            double r = Math.max(0.5, size);
            setBoundingBox(new AABB(x - r, y - r, z - r, x + r, y + r, z + r));
        }

        @Override public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) remove();
            else if (kind == Kind.WAVE) {
                x += xd;
                z += zd;
                widenBounds();
            }
        }

        @Override public void render(VertexConsumer buf, Camera cam, float partial) {
            Vec3 c = cam.getPosition();
            Vector3f p = new Vector3f((float) (Mth.lerp(partial, xo, x) - c.x), (float) (Mth.lerp(partial, yo, y) - c.y),
                    (float) (Mth.lerp(partial, zo, z) - c.z));
            float life = Math.min(1f, (age + partial) / lifetime);
            float grow = 1 - (1 - life) * (1 - life);
            float fade = 1 - life * life;
            Vector3f right, up;
            switch (kind) {
                case RIPPLE -> {
                    float r = size * (0.25f + 0.75f * grow), spin = (age + partial) * 0.05f;
                    right = new Vector3f(Mth.cos(spin) * r, 0, Mth.sin(spin) * r);
                    up = new Vector3f(-Mth.sin(spin) * r, 0, Mth.cos(spin) * r);
                }
                case HALO -> {
                    Vector3f n = new Vector3f(v).normalize();
                    Vector3f ref = Math.abs(n.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                    right = new Vector3f(n).cross(ref).normalize();
                    up = new Vector3f(right).cross(n).normalize();
                    float r = size * (0.35f + 0.65f * grow);
                    right.mul(r);
                    up.mul(r);
                }
                case WAVE -> {
                    float h = size * (0.45f + 0.55f * Mth.sin(life * Mth.PI));
                    right = new Vector3f((float) -zd, 0, (float) xd).normalize().mul(size * 0.8f);
                    up = new Vector3f(0, h * 0.5f, 0);
                    p.add(0, h * 0.5f, 0);
                }
                case STREAK -> {
                    right = new Vector3f(v).mul(-0.5f);
                    up = new Vector3f(right).cross(p);
                    if (up.lengthSquared() < 1e-6f) return;
                    up.normalize().mul(0.2f * (1 - life) + 0.02f);
                }
                default -> {
                    float roll = v.y, s = size * (0.7f + 0.5f * grow);
                    right = new Vector3f(Mth.cos(roll), Mth.sin(roll), 0).rotate(cam.rotation()).mul(s);
                    up = new Vector3f(-Mth.sin(roll), Mth.cos(roll), 0).rotate(cam.rotation()).mul(s);
                }
            }
            alpha = fade;
            Vector3f a = new Vector3f(p).sub(right).sub(up), b = new Vector3f(p).sub(right).add(up),
                    d = new Vector3f(p).add(right).add(up), e = new Vector3f(p).add(right).sub(up);
            vertex(buf, a, getU1(), getV1()); vertex(buf, b, getU1(), getV0()); vertex(buf, d, getU0(), getV0()); vertex(buf, e, getU0(), getV1());
            vertex(buf, e, getU0(), getV1()); vertex(buf, d, getU0(), getV0()); vertex(buf, b, getU1(), getV0()); vertex(buf, a, getU1(), getV1());
        }

        private void vertex(VertexConsumer buf, Vector3f q, float u, float vv) {
            buf.vertex(q.x, q.y, q.z).uv(u, vv).color(rCol, gCol, bCol, alpha).uv2(15728880).endVertex();
        }

        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
