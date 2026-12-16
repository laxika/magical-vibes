package com.github.laxika.magicalvibes.service.effect.replacement.mana;

import java.util.Map;
import java.util.HashMap;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AwardHasteGrantingManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.replacement.LandManaEvent;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Runs a land's mana through every applicable land-mana replacement (Deep Water, Infernal
 * Darkness, Pale Moon, Pulse of Llanowar, Damping Sphere, Mana Reflection, False Dawn, …) in the
 * order its player chooses (CR 616.1). The result is final: a color chosen afterwards is added
 * as is, without applying "colored mana becomes white" again. Each "produces X instead of any other type" effect still applies after
 * another, so the last one applied decides the type, while amount changes compose in the order
 * applied.
 *
 * <p>When only {@code ManaReflection}-style multipliers apply, the result is the land's ordinary
 * production multiplied, which the tap paths already compute themselves.
 */
@Service
public class LandManaReplacementService {

    private static final String MULTIPLIER_KEY = "ManaProductionMultiplier:";

    private final ReplacementOrderService replacementOrderService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    public LandManaReplacementService(ReplacementOrderService replacementOrderService,
                                      @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                      @Lazy ManaAbilityManaSupport manaAbilityManaSupport) {
        this.replacementOrderService = replacementOrderService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.manaAbilityManaSupport = manaAbilityManaSupport;
    }

    /** What a land's tap for mana turns into once its replacement effects are applied. */
    public sealed interface Resolution {

        /** No replacement changes the type; the tap path produces its usual mana. */
        record Unchanged() implements Resolution {}

        /** The player is choosing which replacement to apply next; no mana exists yet. */
        record Prompted() implements Resolution {}

        /**
         * The mana was produced, or — when several colors remain possible — the player is being
         * asked for the color through the usual mana-color choice.
         */
        record Produced(LandManaEvent event) implements Resolution {}
    }

    /**
     * Applies the land-mana replacements that modify {@code land}'s production of
     * {@code baseAmount} mana of {@code baseColors} for {@code playerId}, then adds the result to
     * that player's pool.
     *
     * @param production the plain mana-color choice describing the source's mana tags
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production) {
        return produce(gameData, playerId, land, baseColors, baseAmount, production, false);
    }

    /**
     * {@link #produce(GameData, UUID, Permanent, Set, int, ChoiceContext.ManaColorChoice)}; with
     * {@code spellOnly} the mana can be spent only to cast spells (a land tapped through Piracy).
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production, boolean spellOnly) {
        return produce(gameData, playerId, land, baseColors, baseAmount, production, spellOnly, null);
    }

    /**
     * {@link #produce(GameData, UUID, Permanent, Set, int, ChoiceContext.ManaColorChoice, boolean)}
     * for a mana ability whose mana carries {@code restriction} (Sunken Citadel's "spend this mana
     * only to activate abilities of land sources"); the replaced mana keeps it (CR 106.6a).
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production, boolean spellOnly,
                              ManaRestriction restriction) {
        return produce(gameData, playerId, land, baseColors, baseAmount, production, spellOnly, restriction, Set.of());
    }

    /**
     * {@link #produce(GameData, UUID, Permanent, Set, int, ChoiceContext.ManaColorChoice, boolean, ManaRestriction)}
     * for a mana ability whose mana carries {@code copyRiders} (Sunken Palace). Mana added right away
     * is tagged by the caller from the pool; mana that lands only after a prompt (the order of the
     * replacements, or the color of the mana) is tagged here when it lands (CR 106.6a).
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production, boolean spellOnly,
                              ManaRestriction restriction, Set<ManaCopyRider> copyRiders) {
        return produce(gameData, playerId, land, baseColors, baseAmount, production, spellOnly, restriction,
                copyRiders, List.of());
    }

    /**
     * {@link #produce(GameData, UUID, Permanent, Set, int, ChoiceContext.ManaColorChoice, boolean, ManaRestriction, Set)}
     * for a mana ability whose mana carries {@code spendRiders} (Boseiju, Who Shelters All's "that spell can't be
     * countered"). The riders go on all the mana the replacements produce, whatever its type (CR 106.6a).
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production, boolean spellOnly,
                              ManaRestriction restriction, Set<ManaCopyRider> copyRiders,
                              List<AwardHasteGrantingManaEffect> spendRiders) {
        if (baseAmount <= 0) {
            return new Resolution.Unchanged();
        }
        LandManaEvent event = new LandManaEvent(playerId, land.getId(), baseColors, baseAmount, production, Set.of(),
                spellOnly, restriction, copyRiders, spendRiders);
        return switch (replacementOrderService.run(gameData, event)) {
            case ReplacementOrderService.Outcome.Prompted<LandManaEvent> ignored -> new Resolution.Prompted();
            case ReplacementOrderService.Outcome.Suspended<LandManaEvent> ignored ->
                    throw new IllegalStateException("Land-mana replacements never wait for another decision");
            case ReplacementOrderService.Outcome.Completed<LandManaEvent> completed -> {
                LandManaEvent result = completed.event();
                if (result.appliedKeys().stream().allMatch(key -> key.startsWith(MULTIPLIER_KEY))) {
                    yield new Resolution.Unchanged();
                }
                addOrAskForColor(gameData, result);
                yield new Resolution.Produced(result);
            }
        };
    }

    /**
     * What tapping {@code land} for {@code baseAmount} mana of {@code baseColors} could produce for
     * {@code playerId} under the active replacements, computed without changing the game.
     *
     * @param colors      every type the mana could end up as, over every order the player may choose
     * @param amount      the largest amount any order produces
     * @param opensChoice whether the tap would stop for a decision: the order of the replacements
     *                    or the color of the mana
     */
    public record Preview(Set<ManaColor> colors, int amount, boolean opensChoice) {}

