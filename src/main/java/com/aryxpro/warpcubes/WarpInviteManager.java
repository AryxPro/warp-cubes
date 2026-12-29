package com.aryxpro.warpcubes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class WarpInviteManager {
    private static final int SAFE_SEARCH_HORIZONTAL_RADIUS = 3;
    private static final int SAFE_SEARCH_VERTICAL_RANGE = 2;

    private static final Map<UUID, Invite> INVITES_BY_ID = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE_INVITE_BY_SUMMONER = new HashMap<>();

    private WarpInviteManager() {
    }

    public static final class Invite {
        private final UUID id;
        private final UUID summonerId;
        private final WarpCubeItem.Tier tier;
        private final long expiresAtMillis;
        private final Set<UUID> usedPlayers = new HashSet<>();
        private boolean cubeConsumed = false;

        private Invite(UUID id, UUID summonerId, WarpCubeItem.Tier tier, long expiresAtMillis) {
            this.id = id;
            this.summonerId = summonerId;
            this.tier = tier;
            this.expiresAtMillis = expiresAtMillis;
        }

        public UUID id() {
            return id;
        }

        public UUID summonerId() {
            return summonerId;
        }

        public WarpCubeItem.Tier tier() {
            return tier;
        }

        public boolean isExpired(long nowMillis) {
            return nowMillis > expiresAtMillis;
        }
    }

    public static void clearAll() {
        INVITES_BY_ID.clear();
        ACTIVE_INVITE_BY_SUMMONER.clear();
    }

    private static void pruneExpired(long nowMillis) {
        List<UUID> expiredIds = new ArrayList<>();
        for (Map.Entry<UUID, Invite> entry : INVITES_BY_ID.entrySet()) {
            if (entry.getValue().isExpired(nowMillis)) {
                expiredIds.add(entry.getKey());
            }
        }
        for (UUID id : expiredIds) {
            Invite removed = INVITES_BY_ID.remove(id);
            if (removed != null) {
                UUID activeId = ACTIVE_INVITE_BY_SUMMONER.get(removed.summonerId);
                if (id.equals(activeId)) {
                    ACTIVE_INVITE_BY_SUMMONER.remove(removed.summonerId);
                }
            }
        }
    }

    public static Invite createInvite(ServerPlayer summoner, WarpCubeItem.Tier tier) {
        long now = System.currentTimeMillis();
        pruneExpired(now);

        // Replace any previously active invitation from the same summoner.
        UUID summonerId = summoner.getUUID();
        UUID oldInviteId = ACTIVE_INVITE_BY_SUMMONER.remove(summonerId);
        if (oldInviteId != null) {
            INVITES_BY_ID.remove(oldInviteId);
        }

        UUID inviteId = UUID.randomUUID();
        long expiresAt = now + (WarpCubesConfig.INVITE_EXPIRATION_SECONDS.get() * 1000L);
        Invite invite = new Invite(inviteId, summonerId, tier, expiresAt);

        INVITES_BY_ID.put(inviteId, invite);
        ACTIVE_INVITE_BY_SUMMONER.put(summonerId, inviteId);
        return invite;
    }

    public static List<ServerPlayer> findPlayersInRange(ServerPlayer summoner, WarpCubeItem.Tier tier) {
        MinecraftServer server = summoner.getServer();
        if (server == null) {
            return List.of();
        }
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (candidate.getUUID().equals(summoner.getUUID())) {
                continue;
            }
            if (candidate.isSpectator()) {
                continue;
            }
            if (isInRange(summoner, candidate, tier)) {
                result.add(candidate);
            }
        }
        return result;
    }

    public static boolean isInRange(ServerPlayer summoner, ServerPlayer target, WarpCubeItem.Tier tier) {
        if (!tier.isCrossDimension() && summoner.level() != target.level()) {
            return false;
        }
        if (tier.hasRadiusLimit()) {
            double radius = WarpCubesConfig.T1_RADIUS.get();
            double dx = summoner.getX() - target.getX();
            double dz = summoner.getZ() - target.getZ();
            return (dx * dx + dz * dz) <= (radius * radius);
        }
        return true;
    }

    public static boolean handleTeleportCommand(ServerPlayer target, String rawId) {
        long now = System.currentTimeMillis();
        pruneExpired(now);

        UUID inviteId;
        try {
            inviteId = UUID.fromString(rawId);
        } catch (IllegalArgumentException e) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.invalid_invite").withStyle(ChatFormatting.RED));
            return false;
        }

        Invite invite = INVITES_BY_ID.get(inviteId);
        if (invite == null) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.invalid_invite").withStyle(ChatFormatting.RED));
            return false;
        }

        if (invite.isExpired(now)) {
            removeInvite(invite);
            target.sendSystemMessage(Component.translatable("message.warpcubes.invite_expired").withStyle(ChatFormatting.RED));
            return false;
        }

        if (target.getUUID().equals(invite.summonerId)) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.cannot_teleport_self").withStyle(ChatFormatting.RED));
            return false;
        }

        if (invite.usedPlayers.contains(target.getUUID())) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.already_used").withStyle(ChatFormatting.RED));
            return false;
        }

        if (invite.usedPlayers.size() >= invite.tier.getMaxPlayers()) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.invite_full").withStyle(ChatFormatting.RED));
            return false;
        }

        MinecraftServer server = target.getServer();
        ServerPlayer summoner = server == null ? null : server.getPlayerList().getPlayer(invite.summonerId);
        if (summoner == null) {
            removeInvite(invite);
            target.sendSystemMessage(Component.translatable("message.warpcubes.summoner_offline").withStyle(ChatFormatting.RED));
            return false;
        }

        if (!isInRange(summoner, target, invite.tier)) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.out_of_range").withStyle(ChatFormatting.RED));
            return false;
        }

        // Before the first successful teleport, the summoner must still hold a matching cube.
        ItemStack cubeStackToConsume = ItemStack.EMPTY;
        if (!invite.cubeConsumed) {
            cubeStackToConsume = findCubeInInventory(summoner, invite.tier);
            if (cubeStackToConsume.isEmpty()) {
                target.sendSystemMessage(Component.translatable("message.warpcubes.summoner_no_cube").withStyle(ChatFormatting.RED));
                return false;
            }
        }

        ServerLevel destLevel = summoner.serverLevel();
        BlockPos safePos = findSafeLandingSpot(destLevel, summoner.blockPosition());
        if (safePos == null) {
            target.sendSystemMessage(Component.translatable("message.warpcubes.no_safe_spot").withStyle(ChatFormatting.RED));
            return false;
        }

        // Consume the cube only on the first successful teleport (skip in creative mode).
        if (!invite.cubeConsumed) {
            if (!summoner.getAbilities().instabuild) {
                cubeStackToConsume.shrink(1);
            }
            invite.cubeConsumed = true;
        }

        invite.usedPlayers.add(target.getUUID());

        // Spawn portal particles and enderman sound at the origin.
        ServerLevel originLevel = target.serverLevel();
        spawnEffects(originLevel, target.getX(), target.getY(), target.getZ());

        // Teleport immediately to the summoner's current safe position.
        double destX = safePos.getX() + 0.5;
        double destY = safePos.getY();
        double destZ = safePos.getZ() + 0.5;
        target.teleportTo(destLevel, destX, destY, destZ, target.getYRot(), target.getXRot());

        // Spawn portal particles and enderman sound at the destination.
        spawnEffects(destLevel, destX, destY, destZ);

        target.sendSystemMessage(
                Component.translatable("message.warpcubes.teleported", summoner.getDisplayName())
                        .withStyle(ChatFormatting.GREEN)
        );
        summoner.sendSystemMessage(
                Component.translatable("message.warpcubes.player_arrived", target.getDisplayName())
                        .withStyle(ChatFormatting.AQUA)
        );

        return true;
    }

    private static void removeInvite(Invite invite) {
        INVITES_BY_ID.remove(invite.id);
        UUID activeId = ACTIVE_INVITE_BY_SUMMONER.get(invite.summonerId);
        if (invite.id.equals(activeId)) {
            ACTIVE_INVITE_BY_SUMMONER.remove(invite.summonerId);
        }
    }

    private static ItemStack findCubeInInventory(ServerPlayer summoner, WarpCubeItem.Tier tier) {
        Item requiredItem = switch (tier) {
            case T1 -> WarpCubesMod.WARP_CUBE_T1.get();
            case T2 -> WarpCubesMod.WARP_CUBE_T2.get();
            case T3 -> WarpCubesMod.WARP_CUBE_T3.get();
        };

        Inventory inventory = summoner.getInventory();
        for (ItemStack stack : inventory.items) {
            if (!stack.isEmpty() && stack.is(requiredItem)) {
                return stack;
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (!stack.isEmpty() && stack.is(requiredItem)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static BlockPos findSafeLandingSpot(ServerLevel level, BlockPos center) {
        if (isSafeSpot(level, center)) {
            return center;
        }

        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -SAFE_SEARCH_HORIZONTAL_RADIUS; dx <= SAFE_SEARCH_HORIZONTAL_RADIUS; dx++) {
            for (int dz = -SAFE_SEARCH_HORIZONTAL_RADIUS; dz <= SAFE_SEARCH_HORIZONTAL_RADIUS; dz++) {
                for (int dy = -SAFE_SEARCH_VERTICAL_RANGE; dy <= SAFE_SEARCH_VERTICAL_RANGE; dy++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    candidates.add(center.offset(dx, dy, dz));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));

        for (BlockPos pos : candidates) {
            if (isSafeSpot(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isSafeSpot(ServerLevel level, BlockPos feetPos) {
        if (feetPos.getY() < level.getMinBuildHeight() + 1 || feetPos.getY() + 1 >= level.getMaxBuildHeight()) {
            return false;
        }
        if (!level.getWorldBorder().isWithinBounds(feetPos)) {
            return false;
        }

        BlockPos belowPos = feetPos.below();
        BlockPos headPos = feetPos.above();

        BlockState belowState = level.getBlockState(belowPos);
        BlockState feetState = level.getBlockState(feetPos);
        BlockState headState = level.getBlockState(headPos);

        // Ground block must be sturdy and non-hazardous.
        if (!belowState.isFaceSturdy(level, belowPos, Direction.UP)) {
            return false;
        }
        if (isHazard(belowState)) {
            return false;
        }

        // Feet and head blocks must be passable (no collision) and non-hazardous.
        return isPassableSafe(level, feetPos, feetState) && isPassableSafe(level, headPos, headState);
    }

    private static boolean isPassableSafe(ServerLevel level, BlockPos pos, BlockState state) {
        if (isHazard(state)) {
            return false;
        }
        return state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isHazard(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return true;
        }
        if (state.is(BlockTags.FIRE)) {
            return true;
        }
        return state.is(Blocks.LAVA)
                || state.is(Blocks.WATER)
                || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE);
    }

    private static void spawnEffects(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ParticleTypes.PORTAL, x, y + 1.0, z, 32, 0.4, 0.8, 0.4, 0.25);
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
