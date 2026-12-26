package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.client.BossGroundShape.Ink;
import com.tonywww.dustandash.content.boss.client.BossGroundShape.Pen;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.platform.client.WorldShape;

/**
 * The warnings that are not on the ground. For a player in the air the ink lies just under their feet and can be seen through. If a
 * blow goes from the ground up to the sky, the ink is there again every few blocks, so its edges stand like pillars and the gaps
 * between them can be seen.
 */
record BossAirShape(Frame frame) implements WorldShape {
    private static final int BLACK = 0x030303;
    private static final double BELOW_FEET = 0.04;
    private static final double LINE = 0.02;
    private static final double LONGEST_PIECE = 2;
    private static final int STOREYS = 9;
    private static final double STOREY = 3;
    private static final double PILLAR = 0.07;
    private static final double PILLAR_HEIGHT = 60;

    @Override
    public Mode mode() {
        return Mode.FLAT;
    }

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = frame.boxes(vertices);
        double floor = frame.plan().floor(frame.beat());
        if (floor >= 1) {
            BossGroundShape.drawCircles(frame, (x, z, white) -> boxes.corner(x, floor, z, Boxes.WHITE, 255));
        }
        if (BossGroundShape.isInTheAir(frame)) {
            drawInk(boxes);
        }
        if (frame.plan().move() == Move.NULLIFY) {
            drawRefuge(boxes);
        }
    }

    private void drawInk(Boxes boxes) {
        double height = BossGroundShape.height(frame);
        Ink ink = BossGroundShape.ink(frame.plan(), frame.beat(), height);
        if (ink == null) {
            return;
        }
        if (BossGroundShape.isStacked(frame.plan())) {
            int lowest = Math.max(0, (int) Math.round(height / STOREY) - STOREYS / 2);
            for (int storey = lowest; storey < lowest + STOREYS; storey++) {
                double y = storey * STOREY + BELOW_FEET;
                double away = Math.abs(y - height);
                // The one at the feet is drawn on its own, and none may be right in front of the camera.
                double part = (1 - Boxes.eased(away - 4, 11)) * Boxes.eased(away - 0.6, 1) * Boxes.eased(Math.abs(y - frame.eye().y()) - 0.4, 2);
                if (part > 0.02) {
                    Pen pen = (x, z, white) -> boxes.corner(x, y, z, white ? Boxes.WHITE : BLACK, (int) (255 * part * (white ? 0.8 : 0.16)));
                    BossGroundShape.drawInk(frame, ink, pen, pen, true, Double.MAX_VALUE);
                }
            }
        }
        BossGroundShape.drawInk(frame, ink, pen(boxes, height - BELOW_FEET), pen(boxes, height - BELOW_FEET + LINE), false, LONGEST_PIECE);
    }

    /** Less can be seen through it close to the player. */
    private Pen pen(Boxes boxes, double height) {
        return (x, z, white) -> {
            double away = Math.hypot(x - frame.viewer().x(), z - frame.viewer().z());
            boxes.corner(x, height, z, white ? Boxes.WHITE : BLACK, (int) (255 * (0.78 - 0.5 * Boxes.eased(away - 5, 10))));
        };
    }

    /** What someone has built, before it comes back, and four pillars around it that can be seen from everywhere. */
    private void drawRefuge(Boxes boxes) {
        double beat = frame.beat();
        double reach = BossMoves.REFUGE_REACH * Boxes.eased(beat, 0.8) * (1 - Boxes.eased(beat - 9, 0.6));
        if (reach > 0.01) {
            for (int corner = 0; corner < 4; corner++) {
                boxes.box(BossMoves.REFUGE.x() + (corner % 2 * 2 - 1) * reach, PILLAR_HEIGHT / 2, BossMoves.REFUGE.z() + (corner / 2 * 2 - 1) * reach,
                    Turn.NONE, PILLAR, PILLAR_HEIGHT, PILLAR).plain(Boxes.WHITE, 255);
            }
        }
        if (beat < 8.4) {
            for (Cell cell : frame.plan().start().work()) {
                boxes.cube(cell.u() + BossMoves.REFUGE.x(), cell.y(), cell.n() + BossMoves.REFUGE.z(), Turn.NONE, 1.03 * cell.size()).outline(Boxes.WHITE, 255);
            }
        }
    }
}
