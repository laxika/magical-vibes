package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeCost;
import com.github.laxika.magicalvibes.model.effect.ChooseXValueCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guard for the additional-cast-cost system: every {@code CostEffect} implementation in the domain module must be
 * classified — either listed here as payable as an additional cost when casting a spell ({@link #SPELL_COST_TYPES}) or
 * as ability-only (paid by {@code AbilityActivationService}'s activation flow and never placed in a card's SPELL slot).
 *
 * <p>Why: a SPELL-slot cost type a cast can't pay must not be skipped by satisfiability, validation
 * or payment — exactly how Seize the Spoils'
 * {@code DiscardCardTypeCost} once let the engine consume mana for a cast it then rejected. A new
 * cost type fails this test until a deliberate decision puts it in one of the two sets (and, if
 * spell-handled, gives it a handler that can check and pay it for a spell).
 */
class CostEffectClassificationTest {

    /** Paid only as part of an alternative or splice cost by the casting services, not as an additional cost. */
    private static final Set<String> ALTERNATIVE_ONLY_COST_TYPES = Set.of(
            "EachOpponentGainsLifeCost",
            "PayLifeEqualToSpellManaValueCost");

    /**
     * Cost types only ever paid as an effect resolves, as the ransom of an {@code UnlessPaysEffect} ("counter target
     * spell unless its controller …", ward), by {@code ResolutionCostPaymentService}; never in a SPELL slot or an
     * activation cost. Using one as a casting or activation cost needs that flow's support first.
     */
    private static final Set<String> RESOLUTION_ONLY_COST_TYPES = Set.of(
            "AllOfCost",
            "DamageFromSourceCost",
            "ExileCardsCost",
            "GetPoisonCountersCost",
            "PayEchoCost",
            "PayXManaCost",
            "SacrificeCreaturesWithTotalPowerCost",
            "SourceControllerDrawsCost");

    /**
     * Cost types only ever used as activation costs (activated/triggered abilities, crew, etc.).
     * If one of these starts appearing in a SPELL slot, move it to
     * {@code SPELL_COST_TYPES} and implement its cast-time support instead. TapMultiplePermanentsCost
     * is intentionally spell-handled as well as activation-handled because fixed-count spell costs
     * reuse the same domain record.
     */
    private static final Set<String> ABILITY_ONLY_COST_TYPES = Set.of(
            "CrewCost",
            "SaddleCost",
            "DrawCardsCost",
            "FlipCoinsCost",
            "ExertSelfCost",
            "ExileInstantOrSorcerySpellCost",
            "ExileArtifactsWithTotalManaValueCost",
            "ExileSelfCost",
            "ExileSourceEquipmentCost",
            "CraftMaterialCost",
            "ExileSelfFromGraveyardCost",
            "ExileTopCardOfGraveyardCost",
            "ExileTopCardOfLibraryCost",
            "IncreaseActivationCostEffect",
            "ReduceActivationCostEffect",
            "ReduceActivationCostByManaCostEffect",
            "MillControllerCost",
            "OpponentCreatesTokensCost",
            "OpponentGainsLifeCost",
            "GainControlOfPermanentsCost",
            "PayEnergyCost",
            "PayMulticoloredSourceManaCost",
            "PutCounterOnOpponentCreatureCost",
            "PutCounterOnSourceCost",
            "PutCardsFromGraveyardOnBottomOfLibraryCost",
            "PutCardExiledWithSourceIntoGraveyardCost",
            "PutCardFromHandOnTopOfLibraryCost",
            "PutSelfOnBottomOfOwnersLibraryCost",
            "RemoveCounterFromControlledCreatureCost",
            "RemoveCounterFromControlledPermanentCost",
            "RemoveTimeCounterFromPermanentOrSuspendedCardCost",
            "RemoveCounterFromGrantingPermanentCost",
            "RemoveCounterFromSourceCost",
            "RemoveOneOrMoreCountersFromControlledPermanentsCost",
            "RemoveOneOrMoreCountersFromSourceCost",
            "RemoveXCountersFromSourceCost",
            "ReturnCardFromGraveyardToHandCost",
            "ReturnSelfToHandCost",
            "RevealHandCost",
            "RevealChosenPlayerCost",
            "RevealSourceChosenSubtypeCost",
            "RevealTwoCardsSharingColorCost",
            "RevealXCardsFromHandCost",
            "SacrificeDistinctNamePermanentsCost",
            "SacrificePermanentsSequenceCost",
            "SacrificeSelfCost",
            "SacrificeSourceEquipmentCost",
            "TapEnchantedPermanentCost",
            "TapGrantingEquipmentCost",
            "TapTwoCreaturesSharingTypeCost",
            "DiscardLastDrawnCardCost",
            "UnattachSourceEquipmentCost",
            "UnattachEquipmentFromSourceCost",
            "UntapMultiplePermanentsCost");

    /** The cost types a spell can have as an additional cost. */
    private static final List<Class<? extends CostEffect>> SPELL_COST_TYPES = List.of(
            AnyOfCost.class,
            CasualtyCost.class,
            ForageCost.class,
            SacrificePermanentCost.class,
            ExilePermanentCost.class,
            EscalateCost.class,
            TapAnyNumberOfPermanentsCost.class,
            TapCreaturesForManaCost.class,
            TapMultiplePermanentsCost.class,
            TeamworkCost.class,
            ReturnPermanentToHandCost.class,
            PutCounterOnControlledCreatureCost.class,
            PayLifeCost.class,
            PayManaCost.class,
            ExileCardFromHandCost.class,
            PutOpponentOwnedExiledCardIntoGraveyardCost.class,
            CollectEvidenceCost.class,
            ExileCardsFromGraveyardCost.class,
            DiscardCardTypeCost.class,
            DiscardRandomCardCost.class,
            DiscardHandCost.class,
            DiscardXCardsCost.class,
            RepeatableAdditionalManaCost.class,
            ChooseXValueCost.class,
            ChooseCreatureTypeCost.class,
            ChooseCreatureOrRevealCreatureCardCost.class,
            ChooseCreatureOrWarpedCardCost.class,
            BeholdAndExileCost.class,
            BeholdCost.class,
            DelveCost.class,
            RevealCardFromHandCost.class,
            TieredManaCost.class,
            SpreeAdditionalManaCost.class,
            WaterbendCost.class,
            LandDropCost.class);

    /**
     * Spell-handled cost types that do not use the generic single-permanent payment field. These
     * either consume a non-permanent resource or have a dedicated selection route. Every other
     * spell-handled cost is paid with one permanent and must expose
     * the permanent it consumes through {@code CostEffect.consumedPermanentFilter()}.
     */
    private static final Set<String> NON_PERMANENT_SPELL_COST_TYPES = Set.of(
            "LandDropCost",
            "PayLifeCost",
            "ChooseXValueCost",
            "ChooseCreatureTypeCost",
            "ExileCardFromHandCost",
            "PutOpponentOwnedExiledCardIntoGraveyardCost",
            "CollectEvidenceCost",
            "ExileCardsFromGraveyardCost",
            "DiscardCardTypeCost",
            "DiscardRandomCardCost",
            "PayManaCost",
            "DiscardHandCost",
            "DiscardXCardsCost",
            "TieredManaCost",
            "RepeatableAdditionalManaCost",
            "SpreeAdditionalManaCost",
            "BeholdCost",
            "BeholdAndExileCost",
            "ChooseCreatureOrRevealCreatureCardCost",
            "ChooseCreatureOrWarpedCardCost",
            "RevealCardFromHandCost",
            "DelveCost",
            "WaterbendCost");

    private static final String EFFECT_PKG_PATH =
            "magical-vibes-domain/src/main/java/com/github/laxika/magicalvibes/model/effect";
    private static final String EFFECT_PKG = "com.github.laxika.magicalvibes.model.effect";

    @Test
    @DisplayName("Every CostEffect type is classified as spell-handled or ability-only")
    void everyCostEffectTypeIsClassified() throws IOException {
        Set<String> handled = SPELL_COST_TYPES.stream()
                .map(Class::getSimpleName)
                .collect(java.util.stream.Collectors.toSet());

        List<String> unclassified = new ArrayList<>();
        List<String> doublyClassified = new ArrayList<>();
        for (String typeName : costEffectTypeNames()) {
            boolean isHandled = handled.contains(typeName);
            boolean isAbilityOnly = ABILITY_ONLY_COST_TYPES.contains(typeName);
            boolean isAlternativeOnly = ALTERNATIVE_ONLY_COST_TYPES.contains(typeName);
            boolean isResolutionOnly = RESOLUTION_ONLY_COST_TYPES.contains(typeName);
            if (!isHandled && !isAbilityOnly && !isAlternativeOnly && !isResolutionOnly) {
                unclassified.add(typeName);
            }
            if ((isHandled ? 1 : 0) + (isAbilityOnly ? 1 : 0)
                    + (isAlternativeOnly ? 1 : 0) + (isResolutionOnly ? 1 : 0) > 1) {
                doublyClassified.add(typeName);
            }
        }

        assertThat(unclassified)
                .withFailMessage(() -> "Unclassified CostEffect type(s): " + unclassified + ".\n"
                        + "Every additional-cost effect must be either handled by "
                        + "SPELL_COST_TYPES (with a handler that can check "
                        + "and pay it for a spell) or declared ability-only in this test — otherwise a spell "
                        + "carrying it would be advertised as castable and then rejected (or worse, cast "
                        + "without paying the cost).")
                .isEmpty();
        assertThat(doublyClassified)
                .withFailMessage(() -> "CostEffect type(s) listed both as spell-handled and ability-only: "
                        + doublyClassified)
                .isEmpty();
    }

    @Test
    @DisplayName("Every permanent-selecting spell cost declares consumedPermanentFilter")
    void permanentSelectingSpellCostsDeclareTheirFilter() {
        List<String> missingFilter = new ArrayList<>();
        for (Class<?> type : SPELL_COST_TYPES) {
            if (NON_PERMANENT_SPELL_COST_TYPES.contains(type.getSimpleName())) {
                continue;
            }
            try {
                type.getDeclaredMethod("consumedPermanentFilter");
            } catch (NoSuchMethodException e) {
                missingFilter.add(type.getSimpleName());
            }
        }

        assertThat(missingFilter)
                .withFailMessage(() -> "Spell cost type(s) paid with a chosen permanent but not overriding "
                        + "CostEffect.consumedPermanentFilter(): " + missingFilter + ".\n"
                        + "Without the filter every AI cast path (AiDecisionEngine.selectSacrificeTarget, "
                        + "GameSimulator.computeSacrificeTarget, the fuzzer's random selector) sends a null "
                        + "sacrificePermanentId, so the engine rejects the cast after advertising it as "
                        + "playable. Declare the filter, or list the type in NON_PERMANENT_SPELL_COST_TYPES "
                        + "if it is paid with a non-permanent resource.")
                .isEmpty();

        List<String> staleNonPermanent = NON_PERMANENT_SPELL_COST_TYPES.stream()
                .filter(name -> SPELL_COST_TYPES.stream()
                        .noneMatch(type -> type.getSimpleName().equals(name)))
                .sorted()
                .toList();
        assertThat(staleNonPermanent)
                .withFailMessage(() -> "NON_PERMANENT_SPELL_COST_TYPES lists type(s) that are no longer "
                        + "spell-handled costs: " + staleNonPermanent)
                .isEmpty();
    }

    @Test
    @DisplayName("Ability-only list contains no stale entries")
    void abilityOnlyListHasNoStaleEntries() throws IOException {
        List<String> existing = costEffectTypeNames();
        List<String> stale = java.util.stream.Stream.concat(ABILITY_ONLY_COST_TYPES.stream(),
                        RESOLUTION_ONLY_COST_TYPES.stream())
                .filter(name -> !existing.contains(name))
                .sorted()
                .toList();
        assertThat(stale)
                .withFailMessage(() -> "ABILITY_ONLY_COST_TYPES or RESOLUTION_ONLY_COST_TYPES lists CostEffect type(s) that no longer exist "
                        + "(or no longer implement CostEffect): " + stale)
                .isEmpty();
    }

    /** Enumerates the simple names of every concrete CostEffect implementor in the effect package. */
    private static List<String> costEffectTypeNames() throws IOException {
        Path effectPkg = locateRepoRoot().resolve(EFFECT_PKG_PATH);
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(effectPkg)) {
            for (Path path : (Iterable<Path>) files.sorted()::iterator) {
                String fileName = path.getFileName().toString();
                if (!fileName.endsWith(".java")) {
                    continue;
                }
                String typeName = fileName.substring(0, fileName.length() - ".java".length());
                Class<?> type;
                try {
                    type = Class.forName(EFFECT_PKG + "." + typeName);
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException("Effect source file without a loadable class: " + fileName, e);
                }
                if (CostEffect.class.isAssignableFrom(type) && !type.isInterface()) {
                    names.add(typeName);
                }
            }
        }
        return names;
    }

    /** Walk up from the test working directory until a Gradle settings file is found. */
    private static Path locateRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            if (Files.exists(p.resolve("settings.gradle.kts")) || Files.exists(p.resolve("settings.gradle"))) {
                return p;
            }
        }
        throw new IllegalStateException(
                "Could not locate repo root (no settings.gradle[.kts]) walking up from " + dir);
    }
}
