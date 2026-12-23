package opentera.module.visuals;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.render.BarrierRenderEvent;
import opentera.event.render.BarrierSideRenderEvent;
import opentera.event.world.BlockUpdateEvent;
import opentera.event.world.ChunkLoadEvent;
import opentera.event.world.ChunkUnloadEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class BarrierViewer implements Module {
    private final Set<BlockPos> sections = new HashSet<>();
    private BooleanOption nearbyOnly;
    private IntOption radius;
    private IBlockState glass;
    private volatile BlockPos center = BlockPos.ORIGIN;

    @Override
    public String getName() {
        return "BarrierViewer";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Draws barrier blocks as red stained glass instead of leaving them invisible";
    }

    @Override
    public void init(ModuleConfig config) {
        glass = Blocks.stained_glass.getDefaultState().withProperty(BlockStainedGlass.COLOR, EnumDyeColor.RED);
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        nearbyOnly = general.addBoolean("Nearby Only", false,
                "Whether to hide the barriers further than Radius away, which rebuilds a section of barriers "
                        + "every time one crosses that distance");
        radius = general.addInt("Radius", 32, 8, 64, " b", "How far a barrier may be while Nearby Only is on");
        nearbyOnly.observe(value -> rebuildAll());
        radius.observe(value -> rebuildAll());
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, BarrierRenderEvent.class, event -> event.setState(glass));
        EventBus.CLIENT.register(this, BarrierSideRenderEvent.class, this::onSideRender);
        EventBus.CLIENT.register(this, BlockUpdateEvent.class, this::onBlockUpdate);
        EventBus.CLIENT.register(this, ChunkLoadEvent.class, event -> scanChunk(event.getChunk()));
        EventBus.CLIENT.register(this, ChunkUnloadEvent.class, event -> forgetChunk(event.getChunk()));
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        scanWorld();
        rebuildAll();
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        rebuildAll();
        sections.clear();
    }

    private boolean containsBarrier(ExtendedBlockStorage storage) {
        if (storage == null || storage.isEmpty()) return false;
        char barrier = (char) Block.BLOCK_STATE_IDS.get(Blocks.barrier.getDefaultState());
        for (char state : storage.getData()) {
            if (state == barrier) return true;
        }
        return false;
    }

    private void scanSection(Chunk chunk, int index) {
        ExtendedBlockStorage[] storage = chunk.getBlockStorageArray();
        if (index < 0 || index >= storage.length) return;
        BlockPos origin = new BlockPos(chunk.xPosition << 4, index << 4, chunk.zPosition << 4);
        if (containsBarrier(storage[index])) sections.add(origin);
        else sections.remove(origin);
    }

    private void scanChunk(Chunk chunk) {
        for (int i = 0; i < chunk.getBlockStorageArray().length; i++) scanSection(chunk, i);
    }

    private void forgetChunk(Chunk chunk) {
        for (int i = 0; i < chunk.getBlockStorageArray().length; i++) {
            sections.remove(new BlockPos(chunk.xPosition << 4, i << 4, chunk.zPosition << 4));
        }
    }

    private void scanWorld() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        int distance = mc.gameSettings.renderDistanceChunks;
        int chunkX = (int) mc.thePlayer.posX >> 4;
        int chunkZ = (int) mc.thePlayer.posZ >> 4;
        for (int x = chunkX - distance; x <= chunkX + distance; x++) {
            for (int z = chunkZ - distance; z <= chunkZ + distance; z++) {
                Chunk chunk = mc.theWorld.getChunkFromChunkCoords(x, z);
                if (!chunk.isEmpty()) scanChunk(chunk);
            }
        }
    }

    private void rebuild(BlockPos origin) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.renderGlobal == null) return;
        int x = origin.getX();
        int y = origin.getY();
        int z = origin.getZ();
        mc.renderGlobal.markBlockRangeForRenderUpdate(x, y, z, x + 15, y + 15, z + 15);
    }

    private void rebuildAll() {
        for (BlockPos origin : sections) rebuild(origin);
    }

    private boolean isNearby(BlockPos pos, BlockPos origin) {
        int range = radius.get() + 16;
        return pos.distanceSq(origin.getX() + 8, origin.getY() + 8, origin.getZ() + 8) <= range * range;
    }

    public void onBlockUpdate(BlockUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return;
        BlockPos pos = event.getPos();
        scanSection(mc.theWorld.getChunkFromBlockCoords(pos), pos.getY() >> 4);
    }

    public void onSideRender(BarrierSideRenderEvent event) {
        if (nearbyOnly.get() && center.distanceSq(event.getPos()) > radius.get() * radius.get()) {
            event.setVisible(false);
        }
    }

    public void onTick(ClientTickStartEvent event) {
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        if (camera == null) {
            sections.clear();
            return;
        }
        BlockPos next = camera.getPosition();
        if (center.distanceSq(next) < 256) return;
        if (nearbyOnly.get()) {
            for (BlockPos origin : sections) {
                if (isNearby(center, origin) != isNearby(next, origin)) rebuild(origin);
            }
        }
        center = next;
    }
}
