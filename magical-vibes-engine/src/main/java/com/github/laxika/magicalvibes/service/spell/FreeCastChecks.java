package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.service.target.GraveyardTargetGroups;
import com.github.laxika.magicalvibes.model.SpellGraveyardTargets;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.TieredManaCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * What a cast made without paying a mana cost may be, judged before it begins: the faces a card can be cast as now, the
 * modes it may choose, whether it has a legal target and whether its additional costs can be paid (CR 601.2b, 601.2c,
 * 601.2h). {@link CastAnnouncer} asks the same questions of the modes as the cast announces them.
 */
@Component
public class FreeCastChecks {

    // @Lazy: the casting services ask this one back.
    @Autowired @Lazy private CastPayability castPayability;
    @Autowired @Lazy private CastTargetSupport castTargetSupport;
    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private AdditionalSpellCostService additionalSpellCostService;
    @Autowired @Lazy private CastingPermissionService castingPermissionService;
    @Autowired @Lazy private CastingCostService castingCostService;
    @Autowired @Lazy private GameQueryService gameQueryService;
    @Autowired @Lazy private PredicateEvaluationService predicateEvaluationService;
    @Autowired @Lazy private GraveyardTargetGroups graveyardTargetGroups;
    @Autowired @Lazy private ConditionEvaluationService conditionEvaluationService;

    /**
     * The faces {@code playerId} could cast {@code card} as now from {@code zone} while something resolves, without
     * paying its mana cost or, with {@code genericCost} above 0, for that much generic mana instead (CR 118.9): those
     * that aren't a land and whose own characteristics {@code admits} (CR 709.3a, 712.8c, 716.3a), that may be cast from
     * that zone (CR 601.3), have a legal mode or target, additional costs that can be paid, and cost increases their
     * caster could pay (CR 601.2f, 601.2g). A spell that can't be cast is no option (CR 608.2d), so an effect that lets
     * a card be cast offers only a card with such a face. A card in exile is judged by the zone it is cast from
     * ({@link GameData#exileCastZone}).
     */
    public Set<SpellFace> castableFaces(GameData gameData, UUID playerId, Card card, Zone zone, int genericCost,
                                        Predicate<Card> admits) {
        Set<SpellFace> faces = CastAnnouncer.facesWhere(card, face -> !face.hasType(CardType.LAND)
                && admits.test(face)
                && castingPermissionService.canCastDuringResolution(gameData, playerId, face, zone)
                && additionalSpellCostService.satisfiableWithoutManaCost(gameData, playerId, face)
                && castingCostService.canPayImposedSacrificeTax(gameData, playerId, face)
                && castPayability.payableWithManaAbilities(gameData, playerId, face, zone, genericCost));
        if (SplitCards.isSplitCard(card)) {
            // Both halves are cast together only from a hand (fuse, CR 702.102a).
            faces.remove(SpellFace.CARD);
        }
        faces.removeIf(face -> !hasLegalModeOrTarget(gameData, playerId, card, face,
                CastAnnouncer.characteristics(card, face), zone));
        return faces;
    }

    /**
     * How many modes a free cast chooses (CR 601.2b, 700.2): {@code modeChoice} is the modal as the caster chooses
     * from it, {@code maximumChoices} the most modes, and with {@code requiredOrAllModes} the caster stops only at the
     * number specified or at every mode (entwine, CR 702.42a).
     */
    public record ModeCount(ChooseOneEffect modeChoice, int maximumChoices, boolean requiredOrAllModes) {
    }

