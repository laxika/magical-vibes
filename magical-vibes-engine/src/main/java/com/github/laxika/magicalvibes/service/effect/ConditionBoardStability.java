package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.CardsInExile;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.amount.NoncombatDamageDealtToOpponentsThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PermanentCounterSum;
import com.github.laxika.magicalvibes.model.amount.PermanentsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentsSacrificedThisTurn;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.StartingLifeTotal;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.CommittedCrimeThisTurn;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsOwnCommander;
import com.github.laxika.magicalvibes.model.condition.ControllerEndStep;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCityBlessing;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCompletedDungeon;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEmblem;
import com.github.laxika.magicalvibes.model.condition.ControllerHasEnduringStory;
import com.github.laxika.magicalvibes.model.condition.ControllerMaximumHandSizeOtherThanSeven;
import com.github.laxika.magicalvibes.model.condition.ControllerSurveiledThisTurn;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.ControlsAnotherPermanent;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.DevouredCreature;
import com.github.laxika.magicalvibes.model.condition.Enchanted;
import com.github.laxika.magicalvibes.model.condition.EnchantedPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.Equipped;
import com.github.laxika.magicalvibes.model.condition.EquippedCreatureHasAtLeastEquipment;
import com.github.laxika.magicalvibes.model.condition.ExiledCardTypeThreshold;
import com.github.laxika.magicalvibes.model.condition.ImprintedCardMatches;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.condition.PlayerComparison;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.condition.PlusOnePlusOneCounterPutOnCreatureThisTurn;
import com.github.laxika.magicalvibes.model.condition.SelfHasKeyword;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedBattleThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceClassLevelAtLeast;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.condition.SourceHasChosenMode;
import com.github.laxika.magicalvibes.model.condition.SourceHasDealtDamage;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttackingOrBlocking;
import com.github.laxika.magicalvibes.model.condition.SourceIsCreature;
import com.github.laxika.magicalvibes.model.condition.SourceIsMonstrous;
import com.github.laxika.magicalvibes.model.condition.SourceIsPaired;
import com.github.laxika.magicalvibes.model.condition.SourceIsRenowned;
import com.github.laxika.magicalvibes.model.condition.SourceIsSolved;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryColor;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryType;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.condition.WayBehind;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RareBoardInput;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreatureControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastAttachedAurasPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasProtectionFromColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTransformedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.Layer;

import java.util.List;

/**
 * Whether a {@link Condition} may be evaluated inside the CR 613 layered pass without making the
 * memoized board unsound.
 *
 * <p>{@code LayerSystemService.computeBoardFingerprint} hashes the inputs the pass reads. A condition that reads
 * anything else would let a cached board hand back a verdict that is no longer true. So would one that reads what the pass
 * hasn't decided yet when it is asked: a power or toughness (sublayers 7a to 7d), or before layer 6 a keyword or how
 * many creatures there are, which an ability may raise. In layer 6 such an ability is asked about as of the effects
 * applied so far, after those it depends on (CR 613.8).
 *
 * <p><strong>Default-deny.</strong> An unlisted condition isn't admitted to the pass, so introducing a condition can never
 * silently make the board cache stale. Test JVMs throw when an effect of layers 3 to 7b has one, and check every listed
 * condition on each reuse of a board
 * ({@code -DverifyConditionBoardStability}).
 */
public final class ConditionBoardStability {

    private ConditionBoardStability() {
    }

    /**
     * Whether evaluating the condition while {@code layer} applies reads only what the board fingerprint covers and what
     * the layers up to then decide.
     */
    public static boolean readsOnlyFingerprintedState(Condition condition, Layer layer) {
        return readsOnlyFingerprintedState(condition, abilitiesDecided(layer));
    }

    /** As {@link #readsOnlyFingerprintedState(Condition, Layer)}, for a permanent filter. */
    public static boolean readsOnlyFingerprintedState(PermanentPredicate filter, Layer layer) {
        return readsOnlyFingerprintedState(filter, abilitiesDecided(layer));
    }