    /**
     * The {@link Preview} of {@code land}'s mana, or {@code null} when no replacement changes its
     * type, so the land's own mana abilities describe it. For previews and AI planning.
     */
    public Preview preview(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                           int baseAmount) {
        LandManaEvent event = new LandManaEvent(playerId, land.getId(), baseColors, Math.max(1, baseAmount),
                ChoiceContext.ManaColorChoice.builder().playerId(playerId).build(), Set.of(), false);
        Set<LandManaEvent> outcomes = replacementOrderService.possibleOutcomes(gameData, event);
        Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
        int amount = 0;
        boolean severalColors = false;
        for (LandManaEvent outcome : outcomes) {
            colors.addAll(outcome.colors());
            amount = Math.max(amount, outcome.amount());
            severalColors |= outcome.colors().size() > 1;
        }
        if (colors.equals(Set.copyOf(baseColors))) {
            return null;
        }
        return new Preview(colors, amount, outcomes.size() > 1 || severalColors);
    }

    /**
     * What one mana ability of {@code land} producing {@code baseAmount} mana of {@code baseColors}
     * yields for {@code playerId} under the active replacements, computed without changing the game.
     * Unlike {@link #preview}, a replacement that only lowers the amount counts as a change (Damping
     * Sphere turning a land's two mana into one {C}), and the reported amount is the smallest any
     * order produces, capped at {@code baseAmount}: a multiplier is applied by the tap paths
     * themselves, so a planner must not count it here.
     *
     * @return {@code null} when every order keeps the ability's colors and at least its amount
     */
    public Preview previewAbility(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                                  int baseAmount) {
        if (baseAmount <= 0) {
            return null;
        }
        LandManaEvent event = new LandManaEvent(playerId, land.getId(), baseColors, baseAmount,
                ChoiceContext.ManaColorChoice.builder().playerId(playerId).build(), Set.of(), false);
        Set<LandManaEvent> outcomes = replacementOrderService.possibleOutcomes(gameData, event);
        Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
        int amount = baseAmount;
        boolean severalColors = false;
        for (LandManaEvent outcome : outcomes) {
            colors.addAll(outcome.colors());
            amount = Math.min(amount, outcome.amount());
            severalColors |= outcome.colors().size() > 1;
        }
        if (colors.isEmpty() || (colors.equals(Set.copyOf(baseColors)) && amount >= baseAmount)) {
            return null;
        }
        return new Preview(colors, amount, outcomes.size() > 1 || severalColors);
    }

    /**
     * Finishes an event whose last replacement was chosen through a prompt. Returns the single
     * color to add through the mana-color choice handler, or {@code null} after asking the player
     * to choose among several colors. Either way the event's copy and spend riders go on the mana it adds:
     * unrestricted mana the choice handler adds for the land picks them up as it lands; the caller puts them on
     * other mana with {@link #tagRiders} once it is in the pool.
     */
    public ManaColor finishAfterChoice(GameData gameData, LandManaEvent event) {
        if (event.colors().size() == 1) {
            if (event.restriction() == null && !event.spellOnly()) {
                markPendingRiders(gameData, event);
            }
            return event.colors().iterator().next();
        }
        askForColor(gameData, event);
        return null;
    }

