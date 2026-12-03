package cinematicarrival.client.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * What the place where the player appears actually looks like: ground heights, room to walk, water nearby,
 * which way the view opens up. Scenes only ask; nothing here changes the world.
 */
public final class Env {
    /** The loaders' common biome tags ("c:is_plains" since 1.21; before: Forge's "forge:is_plains", Fabric's "c:plains"). */
    public static TagKey<net.minecraft.world.level.biome.Biome> common(String name) {
        //? if >=1.21 {
        return TagKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "is_" + name));
        //?} elif forge {
        /*return TagKey.create(net.minecraft.core.registries.Registries.BIOME, new net.minecraft.resources.ResourceLocation("forge", "is_" + name));
        *///?} else
        /*return TagKey.create(net.minecraft.core.registries.Registries.BIOME, new net.minecraft.resources.ResourceLocation("c", name));*/
    }

    private static final TagKey<net.minecraft.world.level.biome.Biome> C_SNOWY = common("snowy"), C_SWAMP = common("swamp"),
            C_DESERT = common("desert"), C_BADLANDS = common("badlands"), C_MOUNTAIN = common("mountain"),
            C_WINDSWEPT = common("windswept"), C_FOREST = common("forest"), C_PLAINS = common("plains");

    public enum Biome { PLAINS, FOREST, JUNGLE, DESERT, SNOW, MOUNTAIN, SWAMP, BEACH, OTHER }

    public final Level level;
    public final Vec3 anchor;
    public final Biome biome;
    public final boolean snowy, water;
    private final Map<Long, Double> heights = new HashMap<>();

    public Env(Level level, Vec3 anchor) {
        this.level = level;
        this.anchor = anchor;
        BlockPos p = BlockPos.containing(anchor);
        Holder<net.minecraft.world.level.biome.Biome> b = level.getBiome(p);
        snowy = b.is(C_SNOWY) || b.value().coldEnoughToSnow(p
                //? if >=1.21.11
                /*, level.getSeaLevel()*/
        ) || level.getBlockState(p).is(BlockTags.SNOW);
        water = b.is(BiomeTags.IS_BEACH) || b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER);
        if (b.is(C_SWAMP)) biome = Biome.SWAMP;
        else if (b.is(C_DESERT) || b.is(C_BADLANDS)) biome = Biome.DESERT;
        else if (b.is(BiomeTags.IS_JUNGLE)) biome = Biome.JUNGLE;
        else if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(C_MOUNTAIN) || b.is(C_WINDSWEPT)) biome = Biome.MOUNTAIN;
        else if (snowy) biome = Biome.SNOW;
        else if (water) biome = Biome.BEACH;
        else if (b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || b.is(C_FOREST)) biome = Biome.FOREST;
        else if (b.is(C_PLAINS) || b.is(BiomeTags.IS_SAVANNA)) biome = Biome.PLAINS;
        else biome = Biome.OTHER;
    }

    public Vec3 world(Vec3 rel) { return anchor.add(rel); }

    // ---------------------------------------------------------------- ground

    /** Top of the walkable surface in a column near the anchor's height, NaN when there is none (a drop or water). */
    public double column(int x, int z) {
        long key = BlockPos.asLong(x, 0, z);
        Double c = heights.get(key);
        if (c != null) return c;
        // every surface with headroom for a person; the one nearest the anchor's height wins, so a tree canopy
        // overhead or a cave below never counts as the ground here
        double result = Double.NaN;
        int top = Mth.floor(anchor.y) + 5, bottom = Mth.floor(anchor.y) - 7;
        boolean free1 = false, free2 = false; // the two blocks above the one being looked at
        for (int y = top + 2; y >= bottom; y--) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            VoxelShape shape = s.getCollisionShape(level, p);
            boolean free = shape.isEmpty() && s.getFluidState().isEmpty();
            if (!shape.isEmpty() && free1 && free2 && y <= top) {
                double h = y + shape.max(net.minecraft.core.Direction.Axis.Y);
                if (Double.isNaN(result) || Math.abs(h - anchor.y) < Math.abs(result - anchor.y)) result = h;
            }
            free2 = free1;
            free1 = free;
        }
        heights.put(key, result);
        return result;
    }

    /**
     * Ground under a person standing at (x, z): like a real hitbox, a foot on the edge of a higher block is enough to
     * stand on it. Higher columns nearby count with a short ramp (2.5 blocks of height per block of distance), so
     * walking up a step rises over a few tenths of a block instead of popping.
     */
    public double ground(double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        double center = column(bx, bz);
        double best = Double.NaN;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                double h = column(bx + dx, bz + dz);
                if (Double.isNaN(h)) continue;
                // a wall or a tree trunk is not something to stand on
                if ((dx != 0 || dz != 0) && (!Double.isNaN(center) && h - center > 1.01 || !standable(bx + dx + 0.5, bz + dz + 0.5))) continue;
                double ex = Math.max(0, Math.max(bx + dx - x, x - (bx + dx + 1))), ez = Math.max(0, Math.max(bz + dz - z, z - (bz + dz + 1)));
                double d = Math.max(0, Math.hypot(ex, ez) - 0.22); // the foot reaches 0.22 out
                double v = h - d * 5;
                if (Double.isNaN(best) || v > best) best = v;
            }
        return Double.isNaN(best) ? anchor.y : best;
    }

    /** Ground under a body lying or sitting there is level: every column of the footprint at the same height. */
    public boolean level(Vec3 a, Vec3 b, double halfWidth) {
        double h0 = column(Mth.floor(anchor.x + a.x), Mth.floor(anchor.z + a.z));
        if (Double.isNaN(h0)) return false;
        Vec3 d = b.subtract(a);
        Vec3 side = new Vec3(-d.z, 0, d.x).normalize().scale(halfWidth);
        int n = Math.max(2, (int) (d.length() * 4));
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.add(d.scale(i / (double) n));
            for (int s = -1; s <= 1; s++) {
                Vec3 q = p.add(side.scale(s));
                double h = column(Mth.floor(anchor.x + q.x), Mth.floor(anchor.z + q.z));
                if (Double.isNaN(h) || Math.abs(h - h0) > 0.07 || !standable(anchor.x + q.x, anchor.z + q.z)) return false;
            }
        }
        return true;
    }

    /** Ground height at a spot, anchor relative. */
    public double groundRel(Vec3 rel) { return ground(anchor.x + rel.x, anchor.z + rel.z) - anchor.y; }

    /** Room for a standing person with feet on the ground at (x, z): two free blocks, no fluid. */
    public boolean standable(double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        double h = column(bx, bz);
        if (Double.isNaN(h) || Math.abs(h - anchor.y) > 4.5) return false;
        int fy = Mth.floor(h + 0.01);
        for (int dy = 0; dy < 2; dy++) {
            BlockPos p = new BlockPos(bx, fy + dy, bz);
            BlockState s = level.getBlockState(p);
            if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty() || s.is(BlockTags.FIRE) || s.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)
                    || s.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW) || s.is(net.minecraft.world.level.block.Blocks.CACTUS)) return false;
        }
        return true;
    }

    /** A person can walk straight from a to b (anchor relative): room everywhere, no climbs over one block, no drops. */
    public boolean walkable(Vec3 a, Vec3 b) {
        double len = Math.hypot(b.x - a.x, b.z - a.z);
        int n = Math.max(2, (int) (len * 4));
        double prev = Double.NaN;
        for (int i = 0; i <= n; i++) {
            double x = anchor.x + Mth.lerp(i / (double) n, a.x, b.x), z = anchor.z + Mth.lerp(i / (double) n, a.z, b.z);
            if (!standable(x, z) || !standable(x + 0.3, z) || !standable(x - 0.3, z) || !standable(x, z + 0.3) || !standable(x, z - 0.3)) return false;
            double h = column(Mth.floor(x), Mth.floor(z));
            if (!Double.isNaN(prev) && Math.abs(h - prev) > 1.01) return false;
            prev = h;
        }
        return true;
    }

    /** Nothing in the way between two anchor-relative points: blocks, but also grass and flowers that would hide the view. */
    public boolean clear(Vec3 a, Vec3 b) {
        Vec3 wa = world(a), wb = world(b);
        return level.clip(new ClipContext(wa, wb, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()))
                .getType() == HitResult.Type.MISS;
    }

    /** Camera can stand there: in the air (or water surface), not inside anything, and sees the focus. */
    public boolean cameraSpot(Vec3 cam, Vec3 focus) {
        BlockPos p = BlockPos.containing(world(cam));
        BlockState s = level.getBlockState(p);
        if (!s.getCollisionShape(level, p).isEmpty() || s.getFluidState().is(FluidTags.WATER) || s.getFluidState().is(FluidTags.LAVA)) return false;
        return clear(cam, focus);
    }

    /** How far the eye sees along a yaw before hitting something (max 64). */
    public double sight(float yaw, double eye) {
        Vec3 dir = dir(yaw);
        Vec3 from = new Vec3(0, eye, 0);
        Vec3 to = from.add(dir.scale(64)).add(0, -3, 0);
        HitResult h = level.clip(new ClipContext(world(from), world(to), ClipContext.Block.VISUAL, ClipContext.Fluid.ANY,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return h.getType() == HitResult.Type.MISS ? 64 : h.getLocation().distanceTo(world(from));
    }

    /** The direction with the widest view, preferring downhill and water: where the landscape is worth showing. */
    public float scenicYaw(java.util.Random r) {
        float best = r.nextFloat() * 360, bestScore = -1;
        for (int i = 0; i < 24; i++) {
            float yaw = i * 15 + r.nextFloat() * 6;
            double s = sight(yaw, 1.62);
            Vec3 far = dir(yaw).scale(14);
            double drop = anchor.y - surface(far.x, far.z);
            float score = (float) (Math.min(s, 64) + Mth.clamp(drop, -6, 12) * 1.5 + r.nextFloat() * 6);
            if (score > bestScore) { bestScore = score; best = yaw; }
        }
        return best;
    }

    /** Surface height including water, for looking at landscapes (not for walking). */
    public double surface(double rx, double rz) {
        return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, Mth.floor(anchor.x + rx), Mth.floor(anchor.z + rz));
    }

    public boolean waterSurface(double rx, double rz) {
        int x = Mth.floor(anchor.x + rx), z = Mth.floor(anchor.z + rz);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        BlockPos p = new BlockPos(x, y, z);
        return level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p.above()).isAir() && Math.abs(y + 1 - anchor.y) < 3.5;
    }

    public static Vec3 dir(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** Leaves and logs within a radius: a hint of trees to brush past. */
    public int foliage(int radius) {
        int n = 0;
        BlockPos c = BlockPos.containing(anchor);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-radius, -1, -radius), c.offset(radius, 5, radius))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) n++;
        }
        return n;
    }

    /** All sky above the anchor (not under a tree or overhang). */
    public boolean openSky() {
        return level.canSeeSky(BlockPos.containing(anchor).above());
    }

    /**
     * A start point from which a person can walk straight to the anchor, arriving while facing roughly `towardYaw`.
     * Longest distance first; null if there is no such path.
     */
    public Vec3 approach(float towardYaw, double min, double max, java.util.Random r) {
        float[] offs = {0, 20, -20, 40, -40, 60, -60, 90, -90, 120, -120, 150, -150, 180};
        float jitter = (r.nextFloat() - 0.5f) * 16;
        for (double d = max; d >= min; d -= 1) {
            for (float o : offs) {
                Vec3 s = dir(towardYaw + 180 + o + jitter).scale(d);
                if (walkable(s, Vec3.ZERO)) return s;
            }
        }
        return null;
    }

    /** A shore: yaw toward open water, distance to the water's edge and the water surface height (world). Null if none. */
    public record Shore(float yaw, double edge, double surfaceY) {}

    public Shore shore() {
        Shore best = null;
        for (int i = 0; i < 32; i++) {
            float yaw = i * 11.25f;
            Vec3 d = dir(yaw);
            double edge = -1;
            for (double s = 1; s <= 9; s += 0.5) {
                if (waterSurface(d.x * s, d.z * s)) { edge = s; break; }
            }
            if (edge < 0) continue;
            boolean open = true;
            for (double s = edge; s <= edge + 16 && open; s += 1) open = waterSurface(d.x * s, d.z * s);
            if (!open || (edge > 1.5 && !walkable(d.scale(edge - 0.8), Vec3.ZERO))) continue;
            int x = Mth.floor(anchor.x + d.x * (edge + 2)), z = Mth.floor(anchor.z + d.z * (edge + 2));
            double surf = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 0.11;
            if (best == null || edge < best.edge) best = new Shore(yaw, edge, surf);
        }
        return best;
    }

    /** Flat, free spot of ground in front of the anchor (anchor relative), for props. */
    public boolean flatSpot(Vec3 rel) {
        double h = column(Mth.floor(anchor.x + rel.x), Mth.floor(anchor.z + rel.z));
        return !Double.isNaN(h) && Math.abs(h - anchor.y) < 0.05 && standable(anchor.x + rel.x, anchor.z + rel.z);
    }
}