    /**
     * Whether what {@code effect} does to power and toughness (CR 613.4a, 613.4c) reads only what the fingerprint covers
     * and what the finished layers 3 to 7b decided, so that it stays the same as long as the board does. Default-deny
     * like the conditions: a power or toughness that a filter or an amount reads is refused, and so is a
     * {@link RareBoardInput}, which the fingerprint has for the conditions of printed abilities alone.
     */
    public static boolean settlesPowerToughness(CardEffect effect) {
        return switch (effect) {
            case StaticBoostEffect boost -> boost.scalingCounter() != CounterType.CHOSEN
                    && isSettled(boost.subject()) && isSettled(boost.filter());
            case DynamicStaticBoostEffect boost -> isSettled(boost.subject()) && isSettled(boost.filter())
                    && isSettled(boost.powerBoost()) && isSettled(boost.toughnessBoost());
            case AttachedBoostEffect boost -> isSettled(boost.subject())
                    && isSettled(boost.powerBoost()) && isSettled(boost.toughnessBoost());
            case SetPowerToughnessToAmountEffect defining -> isSettled(defining.power())
                    && isSettled(defining.toughness());
            case ConditionalEffect conditional -> RareBoardInput.readBy(List.of(conditional)).isEmpty()
                    && readsOnlyFingerprintedState(conditional.condition(), true)
                    && settlesPowerToughness(conditional.wrapped());
            default -> false;
        };
    }

    private static boolean isSettled(DynamicAmount amount) {
        return amount != null && RareBoardInput.readBy(amount).isEmpty() && readsOnlyFingerprintedState(amount, true);
    }

    private static boolean isSettled(PermanentPredicate filter) {
        return filter == null || readsOnlyFingerprintedState(filter, true);
    }

    private static boolean isSettled(PermanentSubject subject) {
        return switch (subject) {
            case PermanentSubject.Source ignored -> true;
            case PermanentSubject.Attached ignored -> true;
            case PermanentSubject.ControlledBy controlled -> (controlled.players() instanceof PlayerSubject.You
                    || controlled.players() instanceof PlayerSubject.Each) && isSettled(controlled.filter());
            case PermanentSubject.Except except -> isSettled(except.permanents()) && isSettled(except.excluded());
            case null, default -> false;
        };
    }

    private static boolean abilitiesDecided(Layer layer) {
        return layer.compareTo(Layer.L6_ABILITIES) >= 0;
    }

