package com.ali.domain;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

public class PowerItem extends Item {
    enum Power { DOMAIN_FIRE, DOMAIN_SOUL, DOMAIN_STILL, DASH, QUAKE, METEOR, HEAL }

    private final Power power;

    PowerItem(Power power) {
        super(new Item.Properties().tab(ItemGroup.TAB_COMBAT).stacksTo(1));
        this.power = power;
    }

    private boolean isDomain() { return power.name().startsWith("DOMAIN"); }

    // این دو متد حرکت دست را می‌سازند
    @Override
    public UseAction getUseAnimation(ItemStack s) { return isDomain() ? UseAction.BOW : UseAction.SPEAR; }

    @Override
    public int getUseDuration(ItemStack s) { return isDomain() ? 40 : 12; }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        player.startUsingItem(hand);
        return ActionResult.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(World world, LivingEntity user, ItemStack stack, int left) {
        if (world instanceof ServerWorld) {
            ((ServerWorld) world).sendParticles(ParticleTypes.ENCHANT, user.getX(), user.getY() + 1.5, user.getZ(), 8, 0.5, 0.5, 0.5, 0.5);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World world, LivingEntity user) {
        if (!(world instanceof ServerWorld) || !(user instanceof PlayerEntity)) return stack;
        ServerWorld w = (ServerWorld) world;
        PlayerEntity p = (PlayerEntity) user;
        p.swing(p.getUsedItemHand(), true);
        p.getCooldowns().addCooldown(this, isDomain() ? 600 : 100);
        Vector3d look = p.getLookAngle();
        switch (power) {
            case DOMAIN_FIRE: Domains.open(w, p, 0); break;
            case DOMAIN_SOUL: Domains.open(w, p, 1); break;
            case DOMAIN_STILL: Domains.open(w, p, 2); break;
            case DASH:
                p.push(look.x * 2.5, 0.3, look.z * 2.5);
                p.hurtMarked = true;
                hit(w, p, p.position().add(look.scale(3)), 3, 8);
                break;
            case QUAKE:
                for (LivingEntity e : hit(w, p, p.position(), 8, 10)) {
                    e.push(0, 0.9, 0);
                    e.hurtMarked = true;
                }
                w.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY(), p.getZ(), 40, 4, 0.2, 4, 0);
                break;
            case METEOR:
                Vector3d eye = p.getEyePosition(1F);
                Vector3d end = eye;
                for (int i = 0; i < 30 && w.isEmptyBlock(new BlockPos(end)); i++) end = end.add(look);
                for (int i = 0; i < 20; i++) w.sendParticles(ParticleTypes.FLAME, end.x, end.y + i * 0.7, end.z, 8, 0.3, 0.3, 0.3, 0.02);
                w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, end.x, end.y, end.z, 1, 0, 0, 0, 0);
                w.playSound(null, new BlockPos(end), SoundEvents.GENERIC_EXPLODE, SoundCategory.PLAYERS, 2F, 0.8F);
                for (LivingEntity e : hit(w, p, end, 5, 16)) e.setSecondsOnFire(5);
                break;
            case HEAL:
                p.heal(10F);
                p.addEffect(new EffectInstance(Effects.REGENERATION, 160, 1));
                w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2, p.getZ(), 12, 0.6, 0.4, 0.6, 0);
                break;
        }
        return stack;
    }

    private static java.util.List<LivingEntity> hit(ServerWorld w, PlayerEntity p, Vector3d c, double r, float damage) {
        java.util.List<LivingEntity> list = w.getEntitiesOfClass(LivingEntity.class,
                new AxisAlignedBB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r), e -> e != p);
        for (LivingEntity e : list) e.hurt(DamageSource.playerAttack(p), damage);
        return list;
    }
}
