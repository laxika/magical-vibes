package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaProduction;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.effect.AwardHasteGrantingManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Mana a land is about to produce while replacement effects such as Deep Water, Infernal
 * Darkness or Mana Reflection modify it. {@code colors} holds the single type the land produces,
 * or every color the player may still pick from; {@code amount} is the total mana.
 *
 * @param playerId    the player tapping the land, who receives the mana and orders the effects
 * @param permanentId the tapped land
 * @param production  the plain mana-color choice describing the source's tags; its amount and
 *                    color options are ignored until the event is finished
 * @param spellOnly   whether the mana can be spent only to cast spells (a land tapped through Piracy)
 * @param restriction the spending restriction the mana ability puts on its mana, or {@code null};
 *                    it stays on the mana whatever type and amount the replacements make it
 *                    (CR 106.6a)
 * @param copyRiders  the "when this mana is spent ..., copy that spell" riders the mana ability puts
 *                    on every unit of its mana (Sunken Palace); like {@code restriction} they stay on
 *                    the mana whatever the replacements make it (CR 106.6a)
 * @param spendRiders the mana abilities' "if that mana is spent on ..." riders (Boseiju, Who Shelters
 *                    All's "that spell can't be countered", Hall of the Bandit Lord's haste); they stay
 *                    on all the mana whatever type and amount the replacements make it (CR 106.6a)
 */
public record LandManaEvent(UUID playerId, UUID permanentId, Set<ManaColor> colors, int amount,
                            ChoiceContext.ManaColorChoice production, Set<String> appliedKeys, boolean spellOnly,
                            ManaRestriction restriction, Set<ManaCopyRider> copyRiders,
                            List<AwardHasteGrantingManaEffect> spendRiders)
        implements ReplacementEvent {

    public LandManaEvent {
        colors = Set.copyOf(colors);
        appliedKeys = Set.copyOf(appliedKeys);
        copyRiders = Set.copyOf(copyRiders);
        spendRiders = List.copyOf(spendRiders);
    }

    public LandManaEvent(UUID playerId, UUID permanentId, Set<ManaColor> colors, int amount,
                         ChoiceContext.ManaColorChoice production, Set<String> appliedKeys, boolean spellOnly,
                         ManaRestriction restriction, Set<ManaCopyRider> copyRiders) {
        this(playerId, permanentId, colors, amount, production, appliedKeys, spellOnly, restriction, copyRiders,
                List.of());
    }

    public LandManaEvent(UUID playerId, UUID permanentId, Set<ManaColor> colors, int amount,
                         ChoiceContext.ManaColorChoice production, Set<String> appliedKeys, boolean spellOnly,
                         ManaRestriction restriction) {
        this(playerId, permanentId, colors, amount, production, appliedKeys, spellOnly, restriction, Set.of());
    }

    public LandManaEvent(UUID playerId, UUID permanentId, Set<ManaColor> colors, int amount,
                         ChoiceContext.ManaColorChoice production, Set<String> appliedKeys, boolean spellOnly) {
        this(playerId, permanentId, colors, amount, production, appliedKeys, spellOnly, null, Set.of());
    }

    /** Every rider the mana carries: its copy riders and its spend riders (CR 106.6). */
    public Set<ManaRider> riders() {
        Set<ManaRider> riders = new HashSet<>();
        copyRiders.forEach(rider -> riders.add(new ManaRider.Copy(rider)));
        spendRiders.forEach(rider -> riders.add(rider.manaRider()));
        return riders;
    }

    /**
     * What every unit of the mana carries whatever its type and amount (CR 106.6a): its {@link #riders()} and, for a
     * land tapped through Piracy, the spells-only restriction on mana its ability doesn't restrict otherwise.
     */
    public ManaProduction manaProduction() {
        return new ManaProduction(riders(), spellOnly ? new ManaRestriction.Spells() : null);
    }

    @Override
    public UUID chooserId() {
        return playerId;
    }

    public LandManaEvent withColors(Set<ManaColor> newColors) {
        return new LandManaEvent(playerId, permanentId, newColors, amount, production, appliedKeys, spellOnly, restriction, copyRiders, spendRiders);
    }

    public LandManaEvent withAmount(int newAmount) {
        return new LandManaEvent(playerId, permanentId, colors, newAmount, production, appliedKeys, spellOnly, restriction, copyRiders, spendRiders);
    }

    @Override
    public LandManaEvent withApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.add(key);
        return new LandManaEvent(playerId, permanentId, colors, amount, production, keys, spellOnly, restriction, copyRiders, spendRiders);
    }

    @Override
    public LandManaEvent withoutAppliedKeys() {
        return new LandManaEvent(playerId, permanentId, colors, amount, production, Set.of(), spellOnly, restriction, copyRiders, spendRiders);
    }
}