    /**
     * Puts {@code event}'s copy and spend riders (CR 106.6) on the {@code color} mana it added, now in the pool: all
     * the mana the replacements made carries them (CR 106.6a).
     */
    public void tagRiders(GameData gameData, LandManaEvent event, ManaColor color) {
        ManaPool pool = gameData.playerManaPools.get(event.playerId());
        for (ManaCopyRider rider : event.copyRiders()) {
            pool.addRider(color, event.amount(), new ManaRider.Copy(rider));
        }
        tagSpendRiders(pool, event, color);
    }

    /** Leaves {@code event}'s riders for the mana its land adds after a color choice to pick up as it lands. */
    private static void markPendingRiders(GameData gameData, LandManaEvent event) {
        for (ManaCopyRider rider : event.copyRiders()) {
            gameData.markPendingCopyRiderManaChoice(event.permanentId(), rider, event.amount());
        }
        for (AwardHasteGrantingManaEffect rider : event.spendRiders()) {
            gameData.markPendingSpendRiderManaChoice(event.permanentId(), rider, event.amount());
        }
    }

    /**
     * What the mana {@code event}'s land adds records about the land that produced it (CR 106.3): what
     * {@link ManaAbilityManaSupport#provenanceOf} says of the land, or what the tap noted of it once it has left the
     * battlefield.
     */
    public ManaProvenance provenanceOf(GameData gameData, LandManaEvent event) {
        ManaProvenance land = manaAbilityManaSupport.provenanceOf(gameData, event.permanentId());
        if (land != null) {
            return land;
        }
        return event.production().provenance();
    }

    private void addOrAskForColor(GameData gameData, LandManaEvent event) {
        if (event.colors().size() != 1) {
            askForColor(gameData, event);
            return;
        }
        ChoiceContext.ManaColorChoice production = event.production();
        ManaColor color = event.colors().iterator().next();
        int amount = event.amount();
        ManaPool pool = gameData.playerManaPools.get(event.playerId());
        ManaProvenance provenance = provenanceOf(gameData, event);
        if (event.restriction() != null) {
            event.restriction().applyTo(pool, color, amount, provenance);
            return;
        }
        Map<ManaUnit, Integer> before = event.spellOnly() ? new HashMap<>(pool.getUnits()) : Map.of();
        if (production.creatureSpellOnly()) {
            new ManaRestriction.CreatureSpells().applyTo(pool, color, amount, provenance);
        } else {
            pool.add(color, amount, provenance);
        }
        tagSpendRiders(pool, event, color);
        if (event.spellOnly()) {
            pool.restrictAddedSince(before, new ManaRestriction.Spells());
        }
    }

    /** CR 106.6a: the mana ability's "if that mana is spent on ..." riders go on all the mana the replacements made. */
    private static void tagSpendRiders(ManaPool pool, LandManaEvent event, ManaColor color) {
        for (AwardHasteGrantingManaEffect rider : event.spendRiders()) {
            rider.tagRider(pool, color, event.amount());
        }
    }

    private void askForColor(GameData gameData, LandManaEvent event) {
        List<String> colors = event.colors().stream().sorted().map(Enum::name).toList();
        if (event.restriction() != null) {
            ChoiceContext.RestrictedManaColorChoice restricted = new ChoiceContext.RestrictedManaColorChoice(
                    event.playerId(), event.amount(), event.production().provenance().has(ManaSourceTrait.CREATURE),
                    event.colors().stream().sorted().toList(), event.restriction(), true)
                    .withReplacementsApplied();
            PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(
                    event.playerId(), null, null, restricted, colors,
                    "Choose a color of mana to add (" + event.restriction().description() + ").");
            if (gameData.interaction.isAwaitingInput()) {
                gameData.queueInteraction(choice);
            } else {
                interactionHandlerRegistry.begin(gameData, choice);
            }
            return;
        }
        ChoiceContext context;
        if (event.spellOnly()) {
            context = new ChoiceContext.SpellOnlyManaColorChoice(event.playerId(),
                    event.production().provenance().has(ManaSourceTrait.CREATURE), event.amount(), false)
                    .withReplacementsApplied();
        } else {
            ChoiceContext.ManaColorChoice.ManaColorChoiceBuilder production = event.production().toBuilder()
                    .amount(event.amount()).replacementsApplied(true);
            if (!event.copyRiders().isEmpty() || !event.spendRiders().isEmpty()) {
                production.sourcePermanentId(event.permanentId());
                markPendingRiders(gameData, event);
            }
            context = production.build();
        }
        PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(
                event.playerId(), null, null, context, colors,
                event.spellOnly() ? "Choose a color of mana to add (spells only)." : "Choose a color of mana to add.");
        if (gameData.interaction.isAwaitingInput()) {
            gameData.queueInteraction(choice);
        } else {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }
}
