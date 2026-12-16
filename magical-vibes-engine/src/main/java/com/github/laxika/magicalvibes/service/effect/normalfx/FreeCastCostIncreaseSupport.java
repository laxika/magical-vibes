package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.mayfx.PayFreeCastCostIncreaseHandler;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * The cost-increase payment of a spell cast "without paying its mana cost" (CR 118.9) during a resolution: its total
 * cost is its cost increases (CR 601.2f). A cast for generic mana rather than its mana cost ("by paying {1}") pays
 * that mana the same way, its cost increases and reductions applied to it (CR 118.9d), the base read from the paused
 * cast ({@link PayFreeCastCostIncreaseEffect.PausedCast#baseGenericCost()}). The caster's mana pool pays them at once when it can. Otherwise, when the
 * mana the caster's untapped sources could make covers them, the cast pauses on a "you may" question with that mana
 * cost, during which the caster may activate mana abilities (CR 601.2g, 608.2g; the same window as every other
 * mid-resolution mana payment, {@code GameService.isMayCostManaPayment}); its answer is
 * {@link PayFreeCastCostIncreaseEffect}'s handler, which resumes or abandons the paused flow. When even that mana
 * can't cover them, the spell can't be cast.
 *
 * <p>A targeted spell's payment waits for its targets ({@link #payOrDefer}, {@link #askAfterTargets}), even one the
 * pool could make at once or one with nothing to pay until a targeting tax applies: its total cost is determined and
 * paid after they are chosen (CR 601.2c, 601.2f, 601.2h), its targeting taxes (Icefall Regent) included, so a mana
 * ability activated while it is asked can't keep a chosen target from being targeted. A total cost the caster can't
 * pay even then means the spell isn't cast, as if the payment were declined. A modal spell's waits for its mode the
 * same way: its flow asks once the mode is chosen, deferring to the target choice for a mode that
 * needs a target ({@link PayFreeCastCostIncreaseEffect.AfterModes}).
 */
@Component
public class FreeCastCostIncreaseSupport {

    /** What became of the payment. */
    public enum Payment {
        /** Paid from the pool (or there was nothing to pay): the cast goes on. */
        PAID,
        /** The cast paused on the payment question; the flow returns and its answer resumes it. */
        ASKED,
        /** Not payable even with mana abilities: the spell can't be cast. */
        UNPAYABLE,
        /** Payable, paid or asked once the targets are chosen ({@link #askAfterTargets}). */
        DEFERRED
    }

    private final CastingCostService castingCostService;
    private final PotentialManaService potentialManaService;
    @Autowired
    @Lazy
    private SpellCastingService spellCastingService;
    @Autowired
    @Lazy
    private PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private PermanentRemovalService permanentRemovalService;
    @Autowired
    @Lazy
    private GameQueryService gameQueryService;
    @Autowired
    @Lazy
    private CastingPermissionService castingPermissionService;
    @Autowired
    @Lazy
    private PayFreeCastCostIncreaseHandler payFreeCastCostIncreaseHandler;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    public FreeCastCostIncreaseSupport(CastingCostService castingCostService,
                                       PotentialManaService potentialManaService) {
        this.castingCostService = castingCostService;
        this.potentialManaService = potentialManaService;
    }

    /**
     * Pays {@code card}'s cost increases from the pool, or pauses the cast on the payment question.
     *
     * @param cardId the id the paused flow resumes by (the exile id for an exile cast)
     * @param paused the paused flow and what it needs to go on
     */
    public Payment payOrAsk(GameData gameData, UUID casterId, Card card, UUID cardId, Zone zone,
                            PayFreeCastCostIncreaseEffect.PausedCast paused) {
        int base = paused.baseGenericCost();
        if (spellCastingService.payFreeCastCostIncreases(gameData, casterId, card, zone, base)) {
            return Payment.PAID;
        }
        if (!payableWithManaAbilities(gameData, casterId, card, zone, base)) {
            return Payment.UNPAYABLE;
        }
        ask(gameData, casterId, card, cardId, zone, paused);
        return Payment.ASKED;
    }

    /**
     * For a targeted spell: when {@code card}'s total cost is more than {0}, or its targets could make it so (a
     * targeting tax such as Icefall Regent's), and the pool, or the pool and its caster's mana abilities, could cover
     * it without its targets' taxes, leaves the payment for its target choice's completion ({@link #askAfterTargets}),
     * as the total cost, those taxes included, is determined and paid only once the targets are chosen (CR 601.2c,
     * 601.2f, 601.2h). The card stays where it is until then, so the flow doesn't move it on
     * {@link Payment#DEFERRED}. A total cost of {0} no target can raise pays nothing ({@link Payment#PAID}).
     *
     * @param cardId the id of the card its target choice casts
     * @param origin the cast flow, answered as declined when the deferred payment isn't made
     */
    public Payment payOrDefer(GameData gameData, UUID casterId, Card card, UUID cardId, Zone zone,
                              PayFreeCastCostIncreaseEffect.PausedCast origin) {
        int base = origin.baseGenericCost();
        if (base + castingCostService.getCastCostModifier(gameData, casterId, card, 0, zone) <= 0
                && !castingCostService.mayIncreaseSpellCostForTargets(gameData, casterId, card)) {
            return Payment.PAID;
        }
        if (!payableWithManaAbilities(gameData, casterId, card, zone, base)) {
            return Payment.UNPAYABLE;
        }
        gameData.freeCastCostIncreasesAfterTargets.put(cardId,
                new PayFreeCastCostIncreaseEffect.Deferred(zone, origin));
        return Payment.DEFERRED;
    }

    /**
     * Completing the target choice of a spell whose payment {@link #payOrDefer} deferred: pays its total cost, the
     * targeting taxes of {@code targetIds} included (CR 601.2f), from the pool and moves the card out of its zone, or
     * pauses the cast on the payment question, during which mana abilities may be activated (CR 601.2g). Its answer
     * completes {@code targetChoice} again with {@code chosenId}. A total cost not payable even with mana abilities
     * answers the cast flow as declined: the spell isn't cast (CR 601.2h).
     *
     * @param card      the spell whose cost increases are paid
     * @param cardId    the id of the card the target choice casts
     * @param targetIds every target chosen
     * @return whether the cast paused on the question or was abandoned
     */
    public boolean askAfterTargets(GameData gameData, UUID casterId, Card card, UUID cardId,
                                   PermanentChoiceContext targetChoice, UUID chosenId, List<UUID> targetIds) {
        return payOrAskDeferred(gameData, casterId, card, cardId, targetIds,
                origin -> new PayFreeCastCostIncreaseEffect.AfterTargets(origin, targetChoice, chosenId,
                        targetIds));
    }

    /** Whether the cast of the card with id {@code cardId} still waits for its targets to pay ({@link #payOrDefer}). */
    public boolean paysAfterTargets(GameData gameData, UUID cardId) {
        return gameData.freeCastCostIncreasesAfterTargets.containsKey(cardId);
    }

    /**
     * As {@link #askAfterTargets}, for a prepared spell whose target choice left the payment for its graveyard card
     * targets, chosen after its other targets: every target is chosen before the total cost is paid (CR 601.2c,
     * 601.2h). Its answer goes on with {@code entry}'s cast ({@link PayFreeCastCostIncreaseEffect.AfterGraveyardTargets}).
     *
     * @return whether the cast paused on the question or was abandoned
     */
    public boolean askAfterGraveyardTargets(GameData gameData, StackEntry entry) {
        Card card = entry.isCastWithAdventure() ? entry.getCard().getBackFaceCard() : entry.getCard();
        List<UUID> targetIds = new ArrayList<>(entry.getTargetIds() == null ? List.of() : entry.getTargetIds());
        if (entry.getTargetId() != null && !targetIds.contains(entry.getTargetId())) {
            targetIds.add(entry.getTargetId());
        }
        return payOrAskDeferred(gameData, entry.getControllerId(), card, entry.getCard().getId(), targetIds,
                origin -> new PayFreeCastCostIncreaseEffect.AfterGraveyardTargets(origin, entry, targetIds));
    }

    private boolean payOrAskDeferred(GameData gameData, UUID casterId, Card card, UUID cardId, List<UUID> targetIds,
                                     Function<PayFreeCastCostIncreaseEffect.PausedCast,
                                             PayFreeCastCostIncreaseEffect.PausedCast> pausedAfterTargets) {
        PayFreeCastCostIncreaseEffect.Deferred deferred = gameData.freeCastCostIncreasesAfterTargets.remove(cardId);
        if (deferred == null) {
            return false;
        }
        int base = deferred.origin().baseGenericCost();
        if (spellCastingService.payFreeCastCostIncreases(gameData, casterId, card, deferred.zone(), base,
                targetIds)) {
            leaveZone(gameData, cardId, deferred.zone(), deferred.origin());
            return false;
        }
        PayFreeCastCostIncreaseEffect.PausedCast paused = pausedAfterTargets.apply(deferred.origin());
        if (!payableWithManaAbilities(gameData, casterId, card, deferred.zone(), base, targetIds)) {
            payFreeCastCostIncreaseHandler.abandonUnpayable(gameData, casterId,
                    payment(gameData, casterId, card, cardId, deferred.zone(), paused));
            return true;
        }
        ask(gameData, casterId, card, cardId, deferred.zone(), paused);
        return true;
    }

    /**
     * Asks for the mana of the graveyard cast {@code gct}, prepared as {@code entry} with all its targets chosen, when
     * its caster's pool doesn't cover it: a "you may" question with that mana as its cost, during which mana abilities
     * may be activated before the total cost is paid (CR 601.2g, 601.2h). Its answer goes on with {@code entry}'s cast
     * ({@link PayFreeCastCostIncreaseEffect.GraveyardCastMana}). Nothing is asked when even the mana the caster's
     * untapped sources could make doesn't cover it, paid as the payment may pay it: its black mana with life (K'rrik,
     * Son of Yawgmoth), and mana of any type with a permission to spend it so (North Star, CR 118.14), as a hand cast's
     * payability check reads them.
     *
     * @return whether the cast paused on the question
     */
    public boolean askGraveyardCastMana(GameData gameData, StackEntry entry,
                                        PermanentChoiceContext.GraveyardCastSpellTarget gct) {
        Card spellCard = gct.castWithAdventure() ? gct.cardToCast().getBackFaceCard() : gct.cardToCast();
        ManaCost cost = graveyardCastManaCost(gameData, gct, spellCard);
        boolean anyManaType = gct.anyManaType()
                || castingPermissionService.canSpendAnyManaTypeToCast(gameData, gct.controllerId(), spellCard);
        ManaPaidFor.Spell spell = freeCast(gameData, gct.controllerId(), spellCard,
                gameData.freeCastKickedIds.contains(gct.cardToCast().getId()), gct.xValue(), Zone.GRAVEYARD);
        if (!manaPayableWithManaAbilities(gameData, gct.controllerId(), spell, cost,
                AnyManaSpending.of(anyManaType, false))
                && !(gameQueryService.canPayBlackManaWithLife(gameData, gct.controllerId())
                && manaPayableWithManaAbilities(gameData, gct.controllerId(), spell,
                cost.withBlackManaAsPhyrexian()))) {
            return false;
        }
        String manaCost = cost.toManaCostString();
        UUID cardId = gct.cardToCast().getId();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(spellCard, gct.controllerId(),
                List.of(new PayFreeCastCostIncreaseEffect(cardId, Zone.GRAVEYARD,
                        new PayFreeCastCostIncreaseEffect.GraveyardCastMana(entry))),
                GameText.builder()
                        .text("Pay " + manaCost + " to cast ")
                        .ref(FaceDownVisibility.ref(gameData, spellCard))
                        .text("?")
                        .build(), cardId, manaCost));
        if (!gameData.interaction.isAwaitingInput()) {
            playerInputService.processNextMayAbility(gameData);
        }
        return true;
    }

    /**
     * The mana a graveyard cast pays, as one total (CR 601.2f): its mana cost with X as announced, the mana of the
     * permanent's alternative cost it named instead ({@link FreeCastCostAnnouncementSupport#asksAlternativeCost}), or the
     * generic mana it is cast for instead (CR 118.9), with a chosen tier's or kicker's cost, plus its cost increases and
     * less its reductions.
     */
    private ManaCost graveyardCastManaCost(GameData gameData, PermanentChoiceContext.GraveyardCastSpellTarget gct,
                                           Card spellCard) {
        ManaCost printed = gameData.manaCostOf(spellCard);
        String alternative = FreeCastCostAnnouncementSupport.announcesAlternativeCost(gameData,
                gct.cardToCast().getId())
                ? castingCostService.manaPaymentAlternativeManaCost(gameData, gct.controllerId(), spellCard,
                Zone.GRAVEYARD, FreeCastCostAnnouncementSupport.announcedAlternativeCostId(gameData,
                        gct.cardToCast().getId()))
                : null;
        String base = gct.withoutPayingManaCost() ? "{" + gct.baseGenericCost() + "}"
                : alternative != null ? (alternative.isEmpty() ? "{0}" : alternative)
                : printed == null ? "{0}" : printed.toManaCostString().replace("{X}", "{" + gct.xValue() + "}");
        ManaCost cost = new ManaCost(base + (gct.tieredManaCost() == null ? "" : gct.tieredManaCost()));
        int modifier = castingCostService.getCastCostModifier(gameData, gct.controllerId(), spellCard, gct.xValue(),
                Zone.GRAVEYARD);
        return modifier >= 0 ? cost.increasedBy(new ManaCost("{" + modifier + "}"))
                : cost.reducedBy(new ManaCost("{" + -modifier + "}"));
    }

    /**
     * Moves a card whose payment was made out of the zone its flow left it in, as casting it does (CR 601.2a): its
     * hand, graveyard or library, or exile for a searched card; a face being cast (a modal double-faced card's back
     * face, an Adventure) moves the card it is a face of. An exile cast's target choice moves the card itself, and a
     * searched or revealed card is already out of every zone.
     */
    public void leaveZone(GameData gameData, UUID cardId, Zone zone, PayFreeCastCostIncreaseEffect.PausedCast origin) {
        if (origin instanceof PayFreeCastCostIncreaseEffect.ExileCast
                || origin instanceof PayFreeCastCostIncreaseEffect.QueueCast) {
            return;
        }
        UUID physicalId = origin instanceof PayFreeCastCostIncreaseEffect.LibraryCast library
                && library.physicalCard() != null ? library.physicalCard().getId() : cardId;
        switch (zone) {
            case HAND -> gameData.playerHands.values().forEach(hand -> hand.removeIf(c -> c.getId().equals(physicalId)));
            case GRAVEYARD -> permanentRemovalService.removeCardFromGraveyardById(gameData, physicalId);
            case LIBRARY -> gameData.playerDecks.values()
                    .forEach(deck -> deck.removeIf(c -> c.getId().equals(physicalId)));
            case EXILE -> gameData.removeFromExile(physicalId);
            default -> {
            }
        }
    }

    private void ask(GameData gameData, UUID casterId, Card card, UUID cardId, Zone zone,
                     PayFreeCastCostIncreaseEffect.PausedCast paused) {
        gameData.pendingMayAbilities.addFirst(payment(gameData, casterId, card, cardId, zone, paused));
        if (!gameData.interaction.isAwaitingInput()) {
            playerInputService.processNextMayAbility(gameData);
        }
    }

    /** The payment question of {@code paused}: its total cost, its chosen targets' taxes included (CR 601.2f). */
    private PendingMayAbility payment(GameData gameData, UUID casterId, Card card, UUID cardId, Zone zone,
                                      PayFreeCastCostIncreaseEffect.PausedCast paused) {
        int base = paused.baseGenericCost();
        String cost = "{" + totalCost(gameData, casterId, card, zone, base, paused.targetIds()) + "}";
        return new PendingMayAbility(card, casterId,
                List.of(new PayFreeCastCostIncreaseEffect(cardId, zone, paused)),
                GameText.builder()
                        .text("Pay " + cost + " to cast ")
                        .ref(FaceDownVisibility.ref(gameData, card))
                        .text(base > 0 ? "?" : " (its cost increase)?")
                        .build(), cardId, cost);
    }

    /**
     * Whether the pool, or the pool and the mana the caster's untapped sources could make, covers the spell's cost
     * increases (nothing to pay counts as covered).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone) {
        return payableWithManaAbilities(gameData, casterId, card, zone, 0);
    }

    /**
     * As {@link #payableWithManaAbilities(GameData, UUID, Card, Zone)}, for a spell cast for {@code baseGenericCost}
     * generic mana rather than its mana cost (CR 118.9): that mana with its cost increases, less its reductions
     * (CR 601.2f, 118.9d).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone,
                                            int baseGenericCost) {
        return payableWithManaAbilities(gameData, casterId, card, zone, baseGenericCost, List.of());
    }

    /**
     * As {@link #payableWithManaAbilities(GameData, UUID, Card, Zone, int)}, for a spell whose targets
     * {@code targetIds} are chosen, their targeting cost changes included (CR 601.2f).
     */
    public boolean payableWithManaAbilities(GameData gameData, UUID casterId, Card card, Zone zone,
                                            int baseGenericCost, List<UUID> targetIds) {
        if (spellCastingService.canPayFreeCastCostIncreases(gameData, casterId, card, zone, baseGenericCost,
                targetIds)) {
            return true;
        }
        int total = totalCost(gameData, casterId, card, zone, baseGenericCost, targetIds);
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, casterId);
        return new ManaCost("{0}").canPay(potential, spellContext(gameData, casterId, potential,
                freeCast(gameData, casterId, card, false, 0, zone)), 0, total);
    }

    /**
     * The generic mana a free cast's total cost is (CR 601.2f, 118.9d): {@code baseGenericCost} with the spell's cost
     * increases, less its reductions, those of its chosen targets {@code targetIds} included.
     */
    private int totalCost(GameData gameData, UUID casterId, Card card, Zone zone, int baseGenericCost,
                          List<UUID> targetIds) {
        return baseGenericCost + castingCostService.getCastCostModifier(gameData, casterId, card, 0, zone)
                + (targetIds.isEmpty() ? 0
                : castingCostService.getTargetingSpellCostModifier(gameData, casterId, card, null, targetIds));
    }

    /**
     * Whether the caster can pay {@code cost}, mana for {@code spell}, the spell they are casting (a kicker's, a
     * mode's), from the pool or with the mana their untapped sources could make while it is asked (CR 601.2g).
     */
    public boolean manaPayableWithManaAbilities(GameData gameData, UUID casterId, ManaPaidFor.Spell spell,
                                                ManaCost cost) {
        return manaPayableWithManaAbilities(gameData, casterId, spell, cost, AnyManaSpending.NONE);
    }

    /**
     * As {@link #manaPayableWithManaAbilities(GameData, UUID, ManaPaidFor.Spell, ManaCost)}, with the mana spent as
     * {@code spending} lets it ("mana of any type can be spent", CR 118.14).
     */
    public boolean manaPayableWithManaAbilities(GameData gameData, UUID casterId, ManaPaidFor.Spell spell,
                                                ManaCost cost, AnyManaSpending spending) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        if (pool != null && cost.canPayWithSpending(pool, spellContext(gameData, casterId, pool, spell), 0,
                spending)) {
            return true;
        }
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, casterId);
        return cost.canPayWithSpending(potential, spellContext(gameData, casterId, potential, spell), 0, spending);
    }

    /**
     * The greatest X for which the caster can pay {@code cost}, mana with {X} for {@code spell}, the spell they are
     * casting (a kicker with {X}), from the pool or with the mana their untapped sources could make (CR 601.2g);
     * below 0 when not even X = 0 can be paid.
     */
    public int maxXPayableWithManaAbilities(GameData gameData, UUID casterId, ManaPaidFor.Spell spell,
                                            ManaCost cost) {
        ManaPool pool = gameData.playerManaPools.get(casterId);
        int fromPool = pool == null ? -1 : maxXPayable(cost, pool, spellContext(gameData, casterId, pool, spell));
        ManaPool potential = potentialManaService.buildManaWindowPool(gameData, casterId);
        return Math.max(fromPool, maxXPayable(cost, potential, spellContext(gameData, casterId, potential, spell)));
    }

    private static int maxXPayable(ManaCost cost, ManaPool pool, ManaSpendContext context) {
        return cost.canPay(pool, context, 0) ? cost.calculateMaxX(pool, context, 0) : -1;
    }

    /**
     * {@code casterId}'s free cast of {@code card} (the face or half being cast) from {@code zone}, kicked or not,
     * with {@code xValue} announced for its X, as restricted mana judges a payment for it: from the zone of a cast in
     * progress when one is recorded ({@link ManaSpendRules#castFacts}).
     */
    public static ManaPaidFor.Spell freeCast(GameData gameData, UUID casterId, Card card, boolean kicked, int xValue,
                                             Zone zone) {
        return ManaPaidFor.Spell.of(card, kicked, xValue).withCast(ManaSpendRules.castFacts(gameData, casterId, zone));
    }

    /** {@code casterId}'s payment from {@code pool} for {@code spell}. */
    private ManaSpendContext spellContext(GameData gameData, UUID casterId, ManaPool pool, ManaPaidFor.Spell spell) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, casterId, pool, spell);
    }
}
