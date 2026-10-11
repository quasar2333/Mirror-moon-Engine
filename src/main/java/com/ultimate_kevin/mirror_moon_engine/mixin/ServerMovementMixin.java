package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skill travel owns position until completion; vanilla keeps its ordinary validation outside travel. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerMovementMixin implements com.ultimate_kevin.mirror_moon_engine.api.SkillVehicleSync {
    @Shadow public ServerPlayer player;
    @Shadow private net.minecraft.world.entity.Entity lastVehicle;
    @Shadow private double vehicleFirstGoodX,vehicleFirstGoodY,vehicleFirstGoodZ,vehicleLastGoodX,vehicleLastGoodY,vehicleLastGoodZ;
    @Shadow private boolean clientVehicleIsFloating;
    @Shadow private int aboveGroundVehicleTickCount;
    @Override public void mirrorMoon$vehiclePosition(net.minecraft.world.entity.Entity vehicle){
        if(vehicle!=player.getRootVehicle()||vehicle.getControllingPassenger()!=player)return;
        lastVehicle=vehicle;vehicleFirstGoodX=vehicleLastGoodX=vehicle.getX();vehicleFirstGoodY=vehicleLastGoodY=vehicle.getY();vehicleFirstGoodZ=vehicleLastGoodZ=vehicle.getZ();
        clientVehicleIsFloating=false;aboveGroundVehicleTickCount=0;
    }
    @Inject(method="handleMoveVehicle",at=@At(value="INVOKE",target="Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",shift=At.Shift.AFTER),cancellable=true)
    private void mirrorMoon$mountedTravel(net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket packet,CallbackInfo ci){
        if(!RpgServer.traveling(player))return;
        if(!Double.isFinite(packet.getX())||!Double.isFinite(packet.getY())||!Double.isFinite(packet.getZ())||!Float.isFinite(packet.getYRot())||!Float.isFinite(packet.getXRot()))return;
        player.setYRot(Mth.wrapDegrees(packet.getYRot()));player.setXRot(Mth.clamp(packet.getXRot(),-90,90));ci.cancel();
    }

    @Inject(method="handleMovePlayer", at=@At(value="INVOKE", target="Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V", shift=At.Shift.AFTER), cancellable=true)
    private void mirrorMoon$travel(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!RpgServer.traveling(player)) return;
        float yaw=packet.getYRot(player.getYRot()), pitch=packet.getXRot(player.getXRot());
        if (!Float.isFinite(yaw)||!Float.isFinite(pitch)||!Double.isFinite(packet.getX(0))
                ||!Double.isFinite(packet.getY(0))||!Double.isFinite(packet.getZ(0))) return;
        player.setYRot(Mth.wrapDegrees(yaw));
        player.setXRot(Mth.clamp(pitch,-90,90));
        ci.cancel();
    }
}
