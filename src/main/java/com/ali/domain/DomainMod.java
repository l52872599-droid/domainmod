package com.ali.domain;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod("domainmod")
public class DomainMod {
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "domainmod");
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "domainmod");

    static final RegistryObject<Block> WALL_FIRE = wall("wall_fire");
    static final RegistryObject<Block> WALL_SOUL = wall("wall_soul");
    static final RegistryObject<Block> WALL_STILL = wall("wall_still");

    static RegistryObject<Block> wall(String name) {
        return BLOCKS.register(name, () -> new Block(AbstractBlock.Properties.of(Material.STONE)
                .strength(50F, 1200F).lightLevel(s -> 12).noDrops()));
    }

    static {
        for (PowerItem.Power p : PowerItem.Power.values()) {
            ITEMS.register(p.name().toLowerCase(java.util.Locale.ROOT), () -> new PowerItem(p));
        }
    }

    public DomainMod() {
        BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(Domains.class);
    }
}