    private static boolean readsOnlyFingerprintedState(Condition condition, boolean abilities) {
        return switch (condition) {
            case NotCondition c -> readsOnlyFingerprintedState(c.inner(), abilities);
            case AllConditions c -> allStable(c.conditions(), abilities);
            case AllOf c -> allStable(c.conditions(), abilities);
            case AnyOf c -> allStable(c.conditions(), abilities);
            case AmountComparison c -> readsOnlyFingerprintedState(c.amount(), abilities)
                    && readsOnlyFingerprintedState(c.other(), abilities);
            case PlayerMeets c -> namesPlayersByBoard(c.players())
                    && readsOnlyFingerprintedState(c.condition(), abilities);
            case PlayerComparison c -> namesPlayersByBoard(c.players())
                    && readsOnlyFingerprintedState(c.amount(), abilities);

            // Fields of the source permanent, each hashed with it.
            case SourceClassLevelAtLeast ignored -> true;
            case SourceRoomDoorUnlocked ignored -> true;
            case CastForAlternateCost ignored -> true;
            case SourceIsTapped ignored -> true;
            case SourceUntapped ignored -> true;
            case SourceIsPaired ignored -> true;
            case SourceHasChosenMode ignored -> true;
            case SourceIsAttacking ignored -> true;
            case SourceIsAttackingOrBlocking ignored -> true;
            case SourceIsMonstrous ignored -> true;
            case SourceIsRenowned ignored -> true;
            case SourceIsSolved ignored -> true;
            case DevouredCreature ignored -> true;
            // Whose control it was cast under is not hashed.
            case WasCast c -> !c.byController();

            // What is attached to the source, or what it is attached to: the attachments are hashed, and the subtypes
            // that make one an Aura or Equipment come from the layered states.
            case Equipped ignored -> true;
            case Enchanted ignored -> true;
            case EquippedCreatureHasAtLeastEquipment ignored -> true;
            case EnchantedPermanentMatches c -> readsOnlyFingerprintedState(c.filter(), abilities);

            // Its type is in the layered states.
            case SourceIsCreature ignored -> true;
            case SelfHasKeyword ignored -> abilities;
            // The record of the permanents that have dealt damage is hashed.
            case SourceHasDealtDamage ignored -> true;
            // The exiled cards, with the source and link each was exiled through, and the imprinted cards are hashed.
            case ExiledCardTypeThreshold ignored -> true;
            case ImprintedCardMatches ignored -> true;

            // Compares hands, life and creatures. Whether it was so earlier in the turn is hashed for such a card.
            case WayBehind ignored -> abilities;
            // Settled by static abilities in force and by hashed effects.
            case ControllerMaximumHandSizeOtherThanSeven ignored -> abilities;

            // The turn history is hashed, and so is the active player and the step.
            case SourceEnteredBattlefieldThisTurn ignored -> true;
            case SourceAttackedThisTurn ignored -> true;
            case SourceAttackedBattleThisTurn ignored -> true;
            case CommittedCrimeThisTurn ignored -> true;
            case ControllerSurveiledThisTurn ignored -> true;
            case PlusOnePlusOneCounterPutOnCreatureThisTurn ignored -> true;
            case ControllerTurn ignored -> true;
            case NotControllerTurn ignored -> true;
            case ControllerEndStep ignored -> true;

            // Three or more controlled artifacts: battlefield membership plus each permanent's type, which the static
            // branch reads from the in-flight layer 4 states (CR 613.1d).
            case Metalcraft ignored -> true;
            case ControlsPermanent c -> readsOnlyFingerprintedState(c.filter(), abilities);
            case ControlsAnotherPermanent c -> readsOnlyFingerprintedState(c.filter(), abilities);
            // The commanders and each permanent's cards are hashed; one merged with another (mutate) gets a new card.
            case ControllerControlsOwnCommander ignored -> true;

            // What a player has, each hashed with the player.
            case MaxSpeed ignored -> true;
            case ControllerHasCityBlessing ignored -> true;
            case ControllerHasEnduringStory ignored -> true;
            // Which dungeons were completed is not hashed.
            case ControllerHasCompletedDungeon c -> c.dungeon() == null;
            case ControllerHasEmblem ignored -> true;
            case TopCardOfLibraryColor ignored -> true;
            case TopCardOfLibraryType c -> c.libraryOwner() instanceof PlayerSubject.You;
            default -> false;
        };
    }

    private static boolean readsOnlyFingerprintedState(DynamicAmount amount, boolean abilities) {
        return switch (amount) {
            case Fixed ignored -> true;
            case StartingLifeTotal ignored -> true;
            case HalvedRoundedUp a -> readsOnlyFingerprintedState(a.amount(), abilities);
            case Sum a -> a.amounts().stream().allMatch(part -> readsOnlyFingerprintedState(part, abilities));

            // "Five or more enchantments": battlefield membership plus what the filter reads. A creature may count as
            // more than one by an ability it was given.
            case PermanentCount c -> !c.declaredAttackersOnly() && namesPlayersByBoard(c.scope())
                    && (abilities || !CreatureCountSupport.countsCreatures(c.filter()))
                    && readsOnlyFingerprintedState(c.filter(), abilities);
            case PermanentCounterSum c -> namesPlayersByBoard(c.scope())
                    && readsOnlyFingerprintedState(c.filter(), abilities);
            case AttachmentsOnSource ignored -> true;
            // Counter quantities are part of the structural board fingerprint.
            case CountersOnSource ignored -> true;
            // Persistent card intensity is included in the board fingerprint.
            case SourceIntensity ignored -> true;
            // Devotion reads the mana costs of battlefield permanents, whose identities and
            // current mana-cost strings are included in the board fingerprint.
            case Devotion ignored -> true;

            // Graveyard contents and the card identities/types they carry are hashed by the board fingerprint, and so
            // are the cards that just died and that a look back in time leaves out.
            case CardsInGraveyard c -> namesPlayersByBoard(c.scope());
            case CardTypesAmongCardsInGraveyard c -> namesPlayersByBoard(c.scope());
            case DistinctManaValuesAmongCardsInGraveyard c -> namesPlayersByBoard(c.scope());
            case CardsInExile c -> namesPlayersByBoard(c.scope());
            case CardsExiledWithSource ignored -> true;
            // The numbers of cards are hashed.
            case CardsInHand c -> namesPlayersByBoard(c.scope());
            case CardsInLibrary c -> namesPlayersByBoard(c.scope());

            case ControllerLifeTotal ignored -> true;
            // Hashed while a permanent has such a card.
            case UnspentMana ignored -> true;
            case PoisonCounters c -> namesPlayersByBoard(c.scope());

            // The turn history is hashed.
            case PermanentsEnteredBattlefieldThisTurn c -> namesPlayersByBoard(c.scope());
            case CardsDrawnThisTurn c -> namesPlayersByBoard(c.scope());
            case SpellsCastThisTurn c -> namesPlayersByBoard(c.scope());
            // What the cast in progress sacrificed is not hashed.
            case PermanentsSacrificedThisTurn c -> namesPlayersByBoard(c.scope())
                    && !c.excludeCurrentCastSacrifices();
            case LifeLostThisTurn c -> namesPlayersByBoard(c.scope());
            case LifeGainedThisTurn c -> namesPlayersByBoard(c.scope());
            case NoncombatDamageDealtToOpponentsThisTurn ignored -> true;
            default -> false;
        };
    }

