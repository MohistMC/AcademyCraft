package com.mohistmc.academy.energy.impl;

import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.energy.api.block.IWirelessReceiver;
import com.mohistmc.academy.energy.impl.VBlocks.VNGenerator;
import com.mohistmc.academy.energy.impl.VBlocks.VNReceiver;
import com.mohistmc.academy.energy.impl.VBlocks.VWNode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.mohistmc.academy.energy.api.block.IWirelessMatrix;
import com.mohistmc.academy.energy.api.block.IWirelessNode;

/**
 * 无线能源系统入口 —— 监听服务端 tick，驱动所有网络和节点连接的更新。
 */
@EventBusSubscriber
public class WirelessSystem {

    private WirelessSystem() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            WiWorldData data = WiWorldData.getNonCreate(level);
            if (data != null) {
                data.level = level;
                data.tick();
            }
        }
    }

    // ==================== 便捷方法 ====================

    /** 创建无线网络 */
    public static boolean createNetwork(ServerLevel level,
                                         IWirelessMatrix matrix,
                                         String ssid, String password) {
        WiWorldData data = WiWorldData.get(level);
        return data.createNetwork(matrix, ssid, password);
    }

    /** 节点加入网络 */
    public static boolean linkNode(ServerLevel level,
                                    IWirelessMatrix matrix,
                                    IWirelessNode node,
                                    String password) {
        WiWorldData data = WiWorldData.get(level);
        WirelessNet net = data.getNetwork(matrix);
        if (net == null) return false;
        return net.addNode(new VWNode(node), password);
    }

    /** 发电机加入节点 */
    public static boolean linkGenerator(ServerLevel level,
                                         IWirelessNode node,
                                         IWirelessGenerator gen,
                                         boolean needAuth, String password) {
        WiWorldData data = WiWorldData.get(level);
        if (needAuth) {
            if (!node.getPassword().equals(password)) return false;
        }
        NodeConn conn = data.getNodeConnection(node);
        return conn.addGenerator(new VNGenerator(gen));
    }

    /** 接收器加入节点 */
    public static boolean linkReceiver(ServerLevel level,
                                        IWirelessNode node,
                                        IWirelessReceiver rec,
                                        boolean needAuth, String password) {
        WiWorldData data = WiWorldData.get(level);
        if (needAuth) {
            if (!node.getPassword().equals(password)) return false;
        }
        NodeConn conn = data.getNodeConnection(node);
        return conn.addReceiver(new VNReceiver(rec));
    }

    /** 获取节点连接信息 */
    public static NodeConn getNodeConnection(ServerLevel level,
                                               IWirelessNode node) {
        WiWorldData data = WiWorldData.getNonCreate(level);
        if (data == null) return null;
        return data.getNodeConnection(node);
    }

    /** 获取节点所属网络 */
    public static WirelessNet getNetwork(ServerLevel level,
                                           IWirelessNode node) {
        WiWorldData data = WiWorldData.getNonCreate(level);
        if (data == null) return null;
        return data.getNetwork(node);
    }

    /** 节点离开当前无线网络 (1.12.2 MSG_NODE_DISCONNECT). */
    public static boolean unlinkNode(ServerLevel level, IWirelessNode node) {
        WiWorldData data = WiWorldData.getNonCreate(level);
        if (data == null) return false;
        WirelessNet net = data.getNetwork(node);
        if (net == null) return false;
        net.removeNode(new VWNode(node));
        return true;
    }

    /** 发电机是否已连接到节点 (1.12.2 WirelessHelper.isGeneratorLinked). */
    public static boolean isGeneratorLinked(ServerLevel level, IWirelessGenerator gen) {
        WiWorldData data = WiWorldData.getNonCreate(level);
        return data != null && data.getNodeConnection(gen) != null;
    }

    /** 发电机离开节点 (1.12.2 UnlinkUserEvent -> WirelessSystem.unlinkUser). */
    public static boolean unlinkGenerator(ServerLevel level, IWirelessGenerator gen) {
        WiWorldData data = WiWorldData.getNonCreate(level);
        if (data == null) return false;
        NodeConn conn = data.getNodeConnection(gen);
        if (conn == null) return false;
        conn.removeGenerator(new VNGenerator(gen));
        return true;
    }

    /**
     * 20 格内可连接(节点范围覆盖 + 有空位)的无线节点, 最多 100 个。
     * 逐格扫描顺序与 1.12.2 LambdaLib2 WorldUtils.getBlocksWithin (x -> y -> z) 一致。
     */
    public static List<IWirelessNode> getNodesInRange(ServerLevel level, BlockPos pos) {
        WiWorldData data = WiWorldData.get(level);
        List<IWirelessNode> ret = new ArrayList<>();
        double range = 20.0;
        double rangeSq = range * range;
        int minX = Mth.floor(pos.getX() - range);
        int minY = Mth.floor(pos.getY() - range);
        int minZ = Mth.floor(pos.getZ() - range);
        int maxX = Mth.ceil(pos.getX() + range);
        int maxY = Mth.ceil(pos.getY() + range);
        int maxZ = Mth.ceil(pos.getZ() + range);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double dx = x - pos.getX();
                    double dy = y - pos.getY();
                    double dz = z - pos.getZ();
                    double distSq = dx * dx + dy * dy + dz * dz;
                    if (distSq > rangeSq) continue;
                    BlockPos bp = new BlockPos(x, y, z);
                    if (!level.isLoaded(bp)) continue;
                    BlockEntity be = level.getBlockEntity(bp);
                    if (!(be instanceof IWirelessNode node)) continue;
                    NodeConn conn = data.getNodeConnection(node);
                    double nodeRange = node.getRange();
                    if (nodeRange * nodeRange >= distSq && conn.getLoad() < conn.getCapacity()) {
                        ret.add(node);
                        if (ret.size() == 100) return ret;
                    }
                }
            }
        }
        return ret;
    }
}
