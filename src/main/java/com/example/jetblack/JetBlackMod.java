package com.example.jetblack;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(JetBlackMod.MODID)
public class JetBlackMod {
    public static final String MODID = "jetblack";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    // Obrazenia: 1 (reka) + 3 (diament) + 3 = 7, jak diamentowy miecz
    public static final RegistryObject<Item> JET_BLACK = ITEMS.register("jet_black",
            () -> new SwordItem(Tiers.DIAMOND, 3, -2.4F, new Item.Properties()));

    public static final RegistryObject<Item> ASTROLIT = ITEMS.register("astrolit",
            () -> new WatchItem(new Item.Properties().stacksTo(1)));

    public JetBlackMod() {
        Network.init();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::addToCreativeTab);
    }

    private void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(JET_BLACK);
            event.accept(ASTROLIT);
        }
    }
}
