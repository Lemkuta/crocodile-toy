package com.crocodiledentist;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CrocodileSoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CrocodileDentistMod.MODID);

    public static final RegistryObject<SoundEvent> TOOTH_CLICK = reg("tooth_click");
    public static final RegistryObject<SoundEvent> TOOTH_PLASTIC = reg("tooth_plastic");
    public static final RegistryObject<SoundEvent> TOY_MECHANISM = reg("toy_mechanism");
    public static final RegistryObject<SoundEvent> TOOTH_POP = reg("tooth_pop");
    public static final RegistryObject<SoundEvent> MOUTH_OPEN = reg("mouth_open");
    public static final RegistryObject<SoundEvent> MOUTH_CLOSE = reg("mouth_close");
    public static final RegistryObject<SoundEvent> CROC_BITE = reg("croc_bite");
    public static final RegistryObject<SoundEvent> SCREAM = reg("scream");
    public static final RegistryObject<SoundEvent> THUNDER = reg("thunder");
    public static final RegistryObject<SoundEvent> ELECTRIC = reg("electric");
    public static final RegistryObject<SoundEvent> ROUND_START = reg("round_start");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                new ResourceLocation(CrocodileDentistMod.MODID, name)));
    }

    private CrocodileSoundRegistry() {}
}
