package com.crocodiledentist;

import com.crocodiledentist.block.CrocodileToyBlock;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import com.crocodiledentist.block.CrocodileToyItem;
import com.crocodiledentist.network.CrocodileNetworkHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(CrocodileDentistMod.MODID)
public class CrocodileDentistMod {
    public static final String MODID = "crocodiledentist";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> CROCODILE_TOY_BLOCK = BLOCKS.register("crocodile_toy",
            () -> new CrocodileToyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(1.0F, 3.0F)
                    .sound(SoundType.BONE_BLOCK)
                    .noOcclusion()));

    public static final RegistryObject<Item> CROCODILE_TOY_ITEM = ITEMS.register("crocodile_toy",
            () -> new CrocodileToyItem(CROCODILE_TOY_BLOCK.get(), new Item.Properties().stacksTo(16)));

    public static final RegistryObject<BlockEntityType<CrocodileToyBlockEntity>> CROCODILE_TOY_BE =
            BLOCK_ENTITIES.register("crocodile_toy", () -> BlockEntityType.Builder
                    .of(CrocodileToyBlockEntity::new, CROCODILE_TOY_BLOCK.get()).build(null));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + MODID))
            .icon(() -> new ItemStack(CROCODILE_TOY_ITEM.get()))
            .displayItems((params, output) -> output.accept(CROCODILE_TOY_ITEM.get()))
            .build());

    public CrocodileDentistMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        TABS.register(bus);
        CrocodileSoundRegistry.SOUNDS.register(bus);
        bus.addListener(this::commonSetup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CrocodileConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CrocodileNetworkHandler::register);
    }
}
