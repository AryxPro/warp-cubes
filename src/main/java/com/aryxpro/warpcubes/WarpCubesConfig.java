package com.aryxpro.warpcubes;

import net.neoforged.neoforge.common.ModConfigSpec;

public class WarpCubesConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue T1_RADIUS = BUILDER
            .comment("Horizontal radius (in blocks) for Warp Cube (Tier I).")
            .defineInRange("t1Radius", 1000, 1, 30000000);

    public static final ModConfigSpec.IntValue T1_MAX_PLAYERS = BUILDER
            .comment("Maximum number of players that can teleport using a single Tier I invitation.")
            .defineInRange("t1MaxPlayers", 3, 1, 1000);

    public static final ModConfigSpec.IntValue T2_MAX_PLAYERS = BUILDER
            .comment("Maximum number of players that can teleport using a single Tier II invitation.")
            .defineInRange("t2MaxPlayers", 10, 1, 1000);

    public static final ModConfigSpec.IntValue T3_MAX_PLAYERS = BUILDER
            .comment("Maximum number of players that can teleport using a single Tier III invitation.")
            .defineInRange("t3MaxPlayers", 10, 1, 1000);

    public static final ModConfigSpec.IntValue INVITE_EXPIRATION_SECONDS = BUILDER
            .comment("How long (in seconds) a teleportation invitation remains valid.")
            .defineInRange("inviteExpirationSeconds", 60, 5, 3600);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
