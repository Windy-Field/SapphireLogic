package dev.sapphirelogic.tools.port;

import com.mojang.serialization.Codec;
import dev.sapphirelogic.SapphireLogic;
import dev.sapphirelogic.tools.wire.SapphireSignal;
import dev.sapphirelogic.tools.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** 每个维度保存自己的接线，按位置和区块索引，信号变化时只检查相关连线 */
public final class CableBook extends SavedData {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(SapphireLogic.MOD_ID, "cables");
    private static final Codec<Map<String, String>> ENTRIES = Codec.unboundedMap(Codec.STRING, Codec.STRING);
    private static final Codec<CableBook> CODEC = ENTRIES.xmap(new Load(), new Save());
    private static final SavedDataType<CableBook> TYPE = new SavedDataType<>(ID, new Empty(), CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private final Map<BlockPos, Set<Cable>> blocks = new HashMap<>();
    private final Map<ChunkPos, Set<Cable>> chunks = new HashMap<>();
    private final Set<Cable> links = new LinkedHashSet<>();
    private final Set<Cable> dirty = new LinkedHashSet<>();
    private final Set<Cable> blocked = new HashSet<>();
    private final Set<Cable> terrain = new HashSet<>();
    private final Set<BlockPos> changed = new LinkedHashSet<>();
    private final Set<BlockPos> removed = new HashSet<>();
    private long revision;
    private boolean updating;

    /** 玩家重连后仍从当前维度读取保存的线 */
    public static CableBook get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** 返回接线提供的值，负数表示没有插线，应继续读取相邻粉末 */
    public static int input(Level level, BlockPos pos, Direction side) {
        if (!(level instanceof ServerLevel)) {
            return -1;
        }
        CableBook book = get((ServerLevel) level);
        for (Cable cable : book.at(pos)) {
            if (!cable.target.pos.equals(pos)) {
                continue;
            }
            Socket input = cable.target.resolve(level);
            if (input != null && input.input && (input.side == null || input.side == side)) {
                if (book.blocked.contains(cable)) {
                    return 0;
                }
                Socket source = cable.source.resolve(level);
                if (source == null || source.input || source.width != input.width) {
                    return 0;
                }
                return source.value;
            }
        }
        return -1;
    }

    /** 已插线的输出端只驱动线缆，避免旁边的粉末被意外点亮 */
    public static boolean isolated(ServerLevel level, BlockPos pos, Direction face) {
        for (Cable cable : get(level).at(pos)) {
            if (cable.source.pos.equals(pos)) {
                Socket pin = cable.source.resolve(level);
                if (pin != null && (pin.side == null || pin.side == face)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 一个输入只能有一条线，输出可以分给多个设备 */
    boolean occupied(Endpoint target) {
        for (Cable cable : at(target.pos)) {
            if (cable.target.pos.equals(target.pos) && cable.target.name.equals(target.name)) {
                return true;
            }
        }
        return false;
    }

    /** 只拆准星选中的一条分支，把材料掉在剪断的位置 */
    void cutLine(ServerLevel level, CablePick hit) {
        Cable cable = hit.cable();
        Socket socket = cable.source.resolve(level);
        disconnect(level, cable, hit.position(), socket);
    }

    /** 注册两个端点，并安排第一次信号更新 */
    void connect(Cable cable) {
        index(cable);
        changed.add(cable.source.pos);
        changed.add(cable.target.pos);
        setDirty();
        revision = revision + 1;
    }

    /** 剪输入只拆一根，剪输出拆掉该触点的所有分支 */
    boolean cut(ServerLevel level, Endpoint point) {
        boolean found = false;
        Socket socket = point.resolve(level);
        for (Cable cable : new ArrayList<>(at(point.pos))) {
            if (matches(point, cable.source) || matches(point, cable.target)) {
                disconnect(level, cable, point.pos, socket);
                found = true;
            }
        }
        return found;
    }

    /** 换模式前先读取旧插口，创造模式的线也能按原类型掉落粉末 */
    public void releaseChanged(ServerLevel level, BlockPos pos, BlockState previous, BlockState next) {
        for (Cable cable : new ArrayList<>(at(pos))) {
            Endpoint point = cable.source;
            if (cable.target.pos.equals(pos)) {
                point = cable.target;
            }
            Socket oldSocket = SocketDevice.find(previous, point.name);
            Socket newSocket = SocketDevice.find(next, point.name);
            if (oldSocket == null) {
                continue;
            }
            if (newSocket == null || newSocket.input != oldSocket.input || newSocket.width != oldSocket.width) {
                disconnect(level, cable, pos, oldSocket);
            }
        }
    }

    /** 区块进入或离开加载范围时，另一端要重新读取信号 */
    void refresh(ChunkPos chunk) {
        Set<Cable> connected = chunks.get(chunk);
        if (connected != null) {
            dirty.addAll(connected);
            terrain.addAll(connected);
        }
    }

    /** 地形变化时，只复查当前区块内可能经过这个位置的连线 */
    public void terrainChanged(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (links.isEmpty()) {
            return;
        }
        Set<Cable> nearby = chunks.get(ChunkPos.containing(pos));
        if (nearby == null) {
            return;
        }
        // 只在有线的区块比较形状，避免每次信号亮灭都重走整条线路
        if (before.getBlock() == after.getBlock()
                && before.getCollisionShape(level, pos) == after.getCollisionShape(level, pos)) {
            return;
        }
        for (Cable cable : nearby) {
            if (cable.mayCross(pos)) {
                terrain.add(cable);
                dirty.add(cable);
            }
        }
    }

    /** 插口电平变化时立即更新，递归产生的变化由外层循环继续处理 */
    public void mark(ServerLevel level, BlockPos pos, boolean replaced) {
        if (blocks.containsKey(pos)) {
            dirty.addAll(at(pos));
            if (replaced) {
                removed.add(pos.immutable());
            }
            flush(level);
        }
    }

    /** 输出变化通知接收方，换向或拆除导致端口失效时回收线缆 */
    public void flush(ServerLevel level) {
        if (updating) {
            return;
        }
        updating = true;
        try {
            // 防止其他设备不停改变输入，导致同一刻内无法结束更新
            int rounds = 0;
            while ((!dirty.isEmpty() || !changed.isEmpty()) && rounds < WireNetwork.MAX_UPDATE_ROUNDS) {
                rounds = rounds + 1;
                updateLinks(level);
            }
        } finally {
            updating = false;
        }
    }

    /** 一次只处理当前队列，端子引起的新变化交给下一轮 */
    private void updateLinks(ServerLevel level) {
        Set<Cable> updates = new LinkedHashSet<>(dirty);
        dirty.clear();
        Set<BlockPos> gone = new HashSet<>(removed);
        removed.clear();
        Set<BlockPos> receivers = new HashSet<>();
        for (Cable cable : updates) {
            if (!links.contains(cable)) {
                continue;
            }
            if (invalid(level, cable.source, false, gone)) {
                disconnect(level, cable, cable.source.pos);
            } else if (invalid(level, cable.target, true, gone)) {
                disconnect(level, cable, cable.target.pos);
            } else {
                if (terrain.remove(cable)) {
                    checkPath(level, cable);
                }
                receivers.add(cable.target.pos);
            }
        }
        Set<BlockPos> endpoints = new HashSet<>(changed);
        changed.clear();
        for (BlockPos pos : endpoints) {
            if (SapphireSignal.loaded(level, pos)) {
                WireNetwork.updateAround(level, pos);
                level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
                receivers.add(pos);
            }
        }
        for (BlockPos pos : receivers) {
            if (SapphireSignal.loaded(level, pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof SocketDevice) {
                    level.neighborChanged(pos, state.getBlock(), null);
                }
            }
        }
    }

    /** 只有连接关系改变才需要重新同步线缆，颜色从客户端方块状态读取 */
    long revision() {
        return revision;
    }

    /** 只取玩家附近区块的连线，跨区块的线只发送一次 */
    Set<Cable> nearby(ChunkPos center, int radius) {
        Set<Cable> visible = new LinkedHashSet<>();
        for (int x = center.x() - radius; x <= center.x() + radius; x = x + 1) {
            for (int z = center.z() - radius; z <= center.z() + radius; z = z + 1) {
                Set<Cable> group = chunks.get(new ChunkPos(x, z));
                if (group != null) {
                    visible.addAll(group);
                }
            }
        }
        return visible;
    }

    /** 后来筑墙只暂停输送，保留原线，拆墙后自动恢复 */
    private void checkPath(ServerLevel level, Cable cable) {
        if (CablePath.check(level, cable) == null) {
            blocked.remove(cable);
        } else {
            blocked.add(cable);
        }
    }

    /** 没加载的设备暂时输出零，保留连线等它重新加载 */
    private boolean invalid(ServerLevel level, Endpoint endpoint, boolean input, Set<BlockPos> gone) {
        if (gone.contains(endpoint.pos)) {
            return true;
        }
        if (!SapphireSignal.loaded(level, endpoint.pos)) {
            return false;
        }
        Socket socket = endpoint.resolve(level);
        return socket == null || socket.input != input;
    }

    /** 设备被破坏时，仍只返还当初实际消耗的材料 */
    private void disconnect(ServerLevel level, Cable cable, BlockPos drop) {
        disconnect(level, cable, drop, null);
    }

    /** 剪线和换模式时传入原插口，每条线只移除一次，也只掉一份粉 */
    private void disconnect(ServerLevel level, Cable cable, BlockPos drop, Socket socket) {
        if (!links.remove(cable)) {
            return;
        }
        for (BlockPos pos : Set.of(cable.source.pos, cable.target.pos)) {
            remove(blocks, pos, cable);
            changed.add(pos);
        }
        for (ChunkPos chunk : cable.coveredChunks()) {
            remove(chunks, chunk, cable);
        }
        dirty.remove(cable);
        blocked.remove(cable);
        terrain.remove(cable);
        revision = revision + 1;
        setDirty();
        CableMaterial material = cable.payment;
        if (socket != null && material == CableMaterial.NONE) {
            material = CableMaterial.required(socket);
        }
        if (material != CableMaterial.NONE) {
            Block.popResource(level, drop, new ItemStack(material.item()));
        }
    }

    /** 端口名和方块坐标必须同时一致 */
    private boolean matches(Endpoint point, Endpoint other) {
        return point.pos.equals(other.pos) && point.name.equals(other.name);
    }

    /** 没接线的设备不创建空集合 */
    private Set<Cable> at(BlockPos pos) {
        return blocks.getOrDefault(pos, Set.of());
    }

    /** 建立位置和区块索引，读档与新接线共用 */
    private void index(Cable cable) {
        links.add(cable);
        for (BlockPos pos : Set.of(cable.source.pos, cable.target.pos)) {
            add(blocks, pos, cable);
        }
        for (ChunkPos chunk : cable.coveredChunks()) {
            add(chunks, chunk, cable);
        }
        terrain.add(cable);
        dirty.add(cable);
    }

    /** 将一根线加入对应的索引分组 */
    private <K> void add(Map<K, Set<Cable>> groups, K key, Cable cable) {
        if (!groups.containsKey(key)) {
            groups.put(key, new LinkedHashSet<>());
        }
        groups.get(key).add(cable);
    }

    /** 两端可能处于同一区块，移除时跳过已清空的分组 */
    private <K> void remove(Map<K, Set<Cable>> groups, K key, Cable cable) {
        Set<Cable> group = groups.get(key);
        if (group != null) {
            group.remove(cable);
            if (group.isEmpty()) {
                groups.remove(key);
            }
        }
    }

    /** 新维度从空接线表开始 */
    private static final class Empty implements Supplier<CableBook> {
        /** 第一次加载时不预先占用任何端口 */
        @Override
        public CableBook get() {
            return new CableBook();
        }
    }

    /** 每个输入是唯一键，记录来源和实际消耗的材料 */
    private static final class Save implements Function<CableBook, Map<String, String>> {
        /** 只保存拓扑，电平由重新加载后的设备提供 */
        @Override
        public Map<String, String> apply(CableBook book) {
            Map<String, String> saved = new HashMap<>();
            for (Cable cable : book.links) {
                saved.put(cable.target.save(), cable.source.save() + ";" + cable.payment.name());
            }
            return saved;
        }
    }

    /** 恢复已经保存的连线和索引 */
    private static final class Load implements Function<Map<String, String>, CableBook> {
        /** 将每条连线恢复到两个端点对应的分组中 */
        @Override
        public CableBook apply(Map<String, String> saved) {
            CableBook book = new CableBook();
            for (String key : saved.keySet()) {
                String[] fields = saved.get(key).split(";", 2);
                Endpoint target = new Endpoint(key);
                Endpoint source = new Endpoint(fields[0]);
                book.index(new Cable(source, target, CableMaterial.load(fields[1])));
            }
            return book;
        }
    }
}