    /**
     * How many modes a free cast of {@code cardToCast}'s modal {@code modal} chooses: its kicker, when its number of
     * modes depends on it, and an optional cost that chooses every mode were announced before its modes (CR 601.2b);
     * escalate allows a mode for each payment the caster can make, entwine every mode when it can be paid (CR 702.120a,
     * 702.42a). Null when it can't be cast: an additional cost beside its modes it can't pay, or fewer modes than it
     * must choose.
     *
     * @param cardId the id the cast keeps its announcements by
     * @param kicked whether the cast is kicked
     * @param zone   the zone it is cast from
     */
    public ModeCount modeCount(GameData gameData, UUID playerId, Card cardToCast, UUID cardId,
                               ChooseOneEffect modal, boolean kicked, Zone zone) {
        AdditionalSpellCostService.ExtractedCosts additionalCosts =
                additionalSpellCostService.peek(gameData, playerId, cardToCast);
        if (additionalCosts.hasNonEscalateCost()
                && !modalCostsPayable(gameData, playerId, cardToCast, modal, additionalCosts)) {
            return null;
        }
        boolean additionalModes = additionalModesAllowed(gameData, playerId, modal, kicked);
        ChooseOneEffect modeChoice = additionalModes && modal.anyNumberWhenConditionMet()
                ? modal.withChoiceCount(0, modal.choicesMax()) : modal;
        int maximumChoices = additionalCosts.hasEscalate()
                ? maxEscalateModes(gameData, playerId, cardToCast, additionalCosts, modal, zone)
                : modal.effectiveChoicesMax(additionalModes);
        if (modal.allModesWhenOptionalCostPaid()) {
            // Paying the optional cost that chooses every mode is the modes step's own answer (CR 601.2b).
            maximumChoices = modal.choicesRequired();
            modeChoice = modal;
        }
        boolean requiredOrAllModes = additionalCosts.hasEscalate()
                && additionalCosts.escalateCost().kind() == EscalateCost.Kind.ENTWINE;
        if (modeChoice.choicesRequired() > maximumChoices) {
            return null;
        }
        return new ModeCount(modeChoice, maximumChoices, requiredOrAllModes);
    }

    /**
     * The modes a cast of the modal {@code card} from {@code zone}, but a hand, {@code kicked} or not, may choose next
     * after {@code chosenModeIndices}, each with a legal selection of targets (CR 601.2c, 700.2).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked, Zone zone) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices, kicked,
                unfusedModes(gameData, card, controllerId, zone), zone, "");
    }

    /**
     * The modes of {@code card}, cast from {@code zone}, but a fused one, as a split card is fused only from a hand
     * (CR 702.102a), and one casting a modal double-faced card's face that can't be cast from there (CR 712.8c).
     */
    public IntPredicate unfusedModes(GameData gameData, Card card, UUID controllerId, Zone zone) {
        return modeIndex -> !SplitCards.isFusedMode(card, modeIndex)
                && (!card.isModalDoubleFaced() || card.getBackFaceCard() == null
                || castingPermissionService.canCastDuringResolution(gameData, controllerId,
                modeIndex == 1 ? card.createRuntimeCopyWithFace(card.getBackFaceCard()) : card, zone));
    }

