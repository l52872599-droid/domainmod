package com.ali.domain;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;

import java.util.*;

public class Domains {
    private static final int R = 11;
    private static final int LIFE = 300;
    private static final List<Domain> ACTIVE = new ArrayList<>();

    private static class Domain {
        ServerWorld world;
        PlayerEntity owner;
        BlockPos center;
        int type, age;
        Block wall;
        final List<BlockPos> shell = new ArrayList<>();
        final List<BlockPos> placed = new ArrayList<>();
        final Set<MobEntity> frozen = new HashSet<>();
    }

    static void open(ServerWorld w, PlayerEntity p, int type) {
        for (Domain d : ACTIVE) if (d.owner.getUUID().equals(p.getUUID())) return;
        Domain d = new Domain();
        d.world = w;
        d.owner = p;
        d.center = p.blockPosition();
        d.type = type;
        d.wall = (type == 0 ? DomainMod.WALL_FIRE : type == 1 ? DomainMod.WALL_SOUL : DomainMod.WALL_STILL).get();
        for (int x = -R; x <= R; x++)
            for (int y = -2; y <= R; y++)
                for (int z = -R; z <= R; z++) {
                    double dist = Math.sqrt(x * x + y * y + z * z);
                    if (dist <= R && dist > R - 1.2) d.shell.add(d.center.offset(x, y, z));
                }
        d.shell.sort(Comparator.comparingInt(BlockPos::getY));
        ACTIVE.add(d);
        w.playSound(null, d.center, SoundEvents.WITHER_SPAWN, SoundCategory.PLAYERS, 1F, 1.4F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Iterator<Domain> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Domain d = it.next();
            if (d.world != event.world) continue;
            d.age++;
            // گنبد در دو ثانیه از پایین به بالا ساخته می‌شود؛ فقط جای هوا پر می‌شود
            int from = d.shell.size() * Math.min(d.age - 1, 40) / 40;
            int to = d.shell.size() * Math.min(d.age, 40) / 40;
            for (int i = from; i < to; i++) {
                BlockPos pos = d.shell.get(i);
                if (d.world.isEmptyBlock(pos)) {
                    d.world.setBlock(pos, d.wall.defaultBlockState(), 2);
                    d.placed.add(pos);
                }
            }
            if (d.age % 4 == 0) {
                d.world.sendParticles(d.type == 0 ? ParticleTypes.FLAME : d.type == 1 ? ParticleTypes.SOUL : ParticleTypes.END_ROD,
                        d.center.getX(), d.center.getY() + 4, d.center.getZ(), 30, 6, 3, 6, 0.01);
            }
            AxisAlignedBB box = new AxisAlignedBB(d.center).inflate(R);
            for (LivingEntity e : d.world.getEntitiesOfClass(LivingEntity.class, box, e -> e != d.owner)) {
                if (d.type == 2 && e instanceof MobEntity && !((MobEntity) e).isNoAi()) {
                    ((MobEntity) e).setNoAi(true);
                    d.frozen.add((MobEntity) e);
                }
                if (d.age % 20 != 0) continue;
                if (d.type == 0) {
                    e.hurt(DamageSource.playerAttack(d.owner), 4F);
                    e.setSecondsOnFire(2);
                } else if (d.type == 1) {
                    e.addEffect(new EffectInstance(Effects.WITHER, 60, 2));
                } else {
                    e.addEffect(new EffectInstance(Effects.MOVEMENT_SLOWDOWN, 40, 6));
                }
            }
            if (d.type == 1 && d.age % 20 == 0) d.owner.heal(1F);
            if (d.age >= LIFE || !d.owner.isAlive()) {
                close(d);
                it.remove();
            }
        }
    }

    private static void close(Domain d) {
        for (BlockPos pos : d.placed)
            if (d.world.getBlockState(pos).getBlock() == d.wall) d.world.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        for (MobEntity m : d.frozen) m.setNoAi(false);
    }

    @SubscribeEvent
    public static void stopping(FMLServerStoppingEvent event) {
        for (Domain d : ACTIVE) close(d);
        ACTIVE.clear();
    }
}
