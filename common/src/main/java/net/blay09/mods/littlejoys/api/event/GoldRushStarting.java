package net.blay09.mods.littlejoys.api.event;

import net.blay09.mods.balm.api.event.BalmEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public class GoldRushStarting extends BalmEvent {
    private final ServerLevel level;
    private final BlockPos pos;
    private final BlockState state;
    private final ServerPlayer player;

    public GoldRushStarting(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.player = player;
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public BlockState state() {
        return state;
    }

    public ServerPlayer player() {
        return player;
    }
}
