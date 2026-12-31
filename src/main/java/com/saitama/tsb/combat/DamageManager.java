package com.saitama.tsb.combat;

import com.saitama.tsb.awakening.AwakeningManager;
import com.saitama.tsb.config.SaitamaConfig;
import com.saitama.tsb.progression.SaitamaProgression;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;

public final class DamageManager {
    public static boolean hit(ServerPlayer p, LivingEntity target, double amount, boolean ignoreInvulnFrames) {
        if (target == p || !target.isAlive()) return false;
        float dmg = (float) (amount * SaitamaConfig.I.damageMultiplier * SaitamaProgression.damageMultiplier(p));
        if (dmg <= 0) return false;
        if (ignoreInvulnFrames) target.invulnerableTime = 0;
        boolean ok;
        AwakeningManager.ownHit = true;
        try {
            ok = target.hurtServer(p.serverLevel(), p.serverLevel().damageSources().playerAttack(p), dmg);
        } finally {
            AwakeningManager.ownHit = false;
        }
        // Credit every skill hit: other mods (dummies, damage caps) may report false although the hit landed.
        boolean noCredit = target instanceof net.minecraft.world.entity.decoration.ArmorStand || (target instanceof net.minecraft.world.entity.player.Player pl && pl.isCreative());
        if (!noCredit) AwakeningManager.addDamage(p, dmg);
        return ok;
    }
}