    /**
     * As above, offering only the modes {@code modeAllowed} admits, for a cast from {@code zone} that pays the mana
     * {@code paidMana} beside what its modes cost, "" when it doesn't pay its mana cost.
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, boolean kicked,
                                              IntPredicate modeAllowed, Zone zone,
                                              String paidMana) {
        return legalNextModeIndices(gameData, card, controllerId, modal, chosenModeIndices, maximumChoices,
                modeAllowed, zone, paidMana, selection -> isLegalModalSelection(gameData, card, controllerId, modal,
                        selection, maximumChoices, kicked));
    }

    /**
     * The modes a free cast of the modal {@code card} may choose next after {@code chosenModeIndices} (CR 700.2): not
     * one already chosen unless modes may repeat, one {@code modeAllowed} admits, one whose spree or tiered mana could
     * be paid from {@code zone} beside {@code paidMana}, the mana the cast pays otherwise
     * ({@code CastPayability.additionalManaPayable}, CR 702.172a, 702.183a), and, once the modes reach the number the
     * spell specifies, a selection {@code selectionAllowed} judges legal (its targets, CR 601.2c).
     */
    public List<Integer> legalNextModeIndices(GameData gameData, Card card, UUID controllerId,
                                              ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                              int maximumChoices, IntPredicate modeAllowed,
                                              Zone zone, String paidMana,
                                              Predicate<List<Integer>> selectionAllowed) {
        List<Integer> legal = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < modal.options().size(); modeIndex++) {
            if (!modal.modesMayRepeat() && chosenModeIndices.contains(modeIndex)) {
                continue;
            }
            if (!modeAllowed.test(modeIndex)) {
                continue;
            }
            List<Integer> trial = new ArrayList<>(chosenModeIndices);
            trial.add(modeIndex);
            // A spree or tiered mode's cost is an additional cost, paid even without the mana cost (CR 702.172a,
            // 702.183a).
            if (!castPayability.additionalManaPayable(gameData, controllerId, card, zone, paidMana,
                    modeCostMana(card.getCastingCosts(), trial))) {
                continue;
            }
            if (trial.size() < modal.choicesRequired() || selectionAllowed.test(trial)) {
                legal.add(modeIndex);
            }
        }
        return legal;
    }

    private boolean isLegalModalSelection(GameData gameData, Card card, UUID controllerId,
                                          ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                          int maximumChoices, boolean kicked) {
        PreparedModalCast prepared = prepareModalCast(
                gameData, card, controllerId, modal, chosenModeIndices, null, maximumChoices, kicked).orElse(null);
        if (prepared == null) {
            return false;
        }
        if (!needsCastTarget(prepared.card(), prepared.effects())) {
            return true;
        }
        // Each mode's target group is given its least targets, judged by its own mode (CR 601.2c, 601.2d), a split
        // half's by that half alone (CR 709.3b).
        return castTargetSupport.hasLegalTargets(gameData, prepared.card(), prepared.effects(), controllerId,
                prepared.effectiveXValue(), kicked, () -> castTargetSupport.firstSlotCandidates(
                        gameData, prepared.card(), prepared.effects(), controllerId));
    }

    /**
     * The modes of the split card {@code card}'s modal spell (its halves, then its fused spell) whose spell, as
     * {@code controllerId} would cast it, has the characteristics {@code test} asks for. A permission to cast a spell
     * with certain characteristics considers only the half being cast (CR 709.3a); check while the card is still in its
     * zone, so counts such as the cards in hand are those the permission sees. A permission worded "cast a card with"
     * certain characteristics is not checked here: it looks at the whole card's combined characteristics (CR 709.4),
     * which the card itself reports off the stack.
     */
    public List<Integer> splitModesMatching(GameData gameData, Card card, UUID controllerId,
                                            Predicate<Card> test) {
        ChooseOneEffect modal = SplitCards.splitModal(card);
        List<Integer> matching = new ArrayList<>();
        for (int modeIndex = 0; modeIndex < modal.options().size(); modeIndex++) {
            if (prepareModalCast(gameData, card, controllerId, modal, List.of(modeIndex), null, modal.choicesMax(),
                    false).filter(prepared -> test.test(prepared.card())).isPresent()) {
                matching.add(modeIndex);
            }
        }
        return matching;
    }

    /**
     * A runtime copy of {@code card} cast with the chosen modes, at most {@code maximumChoices} of them when that is
     * more than the card's own modal allows, by a cast that is {@code kicked} or not: their effects replace the modal,
     * their targets are declared, and a split half takes that half's characteristics. Empty when those modes can't be
     * chosen ({@code SpellCastingService.checkModalSelection}). {@code castFromOwnHand} says whether the cast is from
     * the owner's hand, where a split card with fuse may cast both halves; {@code null} infers it from whether
     * {@code card} is still in the caster's hand.
     */
    public Optional<PreparedModalCast> prepareModalCast(GameData gameData, Card card, UUID controllerId,
                                                        ChooseOneEffect modal, List<Integer> chosenModeIndices,
                                                        Boolean castFromOwnHand, int maximumChoices, boolean kicked) {
        int mostChoices = Math.max(maximumChoices, modal.choicesMax());
        ChooseOneEffect castModal = mostChoices == modal.choicesMax() ? modal : new ChooseOneEffect(
                modal.options(), modal.optional(), modal.choicesRequired(), mostChoices,
                modal.allModesWhenOptionalCostPaid(), modal.modesMayRepeat(), null,
                modal.modeCosts(), modal.modeBudget(), modal.choicesEqualModalXValue());
        OptionalInt modeEncoding = castModal.encodingOf(chosenModeIndices);
        if (modeEncoding.isEmpty()) {
            return Optional.empty();
        }

        Card runtimeCard = card.createRuntimeCopy();
        List<CardEffect> effects = new ArrayList<>(runtimeCard.getCastingCostsAndSpellEffects());
        if (castModal != modal) {
            int modalIndex = effects.indexOf(modal);
            if (modalIndex >= 0) {
                effects.set(modalIndex, castModal);
            }
        }
        additionalSpellCostService.extractAndRemove(gameData, controllerId, runtimeCard, effects, false);
        if (spellCastingService.checkModalSelection(gameData, controllerId, runtimeCard, effects,
                modeEncoding.getAsInt(), castFromOwnHand, kicked).isPresent()) {
            return Optional.empty();
        }
        int effectiveXValue = spellCastingService.prepareModalSpellCast(gameData, controllerId, runtimeCard, effects,
                modeEncoding.getAsInt(), castFromOwnHand, kicked);
        return Optional.of(new PreparedModalCast(runtimeCard, effects, effectiveXValue));
    }

    /**
     * Whether a free cast of {@code card} can pay its additional costs: it has none, or the caster could pay each now
     * (CR 601.2f, 601.2h). A cast path asks this before the card leaves its zone, so a cost that can't be paid is
     * refused rather than skipped.
     */
    public boolean preparedCastCostsPayable(GameData gameData, UUID playerId, Card card) {
        return preparedEffectsPayable(gameData, playerId, card, new ArrayList<>(card.getCastingCosts()));
    }

    /**
     * Whether the caster could pay now each of the additional costs among {@code effects}, a free cast's casting costs,
     * one after another (CR 118.3, 601.2h).
     */
    public boolean preparedEffectsPayable(GameData gameData, UUID playerId, Card card, List<CardEffect> effects) {
        List<CostEffect> costs = effects.stream().filter(CostEffect.class::isInstance).map(CostEffect.class::cast)
                .toList();
        if (costs.isEmpty()) {
            return true;
        }
        return costs.stream().allMatch(cost -> preparedCostPayable(gameData, playerId, card, cost));
    }

    /**
     * Whether a free cast can cast the modal {@code card} with its additional costs other than escalate: none of them
     * comes beside escalate, and the caster could pay each now (CR 118.3, 601.2h). A spree or tiered cost is judged by
     * the modes it would be paid for ({@link #legalNextModeIndices}), and an optional cost that chooses every mode is
     * the modes step's own answer. Teamwork, always optional, never keeps it from being cast.
     */
    private boolean modalCostsPayable(GameData gameData, UUID playerId, Card card, ChooseOneEffect modal,
                                      AdditionalSpellCostService.ExtractedCosts costs) {
        if (costs.hasEscalate()) {
            return false;
        }
        List<CardEffect> otherCosts = new ArrayList<>(card.getCastingCosts());
        otherCosts.removeIf(FreeCastChecks::isModePricedCost);
        otherCosts.remove(CastPayability.optionalAllModesCost(card));
        otherCosts.removeIf(TeamworkCost.class::isInstance);
        return preparedEffectsPayable(gameData, playerId, card, otherCosts);
    }

    /** Whether {@code effect} is an additional cost priced by the modes chosen: spree or tiered. */
    private static boolean isModePricedCost(CardEffect effect) {
        return effect instanceof SpreeAdditionalManaCost || effect instanceof TieredManaCost;
    }

    /**
     * The mana a spell's spree or tiered cost asks for the modes {@code modeIndices} (CR 702.172a, 702.183a): each
     * chosen spree mode's cost, or the chosen tier's; empty when it has neither.
     */
    public static String modeCostMana(List<? extends CardEffect> castingCosts, List<Integer> modeIndices) {
        StringBuilder mana = new StringBuilder();
        for (CardEffect cost : castingCosts) {
            switch (cost) {
                case SpreeAdditionalManaCost spree -> modeIndices.stream()
                        .filter(index -> index < spree.modeManaCosts().size())
                        .forEach(index -> mana.append(spree.modeManaCosts().get(index)));
                case TieredManaCost tiered -> modeIndices.stream()
                        .filter(index -> index < tiered.additionalManaCosts().size())
                        .forEach(index -> mana.append(tiered.additionalManaCosts().get(index)));
                default -> {
                }
            }
        }
        return mana.toString();
    }

    /**
     * Whether {@code modal}'s condition for more modes ("If this spell was kicked, choose any number instead") is met
     * as a free cast that announced {@code kicked} chooses them (CR 601.2b).
     */
    private boolean additionalModesAllowed(GameData gameData, UUID playerId, ChooseOneEffect modal, boolean kicked) {
        return modal.additionalModesCondition() != null && conditionEvaluationService.isMet(gameData,
                modal.additionalModesCondition(),
                ConditionContext.forCasting(playerId, kicked, false));
    }

    private boolean preparedCostPayable(GameData gameData, UUID playerId, Card card, CostEffect cost) {
        boolean handled = switch (cost) {
            case AnyOfCost anyOf -> !anyOf.isLifeOrMana();
            case BeholdAndExileCost ignored -> true;
            case DiscardCardTypeCost ignored -> true;
            case PayManaCost ignored -> true;
            case PayLifeCost ignored -> true;
            case PutCounterOnControlledCreatureCost ignored -> true;
            case TapMultiplePermanentsCost ignored -> true;
            case ForageCost ignored -> true;
            case ExileCardsFromGraveyardCost exile -> exile.form() == ExileCardsFromGraveyardCost.Form.EXACTLY;
            case ReturnPermanentToHandCost toHand -> !toHand.multiple();
            case SacrificePermanentCost sacrifice -> !sacrifice.optional()
                    && (!sacrifice.multiple() || sacrifice.allForm() || sacrifice.exactCount());
            default -> false;
        };
        if (!handled) {
            return false;
        }
        if (cost instanceof AnyOfCost anyOf) {
            return !castPayability.payableWays(gameData, playerId, card, anyOf).isEmpty();
        }
        return additionalSpellCostService.alternativeSatisfiable(gameData, playerId, card, cost, true);
    }

    /**
     * The most modes a free cast of an escalate spell may choose: one, plus one for each escalate
     * payment the caster can still make (CR 702.120a); for an entwine spell every mode when the caster
     * can pay entwine, else the number specified (CR 702.42a). The spell is cast from {@code zone},
     * not a hand, so every card in the caster's hand can be discarded.
     */
    private int maxEscalateModes(GameData gameData, UUID playerId, Card card,
                                 AdditionalSpellCostService.ExtractedCosts costs, ChooseOneEffect modal, Zone zone) {
        if (costs.escalateCost().kind() == EscalateCost.Kind.ENTWINE) {
            int allModes = modal.options().size();
            return allModes > modal.choicesRequired() && canPayEscalate(gameData, playerId, card, costs, allModes, zone)
                    ? allModes : modal.choicesRequired();
        }
        int choicesMax = modal.choicesMax();
        int modes = 1;
        while (modes < choicesMax && canPayEscalate(gameData, playerId, card, costs, modes + 1, zone)) {
            modes++;
        }
        return modes;
    }

    private boolean canPayEscalate(GameData gameData, UUID playerId, Card card,
                                   AdditionalSpellCostService.ExtractedCosts costs, int modes, Zone zone) {
        EscalateCost cost = costs.escalateCost();
        if (cost == null) {
            return false;
        }
        int payments = additionalSpellCostService.escalatePayments(card, cost, modes);
        if (cost.discards()) {
            return gameData.playerHands.getOrDefault(playerId, List.of()).size() >= payments;
        }
        if (cost.manaCost() != null) {
            return castPayability.additionalManaPayable(gameData, playerId, card, zone, "",
                    additionalSpellCostService.escalateManaSuffix(card, cost, modes));
        }
        return escalatePermanentCandidates(gameData, playerId, cost).size()
                >= cost.permanentsPerPayment() * payments;
    }

    private List<UUID> escalatePermanentCandidates(GameData gameData, UUID playerId, EscalateCost cost) {
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, cost.consumedPermanentFilter())
                        && (cost.sacrifices()
                        ? gameQueryService.canChooseToSacrificeForCosts(gameData, permanent)
                        : !permanent.isTapped() && !gameQueryService.cantBeChosen(gameData, permanent)))
                .map(Permanent::getId).toList();
    }

    private boolean needsCastTarget(Card card, List<CardEffect> spellEffects) {
        return EffectResolution.needsSpellCastTarget(spellEffects,
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())
                || EffectResolution.needsSpellTarget(spellEffects);
    }

    /**
     * Whether {@code card} cast as {@code face}, with the characteristics {@code characteristics} from {@code zone}, has a
     * legal mode or target: a split card's half is judged as the mode of the split card that casts it (CR 709.3a), else
     * {@link #hasLegalModeOrTarget(GameData, UUID, Card, Zone)} judges the face.
     */
    private boolean hasLegalModeOrTarget(GameData gameData, UUID playerId, Card card, SpellFace face,
                                         Card characteristics, Zone zone) {
        if (!SplitCards.isSplitCard(card) || face == SpellFace.CARD) {
            return hasLegalModeOrTarget(gameData, playerId, characteristics, zone);
        }
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (modal == null) {
            return hasLegalModeOrTarget(gameData, playerId, characteristics, zone);
        }
        int halfMode = face == SpellFace.FIRST_HALF ? 0 : 1;
        return legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(), 1, false,
                zone)
                .contains(halfMode);
    }

    /**
     * Whether the front face of the modal double-faced {@code card}, whose spell chooses its face by a mode
     * ({@link CastAnnouncer#selectsFace}), has a legal target when it needs one, cast from {@code zone} (CR 601.2c,
     * 712.8c): the mode naming the back face is no mode of that spell.
     */
    public boolean frontFaceHasLegalTargets(GameData gameData, UUID playerId, Card card, Zone zone) {
        ChooseOneEffect modal = (ChooseOneEffect) card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal).findFirst().orElseThrow();
        return !legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(),
                modal.choicesMax(), false, modeIndex -> modeIndex == 0, zone, "").isEmpty();
    }

    /**
     * Whether the modes of the modal {@code card}, cast from {@code zone} {@code kicked} or not, leave its caster a
     * legal choice: as many as {@code modal} requires, each with a legal target if it needs one, as the cast itself
     * offers them ({@link #legalNextModeIndices}, CR 601.2c, 700.2a); a split card's half only as itself. An escalate, entwine or other cost only adds modes
     * to such a choice, so it never makes one legal. {@code paidMana} is the mana the cast pays beside its modes' own.
     */
    public boolean hasLegalModes(GameData gameData, UUID playerId, Card card, ChooseOneEffect modal, boolean kicked,
                                 Zone zone, String paidMana) {
        if (modal.choicesRequired() == 0
                || modal.anyNumberWhenConditionMet() && additionalModesAllowed(gameData, playerId, modal, kicked)) {
            return true;
        }
        return completesModes(gameData, playerId, card, modal, List.of(), kicked, zone, paidMana);
    }

    /** Whether modes after the last of {@code chosen} complete it to a legal choice. */
    private boolean completesModes(GameData gameData, UUID playerId, Card card, ChooseOneEffect modal,
                                   List<Integer> chosen, boolean kicked, Zone zone, String paidMana) {
        int first = chosen.isEmpty() ? 0 : chosen.getLast() + (modal.modesMayRepeat() ? 0 : 1);
        for (int modeIndex = first; modeIndex < modal.options().size(); modeIndex++) {
            int next = modeIndex;
            // One mode at a time: the first legal choice is enough.
            if (!SplitCards.mayCastMode(card, next) || legalNextModeIndices(gameData, card, playerId, modal, chosen,
                    modal.choicesMax(), kicked, candidate -> candidate == next, zone, paidMana).isEmpty()) {
                continue;
            }
            List<Integer> longer = new ArrayList<>(chosen);
            longer.add(next);
            if (longer.size() >= modal.choicesRequired()
                    || completesModes(gameData, playerId, card, modal, longer, kicked, zone, paidMana)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether {@code card} has a mode it may be cast with, and a legal target for a spell that needs one, the graveyard
     * cards it must target among them.
     */
    private boolean hasLegalModeOrTarget(GameData gameData, UUID playerId, Card card, Zone zone) {
        List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        ChooseOneEffect modal = spellEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (modal != null) {
            // A modal double-faced card's front face is the first mode of the mode choosing its face (CR 712.8c).
            List<Integer> legal = legalNextModeIndices(gameData, card.createRuntimeCopy(), playerId, modal, List.of(),
                    modal.choicesMax(), false, zone);
            return CastAnnouncer.selectsFace(card) ? legal.contains(0) : !legal.isEmpty();
        }
        if (graveyardTargetGroups.refusal(gameData,
                SpellGraveyardTargets.of(card, playerId, spellEffects, 0, null)).isPresent()) {
            return false;
        }
        if (!needsCastTarget(card, spellEffects)) {
            return true;
        }
        return castTargetSupport.hasLegalTargets(gameData, card, spellEffects, playerId, 0, false,
                () -> castTargetSupport.firstSlotCandidates(gameData, card, spellEffects, playerId));
    }

    /**
     * Whether some spell {@code card}, in exile, may be cast as without paying its mana cost, its X 0 (CR 107.3b), has a legal
     * mode and the targets it needs, each of its faces judged alone (CR 709.3a, 712.8c, 716.3a).
     */
    public boolean someFaceHasLegalModeOrTarget(GameData gameData, UUID playerId, Card card) {
        return CastAnnouncer.facesWhere(card, face -> !face.hasType(CardType.LAND)).stream()
                .anyMatch(face -> hasLegalModeOrTarget(gameData, playerId, card, face,
                        CastAnnouncer.characteristics(card, face), Zone.EXILE));
    }

    /** A modal spell ready for the stack: its runtime card, chosen effects and X value. */
    public record PreparedModalCast(Card card, List<CardEffect> effects, int effectiveXValue) {
    }

    /** An instant, a sorcery or a nonland permanent card: a land card is played, not cast. */
    public static boolean isSpell(Card card) {
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            return true;
        }
        return card.getType().isPermanentType() && !card.hasType(CardType.LAND);
    }
}
