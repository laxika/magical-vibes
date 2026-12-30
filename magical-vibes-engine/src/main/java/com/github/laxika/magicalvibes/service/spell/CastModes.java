package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.GraveyardTargets;
import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SpellTarget;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * The modes and the face of a cast (CR 601.2b, 700.2): which modes a modal spell may be announced with, the effects,
 * targets and mana cost the chosen ones give the runtime copy of its card, and the half of a split card or face of a
 * double-faced one the cast casts.
 */
@Service
@RequiredArgsConstructor
public class CastModes {

    private final GraveyardTargetGroups graveyardTargetGroups;
    private final CastingPermissionService castingPermissionService;
    private final com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    /**
     * True when casting this card writes mode-dependent state onto it: modal spells
     * (ChooseOneEffect) rebuild the card's spell targets and cast-time target filter at cast
     * time ({@link #unwrapChooseOneEffect}). Live cards are
     * frozen and shared with AI simulation copies, so every modal cast must first swap in an
     * unfrozen {@link Card#createRuntimeCopy()} that replaces the original in the casting zone.
     */
    private static boolean isModalSpell(Card card) {
        return card.getSpellEffects().stream().anyMatch(ChooseOneEffect::isCastersModal);
    }

    /**
     * The characteristics a hand cast of {@code card} has as the face {@code modeIndex} selects: a modal double-faced
     * card's back face for mode 1, under the physical card's identity so what it perpetually has still applies; any
     * other card is itself. Only the face being cast is evaluated for whether it can be cast a given way (CR 712.8c).
     */
    static Card modalDoubleFacedCastFace(Card card, int modeIndex) {
        return card.isModalDoubleFaced() && card.getBackFaceCard() != null && modeIndex == 1
                ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card;
    }

    /**
     * Returns the card at {@code cardIndex}, swapping in an unfrozen runtime copy (replacing the
     * original in hand) first when the spell is modal — see {@link #isModalSpell}.
     */
    static Card modalRuntimeCopyForHandCast(List<Card> hand, int cardIndex) {
        Card card = hand.get(cardIndex);
        if (isModalSpell(card)) {
            card = card.createRuntimeCopy();
            hand.set(cardIndex, card);
        }
        return card;
    }

    /**
     * Characteristics of a spell cast for its bestow cost: an Aura enchantment spell with "enchant
     * creature" (CR 702.103a). Its mana cost, and so its mana value, is unchanged.
     */
    static Card bestowRuntimeCopyForHandCast(List<Card> hand, int cardIndex) {
        Card card = BestowCast.auraSpellCopy(hand.get(cardIndex));
        hand.set(cardIndex, card);
        return card;
    }

