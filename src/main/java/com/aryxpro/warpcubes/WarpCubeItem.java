package com.aryxpro.warpcubes;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class WarpCubeItem extends Item {
    public static final int COOLDOWN_TICKS = 5 * 20;

    public enum Tier {
        T1(1),
        T2(2),
        T3(3);

        private final int level;

        Tier(int level) {
            this.level = level;
        }

        public int getLevel() {
            return level;
        }

        public int getMaxPlayers() {
            return switch (this) {
                case T1 -> WarpCubesConfig.T1_MAX_PLAYERS.get();
                case T2 -> WarpCubesConfig.T2_MAX_PLAYERS.get();
                case T3 -> WarpCubesConfig.T3_MAX_PLAYERS.get();
            };
        }

        public boolean isCrossDimension() {
            return this == T3;
        }

        public boolean hasRadiusLimit() {
            return this == T1;
        }
    }

    private final Tier tier;

    public WarpCubeItem(Tier tier, Properties properties) {
        super(properties.stacksTo(16));
        this.tier = tier;
    }

    public Tier getTier() {
        return tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Return consume on client so no swing animation plays.
        if (level.isClientSide() || !(player instanceof ServerPlayer summoner)) {
            return InteractionResultHolder.consume(stack);
        }

        if (summoner.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        List<ServerPlayer> recipients = WarpInviteManager.findPlayersInRange(summoner, tier);
        if (recipients.isEmpty()) {
            summoner.displayClientMessage(Component.translatable("message.warpcubes.no_players").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }

        WarpInviteManager.Invite invite = WarpInviteManager.createInvite(summoner, tier);

        // Apply a 5-second cooldown to all tiers to prevent tier-swapping bypasses.
        summoner.getCooldowns().addCooldown(WarpCubesMod.WARP_CUBE_T1.get(), COOLDOWN_TICKS);
        summoner.getCooldowns().addCooldown(WarpCubesMod.WARP_CUBE_T2.get(), COOLDOWN_TICKS);
        summoner.getCooldowns().addCooldown(WarpCubesMod.WARP_CUBE_T3.get(), COOLDOWN_TICKS);

        int x = summoner.getBlockX();
        int y = summoner.getBlockY();
        int z = summoner.getBlockZ();
        String coords = "[" + x + " " + y + " " + z + "]";

        MutableComponent button = Component.translatable("message.warpcubes.button_teleport")
                .withStyle(style -> style
                        .withColor(ChatFormatting.GREEN)
                        .withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/warpcube_tp " + invite.id()))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.warpcubes.button_hover")))
                );

        Component inviteMessage = Component.translatable(
                "message.warpcubes.invite",
                summoner.getDisplayName(),
                Component.literal(coords).withStyle(ChatFormatting.YELLOW),
                button
        );

        for (ServerPlayer recipient : recipients) {
            recipient.sendSystemMessage(inviteMessage);
        }

        int expireSeconds = WarpCubesConfig.INVITE_EXPIRATION_SECONDS.get();
        summoner.sendSystemMessage(
                Component.translatable("message.warpcubes.invite_sent", recipients.size(), expireSeconds)
                        .withStyle(ChatFormatting.AQUA)
        );

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        switch (tier) {
            case T1 -> tooltipComponents.add(Component.translatable("tooltip.warpcubes.t1").withStyle(ChatFormatting.GRAY));
            case T2 -> tooltipComponents.add(Component.translatable("tooltip.warpcubes.t2").withStyle(ChatFormatting.GRAY));
            case T3 -> tooltipComponents.add(Component.translatable("tooltip.warpcubes.t3").withStyle(ChatFormatting.GRAY));
        }
    }
}
