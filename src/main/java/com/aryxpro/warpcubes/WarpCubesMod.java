package com.aryxpro.warpcubes;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(WarpCubesMod.MODID)
public class WarpCubesMod {
    public static final String MODID = "warpcubes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<WarpCubeItem> WARP_CUBE_T1 = ITEMS.register(
            "warp_cube_t1",
            () -> new WarpCubeItem(WarpCubeItem.Tier.T1, new Item.Properties())
    );
    public static final DeferredItem<WarpCubeItem> WARP_CUBE_T2 = ITEMS.register(
            "warp_cube_t2",
            () -> new WarpCubeItem(WarpCubeItem.Tier.T2, new Item.Properties())
    );
    public static final DeferredItem<WarpCubeItem> WARP_CUBE_T3 = ITEMS.register(
            "warp_cube_t3",
            () -> new WarpCubeItem(WarpCubeItem.Tier.T3, new Item.Properties())
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WARP_CUBES_TAB = CREATIVE_MODE_TABS.register(
            "warpcubes_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.warpcubes"))
                    .withTabsBefore(CreativeModeTabs.TOOLS_AND_UTILITIES)
                    .icon(() -> WARP_CUBE_T3.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(WARP_CUBE_T1.get());
                        output.accept(WARP_CUBE_T2.get());
                        output.accept(WARP_CUBE_T3.get());
                    })
                    .build()
    );

    public WarpCubesMod(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.COMMON, WarpCubesConfig.SPEC);
        LOGGER.info("Warp Cubes loaded!");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("warpcube_tp")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    String rawId = StringArgumentType.getString(context, "id");
                                    return WarpInviteManager.handleTeleportCommand(player, rawId) ? 1 : 0;
                                }))
        );
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        WarpInviteManager.clearAll();
    }
}
