package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A tear in the world behind the target of an open rift, for whoever looks at it: blocks on a dome around the target, of which only
 * those are there that lie behind it. {@link OutsideField} is the ground around it.
 *
 * @param at     where the entity is
 * @param middle the middle of the target
 * @param out    how far the dome reaches to the sides
 * @param up     how far it reaches up and down
 * @param block  how large its blocks are
 * @param open   from 0 to 1, how much of it is there
 */
record OutsideShape(Vec3 at, Vec3 middle, double out, double up, double block, double open, Vec3 eye, double time) implements WorldShape {
    private static final double FAR = 96;
    /** Farther away its blocks are larger, and fewer. */
    private static final double COARSE = 20;
    /** The blocks of domes: their places, and the direction in which they lie. */
    private static final Map<List<Double>, double[][]> DOMES = new HashMap<>();

    static List<WorldShape> of(OutsideEntity rift, float partialTick) {
        Entity target = rift.target();
        double time = rift.tickCount + partialTick;
        Vec3 at = rift.getPosition(partialTick);
        Vec3 eye = PlatformView.eye();
        double wide = target == null ? 0.3 : target.getBbWidth() / 2;
        double tall = target == null ? 0.9 : target.getBbHeight() / 2;
        Vec3 middle = (target == null ? at : target.getPosition(partialTick)).add(0, tall, 0);
        double left = rift.isClosed() ? OutsideField.part(1 - (rift.closing() + partialTick) / OutsideEntity.CLOSES) : 1;
        double away = middle.distanceTo(eye);
        double out = Math.max(wide + 1.3, 2);
        double seen = away / OutsideField.detail(rift);
        // Whoever is the target themselves sees none of it.
        double open = OutsideField.part(time / 12) * left * OutsideField.part((away - wide - 0.9) * 2) * OutsideField.part((FAR - seen) / 16);
        List<WorldShape> shapes = new ArrayList<>(2);
        WorldShape ground = OutsideField.shape(rift, at, partialTick);
        if (ground != null) {
            shapes.add(ground);
        }
        if (open > 0 && PlatformView.sees(new AABB(middle, middle).inflate(out + 1))) {
            double block = Math.max(0.4, out / 6) * (seen < COARSE ? 1 : seen < COARSE * 2 ? 1.5 : 2.25);
            shapes.add(new OutsideShape(at, middle, out, Math.max(tall + 1.1, 1.9), block, open, eye, time));
        }
        return shapes;
    }

    @Override
    public Mode mode() {
        return Mode.HOLES;
    }

    @Override
    public void draw(Vertices vertices) {
        OutsidePieces pieces = new OutsidePieces(vertices, at, eye);
        Vec3 way = middle.subtract(eye).normalize();
        for (double[] place : DOMES.computeIfAbsent(List.of(out, up, block), key -> dome(out, up, block))) {
            double behind = place[3] * way.x() + place[4] * way.y() + place[5] * way.z();
            if (behind < 0.2) {
                continue;
            }
            double chance = place[6];
            double edge = 0.35 + 0.4 * chance + 0.12 * Math.sin(time * (0.05 + 0.08 * chance) + chance * 71);
            double half = block * 0.5 * OutsideField.part((behind - edge) * 5) * open;
            if (half > 0.02) {
                double x = middle.x() + place[0] * open;
                double y = middle.y() + place[1] * open;
                double z = middle.z() + place[2] * open;
                pieces.box(x - half, y - half, z - half, x + half, y + half, z + half);
            }
        }
    }

    private static double[][] dome(double out, double up, double block) {
        List<double[]> dome = new ArrayList<>();
        int reach = Mth.ceil(out / block);
        int high = Mth.ceil(up / block);
        for (int i = -reach; i <= reach; i++) {
            for (int k = -reach; k <= reach; k++) {
                for (int j = -high; j <= high; j++) {
                    double x = i * block;
                    double y = j * block;
                    double z = k * block;
                    double far = Math.sqrt((x * x + z * z) / (out * out) + y * y / (up * up));
                    if (Math.abs(far - 1) * out <= block * 0.6) {
                        double away = Math.sqrt(x * x + y * y + z * z);
                        dome.add(new double[] {x, y, z, x / away, y / away, z / away, OutsideField.scatter(i * 61 + j * 7, k * 43 + j)});
                    }
                }
            }
        }
        return dome.toArray(double[][]::new);
    }
}