    int unwrapChooseOneEffect(GameData gameData, UUID controllerId, Card card,
                                      List<CardEffect> effects, int effectiveXValue,
                                      boolean kicked, boolean collectEvidenceCostPaid, boolean teamworkCostPaid) {
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, effectiveXValue,
                kicked, collectEvidenceCostPaid, teamworkCostPaid, null);
    }

    /**
     * {@code castFromOwnHand} says whether the card is being cast from its owner's hand; {@code null}
     * infers it from whether the card is still in the caster's hand.
     */
    int unwrapChooseOneEffect(GameData gameData, UUID controllerId, Card card,
                                      List<CardEffect> effects, int effectiveXValue,
                                      boolean kicked, boolean collectEvidenceCostPaid, boolean teamworkCostPaid,
                                      Boolean castFromOwnHand) {
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) instanceof ChooseOneEffect coe && coe.chosenByCaster()) {
                boolean additionalModesAllowed = additionalModesAllowed(gameData, controllerId, coe, kicked,
                        collectEvidenceCostPaid, teamworkCostPaid);
                GameActionException.throwIfPresent(checkModalSelection(gameData, controllerId, card, coe,
                        effectiveXValue, additionalModesAllowed, castFromOwnHand));
                List<Integer> chosenModeIndices = coe.decodeModeIndices(
                        effectiveXValue, coe.effectiveChoicesMax(additionalModesAllowed));
                List<ChooseOneEffect.ChooseOneOption> chosenModes = chosenModeIndices.stream()
                        .map(idx -> coe.options().get(idx))
                        .toList();
                Card splitCharacteristics = selectedSplitModeCharacteristics(card, effectiveXValue);
                if (splitCharacteristics != card) {
                    card.rememberSplitWholeCard();
                    card.setName(splitCharacteristics.getName());
                }
                List<List<CardEffect>> chosenModeEffects = chosenModes.stream()
                        .map(ChooseOneEffect.ChooseOneOption::effectsForSelection)
                        .toList();

                effects.remove(i);
                int insertAt = i;
                for (List<CardEffect> modeEffects : chosenModeEffects) {
                    effects.addAll(insertAt, modeEffects);
                    insertAt += modeEffects.size();
                }

                if (card.getRoomDoorManaCosts().size() == 2 && chosenModeIndices.size() == 1) {
                    // Only the door being cast gives the spell its name (CR 709.3b).
                    card.rememberSplitWholeCard();
                    card.setName(chosenModes.getFirst().label());
                    card.setSelectedRoomDoor(chosenModeIndices.getFirst());
                }

                // Split cards with fuse are modes with their own total cost (CR 709.3, CR 702.102c):
                // the chosen half's cost replaces the card's printed cost on the runtime copy, so
                // every downstream cost modifier / payment step sees the cost actually being paid.
                applyModeManaCost(card, chosenModeIndices, chosenModes);

                if (card.getSelectedRoomDoor() == null) {
                    card.clearRuntimeSpellTargets();
                }
                if (chosenModeIndices.stream().distinct().count() < chosenModeIndices.size()) {
                    card.setAllowSharedTargets(true);
                }
                card.setCastTimeTargetFilter(null);

                // Classic choose-one with a single target uses castTimeTargetFilter + targetId.
                // Choose-multiple, "choose one or more", and modes with custom target counts declare
                // target() slots so targets ride in targetIds uniformly.
                boolean useTargetSlots = coe.variableModeCount() || coe.choicesRequired() > 1
                        || chosenModes.stream().anyMatch(chosen ->
                        chosen.minTargets() != 1 || chosen.maxTargets() != 1);
                if (!useTargetSlots && chosenModes.size() == 1) {
                    ChooseOneEffect.ChooseOneOption chosen = chosenModes.getFirst();
                    List<CardEffect> chosenEffects = chosenModeEffects.getFirst();
                    if (chosen.targetFilters() != null) {
                        List<CardEffect> targetingEffects = modeTargetingEffects(chosenEffects, chosen.targetFilters().size());
                        for (int t = 0; t < chosen.targetFilters().size(); t++) {
                            SpellTarget spellTarget = card.target(chosen.targetFilters().get(t));
                            if (t < targetingEffects.size() || targetingEffects.size() == 1) {
                                card.registerEffectTargetIndex(
                                        targetingEffects.get(Math.min(t, targetingEffects.size() - 1)),
                                        spellTarget.getIndex());
                            }
                        }
                    } else if (chosen.targetFilter() != null) {
                        card.setCastTimeTargetFilter(chosen.targetFilter());
                    }
                } else {
                    boolean scopeModeTargets = chosenModes.size() > 1 && chosenModes.stream().anyMatch(chosen ->
                            chosen.targetFilters() != null && chosen.targetFilters().size() > 1);
                    if (scopeModeTargets) {
                        card.setAllowSharedTargets(true);
                    }
                    for (int modeIndex : dividingModesFirst(chosenModeEffects)) {
                        ChooseOneEffect.ChooseOneOption chosen = chosenModes.get(modeIndex);
                        List<CardEffect> modeEffects = chosenModeEffects.get(modeIndex);
                        if (chosen.targetFilters() != null) {
                            List<CardEffect> targetingEffects = modeTargetingEffects(modeEffects, chosen.targetFilters().size());
                            for (int t = 0; t < chosen.targetFilters().size(); t++) {
                                SpellTarget spellTarget = card.target(chosen.targetFilters().get(t));
                                // CR 115.3: only one instance of the word "target" ("two target creatures") needs
                                // distinct objects; a mode with different target clauses may share them.
                                if (scopeModeTargets && (chosen.distinctTargets()
                                        || chosen.targetFilters().stream().distinct().count() == 1)) {
                                    spellTarget.inDistinctScope(modeIndex);
                                }
                                if (t < targetingEffects.size() || targetingEffects.size() == 1) {
                                    card.registerEffectTargetIndex(
                                            targetingEffects.get(Math.min(t, targetingEffects.size() - 1)),
                                            spellTarget.getIndex());
                                }
                            }
                        } else if (chosen.targetFilter() != null
                                || needsFlatModalTargetGroup(chosen.effects())) {
                            SpellTarget spellTarget = declareModeTarget(card, chosen);
                            for (CardEffect modeEffect : modeEffects) {
                                card.registerEffectTargetIndex(modeEffect, spellTarget.getIndex());
                            }
                        }
                    }
                }
                return card.isModalDoubleFaced() ? chosenModeIndices.getFirst() : 0;
            }
        }
        return effectiveXValue;
    }

    /**
     * The positions of the chosen modes, whose effects are {@code chosenModeEffects}, in the order their target groups
     * are declared: a mode that divides an amount among its targets (CR 601.2d) first, the others in the order they are
     * chosen. A division's targets lead its spell's targets ({@code CastRequest.damageAssignments}), however many modes
     * are chosen with it; the modes still resolve in their printed order.
     */
    private static List<Integer> dividingModesFirst(List<List<CardEffect>> chosenModeEffects) {
        List<Integer> order = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < chosenModeEffects.size(); modeIndex++) {
            if (chosenModeEffects.get(modeIndex).stream().anyMatch(CastAnnouncer::divides)) {
                order.add(modeIndex);
            }
        }
        for (int modeIndex = 0; modeIndex < chosenModeEffects.size(); modeIndex++) {
            if (!order.contains(modeIndex)) {
                order.add(modeIndex);
            }
        }
        return order;
    }

    /**
     * The mode effects that take the mode's declared targets, in order. A mode that mixes untargeted
     * effects (Season of the Burrow's Rabbit tokens) with targeted ones pairs each target filter with
     * the targeted effects only; when the targeted effects do not match the filters one-to-one, every
     * effect of the mode is paired positionally.
     */
    private static List<CardEffect> modeTargetingEffects(List<CardEffect> modeEffects, int filterCount) {
        List<CardEffect> targeting = modeEffects.stream()
                .filter(effect -> !TargetSpec.NONE.equals(effect.targetSpec()))
                .toList();
        return targeting.size() == filterCount ? targeting : modeEffects;
    }

    /**
     * Readies {@code card} for a cast that chose the modes {@code modeEncoding} names, and gives the X value the cast
     * goes on with. {@code kicked} is whether it announced its kicker, which a modal's number of modes may depend on ("If this spell was kicked, choose any number
     * instead", CR 601.2b). A teamwork cost whose payment chooses every mode counts as paid
     * ({@link #announcesTeamworkWithModes}).
     */
    public int prepareModalSpellCast(GameData gameData, UUID controllerId, Card card,
                                     List<CardEffect> effects, int modeEncoding, Boolean castFromOwnHand,
                                     boolean kicked) {
        boolean teamworkAnnounced = effects.stream().filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast).anyMatch(CastModes::announcesTeamworkWithModes);
        return unwrapChooseOneEffect(gameData, controllerId, card, effects, modeEncoding,
                kicked, false, teamworkAnnounced, castFromOwnHand);
    }

    /**
     * Whether choosing every mode of {@code modal} announces that its spell's teamwork cost is paid ("If this spell was
     * cast using teamwork, choose both instead"): its caster announces modes and costs together (CR 601.2b), before the
     * costs step names the creatures to tap, so its modes are judged as though that cost were paid. The cast itself
     * refuses every mode without the payment ({@link #validateOptionalCostModalSelection}).
     */
    private static boolean announcesTeamworkWithModes(ChooseOneEffect modal) {
        return modal.allModesWhenOptionalCostPaid() && modal.choicesMaxCondition() instanceof TeamworkCostPaid;
    }

    /**
     * Why the modes {@code modeEncoding} selects of the modal {@code effects} hold can't be chosen for {@code card} by
     * a cast that is {@code kicked} or not (CR 601.2b, 700.2), or empty when they can, or when its caster chooses none.
     */
    public Optional<GameText> checkModalSelection(GameData gameData, UUID controllerId, Card card,
                                                  List<CardEffect> effects, int modeEncoding,
                                                  Boolean castFromOwnHand, boolean kicked) {
        return effects.stream().filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast).findFirst()
                .flatMap(modal -> checkModalSelection(gameData, controllerId, card, modal, modeEncoding,
                        additionalModesAllowed(gameData, controllerId, modal, kicked, false,
                                announcesTeamworkWithModes(modal)),
                        castFromOwnHand));
    }

    private Optional<GameText> checkModalSelection(GameData gameData, UUID controllerId, Card card,
                                                   ChooseOneEffect modal, int modeEncoding,
                                                   boolean additionalModesAllowed, Boolean castFromOwnHand) {
        int choicesMax = modal.effectiveChoicesMax(additionalModesAllowed);
        Optional<GameText> refusal = modal.checkModeSelection(modeEncoding, choicesMax);
        if (refusal.isPresent()) {
            return refusal;
        }
        List<Integer> modeIndices = modal.decodeModeIndices(modeEncoding, choicesMax);
        List<ChooseOneEffect.ChooseOneOption> modes = modeIndices.stream().map(modal.options()::get).toList();
        // Only the chosen half is evaluated to see if it can be cast (CR 709.3a).
        if (gameData != null && controllerId != null && modeIndices.size() == 1 && castingPermissionService
                .isSplitModeForbiddenByName(gameData, controllerId, card, modeIndices.getFirst())) {
            return Optional.of(GameText.plain("Card is not playable"));
        }
        return checkModeCastZone(gameData, controllerId, card, modeIndices, modes, castFromOwnHand)
                .or(() -> checkModesHaveGraveyardTargets(gameData, controllerId, card, modes))
                .or(() -> checkModesHaveSpellTargets(gameData, modes));
    }

    /** Whether {@code modal}'s condition for more modes is met by a cast that paid the costs named (CR 601.2b). */
    private boolean additionalModesAllowed(GameData gameData, UUID controllerId, ChooseOneEffect modal,
                                           boolean kicked, boolean collectEvidenceCostPaid,
                                           boolean teamworkCostPaid) {
        return modal.additionalModesCondition() == null
                || conditionEvaluationService.isMet(gameData, modal.additionalModesCondition(),
                com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(
                        controllerId, kicked, collectEvidenceCostPaid).withTeamworkCostPaid(teamworkCostPaid));
    }

    /**
     * Only a split card with fuse has a mode casting both halves, and that fused mode, like any mode
     * restricted to the hand, may be chosen only when the card is cast from its owner's hand
     * (CR 702.102a).
     */
    private static Optional<GameText> checkModeCastZone(GameData gameData, UUID controllerId, Card card,
                                                        List<Integer> chosenModeIndices,
                                                        List<ChooseOneEffect.ChooseOneOption> chosenModes,
                                                        Boolean castFromOwnHand) {
        boolean fused = chosenModeIndices.stream().anyMatch(index -> SplitCards.isFusedMode(card, index));
        if (fused && !card.hasKeyword(Keyword.FUSE)) {
            return Optional.of(GameText.plain("This card has no fuse ability"));
        }
        if (gameData == null || (!fused && chosenModes.stream().noneMatch(ChooseOneEffect.ChooseOneOption::handOnly))) {
            return Optional.empty();
        }
        // A cast the session makes from a hand holds the card aside while it is announced.
        CastSource source = gameData.castSourceOf(controllerId);
        boolean fromOwnHand = castFromOwnHand != null ? castFromOwnHand
                : source instanceof CastSource.Hand hand ? controllerId.equals(hand.ownerId())
                : source instanceof CastSource.OwnHand
                && gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .anyMatch(handCard -> handCard.getId().equals(card.getId()));
        if (!fromOwnHand) {
            return Optional.of(GameText.plain("This mode can only be cast from hand"));
        }
        return Optional.empty();
    }

    /**
     * CR 601.2c: a mode can only be chosen when every target it requires can be announced, so a mode is refused while
     * graveyards hold too few cards for it to target. What its X sets is judged once X is announced.
     */
    private Optional<GameText> checkModesHaveGraveyardTargets(GameData gameData, UUID controllerId, Card card,
                                                              List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (gameData == null) {
            return Optional.empty();
        }
        return chosenModes.stream().map(mode -> graveyardTargetGroups.refusal(gameData,
                GraveyardTargets.asCastBegins(gameData, card, controllerId, mode.effectsForSelection()))).flatMap(Optional::stream).findFirst();
    }

    /**
     * CR 601.2c: the player must announce an appropriate object for each target the spell requires, and a
     * counter mode requires a spell on the stack, so such a mode is refused while the stack holds none. A mode
     * whose own stack-entry filter may admit abilities ("counter target loyalty ability") is satisfied by any
     * stack object; the filter itself is enforced when the target is chosen.
     */
    private static Optional<GameText> checkModesHaveSpellTargets(GameData gameData,
                                                                 List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (gameData == null) {
            return Optional.empty();
        }
        boolean spellOnStack = gameData.stack.stream()
                .anyMatch(entry -> entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                        && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY);
        boolean anyObjectOnStack = !gameData.stack.isEmpty();
        for (ChooseOneEffect.ChooseOneOption mode : chosenModes) {
            boolean modeMaySelectAbility = mode.targetFilter() instanceof StackEntryPredicateTargetFilter;
            for (CardEffect effect : mode.effectsForSelection()) {
                if (effect instanceof CounterSpellEffect
                        && !(modeMaySelectAbility ? anyObjectOnStack : spellOnStack)) {
                    return Optional.of(GameText.plain("No legal target for the chosen mode"));
                }
            }
        }
        return Optional.empty();
    }

    static void validateOptionalCostModalSelection(
            ChooseOneEffect modal,
            AdditionalCosts additionalCosts,
            int modeEncoding) {
        if (!modal.allModesWhenOptionalCostPaid()) {
            return;
        }
        boolean optionalCostPaid;
        if (additionalCosts.find(PutCounterOnControlledCreatureCost.class)
                .filter(PutCounterOnControlledCreatureCost::optional).isPresent()) {
            optionalCostPaid = additionalCosts.paidWithObjects(PutCounterOnControlledCreatureCost.class);
        } else if (additionalCosts.find(TeamworkCost.class).isPresent()) {
            optionalCostPaid = additionalCosts.paidWithObjects(TeamworkCost.class);
        } else {
            return;
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        int requiredModeCount = optionalCostPaid ? modal.choicesMax() : modal.choicesRequired();
        if (chosenModeCount != requiredModeCount) {
            throw new IllegalStateException(optionalCostPaid
                    ? "Paying the optional cost requires choosing all modes"
                    : "Without paying the optional cost, choose exactly one mode");
        }
    }

    void validateConditionalModalSelection(GameData gameData, UUID controllerId,
                                                    ChooseOneEffect modal, int modeEncoding,
                                                    boolean kicked, boolean collectEvidenceCostPaid,
                                                    boolean teamworkCostPaid) {
        if (modal.choicesMaxCondition() == null) {
            return;
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        boolean conditionMet = conditionEvaluationService.isMet(
                gameData, modal.choicesMaxCondition(),
                com.github.laxika.magicalvibes.service.effect.ConditionContext.forCasting(
                        controllerId, kicked, collectEvidenceCostPaid).withTeamworkCostPaid(teamworkCostPaid));
        int maximumAllowedModes = conditionMet ? modal.choicesMax() : modal.choicesRequired();
        if (chosenModeCount > maximumAllowedModes) {
            throw new IllegalStateException("The additional modal modes are not available");
        }
        if (conditionMet && modal.allModesWhenConditionMet() && chosenModeCount != modal.choicesMax()) {
            throw new IllegalStateException("You must choose all modes");
        }
        if (chosenModeCount < modal.choicesRequired() && !(conditionMet && modal.anyNumberWhenConditionMet())) {
            throw new IllegalStateException("Choose at least " + modal.choicesRequired() + " mode");
        }
    }

    static void validateModalXSelection(ChooseOneEffect modal, int modeEncoding,
                                                Integer modalXValue) {
        if (!modal.choicesEqualModalXValue()) {
            return;
        }
        if (modalXValue == null || modalXValue < 0) {
            throw new IllegalStateException("This modal spell requires a paid X value");
        }
        int chosenModeCount = modal.decodeModeIndices(modeEncoding).size();
        if (chosenModeCount != modalXValue) {
            throw new IllegalStateException("Choose exactly X modes");
        }
    }

    /**
     * Rejects a player handed to a modal mode that only targets permanents.
     * <p>
     * {@code TargetLegalityService} skips its target-type check for modal cards because the card's
     * SPELL slot still holds the raw {@code ChooseOneEffect}, which exposes no target types. Here the
     * chosen mode's effects are already unwrapped, so their {@code targetSpec()}s and any explicit
     * mode target filter answer the question — a mode that admits no player (Far's bounce) must not
     * accept one.
     */
    static void validateModalTargetKind(GameData gameData, boolean wasModal, Card card,
                                                List<CardEffect> resolvedSpellEffects, UUID targetId) {
        if (!wasModal || targetId == null) {
            return;
        }
        Set<TargetType> allowed = EffectResolution.computeAllowedTargets(
                resolvedSpellEffects, List.of(), false, false);
        if (gameData.playerIds.contains(targetId)
                && !allowed.contains(TargetType.PLAYER)
                && !targetFilterAllowsPlayer(card.getCastTimeTargetFilter())
                && !targetFilterAllowsPlayer(card.getTargetFilter())) {
            throw new IllegalStateException("This spell cannot target players");
        }
        boolean targetsSpell = gameData.stack.stream()
                .anyMatch(entry -> entry.isIdentifiedBy(targetId));
        if (targetsSpell
                && !allowed.contains(TargetType.SPELL_ON_STACK)
                && !(card.getCastTimeTargetFilter() instanceof StackEntryPredicateTargetFilter)) {
            throw new IllegalStateException("This mode cannot target a spell on the stack");
        }
    }

    private static boolean targetFilterAllowsPlayer(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof PlayerPredicateTargetFilter;
    }

    /**
     * Applies a chosen mode's own total mana cost to the card being cast, when it declares one.
     * Only single-mode selections carry a cost (split halves and the fuse mode are mutually
     * exclusive choices of one {@code ChooseOneEffect}); ordinary modals leave the cost untouched.
     * A split card's half takes all its characteristics from its oracle half, because only the half
     * being cast exists on the stack (CR 709.3b). The fuse mode keeps the whole card's combined
     * types (CR 702.102b) and pays the mode's total cost.
     */
    private static void applyModeManaCost(Card card, List<Integer> chosenModeIndices,
                                          List<ChooseOneEffect.ChooseOneOption> chosenModes) {
        if (chosenModes.size() != 1) {
            return;
        }
        com.github.laxika.magicalvibes.model.OracleData half =
                splitHalf(card, chosenModeIndices.getFirst(), chosenModes.getFirst());
        if (half != null) {
            card.applySplitHalf(half);
            return;
        }
        if (chosenModes.getFirst().spellType() != null) {
            card.setType(chosenModes.getFirst().spellType());
            card.setAdditionalTypes(Set.of());
        }
        String modeCost = chosenModes.getFirst().manaCost();
        if (modeCost != null) {
            card.setManaCost(modeCost);
            List<com.github.laxika.magicalvibes.model.CardColor> colors = new ArrayList<>();
            if (modeCost.contains("W")) colors.add(com.github.laxika.magicalvibes.model.CardColor.WHITE);
            if (modeCost.contains("U")) colors.add(com.github.laxika.magicalvibes.model.CardColor.BLUE);
            if (modeCost.contains("B")) colors.add(com.github.laxika.magicalvibes.model.CardColor.BLACK);
            if (modeCost.contains("R")) colors.add(com.github.laxika.magicalvibes.model.CardColor.RED);
            if (modeCost.contains("G")) colors.add(com.github.laxika.magicalvibes.model.CardColor.GREEN);
            card.setColors(colors);
            card.setColor(colors.isEmpty() ? null : colors.getFirst());
        }
    }

    /**
     * The oracle half of a split card that a mode casts, or null when the mode is not one half — an
     * ordinary modal, a Room door, or the fuse mode, which follows the halves (CR 709.3).
     */
    static com.github.laxika.magicalvibes.model.OracleData splitHalf(
            Card card, int modeIndex, ChooseOneEffect.ChooseOneOption option) {
        if (card == null || option.manaCost() == null || card.getSubtypes().contains(CardSubtype.ROOM)) {
            return null;
        }
        List<com.github.laxika.magicalvibes.model.OracleData> halves = card.getSplitHalves();
        return halves.size() >= 2 && modeIndex < halves.size() ? halves.get(modeIndex) : null;
    }

    /**
     * Returns the selected split half's characteristics for casting checks: only the chosen half is
     * evaluated to see if it can be cast (CR 709.3a). An aftermath card, cast this way only as its first
     * half (CR 702.127a), has that half's. Without oracle halves, falls back to the half's name and the
     * mode's own cost.
     */
    static Card selectedSplitModeCharacteristics(Card card, int modeEncoding) {
        if (card != null && card.isAftermathSplitCard()) {
            return SplitCards.castableHalves(card).getFirst();
        }
        if (card == null || card.getName() == null || !card.getName().contains(" // ")
                || card.getSubtypes().contains(CardSubtype.ROOM)) return card;
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null) return card;
        List<Integer> modes = modal.decodeModeIndices(modeEncoding);
        String[] halfNames = card.getName().split(" // ");
        if (modes.size() != 1 || modes.getFirst() >= halfNames.length) return card;
        ChooseOneEffect.ChooseOneOption option = modal.options().get(modes.getFirst());
        if (option.manaCost() == null) return card;
        Card characteristics = card.createRuntimeCopy();
        characteristics.setName(halfNames[modes.getFirst()]);
        applyModeManaCost(characteristics, modes, List.of(option));
        return characteristics;
    }

    /**
     * Characteristics that decide casting timing for the chosen mode. A split card uses its chosen half
     * (CR 709.3a); a modal double-faced card whose single chosen mode declares its own cost or spell type
     * (e.g. the back face of Flamescroll Celebrant, an instant) is timed as that mode. Returns {@code card}
     * itself when the mode doesn't change its timing characteristics, otherwise a runtime copy.
     */
    public static Card selectedModeTimingCharacteristics(Card card, int modeEncoding) {
        Card split = selectedSplitModeCharacteristics(card, modeEncoding);
        if (split != card || !card.isModalDoubleFaced()) {
            return split;
        }
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null) {
            return card;
        }
        List<Integer> modes = modal.decodeModeIndices(modeEncoding);
        if (modes.size() != 1 || modes.getFirst() >= modal.options().size()) {
            return card;
        }
        ChooseOneEffect.ChooseOneOption option = modal.options().get(modes.getFirst());
        if (option.manaCost() == null && option.spellType() == null) {
            return card;
        }
        Card characteristics = card.createRuntimeCopy();
        applyModeManaCost(characteristics, modes, List.of(option));
        return characteristics;
    }

    /**
     * The characteristics {@code card} is cast with in the chosen mode: those that decide its timing
     * ({@link #selectedModeTimingCharacteristics}), and for a Room the name, mana cost and colors of the door being
     * cast, as only that half's exist on the stack (CR 709.3b, 202.3d). Returns {@code card} itself when the mode
     * leaves its characteristics as they are, otherwise a runtime copy.
     */
    static Card selectedModeCharacteristics(Card card, int modeEncoding) {
        ChooseOneEffect modal = card.getRoomDoorManaCosts().size() == 2 ? SplitCards.splitModal(card) : null;
        if (modal == null) {
            return selectedModeTimingCharacteristics(card, modeEncoding);
        }
        List<Integer> modes = modal.decodeModeIndices(modeEncoding);
        if (modes.size() != 1 || modes.getFirst() >= modal.options().size()) {
            return card;
        }
        ChooseOneEffect.ChooseOneOption door = modal.options().get(modes.getFirst());
        Card characteristics = card.createRuntimeCopy();
        characteristics.setName(door.label());
        applyModeManaCost(characteristics, modes, List.of(door));
        return characteristics;
    }

    static String spreeManaSuffix(SpreeAdditionalManaCost spreeCost,
                                          List<CardEffect> effects, int modeEncoding) {
        if (spreeCost == null) {
            return "";
        }
        ChooseOneEffect modal = effects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Spree cost has no modal choices"));
        return modal.decodeModeIndices(modeEncoding).stream()
                .map(index -> {
                    if (index < 0 || index >= spreeCost.modeManaCosts().size()) {
                        throw new IllegalStateException("Spree mode has no matching additional cost");
                    }
                    return spreeCost.modeManaCosts().get(index);
                })
                .reduce("", String::concat);
    }

    /**
     * Declares the cast-time target group for a chosen modal mode from its {@code targetFilter}
     * and optional min/max/X-scaled bounds (Profane Command's "up to X target creatures").
     */
    private SpellTarget declareModeTarget(Card card, ChooseOneEffect.ChooseOneOption chosen) {
        if (chosen.xScaledTargets()) {
            if (chosen.minTargets() == chosen.maxTargets() && chosen.minTargets() > 0) {
                return card.targetExactlyX(chosen.targetFilter(), chosen.maxTargets());
            }
            return card.targetX(chosen.targetFilter(), chosen.maxTargets());
        }
        if (chosen.minTargets() != 1 || chosen.maxTargets() != 1) {
            return card.target(chosen.targetFilter(), chosen.minTargets(), chosen.maxTargets());
        }
        return card.target(chosen.targetFilter());
    }

    private static boolean needsFlatModalTargetGroup(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        || effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                        || EffectResolution.targetsSpellOnStack(effect));
    }

    static void expandOutsideGameModalModeSelection(List<CardEffect> effects) {
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) instanceof ChooseOneEffect modal) {
                effects.set(i, withAdditionalMode(modal));
            }
        }
    }

    /**
     * {@code modal} with one more mode its caster may choose ("if you cast a modal spell this way, you may choose an
     * additional mode", Your Wish Is My Command); unchanged when it isn't chosen by its caster, is budgeted or already
     * lets every mode be chosen.
     */
    public static ChooseOneEffect withAdditionalMode(ChooseOneEffect modal) {
        if (!modal.chosenByCaster() || modal.isBudgeted() || modal.choicesMax() >= modal.options().size()) {
            return modal;
        }
        return new ChooseOneEffect(modal.options(), modal.optional(), modal.choicesRequired(),
                Math.min(modal.options().size(), modal.choicesMax() + 1), modal.allModesWhenOptionalCostPaid(),
                modal.modesMayRepeat(), null, modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
    }
}
