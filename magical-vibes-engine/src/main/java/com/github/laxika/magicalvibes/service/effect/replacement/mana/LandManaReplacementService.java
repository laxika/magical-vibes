package com.github.laxika.magicalvibes.service.effect.replacement.mana;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.LandManaEvent;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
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
     * @param production the mana-color choice describing the mana the ability makes: its restriction (Sunken Citadel's
     *                   "spend this mana only to activate abilities of land sources") and riders (Sunken Palace's copy
     *                   rider, "that spell can't be countered") go on all the mana the replacements make, also when it
     *                   lands only after a prompt, the order of the replacements or the color of the mana (CR 106.6a)
     */
    public Resolution produce(GameData gameData, UUID playerId, Permanent land, Set<ManaColor> baseColors,
                              int baseAmount, ChoiceContext.ManaColorChoice production) {
        if (baseAmount <= 0) {
            return new Resolution.Unchanged();
        }
        LandManaEvent event = new LandManaEvent(playerId, land.getId(), baseColors, baseAmount, production,
                Set.of());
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
                ChoiceContext.ManaColorChoice.builder().playerId(playerId).build(), Set.of());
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
                ChoiceContext.ManaColorChoice.builder().playerId(playerId).build(), Set.of());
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
     * color the caller adds as {@link #finalProduction} describes, or {@code null} after asking the player to choose
     * among several colors.
     */
    public ManaColor finishAfterChoice(GameData gameData, LandManaEvent event) {
        if (event.colors().size() == 1) {
            return event.colors().iterator().next();
        }
        askForColor(gameData, event);
        return null;
    }

    /**
     * The mana {@code event} ends as, of one color yet to be named: its production in the final amount, recording what
     * {@link ManaAbilityManaSupport#provenanceOf} says of the land, or what the tap noted of it once it has left the
     * battlefield (CR 106.3).
     */
    public ChoiceContext.ManaColorChoice finalProduction(GameData gameData, LandManaEvent event) {
        ManaProvenance land = manaAbilityManaSupport.provenanceOf(gameData, event.permanentId());
        return event.production().toBuilder()
                .amount(event.amount()).replacementsApplied(true)
                .provenance(land != null ? land : event.production().provenance()).build();
    }

    private void addOrAskForColor(GameData gameData, LandManaEvent event) {
        if (event.colors().size() != 1) {
            askForColor(gameData, event);
            return;
        }
        ChoiceContext.ManaColorChoice mana = finalProduction(gameData, event);
        mana.addTo(gameData.playerManaPools.get(event.playerId()), event.colors().iterator().next(),
                mana.amount(), mana.provenance());
    }

    /**
     * Asks for the color of the mana {@code event} ends as, after a prompt already open. A land tapped during a payment
     * prompt asks in front of that prompt, so its mana can make the payment (CR 605.3a).
     */
    private void askForColor(GameData gameData, LandManaEvent event) {
        ChoiceContext.ManaColorChoice mana = finalProduction(gameData, event);
        PendingInteraction.ColorChoice choice = new PendingInteraction.ColorChoice(
                event.playerId(), null, null, mana,
                event.colors().stream().sorted().map(Enum::name).toList(),
                mana.restriction() == null ? "Choose a color of mana to add."
                        : "Choose a color of mana to add (" + mana.restriction().description() + ").");
        if (gameData.interaction.isAwaitingInput() && !gameData.interaction.nestsNewPrompt()) {
            gameData.queueInteraction(choice);
        } else {
            interactionHandlerRegistry.begin(gameData, choice);
        }
    }
}
