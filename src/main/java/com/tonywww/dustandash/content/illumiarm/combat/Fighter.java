package com.tonywww.dustandash.content.illumiarm.combat;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Action;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Build;
import com.tonywww.dustandash.api.IllumiarmApi.Installed;
import com.tonywww.dustandash.api.IllumiarmApi.LightSource;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.api.IllumiarmApi.Trigger;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItem;
import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mirror;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.content.illumiarm.rules.HitRules;
import com.tonywww.dustandash.content.illumiarm.rules.LightState;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** One player who fights with Illumiarms: their light, which keys they hold, and what is under way. */
final class Fighter implements Wielder {
    /** For so many ticks an attack that comes too early is remembered. */
    private static final int PATIENCE = 8;
    /** Without an attack for so many ticks after the next one was possible, a series begins anew. */
    private static final int SERIES_LASTS = 20;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private final LightState state = new LightState();
    private final Map<String, Long> petalReady = new HashMap<>();
    /** What {@link #petalReady} becomes once the skill that is being asked about is used. */
    private final Map<String, Long> whenUsed = new HashMap<>();
    private ServerPlayer player;
    private ItemStack stack = ItemStack.EMPTY;
    /** Null while the hand holds something else. */
    @Nullable
    private Loadout loadout;
    /** How much light there was room for last. */
    private double room;

    private boolean attackHeld;
    private long attackWanted = NEVER;
    private long nextAttack = NEVER;
    private int step = -1;
    /** When a slow blow falls, or {@link #NEVER}. */
    private long blowAt = NEVER;

    private boolean skillHeld;
    private long chargingSince = NEVER;
    private double charge;
    private boolean isFree;

    @Nullable
    private Form blooming;
    private int bloomTick;
    /** What the present bloom has taken from bosses. */
    private final Map<LivingEntity, Double> bloomDone = new HashMap<>();

    @Nullable
    private StatePacket told;

    Fighter(ServerPlayer player) {
        this.player = player;
    }

    /** The game makes a new player now and then. */
    void become(ServerPlayer player) {
        this.player = player;
    }

    /** Looks at what is in the hand. Returns whether that is an Illumiarm. */
    boolean look() {
        stack = player.getMainHandItem();
        loadout = Loadout.of(stack, Parts.of(player.level()));
        if (loadout != null) {
            room = maximumLight();
        }
        return loadout != null;
    }

    private Loadout loadout() {
        if (loadout == null) {
            throw new IllegalStateException(player + " holds no Illumiarm");
        }
        return loadout;
    }

    long now() {
        return level().getServer().getTickCount();
    }

    private static LightState.Rules rules() {
        return IllumiarmConfig.rules();
    }

    private Mirror mirrorPart() {
        return loadout().mirror();
    }

    /** How much longer everything takes because of the mirror. */
    private double slower(Form form) {
        return form.melee() ? mirrorPart().melee().slower() : mirrorPart().ranged().slower();
    }

    private void say(String what) {
        PlatformPlayers.showOverlayMessage(player, Component.translatable("illumiarm.dustandash.message." + what));
    }

    void sound(Supplier<SoundEvent> sound, double volume, double pitch) {
        level().playSound(null, player.getX(), player.getY(), player.getZ(), sound.get(), SoundSource.PLAYERS, (float) volume, (float) pitch);
    }

    void animate(String action) {
        if (stack.getItem() instanceof IllumiarmItem item) {
            item.play(player, stack, level(), action);
        }
    }

    // ---- keys

    void pressAttack() {
        attackHeld = true;
        attackWanted = now();
        if (loadout().form() == null) {
            say(loadout().build().forms().isEmpty() ? "no_form" : "lost_form");
        }
    }

    void releaseAttack() {
        attackHeld = false;
    }

    void pressSkill() {
        if (skillHeld || player.isSpectator()) {
            return;
        }
        skillHeld = true;
        Form form = loadout().form();
        long now = now();
        if (form == null) {
            say(loadout().build().forms().isEmpty() ? "no_form" : "lost_form");
        } else if (state.isBlocked(now)) {
            say("overexposed");
        } else if (blooming == null) {
            isFree = false;
            whenUsed.clear();
            fire(new Moment(Moment.Kind.COST, null, player.position(), state.skillsSinceSwitch() + 1, form.id()));
            if (!isFree && light() < form.skill().cost()) {
                say("no_light");
                return;
            }
            chargingSince = now;
            blowAt = NEVER;
        }
    }

    void releaseSkill() {
        skillHeld = false;
    }

    void switchForm() {
        Loadout loadout = loadout();
        List<Installed> forms = loadout.build().forms();
        if (blooming != null) {
            return;
        }
        Parts parts = Parts.of(player.level());
        for (int further = 1; further < forms.size(); further++) {
            int next = (loadout.build().form() + further) % forms.size();
            String id = forms.get(next).part();
            if (parts.form(id) != null) {
                Loadout.write(stack, loadout.build().withForm(next));
                look();
                stop();
                state.switched(now());
                animate(IllumiarmItem.SWITCH);
                sound(IllumiarmSounds.SWITCH, 0.7, 1);
                fire(new Moment(Moment.Kind.SWITCH, null, player.position(), 1, id));
                IllumiarmApi.tell(listener -> listener.switched(this, id));
                return;
            }
        }
        say(forms.isEmpty() ? "no_form" : "one_form");
    }