    /** Whether the board alone settles who is meant; the other scopes read an attack, a target or a choice. */
    private static boolean namesPlayersByBoard(CountScope scope) {
        return scope == CountScope.CONTROLLER || scope == CountScope.OPPONENTS || scope == CountScope.ANY_PLAYER
                || scope == CountScope.ATTACHED_CONTROLLER;
    }

    /**
     * True when the filter reads only what the static filter answers from the layered states (a name, card types,
     * subtypes, supertypes and colors) or from fields hashed with each permanent. Every leaf not listed is refused.
     */
    private static boolean readsOnlyFingerprintedState(PermanentPredicate filter, boolean abilities) {
        return switch (filter) {
            case PermanentNotPredicate p -> readsOnlyFingerprintedState(p.predicate(), abilities);
            case PermanentAllOfPredicate p ->
                    p.predicates().stream().allMatch(part -> readsOnlyFingerprintedState(part, abilities));
            case PermanentAnyOfPredicate p ->
                    p.predicates().stream().allMatch(part -> readsOnlyFingerprintedState(part, abilities));

            case PermanentIsCreaturePredicate ignored -> true;
            case PermanentIsEnchantmentPredicate ignored -> true;
            case PermanentIsArtifactPredicate ignored -> true;
            case PermanentIsLandPredicate ignored -> true;
            case PermanentIsPlaneswalkerPredicate ignored -> true;
            case PermanentHasCardTypePredicate ignored -> true;
            case PermanentHasSubtypePredicate ignored -> true;
            case PermanentHasAnySubtypePredicate ignored -> true;
            case PermanentHasSupertypePredicate ignored -> true;
            case PermanentColorInPredicate ignored -> true;
            case PermanentIsMulticoloredPredicate ignored -> true;
            case PermanentNamedPredicate ignored -> true;
            case PermanentHasKeywordPredicate p -> p.printedOnly() || abilities;
            case PermanentHasProtectionFromColorPredicate ignored -> abilities;
            // Its counters and what is attached to it.
            case PermanentIsModifiedPredicate ignored -> abilities;
            case PermanentControlledBySourceControllerPredicate ignored -> true;
            case PermanentIsHostOfSourceAuraPredicate ignored -> true;
            case PermanentIsSourcePermanentPredicate ignored -> true;

            // Read from the permanent's card and the hashed record of stolen permanents.
            case PermanentOwnedBySourceControllerPredicate ignored -> true;
            case PermanentIsTokenPredicate ignored -> true;
            case PermanentIsTappedPredicate ignored -> true;
            case PermanentIsAttackingPredicate ignored -> true;
            case PermanentIsTransformedPredicate ignored -> true;
            // The kind chosen in a resolution is that resolution's.
            case PermanentHasCountersPredicate p -> p.counterType() != CounterType.CHOSEN;
            case PermanentHasAtLeastAttachedAurasPredicate ignored -> true;
            case PermanentAttachedToCreatureControlledBySourceControllerPredicate ignored -> true;
            default -> false;
        };
    }

    private static boolean allStable(List<Condition> conditions, boolean abilities) {
        return conditions.stream().allMatch(condition -> readsOnlyFingerprintedState(condition, abilities));
    }
}
