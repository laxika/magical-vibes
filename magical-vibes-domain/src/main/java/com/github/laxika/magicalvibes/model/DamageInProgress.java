package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The damage event being dealt, of a resolving spell or ability or of a combat damage step, and what the damage already
 * dealt in it still results in. The results of all of an event's damage happen together as it ends (CR 120.4), so each
 * is added up here as damage is dealt, and taken from here, once, by what does it.
 */
@InCopies(InCopies.Treatment.COPIED)
public final class DamageInProgress {

    private ResolutionDamageEvent event;
    private final List<FloatingContinuousEffect> usedNextTimeEffects = new ArrayList<>();
    private final List<DamageDealtEvent.Hit> dealt = new ArrayList<>();
    private final List<PendingPreventionRider> preventionRiders = new ArrayList<>();
    private final List<EyeForAnEyeReflection> reflections = new ArrayList<>();
    private final List<ChoiceContext.PlannedCounters> counters = new ArrayList<>();
    private final Map<UUID, Integer> flooredDamage = new LinkedHashMap<>();
    private final List<PendingLifelinkGain> lifelinkGains = new ArrayList<>();
    private final Map<UUID, Integer> proliferating = new LinkedHashMap<>();

    /** The damage event the resolving spell or ability is in, or {@code null} outside a resolution. */
    public ResolutionDamageEvent event() {
        return event;
    }

    /** Starts {@code next}, once the event before it has ended. */
    public void begin(ResolutionDamageEvent next) {
        usedNextTimeEffects.clear();
        event = next;
    }

    /** Ends the event as the outermost resolution finishes; what nothing took of its counters and proliferating is dropped. */
    public void end() {
        usedNextTimeEffects.clear();
        counters.clear();
        proliferating.clear();
        event = null;
    }

    /**
     * The effects about the next time a source would deal damage that this event already used up: all the damage the
     * source deals in it is one instance (CR 615.8), so they still apply to the rest of it.
     */
    public List<FloatingContinuousEffect> usedNextTimeEffects() {
        return List.copyOf(usedNextTimeEffects);
    }

    /** Whether the effect with the id of {@code effect} is one of {@link #usedNextTimeEffects}. */
    public boolean isUsed(FloatingContinuousEffect effect) {
        return usedNextTimeEffects.stream().anyMatch(used -> used.id().equals(effect.id()));
    }

    /** Lets {@code effect}, which is used up, apply to the rest of this event. */
    public void use(FloatingContinuousEffect effect) {
        if (!isUsed(effect)) {
            usedNextTimeEffects.add(effect);
        }
    }

    /** Ends what {@link #use} kept: the damage dealt at once is dealt. */
    public void dropUsedNextTimeEffects() {
        usedNextTimeEffects.clear();
    }

    /** Adds damage a source dealt; the abilities that see damage dealt trigger on all of it together (CR 603.2c). */
    public void dealt(List<DamageDealtEvent.Hit> hits) {
        dealt.addAll(hits);
    }

    /** Takes the damage {@link #dealt} so far. */
    public List<DamageDealtEvent.Hit> takeDealt() {
        return take(dealt);
    }

    /** Adds what a prevention effect still does for the damage it prevented, added up per effect (CR 615.5). */
    public void prevented(PendingPreventionRider rider) {
        for (int i = 0; i < preventionRiders.size(); i++) {
            PendingPreventionRider held = preventionRiders.get(i);
            if (held.isSameRider(rider)) {
                preventionRiders.set(i, held.withPrevented(SaturatingMath.add(held.prevented(), rider.prevented())));
                return;
            }
        }
        preventionRiders.add(rider);
    }

    /** Puts the rest of a rider a question stopped back before the others. */
    public void resumeWith(PendingPreventionRider rest) {
        preventionRiders.addFirst(rest);
    }

    public boolean hasPreventionRiders() {
        return !preventionRiders.isEmpty();
    }

    /** Takes the next of the riders; there has to be one. */
    public PendingPreventionRider takePreventionRider() {
        return preventionRiders.removeFirst();
    }

    /** Adds damage Eye for an Eye deals back. */
    public void reflected(EyeForAnEyeReflection reflection) {
        reflections.add(reflection);
    }

    public List<EyeForAnEyeReflection> takeReflections() {
        return take(reflections);
    }

    /**
     * Adds -1/-1 or poison counters the damage puts, before their replacements (CR 120.4c): one player's on one
     * permanent or player are one placement.
     */
    public void counters(ChoiceContext.PlannedCounters planned) {
        for (int i = 0; i < counters.size(); i++) {
            ChoiceContext.PlannedCounters held = counters.get(i);
            int total = SaturatingMath.add(held.count(), planned.count());
            if (held.withCount(total).equals(planned.withCount(total))) {
                counters.set(i, held.withCount(total));
                return;
            }
        }
        counters.add(planned);
    }

    /** Adds counters that are a placement of their own. */
    public void separateCounters(ChoiceContext.PlannedCounters planned) {
        counters.add(planned);
    }

    public List<ChoiceContext.PlannedCounters> takeCounters() {
        return take(counters);
    }

    /**
     * Adds damage whose loss of life waits for the end of the event, when the life lifelink gives the player for the
     * same event is known, as a life floor needs (Worship, CR 120.4d).
     */
    public void floored(UUID playerId, int damage) {
        flooredDamage.merge(playerId, damage, SaturatingMath::add);
    }

    /** Whether the loss of life for damage to {@code playerId} waits for the end of the event. */
    public boolean isFloored(UUID playerId) {
        return flooredDamage.containsKey(playerId);
    }

    public Map<UUID, Integer> takeFloored() {
        Map<UUID, Integer> taken = new LinkedHashMap<>(flooredDamage);
        flooredDamage.clear();
        return taken;
    }

    /** Adds a lifelink gain: one gain for all its source dealt in the event. */
    public void lifelink(PendingLifelinkGain gain) {
        for (int i = 0; i < lifelinkGains.size(); i++) {
            if (lifelinkGains.get(i).isSameEvent(gain.sourceId(), gain.playerId())) {
                lifelinkGains.set(i, lifelinkGains.get(i).plus(gain.amount()));
                return;
            }
        }
        lifelinkGains.add(gain);
    }

    /** The lifelink gains of the event so far. */
    public List<PendingLifelinkGain> lifelinkGains() {
        return List.copyOf(lifelinkGains);
    }

    public List<PendingLifelinkGain> takeLifelinkGains() {
        return take(lifelinkGains);
    }

    /** Adds times {@code playerId} is to proliferate for damage of their proliferatelink sources. */
    public void proliferate(UUID playerId, int times) {
        proliferating.merge(playerId, times, Integer::sum);
    }

    /** Takes the next player to proliferate and how often, or {@code null} when none is left. */
    public Map.Entry<UUID, Integer> takeProliferating() {
        if (proliferating.isEmpty()) return null;
        Map.Entry<UUID, Integer> next = Map.entry(proliferating.keySet().iterator().next(),
                proliferating.values().iterator().next());
        proliferating.remove(next.getKey());
        return next;
    }

    private static <T> List<T> take(List<T> held) {
        List<T> taken = List.copyOf(held);
        held.clear();
        return taken;
    }
}