    /** Whatever takes time is over. */
    private void stop() {
        chargingSince = NEVER;
        charge = 0;
        blowAt = NEVER;
        step = -1;
    }

    // ---- what happens

    void tick() {
        long now = now();
        state.tick(rules(), now, room);
        if (loadout == null || player.isSpectator() || !player.isAlive()) {
            stop();
            attackHeld = false;
            skillHeld = false;
            blooming = null;
            told = null;
            return;
        }
        if (blooming != null) {
            goOnBlooming();
        } else if (chargingSince != NEVER) {
            charge(now);
        } else if (blowAt != NEVER) {
            if (now >= blowAt) {
                blowAt = NEVER;
                attack(loadout().form());
            }
        } else {
            mayAttack(now);
        }
        tell(now);
    }

    private void mayAttack(long now) {
        Form form = loadout().form();
        if (form == null || now < nextAttack || !attackHeld && now - attackWanted > PATIENCE) {
            return;
        }
        attackWanted = NEVER;
        int steps = form.attack().damage().size();
        step = now - nextAttack > SERIES_LASTS ? 0 : (step + 1) % steps;
        Mirror.Melee mirror = mirrorPart().melee();
        int interval = (int) Math.ceil(form.attack().interval() * slower(form));
        if (form.melee() && mirror.heavyTicks() > 0 && step == steps - 1) {
            blowAt = now + mirror.heavyTicks();
            nextAttack = blowAt + interval;
        } else {
            nextAttack = now + interval;
            attack(form);
        }
    }

    private void attack(@Nullable Form form) {
        if (form == null) {
            return;
        }
        animate(IllumiarmItem.ATTACK);
        action(form).attack(this, form.json(), step);
    }

    /** The parts know only forms whose action exists. */
    private static Action action(Form form) {
        return IllumiarmApi.action(form.action());
    }

    private void charge(long now) {
        Form form = loadout().form();
        if (form == null) {
            chargingSince = NEVER;
            return;
        }
        Mirror.Ranged mirror = mirrorPart().ranged();
        int ready = (int) Math.ceil(form.skill().charge() * slower(form));
        int more = form.melee() || mirror.charge() <= 0 ? 0 : mirror.chargeTicks();
        long held = now - chargingSince;
        charge = ready + more == 0 ? 1 : Math.min(1, held / (double) (ready + more));
        if (held < ready) {
            if (!skillHeld) {
                stop();
            }
        } else if (more == 0 || !skillHeld) {
            double most = more == 0 ? 0 : Math.min(1, (held - ready) / (double) more);
            stop();
            use(form, now, most);
        }
    }

    private void use(Form form, long now, double most) {
        double cost = isFree ? 0 : form.skill().cost();
        if (light() < cost) {
            say("no_light");
            return;
        }
        takeLight(cost);
        nextAttack = now + form.attack().interval();
        petalReady.putAll(whenUsed);
        whenUsed.clear();
        boolean overexposed = state.use(rules(), now, cost);
        animate(IllumiarmItem.SKILL);
        action(form).skill(this, form.json(), most);
        fire(new Moment(Moment.Kind.SKILL, null, player.position(), state.skillsSinceSwitch(), form.id()));
        if (overexposed) {
            say("overexposed");
            sound(IllumiarmSounds.OVEREXPOSED, 1, 1);
            fire(new Moment(Moment.Kind.OVEREXPOSED, null, player.position(), 1, form.id()));
        }
    }

    void startBloom() {
        Form form = loadout().form();
        if (blooming != null) {
            return;
        }
        if (form == null) {
            say(loadout().build().forms().isEmpty() ? "no_form" : "lost_form");
        } else if (!state.canBloom(rules())) {
            say("no_bloom");
        } else {
            state.bloomed(now());
            stop();
            bloomDone.clear();
            blooming = form;
            bloomTick = 0;
            animate(IllumiarmItem.BLOOM);
            sound(IllumiarmSounds.BLOOM, 1, 1);
            fire(new Moment(Moment.Kind.BLOOM, null, player.position(), 1, form.id()));
            IllumiarmApi.tell(listener -> listener.bloomed(this, form.id()));
        }
    }

    private void goOnBlooming() {
        Form form = blooming;
        if (form == null || !loadout().build().forms().stream().map(Installed::part).toList().contains(form.id())) {
            blooming = null;
            return;
        }
        action(form).bloom(this, form.json(), bloomTick);
        if (++bloomTick >= form.bloom().lasts()) {
            blooming = null;
        }
    }

    /** The petals learn what has happened. */
    void fire(Moment moment) {
        long now = now();
        for (Petal petal : loadout().petals()) {
            Trigger trigger = IllumiarmApi.trigger(petal.trigger().type());
            if (trigger == null || now < petalReady.getOrDefault(petal.id(), NEVER) || !trigger.matches(this, moment, petal.trigger().options())) {
                continue;
            }
            if (petal.cooldown() > 0) {
                (moment.kind() == Moment.Kind.COST ? whenUsed : petalReady).put(petal.id(), now + petal.cooldown());
            }
            petal.effects().forEach(effect -> IllumiarmApi.effect(effect.type()).run(this, moment, effect.options()));
        }
    }

