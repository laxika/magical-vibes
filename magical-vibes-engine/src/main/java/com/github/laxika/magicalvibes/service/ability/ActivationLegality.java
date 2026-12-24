package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfChosenNameCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentAbilityLockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantExtraLoyaltyActivationToPlaneswalkersEffect;
import com.github.laxika.magicalvibes.model.effect.MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantActivatePlaneswalkerLoyaltyAbilitiesThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.UntapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whether a player may activate an activated ability, asked the same way whatever zone the ability is activated from
 * (CR 602.2, 602.5): who may activate it, the prohibitions on activating it, its timing and the conditions it is
 * activated under (CR 602.5d), and the restrictions on its use (CR 602.5b). Each check returns why the ability can't be
 * activated, empty when it passes.
 *
 * <p>Some checks only a permanent meets, and an ability of a card that isn't on the battlefield never does (CR 109.2):
 * a lock on the abilities of the permanents it matches (Cursed Totem, an Aura's lock, detain), the tap and untap
 * symbols and summoning sickness (CR 602.5a, 302.6), Serra Bestiary's lock on {T} abilities, loyalty abilities
 * (CR 606.3), and "Activate only if this creature has another activated ability". They run when the resolved source
 * is a permanent ({@link ActivationSources.ResolvedSource#permanent()}).
 *
 * <p>The checks of an ability's costs (whether each can be paid) are not here.
 */
@Service
@RequiredArgsConstructor
public class ActivationLegality {

    private final GameQueryService gameQueryService;
    private final ActivationUseLedger activationUseLedger;
    private final ActivationSources activationSources;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final CastingCostService castingCostService;

    /**
     * Why {@code playerId} can't activate {@code ability} of the resolved {@code source} at {@code abilityIndex} among
     * its abilities, empty when they can, with the announced {@code xValue}: who may activate it (CR 602.2), the
     * prohibitions on activating it (CR 602.5), its timing and conditions (CR 602.5d), the restrictions on its use (CR
     * 602.5b) and, for a permanent, the checks only a permanent meets. A special action listed among a permanent's
     * abilities is not an activated ability (CR 116.2): only who may take it, its timing and its limits are asked.
     */
    public Optional<GameText> check(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                    ActivatedAbility ability, int abilityIndex, int xValue) {
        Optional<GameText> refusal = checkActivator(gameData, playerId, source, ability);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (ability.isSpecialAction()) {
            refusal = checkTiming(gameData, playerId, source, ability);
            if (refusal.isPresent()) {
                return refusal;
            }
            return checkLimits(gameData, playerId, source, ability, abilityIndex);
        }
        refusal = checkZoneLock(gameData, source, ability);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkProhibitions(gameData, playerId, source, ability);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkTiming(gameData, playerId, source, ability);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkLimits(gameData, playerId, source, ability, abilityIndex);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (source.permanent() != null) {
            return checkPermanentAbility(gameData, playerId, source, ability, xValue);
        }
        return Optional.empty();
    }

    /**
     * Why {@code playerId} can't activate {@code ability} of the resolved {@code source}, asked only of who may
     * activate it and the prohibitions on activating it; empty when it may be activated; its timing, the
     * restrictions on its use and its costs aren't asked. Only who may take it is asked of a special action.
     */
    public Optional<GameText> checkAllowed(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                            ActivatedAbility ability) {
        Optional<GameText> refusal = checkActivator(gameData, playerId, source, ability);
        if (refusal.isPresent() || ability.isSpecialAction()) {
            return refusal;
        }
        return checkZoneLock(gameData, source, ability)
                .or(() -> checkProhibitions(gameData, playerId, source, ability));
    }

    /**
     * A lock on the abilities of every card in a zone, which a card's abilities there meet whoever activates them
     * (CR 602.5): Ashes of the Abhorrent on graveyard abilities, and "players can't cycle cards" on cycling abilities
     * of cards in hands. Empty when none applies to {@code ability} of {@code source}.
     */
    private Optional<GameText> checkZoneLock(GameData gameData, ActivationSources.ResolvedSource source,
                                     ActivatedAbility ability) {
        if (source.zone() == Zone.GRAVEYARD && !gameQueryService.canPlayersActivateGraveyardAbilities(gameData)) {
            return Optional.of(GameText.plain("Abilities of cards in graveyards can't be activated"));
        }
        if (source.zone() == Zone.HAND && ability.isCyclingAbility()
                && !gameQueryService.canPlayersCycleCards(gameData)) {
            return Optional.of(GameText.plain("Players can't cycle cards"));
        }
        return Optional.empty();
    }

    /**
     * Who may activate {@code ability} of {@code source} (CR 602.2): its controller (or its owner, when it has no
     * controller) unless the ability says any player may, narrowed by the ability to the enchanted permanent's
     * controller, the source's owner, the player who granted it, or the controller's opponents. Empty when
     * {@code playerId} may.
     */
    private Optional<GameText> checkActivator(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                      ActivatedAbility ability) {
        if (!playerId.equals(source.controllerId()) && !ability.isActivatableByAnyPlayer()
                && !mayTapForeignLandForMana(gameData, playerId, source, ability)) {
            return Optional.of(GameText.plain("You cannot activate that ability"));
        }
        String violation = ability.activatorRestrictionViolation(playerId, source.controllerId(), source.ownerId(),
                enchantedPermanentControllerOf(gameData, source.permanent()));
        return Optional.ofNullable(violation).map(GameText::plain);
    }

    /**
     * Whether {@code playerId} may activate {@code ability}, a mana ability of a land they don't control, because an
     * effect lets them tap lands they don't control for mana (Piracy).
     */
    private boolean mayTapForeignLandForMana(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                             ActivatedAbility ability) {
        return source.permanent() != null && ability.isManaAbility() && ability.isRequiresTap()
                && gameQueryService.isLand(gameData, source.permanent())
                && gameData.hasFloatingEffectOnPlayer(playerId, MayTapLandsYouDontControlForSpellsUntilEndOfTurnEffect.class);
    }

    /**
     * Whether {@code playerId} is a player {@code ability} of {@code permanent} lets activate it, judged only by who
     * may activate it ({@link ActivatedAbility#permitsActivator}); costs, timing and locks are not considered.
     */
    public boolean permitsActivator(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        return ability.permitsActivator(playerId, controllerId,
                ActivationSources.ownerOf(gameData, permanent, controllerId),
                enchantedPermanentControllerOf(gameData, permanent));
    }

    /**
     * For each battlefield permanent, the indices of the abilities the client offers {@code playerId} (every ability
     * of a permanent they control, and those any player may activate on the others) that they may not activate
     * because of who may activate them: Soul Ransom to its controller, an owner-only ability to a non-owner. Permanents
     * with none are left out.
     */
    public Map<UUID, List<Integer>> getBarredAbilityIndices(GameData gameData, UUID playerId) {
        Map<UUID, List<Integer>> barred = new HashMap<>();
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            boolean own = battlefield.getKey().equals(playerId);
            for (Permanent permanent : battlefield.getValue()) {
                List<ActivatedAbility> abilities = activationSources.battlefieldAbilities(gameData, permanent);
                List<Integer> indices = new ArrayList<>();
                for (int i = 0; i < abilities.size(); i++) {
                    ActivatedAbility ability = abilities.get(i);
                    // Every ability of a permanent the player controls is theirs unless it narrows who may activate it.
                    boolean offeredAndRestricted = own ? ability.hasActivatorRestriction()
                            : ability.isActivatableByAnyPlayer();
                    if (offeredAndRestricted && !permitsActivator(gameData, playerId, permanent, ability)) {
                        indices.add(i);
                    }
                }
                if (!indices.isEmpty()) {
                    barred.put(permanent.getId(), List.copyOf(indices));
                }
            }
        }
        return barred;
    }

    private UUID enchantedPermanentControllerOf(GameData gameData, Permanent permanent) {
        return permanent != null && permanent.isAttached()
                ? gameQueryService.findPermanentController(gameData, permanent.getAttachedTo()) : null;
    }

    /**
     * The prohibitions that stop {@code playerId} from activating {@code ability} of the resolved {@code source},
     * wherever it is (CR 602.5): Sen Triplets, a turn's lock on power-up abilities, a lock on every activated ability
     * or on the abilities of permanents of some types (City of Solitude, Grand Abolisher), Pithing Needle naming the
     * source (an emblem has no name), for a permanent the locks on the permanents they match (an Aura's lock, detain, Cursed Totem; they don't
     * reach a card that isn't a permanent, CR 109.2), and a lock on abilities that aren't mana abilities (Abeyance,
     * split second). Empty when none applies.
     */
    public Optional<GameText> checkProhibitions(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                       ActivatedAbility ability) {
        Permanent permanent = source.permanent();
        boolean manaAbility = AbilityActivationService.isManaAbility(ability);
        if (gameData.hasFloatingEffectOnPlayer(playerId, SenTripletsUpkeepEffect.class)) {
            return Optional.of(GameText.plain("You can't activate abilities this turn"));
        }
        if (gameData.powerUpAbilitiesCantBeActivatedThisTurn() && ability.isPowerUpAbility()) {
            return Optional.of(GameText.plain("Power-up abilities can't be activated this turn"));
        }
        Optional<GameText> refusal = checkAbilityLock(gameData, playerId, permanent);
        // An emblem has no name (CR 114.3), so no name lock reaches it.
        if (refusal.isEmpty() && !(source.source() instanceof ActivationSource.OfEmblem)) {
            refusal = permanent != null ? checkNameLock(gameData, permanent, manaAbility)
                    : checkNameLock(gameData, source.card(), manaAbility);
        }
        if (refusal.isEmpty() && permanent != null) {
            refusal = checkPermanentLock(gameData, permanent, manaAbility);
        }
        return refusal.isPresent() ? refusal : checkNonManaAbilityLock(gameData, playerId, ability);
    }

    /**
     * Sen Triplets, City of Solitude, Grand Abolisher: a player locked out of activating any ability, mana abilities
     * included, whatever the ability's source (CR 602.5). Empty when {@code playerId} isn't.
     */
    public Optional<GameText> checkMayActivateAbilities(GameData gameData, UUID playerId) {
        if (gameData.hasFloatingEffectOnPlayer(playerId, SenTripletsUpkeepEffect.class)) {
            return Optional.of(GameText.plain("You can't activate abilities this turn"));
        }
        return checkAbilityLock(gameData, playerId, null);
    }

    /**
     * City of Solitude, Grand Abolisher: a lock on every activated ability, or on the abilities of permanents of
     * {@code permanent}'s card types, mana abilities included (CR 602.5). {@code permanent} is the source permanent, or
     * {@code null} for an ability of a card in another zone or of a spell.
     */
    public Optional<GameText> checkAbilityLock(GameData gameData, UUID playerId, Permanent permanent) {
        String refusal = gameQueryService.abilityLockRefusal(gameData, playerId, permanent);
        return Optional.ofNullable(refusal).map(GameText::plain);
    }

    /**
     * Abeyance, Hand to Hand, Overwhelming Splendor, split second: a player locked out can't activate abilities that
     * aren't mana abilities (CR 602.5), loyalty abilities included unless the lock excepts them. {@code ability} is the
     * activated ability being played, or {@code null} for activations that are never mana or loyalty abilities.
     */
    public Optional<GameText> checkNonManaAbilityLock(GameData gameData, UUID playerId, ActivatedAbility ability) {
        if (ability != null && AbilityActivationService.isManaAbility(ability)) {
            return Optional.empty();
        }
        if (gameData.stack.stream().anyMatch(entry -> gameQueryService.hasSplitSecond(gameData, entry))) {
            return Optional.of(GameText.plain("You can't activate abilities that aren't mana abilities while a spell with split "
                    + "second is on the stack"));
        }
        String refusal = gameQueryService.nonManaAbilityLockRefusal(gameData, playerId,
                ability != null && ability.getLoyaltyCost() != null);
        return Optional.ofNullable(refusal).map(GameText::plain);
    }

    /** Pithing Needle naming {@code permanent} ({@code manaAbility}: a lock that spares mana abilities is no lock). */
    public Optional<GameText> checkNameLock(GameData gameData, Permanent permanent, boolean manaAbility) {
        return checkNameLock(gameData, permanent.getCard().getName(),
                chosenName -> gameQueryService.permanentHasName(gameData, permanent, chosenName), manaAbility);
    }

    private Optional<GameText> checkNameLock(GameData gameData, Card card, boolean manaAbility) {
        return checkNameLock(gameData, card.getName(),
                chosenName -> gameQueryService.cardHasChosenName(gameData, card, chosenName), manaAbility);
    }

    /**
     * Pithing Needle: a source with the chosen name, which a split card has in either half's name (CR 709.4a); it
     * reaches cards in every zone, not only permanents.
     */
    private Optional<GameText> checkNameLock(GameData gameData, String cardName, Predicate<String> hasName,
                                     boolean manaAbility) {
        for (UUID pid : gameData.playerIds) {
            for (Permanent p : gameData.playerBattlefields.getOrDefault(pid, List.of())) {
                if (!hasName.test(p.getChosenName())) continue;
                if (gameQueryService.hasLostAllAbilities(gameData, p)) continue;
                var lockEffect = p.getCard().getStaticEffects().stream()
                        .filter(e -> e instanceof ActivatedAbilitiesOfChosenNameCantBeActivatedEffect)
                        .map(e -> (ActivatedAbilitiesOfChosenNameCantBeActivatedEffect) e)
                        .findFirst().orElse(null);
                if (lockEffect == null) continue;
                if (manaAbility && !lockEffect.blocksManaAbilities()) continue;
                return Optional.of(GameText.builder()
                        .text("Activated abilities of " + cardName + " can't be activated (")
                        .ref(FaceDownVisibility.ref(gameData, p)).text(")").build());
            }
        }
        return Optional.empty();
    }

    /**
     * The locks on the abilities of the permanents they match, which only a permanent meets (CR 109.2): an Aura's
     * lock on its enchanted permanent, detain and Edifice of Authority's lock on one permanent (mana abilities
     * included), and Cursed Totem-style locks on the permanents a predicate matches. Empty when none applies.
     */
    public Optional<GameText> checkPermanentLock(GameData gameData, Permanent permanent, boolean manaAbility) {
        if (gameQueryService.hasAuraWithEffect(gameData, permanent,
                effect -> effect instanceof EnchantedPermanentAbilityLockEffect lock
                        && (lock.blocksManaAbilities() || !manaAbility))) {
            return Optional.of(GameText.builder().text("Activated abilities of ")
                    .ref(FaceDownVisibility.ref(gameData, permanent))
                    .text(" can't be activated (enchanted permanent lock)").build());
        }
        if (gameQueryService.isLockedFromActivatingAbilities(gameData, permanent.getId())) {
            return Optional.of(GameText.builder().text("Activated abilities of ")
                    .ref(FaceDownVisibility.ref(gameData, permanent)).text(" can't be activated (detained)").build());
        }
        for (GameQueryService.ActiveStaticEffect<ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect> active
                : gameQueryService.activeStaticEffects(gameData,
                ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect.class)) {
            ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect lock = active.effect();
            Permanent lockSource = active.source();
            if (!lock.blocksManaAbilities() && manaAbility) {
                continue;
            }
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourceCardId(lockSource.getCard().getId())
                    .withSourceControllerId(active.controllerId())
                    .withSourcePermanentId(lockSource.getId());
            if (predicateEvaluationService.matchesPermanentPredicate(permanent, lock.predicate(), filterContext)) {
                return Optional.of(GameText.builder().text("Activated abilities of ")
                        .ref(FaceDownVisibility.ref(gameData, permanent)).text(" can't be activated (")
                        .ref(FaceDownVisibility.ref(gameData, lockSource)).text(")").build());
            }
        }
        return Optional.empty();
    }

    /**
     * Why {@code ability} of {@code source} can't be activated at a time or in a game state its restrictions don't
     * allow (CR 602.5d): its timing ("Activate only as a sorcery", unless an effect lets the player ignore those words;
     * "only during your upkeep", "only during combat", ...), its conditions (metalcraft, raid, a number of permanents,
     * graveyard cards or cards in hand, a compound condition). A restriction on the source itself ("only if this
     * creature is attacking", "power 4 or greater", "three or more brick counters on it") is met only by a permanent.
     */
    private Optional<GameText> checkTiming(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                           ActivatedAbility ability) {
        Permanent permanent = source.permanent();
        ActivationTimingRestriction timing = ability.getTimingRestriction();
        if (timing != null) {
            Optional<GameText> refusal = checkTimingRestriction(gameData, playerId, permanent, ability, timing);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        if (ability.getRequiredControlledSubtype() != null) {
            int count = gameQueryService.countControlledSubtypePermanents(gameData, playerId,
                    ability.getRequiredControlledSubtype());
            if (count < ability.getRequiredControlledSubtypeCount()) {
                return Optional.of(GameText.plain("Activate only if you control "
                        + ability.getRequiredControlledSubtypeCount() + " or more "
                        + ability.getRequiredControlledSubtype().name() + "s"));
            }
        }
        if (ability.getRequiredSourceCounterType() != null
                && (permanent == null ? 0 : permanent.getCounterCount(ability.getRequiredSourceCounterType()))
                < ability.getRequiredSourceCounterCount()) {
            return Optional.of(GameText.builder()
                    .text("Activate only if there are " + ability.getRequiredSourceCounterCount()
                            + " or more " + ability.getRequiredSourceCounterType().name().toLowerCase()
                            + " counters on ")
                    .ref(permanent != null ? FaceDownVisibility.ref(gameData, permanent)
                            : FaceDownVisibility.ref(gameData, source.card())).build());
        }
        if (ability.getRequiredControlledPermanentPredicate() != null) {
            int count = gameQueryService.countControlledPermanentsMatching(
                    gameData, playerId, ability.getRequiredControlledPermanentPredicate());
            if (count < ability.getRequiredControlledPermanentCount()) {
                return Optional.of(GameText.plain("Activate only if you control "
                        + ability.getRequiredControlledPermanentCount() + " or more "
                        + ability.getRequiredControlledPermanentDescription()));
            }
        }
        if (ability.getRequiredGraveyardCardPredicate() != null) {
            int count = 0;
            for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
                if (!card.isToken() && predicateEvaluationService.matchesCardPredicate(
                        card, ability.getRequiredGraveyardCardPredicate(), null, gameData, playerId)) {
                    count++;
                }
            }
            if (count < ability.getRequiredGraveyardCardCount()) {
                return Optional.of(GameText.plain("Activate only if there are " + ability.getRequiredGraveyardCardCount()
                        + " or more " + ability.getRequiredGraveyardCardDescription()));
            }
        }
        if (ability.getActivationCondition() != null) {
            ConditionContext context = permanent != null
                    ? ConditionContext.forPermanent(permanent, playerId)
                    : ConditionContext.forCard(source.card(), playerId);
            if (!conditionEvaluationService.isMet(gameData, ability.getActivationCondition(), context)) {
                String message = ability.getActivationConditionDescription();
                return Optional.of(GameText.plain(message != null ? message : "Activation condition not met"));
            }
        }
        return checkHandSize(gameData, playerId, ability);
    }

    private Optional<GameText> checkTimingRestriction(GameData gameData, UUID playerId, Permanent permanent,
                                                      ActivatedAbility ability, ActivationTimingRestriction timing) {
        boolean yourTurn = playerId.equals(gameData.activePlayerId);
        TurnStep step = gameData.currentStep;
        return switch (timing) {
            case INSTANT_SPEED -> refuseUnless(!gameData.interaction.isAwaitingInput()
                            && playerId.equals(gameQueryService.getPriorityPlayerId(gameData)),
                    "This ability can only be activated as an instant with priority");
            case COVEN -> refuseUnless(gameQueryService.isCovenMet(gameData, playerId),
                    "Coven — activate only if you control three or more creatures with different powers");
            case METALCRAFT -> refuseUnless(gameQueryService.isMetalcraftMet(gameData, playerId),
                    "Metalcraft — activate only if you control three or more artifacts");
            case MORBID -> refuseUnless(gameQueryService.isMorbidMet(gameData),
                    "Morbid — activate only if a creature died this turn");
            case CAST_NONCREATURE_SPELL_THIS_TURN -> refuseUnless(
                    gameQueryService.playerCastNoncreatureSpellThisTurn(gameData, playerId),
                    "Activate only if you've cast a noncreature spell this turn");
            case OPPONENT_CONTROLS_FLYING_CREATURE -> refuseUnless(
                    gameQueryService.anyOpponentControlsFlyingCreature(gameData, playerId),
                    "Activate only if an opponent controls a creature with flying");
            case OPPONENT_CONTROLS_MORE_LANDS -> refuseUnless(
                    gameQueryService.anyOpponentControlsMoreLands(gameData, playerId),
                    "Activate only if an opponent controls more lands than you");
            case OPPONENT_CONTROLS_AT_LEAST_TWO_MORE_LANDS -> refuseUnless(
                    gameQueryService.anyOpponentControlsAtLeastTwoMoreLands(gameData, playerId),
                    "Activate only if an opponent controls at least two more lands than you");
            case ONLY_WHILE_ATTACKING -> refuseUnless(permanent != null && permanent.isAttacking(),
                    "Activate only if this creature is attacking");
            case ONLY_WHILE_ATTACKING_OR_BLOCKING -> refuseUnless(
                    permanent != null && (permanent.isAttacking() || permanent.isBlocking()),
                    "Activate only if this creature is attacking or blocking");
            case ONLY_DURING_OPPONENTS_TURN -> refuseUnless(!yourTurn,
                    "This ability can only be activated during an opponent's turn");
            case ONLY_DURING_OPPONENTS_TURN_BEFORE_COMBAT -> {
                if (yourTurn) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated during an opponent's turn"));
                }
                yield refuseUnless(step.isBeforeCombat(),
                        "This ability can only be activated before combat");
            }
            case ONLY_BEFORE_ATTACKERS_DECLARED -> {
                if (!yourTurn) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated during your turn, before attackers are declared"));
                }
                yield refuseUnless(gameData.isBeforeFirstCombats(TurnStep.DECLARE_ATTACKERS),
                        "This ability can only be activated before attackers are declared");
            }
            case BEFORE_ATTACKERS_DECLARED -> refuseUnless(
                    gameData.isBeforeFirstCombats(TurnStep.DECLARE_ATTACKERS),
                    "This ability can only be activated before attackers are declared");
            case BEFORE_BLOCKERS_DECLARED -> refuseUnless(
                    gameData.isBeforeFirstCombats(TurnStep.DECLARE_BLOCKERS),
                    "This ability can only be activated before blockers are declared");
            case BEFORE_COMBAT_DAMAGE -> refuseUnless(
                    gameData.isBeforeFirstCombats(TurnStep.COMBAT_DAMAGE),
                    "This ability can only be activated before the combat damage step");
            case ONLY_DURING_COMBAT -> refuseUnless(step.isCombatPhase(),
                    "This ability can only be activated during combat");
            case ONLY_DURING_END_OF_COMBAT -> refuseUnless(step == TurnStep.END_OF_COMBAT,
                    "This ability can only be activated during the end of combat step");
            case ONLY_BEFORE_END_OF_COMBAT -> refuseUnless(step.isBeforeEndOfCombat(),
                    "This ability can only be activated before the end of combat step");
            case ONLY_DURING_DECLARE_ATTACKERS_IF_ATTACKED -> {
                if (step != TurnStep.DECLARE_ATTACKERS) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated during the declare attackers step"));
                }
                yield refuseUnless(gameQueryService.isPlayerBeingAttackedByDeclaredAttacker(gameData, playerId)
                                || gameData.playersAttackedThisCombat.contains(playerId),
                        "This ability can only be activated if you've been attacked this step");
            }
            case ONLY_DURING_COMBAT_AFTER_BLOCKERS_DECLARED -> refuseUnless(
                    gameData.isCombatAfterBlockersDeclared(),
                    "This ability can only be activated during combat after declare blockers");
            case ONLY_DURING_DECLARE_BLOCKERS -> refuseUnless(step == TurnStep.DECLARE_BLOCKERS,
                    "This ability can only be activated during the declare blockers step");
            case ONLY_DURING_DECLARE_BLOCKERS_IF_BLOCKED -> {
                if (step != TurnStep.DECLARE_BLOCKERS) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated during the declare blockers step"));
                }
                yield refuseUnless(permanent != null && gameQueryService.isBlockedByAnyCreature(gameData, permanent),
                        "This ability can only be activated if a creature is blocking this creature");
            }
            case ONLY_WHILE_CREATURE -> refuseUnless(permanent != null && gameQueryService.isCreature(gameData, permanent),
                    "This ability can only be activated while this permanent is a creature");
            case ONLY_WHILE_ANIMATED_BY_ITS_OWN_ABILITY -> {
                if (permanent == null || !gameQueryService.isCreature(gameData, permanent)) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated while this permanent is a creature"));
                }
                yield refuseUnless(isAnimatedByItsOwnAbility(gameData, permanent),
                        "This ability can only be activated while this permanent is a creature because of its own "
                                + "ability");
            }
            case ONLY_DURING_YOUR_TURN -> refuseUnless(yourTurn, "This ability can only be activated during your turn");
            case ONLY_DURING_YOUR_TURN_BEFORE_END_STEP -> refuseUnless(yourTurn && step.isBeforeEndStep(),
                    "This ability can only be activated during your turn before the end step");
            case ONLY_DURING_YOUR_UPKEEP -> refuseUnless(yourTurn && step == TurnStep.UPKEEP,
                    "This ability can only be activated during your upkeep");
            case ONLY_DURING_ANY_UPKEEP -> refuseUnless(step == TurnStep.UPKEEP,
                    "This ability can only be activated during an upkeep step");
            case ONLY_DURING_YOUR_DRAW_STEP -> refuseUnless(yourTurn && step == TurnStep.DRAW,
                    "This ability can only be activated during your draw step");
            case ONLY_DURING_OPPONENTS_UPKEEP -> refuseUnless(step == TurnStep.UPKEEP && !yourTurn,
                    "This ability can only be activated during an opponent's upkeep");
            case POWER_4_OR_GREATER -> refuseUnless(
                    permanent != null && gameQueryService.getEffectivePower(gameData, permanent) >= 4,
                    "Activate only if this creature's power is 4 or greater");
            case RAID -> refuseUnless(AttackHistory.attacked(gameData.turnHistory(), playerId),
                    "Raid — activate only if you attacked this turn");
            case SORCERY_SPEED -> {
                if (gameQueryService.canActivateAbilityAtInstantSpeed(gameData, playerId, ability)) {
                    yield Optional.empty();
                }
                if (!yourTurn) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated at sorcery speed"));
                }
                if (step != TurnStep.PRECOMBAT_MAIN && step != TurnStep.POSTCOMBAT_MAIN) {
                    yield Optional.of(GameText.plain(
                            "This ability can only be activated at sorcery speed during your main phase"));
                }
                yield refuseUnless(gameData.stack.isEmpty(),
                        "This ability can only be activated at sorcery speed when the stack is empty");
            }
        };
    }

    /** Whether {@code permanent} is a creature because of a base power and toughness its own ability set. */
    private static boolean isAnimatedByItsOwnAbility(GameData gameData, Permanent permanent) {
        synchronized (gameData.floatingEffects) {
            return gameData.floatingEffects.stream().anyMatch(floating ->
                    floating.effect() instanceof SetBasePowerToughnessEffect
                            && permanent.getId().equals(floating.sourcePermanentId())
                            && permanent.getId().equals(floating.affectedPermanentId()));
        }
    }

    /**
     * The cards in hand an ability asks for: a minimum (Resonating Lute's "seven or more cards in your hand") and a
     * maximum (Dread Wanderer's "one or fewer cards in hand").
     */
    private static Optional<GameText> checkHandSize(GameData gameData, UUID playerId, ActivatedAbility ability) {
        if (ability.getMinCardsInHandToActivate() <= 0 && ability.getMaxCardsInHandToActivate() == null) {
            return Optional.empty();
        }
        int handSize = gameData.playerHands.getOrDefault(playerId, List.of()).size();
        if (ability.getMinCardsInHandToActivate() > 0 && handSize < ability.getMinCardsInHandToActivate()) {
            return Optional.of(GameText.plain("Activate only if you have " + ability.getMinCardsInHandToActivate()
                    + " or more cards in your hand"));
        }
        if (ability.getMaxCardsInHandToActivate() != null && handSize > ability.getMaxCardsInHandToActivate()) {
            return Optional.of(GameText.plain("Activate only if you have " + ability.getMaxCardsInHandToActivate()
                    + " or fewer cards in your hand"));
        }
        return Optional.empty();
    }

    /**
     * Why an ability the permanent lost can't be activated, nor {@code ability} of {@code source} once a restriction on
     * its use is reached (CR 602.5b), counted under the object it is activated from
     * ({@link ActivationSources.ResolvedSource#useKey()}): a permanent, or a card in its zone in its current stay there
     * (CR 400.7).
     */
    private Optional<GameText> checkLimits(GameData gameData, UUID playerId, ActivationSources.ResolvedSource source,
                                           ActivatedAbility ability, int abilityIndex) {
        Permanent permanent = source.permanent();
        if (permanent != null && gameData.hasLostActivatedAbility(permanent.getId(), ability)) {
            return Optional.of(GameText.plain("This permanent has lost that ability"));
        }
        if (!ActivationUseLedger.isLimited(ability)) {
            return Optional.empty();
        }
        AmountContext capContext = permanent != null
                ? new AmountContext(playerId, permanent, null, 0, 0)
                : new AmountContext(playerId, null, null, 0, 0, false, null, List.of(), source.card());
        return activationUseLedger.check(gameData, playerId, source.useKey(), copyScopeId(source), ability,
                () -> useIndex(gameData, source, ability, abilityIndex), capContext);
    }

    /**
     * Counts an activation of {@code ability} of the resolved {@code source}, under the object it was activated from
     * ({@link ActivationSources.ResolvedSource#useKey()}). Called once the activation can no longer be refused; the
     * source may have left its zone paying a cost, and is still counted under the stay it was activated from. Every
     * activation of a permanent's ability is counted, since "activated an ability this turn" reads them; an ability
     * of a card in another zone is counted only when a restriction limits it.
     *
     * @return which ability of its source it is, for one of a permanent that counts its own resolutions
     *         ({@code StackEntry.getResolutionCountKey()}), else {@code null}
     */
    public String recordUse(GameData gameData, ActivationSources.ResolvedSource source, ActivatedAbility ability,
                          int abilityIndex) {
        if (!source.useKey().isPermanent() && !ActivationUseLedger.isLimited(ability)) {
            return null;
        }
        int useIndex = useIndex(gameData, source, ability, abilityIndex);
        activationUseLedger.record(gameData, source.useKey(), copyScopeId(source), ability, useIndex);
        return source.useKey().isPermanent()
                && ability.getEffects().stream().anyMatch(CardEffect::hasAbilityResolutionCondition)
                ? "activated:" + useIndex + ":" + ability.getDescription() : null;
    }

    /** The copy a permanent shows, whose abilities it didn't have before it became one. */
    private static UUID copyScopeId(ActivationSources.ResolvedSource source) {
        return source.permanent() == null ? null : source.permanent().getCard().getCopyScopeId();
    }

    /**
     * The index {@code ability} is counted under within its object ({@link ActivationUseLedger#useIndex}): a printed
     * ability by its position among the card's printed abilities in the source's zone, one face of a transformed
     * or flipped permanent apart from the other.
     */
    private int useIndex(GameData gameData, ActivationSources.ResolvedSource source, ActivatedAbility ability,
                         int abilityIndex) {
        boolean transformed = source.permanent() != null
                && (source.permanent().isTransformed() || source.permanent().isShowingFlippedHalf());
        return activationUseLedger.useIndex(gameData, source.useKey().objectId(),
                source.card().getActivatedAbilities(source.zone()), transformed, source::abilities, ability,
                abilityIndex);
    }

    /**
     * The checks only a permanent meets: a loyalty ability's (or a spark ability's) restrictions, a {T} ability's
     * (Serra Bestiary's lock, already tapped, can't become tapped, summoning sickness, CR 602.5a), "Activate only if
     * this creature has another activated ability", and a {Q} ability's (not tapped, can't become untapped, summoning
     * sickness, CR 302.6).
     */
    private Optional<GameText> checkPermanentAbility(GameData gameData, UUID playerId,
                                                     ActivationSources.ResolvedSource source,
                                                     ActivatedAbility ability, int xValue) {
        Permanent permanent = source.permanent();
        if (ability.getLoyaltyCost() != null) {
            if (ability.isSparkAbility()) {
                Optional<GameText> refusal = checkSparkCost(gameData, playerId, ability);
                if (refusal.isPresent()) {
                    return refusal;
                }
            } else {
                if (gameQueryService.isPlaneswalkerLoyaltyAbilityLocked(gameData, permanent)) {
                    return Optional.of(GameText.plain("Loyalty abilities of planeswalkers can't be activated"));
                }
                Optional<GameText> refusal = checkLoyaltyCost(gameData, playerId, permanent, ability, xValue);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }
        if (ability.isRequiresTap()) {
            if (gameQueryService.isLockedFromActivatingTapAbilities(gameData, permanent)) {
                return Optional.of(GameText.builder().text("Tap abilities of ")
                        .ref(FaceDownVisibility.ref(gameData, permanent)).text(" can't be activated").build());
            }
            if (permanent.isTapped() && !canUntapSourceToPayTapCost(gameData, permanent, ability)) {
                return Optional.of(GameText.plain("Permanent is already tapped"));
            }
            if (permanent.isTapRestrictedUnlessAttacking()) {
                return Optional.of(GameText.plain("Permanent can't become tapped unless it is attacking"));
            }
            if (gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
                return Optional.of(GameText.plain("Creature has summoning sickness"));
            }
        }
        // Abilities that only function from another zone (cycling, channel, ...) are still activated abilities the
        // permanent has while it is on the battlefield.
        if (ability.isRequiresAnotherActivatedAbility()
                && source.abilities().size() + otherZoneActivatedAbilityCount(gameData, permanent) < 2) {
            return Optional.of(GameText.plain("Activate only if this creature has another activated ability"));
        }
        if (ability.isRequiresUntap()) {
            if (!permanent.isTapped()) {
                return Optional.of(GameText.plain("Permanent is not tapped"));
            }
            if (gameQueryService.cantBecomeUntapped(gameData, permanent)) {
                return Optional.of(GameText.plain("Permanent can't become untapped"));
            }
            if (gameQueryService.isSummoningSickForTapCost(gameData, permanent, playerId)) {
                return Optional.of(GameText.plain("Creature has summoning sickness"));
            }
        }
        return Optional.empty();
    }

    /**
     * Whether a tapped source can still pay its own {T} cost: another cost of the same ability untaps it first (CR
     * 601.2h lets the costs be paid in any order).
     */
    private boolean canUntapSourceToPayTapCost(GameData gameData, Permanent source, ActivatedAbility ability) {
        return ability.getEffects().stream()
                .filter(UntapMultiplePermanentsCost.class::isInstance)
                .map(UntapMultiplePermanentsCost.class::cast)
                .anyMatch(untap -> !untap.excludeSource() && !untap.opponentControlled()
                        && !gameQueryService.cantBecomeUntapped(gameData, source)
                        && predicateEvaluationService.matchesPermanentPredicate(gameData, source, untap.filter()));
    }

    /** Printed activated abilities a permanent's card has that function only from other zones than the battlefield. */
    private int otherZoneActivatedAbilityCount(GameData gameData, Permanent permanent) {
        if (permanent.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, permanent)) {
            return 0;
        }
        return (int) permanent.getCard().getActivatedAbilities().stream()
                .filter(ability -> !ability.functionsIn(Zone.BATTLEFIELD))
                .count();
    }

    /**
     * Why a loyalty ability can't be activated by its own rules, empty when it can (CR 606.3: a main phase of the
     * player's turn with the stack empty unless an effect lets them activate it any time they could cast an instant,
     * and once each turn per permanent unless an effect allows more) or because the permanent hasn't the loyalty (or,
     * for an ability paid with toughness, the toughness) a negative cost removes.
     */
    private Optional<GameText> checkLoyaltyCost(GameData gameData, UUID playerId, Permanent permanent,
                                                ActivatedAbility ability,
                                            int xValue) {
        if (gameData.hasFloatingEffectOnPlayer(playerId,
                OpponentsCantActivatePlaneswalkerLoyaltyAbilitiesThisTurnEffect.class)) {
            return Optional.of(GameText.plain("You can't activate planeswalkers' loyalty abilities this turn"));
        }
        if (!gameQueryService.allowsInstantSpeedLoyaltyActivation(gameData, permanent)) {
            if (!playerId.equals(gameData.activePlayerId)) {
                return Optional.of(GameText.plain("Loyalty abilities can only be activated on your turn"));
            }
            if (gameData.currentStep != TurnStep.PRECOMBAT_MAIN && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN) {
                return Optional.of(GameText.plain("Loyalty abilities can only be activated during a main phase"));
            }
            if (!gameData.stack.isEmpty()) {
                return Optional.of(GameText.plain("Loyalty abilities can only be activated when the stack is empty"));
            }
        }
        // Once per turn (twice with AllowExtraLoyaltyActivationEffect, e.g. Oath of Teferi, or floated on the player
        // for this turn, e.g. Urza Assembles the Titans), plus any one-shot extra activations granted to this
        // planeswalker this turn (The Chain Veil).
        boolean twiceThisTurn = gameQueryService.hasExtraLoyaltyActivation(gameData, playerId);
        int maxActivations = (twiceThisTurn ? 2 : 1)
                + gameData.extraLoyaltyActivationsThisTurn(permanent.getId())
                + gameData.floatingEffectsOnPlayer(playerId,
                GrantExtraLoyaltyActivationToPlaneswalkersEffect.class).size();
        if (permanent.getLoyaltyActivationsThisTurn() >= maxActivations) {
            return Optional.of(GameText.plain("Only one loyalty ability per planeswalker per turn"));
        }

        if (ability.isVariableLoyaltyCost() && xValue < 0) {
            return Optional.of(GameText.plain("X value cannot be negative"));
        }
        int loyaltyCost = loyaltyCostChange(gameData, playerId, permanent, ability, xValue);
        if (loyaltyCost < 0) {
            int available = ability.isToughnessAsLoyalty()
                    ? gameQueryService.getEffectiveToughness(gameData, permanent)
                    : permanent.getCounterCount(CounterType.LOYALTY);
            if (available < Math.abs(loyaltyCost)) {
                return Optional.of(GameText.plain(ability.isToughnessAsLoyalty()
                        ? "Not enough toughness"
                        : "Not enough loyalty counters"));
            }
        }
        return Optional.empty();
    }

    /**
     * The loyalty change activating {@code ability} of {@code permanent} applies: the printed cost, or -X for a
     * variable cost, plus the increases effects make.
     */
    public int loyaltyCostChange(GameData gameData, UUID playerId, Permanent permanent, ActivatedAbility ability,
                                 int xValue) {
        return (ability.isVariableLoyaltyCost() ? -xValue : ability.getLoyaltyCost())
                + castingCostService.getLoyaltyAbilityCostIncrease(gameData, playerId, permanent, ability);
    }

    /**
     * Why a spark ability can't be activated by its own rules, empty when it can: one spark ability each turn, as a
     * sorcery, and the spark counters a negative cost removes; a positive cost can't be paid by a player who can't get
     * counters (Suncleanser's ruling).
     */
    private Optional<GameText> checkSparkCost(GameData gameData, UUID playerId, ActivatedAbility ability) {
        if (ActivationHistory.activatedBy(gameData.turnHistory(), playerId,
                ActivationHistory.ability(ActivatedAbility::isSparkAbility))) {
            return Optional.of(GameText.plain("Only one spark ability may be activated per turn"));
        }
        if (!playerId.equals(gameData.activePlayerId)
                || (gameData.currentStep != TurnStep.PRECOMBAT_MAIN
                && gameData.currentStep != TurnStep.POSTCOMBAT_MAIN)
                || !gameData.stack.isEmpty()) {
            return Optional.of(GameText.plain("Spark abilities can only be activated as a sorcery"));
        }
        int sparkCost = ability.getLoyaltyCost();
        int sparkCounters = gameData.playerSparkCounters.getOrDefault(playerId, 0);
        if (sparkCost < 0 && sparkCounters < Math.abs(sparkCost)) {
            return Optional.of(GameText.plain("Not enough spark counters"));
        }
        if (sparkCost > 0 && gameQueryService.playerCantGetCounters(gameData, playerId)) {
            return Optional.of(GameText.plain("You can't get counters"));
        }
        return Optional.empty();
    }

    private static Optional<GameText> refuseUnless(boolean met, String refusal) {
        return met ? Optional.empty() : Optional.of(GameText.plain(refusal));
    }
}
