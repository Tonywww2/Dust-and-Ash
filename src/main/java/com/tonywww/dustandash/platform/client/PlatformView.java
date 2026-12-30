package com.tonywww.dustandash.platform.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
//? if forge {
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;
*///?}
//? if >=26.1 {
/*import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.clock.ClockNetworkState;

import java.util.Map;
*///?}

/** Where the player looks from, and what is between them and the world: the fog and its colour, and how steadily they look. */
public final class PlatformView {
    private static Supplier<Fog> fog = () -> null;
    private static Supplier<Tilt> tilt = () -> null;
    private static BooleanSupplier still = () -> false;
    /** Null while time passes as usual. */
    @Nullable
    private static Still held;
    /** Whether nothing but air is in front of the eye. In water and the like the fog stays as it is. */
    private static boolean inAir = true;

    private PlatformView() {
    }

    /**
     * Fog that takes the place of the usual one, unless that is closer. It also covers the clouds.
     *
     * @param strength from 0 for the usual fog to 1
     * @param color    red, green and blue
     * @param near     from how many blocks away it is seen
     * @param far      from how many blocks away nothing else is seen
     */
    public record Fog(float strength, int color, float near, float far) {
    }

    /** By how many degrees the view is off. */
    public record Tilt(float yaw, float pitch, float roll) {
    }

    /** The sky as it was when time stood still, and the rain and thunder that would be there by now. */
    private static final class Still {
        private final ClientLevel level;
        private final long time;
        private float rain;
        private float thunder;

        private Still(ClientLevel level) {
            this.level = level;
            this.time = time(level);
        }

        private void hold() {
            // The server tells the time every second, and the weather whenever it changes.
            if (time(level) != time) {
                setTime(level, time);
            }
            float rain = level.getRainLevel(1F);
            if (rain > 0) {
                this.thunder = level.getThunderLevel(1F) / rain;
                this.rain = rain;
                level.setRainLevel(0F);
                level.setThunderLevel(0F);
            }
        }

        private void release() {
            level.setRainLevel(rain);
            level.setThunderLevel(thunder);
        }
    }

    private static void hold() {
        ClientLevel level = Minecraft.getInstance().level;
        boolean holds = level != null && still.getAsBoolean();
        if (held != null && (!holds || held.level != level)) {
            held.release();
            held = null;
        }
        if (holds) {
            if (held == null) {
                held = new Still(level);
            }
            held.hold();
        }
    }

    //? if >=26.1 {
    /*private static long time(ClientLevel level) {
        //? if >=26.4 {
        /^return level.dimensionType().defaultClock().map(clock -> level.clockManager().getInstance(clock).totalTicks()).orElse(0L);
        ^///?} else {
        return level.dimensionType().defaultClock().map(clock -> level.clockManager().getTotalTicks(clock)).orElse(0L);
        //?}
    }

    private static void setTime(ClientLevel level, long time) {
        level.dimensionType().defaultClock().ifPresent(clock ->
            level.clockManager().handleUpdates(level.getGameTime(), Map.of(clock, new ClockNetworkState(time, 0F, 1F))));
    }
    *///?} else {
    private static long time(ClientLevel level) {
        return level.getDayTime();
    }

    private static void setTime(ClientLevel level, long time) {
        level.setDayTime(time);
    }
    //?}

    /** While it says so, the sun and the moon stand still for the player, and it neither rains nor thunders. Asked in every frame. */
    public static void still(BooleanSupplier hook) {
        still = hook;
    }

    /** Asked in every frame; null leaves the fog as it is. */
    public static void fog(Supplier<@Nullable Fog> hook) {
        fog = hook;
    }

    /** Asked in every frame; null leaves the view as it is. */
    public static void tilt(Supplier<@Nullable Tilt> hook) {
        tilt = hook;
    }

    private static Camera camera() {
        //? if >=26.4 {
        /*return Minecraft.getInstance().gameRenderer.mainCamera();
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //?}
    }

    /** Where the camera is. */
    public static Vec3 eye() {
        //? if >=26.1 {
        /*return camera().position();
        *///?} else {
        return camera().getPosition();
        //?}
    }

    /** Whether the player sees the world through the eyes of {@code entity}, with its hands in front of them. */
    public static boolean isThroughEyesOf(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.options.getCameraType().isFirstPerson() && minecraft.getCameraEntity() == entity;
    }

    /** The direction in which the camera looks, one block long. */
    public static Vec3 look() {
        //? if >=26.1 {
        /*return new Vec3(camera().forwardVector());
        *///?} else {
        return new Vec3(camera().getLookVector());
        //?}
    }

    /** Whether anything in {@code box} could be on the screen. To be asked while the level is drawn. */
    public static boolean sees(AABB box) {
        //? if >=26.1 {
        /*return camera().getCullFrustum().isVisible(box);
        *///?} else {
        return Minecraft.getInstance().levelRenderer.getFrustum().isVisible(box);
        //?}
    }

    /** What turns a direction as the camera sees it into one in the world. */
    static Quaternionf turn() {
        return camera().rotation();
    }

    static void bind(IEventBus gameBus) {
        gameBus.addListener((ViewportEvent.ComputeFogColor event) -> {
            Fog fog = PlatformView.fog.get();
            if (fog != null && inAir) {
                event.setRed(Mth.lerp(fog.strength, event.getRed(), (fog.color >> 16 & 255) / 255F));
                event.setGreen(Mth.lerp(fog.strength, event.getGreen(), (fog.color >> 8 & 255) / 255F));
                event.setBlue(Mth.lerp(fog.strength, event.getBlue(), (fog.color & 255) / 255F));
            }
        });
        gameBus.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            // Before anything of the frame is drawn.
            hold();
            Tilt tilt = PlatformView.tilt.get();
            if (tilt != null) {
                event.setYaw(event.getYaw() + tilt.yaw);
                event.setPitch(event.getPitch() + tilt.pitch);
                event.setRoll(event.getRoll() + tilt.roll);
            }
        });
        gameBus.addListener((ViewportEvent.RenderFog event) -> {
            //? if >=26.1 {
            /*inAir = event.getType() == FogType.ATMOSPHERIC || event.getType() == FogType.NONE;
            *///?} else {
            inAir = event.getType() == FogType.NONE;
            //?}
            Fog fog = PlatformView.fog.get();
            if (fog != null && inAir && fog.far < event.getFarPlaneDistance()) {
                change(event, fog);
            }
        });
    }

    private static void change(ViewportEvent.RenderFog event, Fog fog) {
        event.setNearPlaneDistance(Mth.lerp(fog.strength, event.getNearPlaneDistance(), fog.near));
        event.setFarPlaneDistance(closer(event.getFarPlaneDistance(), fog));
        //? if >=26.1 {
        /*FogData data = event.getFogData();
        data.skyEnd = closer(data.skyEnd, fog);
        data.cloudEnd = closer(data.cloudEnd, fog);
        *///?} else {
        // Otherwise the game does not look at what was changed.
        event.setCanceled(true);
        //?}
    }

    /** Between the two as they look: twice as far away is half as dense. */
    private static float closer(float usual, Fog fog) {
        return 1F / Mth.lerp(fog.strength, 1F / Math.max(1F, usual), 1F / fog.far);
    }
}