    /** An attack or a skill has hit. */
    void hit(Blow blow, LivingEntity target) {
        long now = now();
        Form form = loadout().form();
        if (blow == Blow.BLOOM || form == null) {
            state.fight(now);
            return;
        }
        if (blow == Blow.ATTACK) {
            double gain = form.attack().light() * (form.melee() ? loadout().body().meleeLight() : 1);
            state.gain(rules(), gain);
        }
        if (state.earnsCell(rules(), now)) {
            addBloom(1);
        }
        fire(new Moment(Moment.Kind.HIT, target, target.position(), state.hit(now), form.id()));
    }

    /** The player is being hurt. Returns what the damage is multiplied by. */
    double suffer(double amount) {
        if (amount <= 0) {
            return 1;
        }
        long now = now();
        state.fight(now);
        if (loadout != null && !loadout.body().steady()) {
            if (chargingSince != NEVER) {
                chargingSince = now;
            }
            if (blowAt != NEVER) {
                blowAt = now + mirrorPart().melee().heavyTicks();
            }
        }
        return state.hurtFactor(rules());
    }

    /** After death. */
    void comeBack() {
        stop();
        blooming = null;
        state.die();
    }

    /** Parts have been changed. */
    void assembled() {
        if (IllumiarmConfig.LIGHT.emptiesInFight.get() && state.isFighting(rules(), now())) {
            state.empty();
        }
        stop();
        look();
    }

    /** What is left of {@code amount} for a boss, so that a bloom does not take too much. */
    double leftOfBloom(LivingEntity boss, double amount) {
        double done = bloomDone.getOrDefault(boss, 0D);
        double left = HitRules.capped(amount, done, boss.getMaxHealth(), IllumiarmConfig.DAMAGE.bossBloom.get());
        bloomDone.put(boss, done + left);
        return left;
    }

    double skillFactor() {
        return state.skillFactor(rules());
    }

    private void tell(long now) {
        StatePacket packet = new StatePacket((float) light(), (float) maximumLight(), (float) state.radiance(), state.bloom(), state.combo(),
            state.blockedFor(now), chargingSince == NEVER ? 0 : (float) charge, blooming != null);
        if (!packet.looksLike(told)) {
            told = packet;
            StatePacket.MESSAGE.sendToPlayer(player, packet);
        }
    }

    // ---- for others

    @Override
    public ServerPlayer player() {
        return player;
    }

    @Override
    public ServerLevel level() {
        return (ServerLevel) player.level();
    }

    @Override
    public ItemStack illumiarm() {
        return stack;
    }

    @Override
    public Build build() {
        return loadout().build();
    }

    @Override
    public JsonObject mirror() {
        return mirrorPart().json();
    }

    /** What is on the Illumiarm, with everything from the files. */
    Loadout parts() {
        return loadout();
    }

    @Nullable
    private LightSource source() {
        var core = loadout().core();
        return core == null || core.source().isEmpty() ? null : IllumiarmApi.source(core.source());
    }

    @Override
    public double light() {
        LightSource source = source();
        return source == null ? state.light() : source.available(player, stack, loadout().core().json());
    }

    @Override
    public double maximumLight() {
        LightSource source = source();
        return source == null ? loadout().body().light() : source.maximum(player, stack, loadout().core().json());
    }

    private void takeLight(double amount) {
        LightSource source = source();
        if (source != null && amount > 0) {
            source.take(player, stack, loadout().core().json(), amount);
        } else {
            state.add(-amount);
        }
    }

    @Override
    public void addLight(double amount) {
        if (amount < 0) {
            takeLight(-amount);
        } else {
            state.add(amount);
        }
    }

    @Override
    public double radiance() {
        return state.radiance();
    }

    @Override
    public int bloom() {
        return state.bloom();
    }

    @Override
    public void addBloom(int cells) {
        state.fill(rules(), now(), cells);
    }

    @Override
    public int combo() {
        return state.combo();
    }

    @Override
    public void blockSkills(int ticks) {
        state.block(now(), ticks);
    }

    @Override
    public void freeSkill() {
        isFree = true;
    }

    @Override
    public double charge() {
        return charge;
    }

    @Override
    public double damage() {
        return loadout().body().damage() * IllumiarmConfig.damageMultiplier();
    }

    @Override
    public int strike(Blow blow, Map<LivingEntity, ? extends Collection<Double>> targets) {
        return isReady() ? Hits.strike(this, blow, targets) : 0;
    }

    @Override
    public boolean strike(LivingEntity target, double factor, boolean ignoresArmor) {
        return isReady() && Hits.strike(this, target, factor, ignoresArmor);
    }

    /** What an effect does later on needs somebody who still fights. */
    private boolean isReady() {
        return loadout != null && player.isAlive() && !player.isRemoved();
    }
}
