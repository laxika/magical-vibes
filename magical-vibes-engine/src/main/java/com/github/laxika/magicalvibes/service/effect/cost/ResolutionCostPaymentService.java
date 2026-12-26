package com.github.laxika.magicalvibes.service.effect.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.FlipCoinsCost;
import com.github.laxika.magicalvibes.model.effect.GainControlOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.OpponentCreatesTokensCost;
import com.github.laxika.magicalvibes.model.effect.OpponentGainsLifeCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.service.effect.normalfx.CoinFlipCostSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CoinFlipService;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardToHandCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.AllOfCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.UnlessAnswer;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DepartPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SourceControllerDrawsCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SpellDeparture;
import com.github.laxika.magicalvibes.service.effect.normalfx.StepDepartureSupport;
import com.github.laxika.magicalvibes.service.cost.CostPurpose;
import com.github.laxika.magicalvibes.service.cost.TapMultiplePermanentsCostHandler;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageFromSourceCost;
import com.github.laxika.magicalvibes.service.cost.CostContext;
import com.github.laxika.magicalvibes.service.cost.CostHandler;
import com.github.laxika.magicalvibes.service.cost.RemoveCounterFromControlledPermanentCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.cost.PayLifeCostHandler;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.GetPoisonCountersCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PayXManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.service.input.choice.PutOnLibraryContinuation;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeForColorlessManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.MayTapLandsYouDontControlForSpellsEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.ability.ActivationSources;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.cost.WaterbendCostHandler;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlayerInteractionSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import java.util.stream.Collectors;

/**
 * Pays a cost a resolving spell or ability asks a player for: "[do something]" in an "if you do / unless" construction
 * is a cost paid as the effect resolves (CR 118.12, 118.12a), by its controller or by any other player the text names.
 * A caller asks {@link #couldPossiblyPay} whether to ask the payer at all (no question only when they have no way at
 * all to pay), or {@link #canPay} (CR 118.3: a cost can't be paid without the resources to pay it fully) and, once the
 * payer chose to pay, {@link #pay}. Each cost type is paid through the action every other payment of it uses, so the
 * events and replacements of that action apply:
 * <ul>
 *   <li>{@link PayManaCost}: from the payer's pool, judged against the mana they could still make (they may activate
 *   mana abilities while asked, CR 605.3a), {B} paid with 2 life under K'rrik, Son of Yawgmoth when the mana falls
 *   short; mana paid for a permanent or spell another player controls is a tax paid to them
 *   ({@link ActionEvents#taxPaid}, the event the cast and activation taxes raise). Its {@code manaCost} must be the
 *   cost as it is paid now (no reduction, increase or source cost left to read); {@code announcedX} lets mana spendable
 *   only on {X} pay it, and {@code lifeAmount} is paid with it.</li>
 *   <li>{@link PayXManaCost}: the X chosen by its caller first (CR 107.3f), then {@link #paidWith} that X paid as
 *   {@link PayManaCost}; {@link #couldPossiblyPay} asks whether X = 1 might be paid within its limit, and
 *   {@link #mostXPayable} bounds the question.</li>
 *   <li>{@link PayLifeCost}: its {@code PayLifeCostHandler}, losing that life (CR 119.4) only while the payer can lose
 *   life (CR 119.8), recorded as the entry's {@code PAY_LIFE} step, with the Lich's Duel Mastery question asked
 *   first.</li>
 *   <li>{@link DiscardCardTypeCost}: the shared discard prompt, so madness and "whenever a player discards" see it;
 *   caused by the source's controller's ability when the payer is another player (CR 701.9); paid as a cost
 *   ({@link GameData#discardPaidAsCost}), so Library of Leng's "if an effect causes you to discard" doesn't apply.
 *   {@link DiscardRandomCardCost}: its {@code CostHandler}, which discards the cards as one event, caused and
 *   untouched by Library of Leng the same way. Neither is payable to an opponent's spell or ability that can't cause
 *   the payer to discard (Tamiyo, Collector of Tales' ruling).</li>
 *   <li>{@link SacrificePermanentCost} of one permanent: the shared sacrifice choice, through the sacrifice action (sacrifice triggers,
 *   death replacements); the one permanent that could be sacrificed is sacrificed unasked (CR 608.2d), unless its
 *   move to the graveyard has a death replacement question, which its pick's completion asks first (CR 616.1). The
 *   permanent is recorded on the entry as it was ("this way", CR 608.2h).</li>
 *   <li>{@link SacrificePermanentCost} of several permanents: exactly that many chosen permanents, sacrificed together with their
 *   death replacements asked first (CR 616.1); when only that many could be sacrificed and none has a death
 *   replacement question, they are sacrificed together unasked (CR 608.2d).</li>
 *   <li>{@link DiscardHandCost}: its {@code CostHandler}, one discard event, caused like the other discards
 *   (CR 118.12a); payable with an empty hand, but not under that lock.</li>
 *   <li>{@link PutCounterOnControlledCreatureCost#blight} with a fixed count: the payer puts the -1/-1 counters on one
 *   creature they control that can get them (CR 701.68a, 701.68b), through the counter action and its replacements,
 *   on the resolving entry.</li>
 *   <li>{@link CollectEvidenceCost} (plain "collect evidence N"): the graveyard choice with its minimum mana value and
 *   the evidence-collected event (CR 701.59a, 701.59b).</li>
 *   <li>{@link ExileCardsFromGraveyardCost#all()}: every card of the payer's graveyard exiled, its exile events included; payable with
 *   an empty graveyard.</li>
 *   <li>{@link GetPoisonCountersCost}: the poison-counter action, payable only while the payer can get poison
 *   counters.</li>
 *   <li>{@link DamageFromSourceCost} with a fixed amount: the resolving entry deals the damage (CR 608.2h), through the
 *   damage event and its preventions; paid whether or not it is prevented (CR 118.12).</li>
 *   <li>{@link WaterbendCost} with a fixed amount: the waterbend payment, the payer choosing which artifacts and
 *   creatures to tap (CR 701.67a); the mana part is a tax like any other mana.</li>
 *   <li>{@link SacrificeSelfCost}: the resolving entry's source permanent, while it is still that object (CR 400.7)
 *   under the payer's control, through the sacrifice action with its death replacements asked first (CR 616.1).</li>
 *   <li>{@link ExileCardsFromGraveyardCost}: exactly that many matching cards of the payer's graveyard, chosen one at
 *   a time when more are there, unasked when only that many are; the exile events and the {@code EXILE} step.</li>
 *   <li>{@link TapMultiplePermanentsCost} with a fixed count: untapped matching permanents that can become tapped, the
 *   source left out when the cost says so (CR 118.3), picked one at a time, all of them unasked when only that many
 *   are there.</li>
 *   <li>{@link ExileCardsCost}: the cards its subject names where they are expected to be, exiled and recorded as the
 *   entry's {@code EXILE} step; a card that left can't be exiled, so the cost can't be paid. The resolving spell's own card
 *   ({@code Subjects.sourceObjectCard()}: "exile this spell") is exiled from the stack and keeps resolving
 *   (CR 608.2m); a copy has no card, so it can't pay.</li>
 *   <li>{@link AnyOfCost}: payable while any alternative is ({@link #canPay}); its caller asks which
 *   one and pays that.</li>
 *   <li>{@link AllOfCost}: payable while every part is; its caller checks {@link #canPayNow} and pays one part at a
 *   time (CR 601.2h).</li>
 *   <li>{@link SourceControllerDrawsCost}: the source's controller draws (the draw action, its replacements); payable
 *   unless a "can't draw" restriction stops them (CR 608.2d, 121.3; an empty library doesn't).</li>
 *   <li>{@link ReturnPermanentToHandCost}: a matching permanent the payer controls (any player's when the cost says
 *   so), judged by its current characteristics from the entry's source ("another"), chosen and returned to its
 *   owner's hand.</li>
 *   <li>{@link PutCardFromHandOnTopOfLibraryCost}: a card the payer chooses from their hand, put on top of their
 *   library; payable while their hand isn't empty.</li>
 *   <li>{@link LandDropCost} ({D}), {@link MillControllerCost} and {@link ExileTopCardOfLibraryCost}: their
 *   {@code CostHandler}s, as a cast or activation pays them.</li>
 *   <li>{@link SacrificeCreaturesWithTotalPowerCost}: any number of the payer's creatures they could sacrifice, whose
 *   total power reaches the amount, chosen together and sacrificed together with their death replacements asked
 *   first (CR 616.1).</li>
 *   <li>The cumulative upkeep costs (CR 702.24a: each choice made once for each age counter, all or none paid):
 *   {@link FlipCoinsCost} (the coin-flip action, its win and loss events, inside the Krark's Thumb window of the
 *   answer); {@link OpponentCreatesTokensCost} (the opponent creates the tokens through the token action);
 *   {@link PutCounterOnOpponentCreatureCost} (one creature an opponent controls chosen for each counter, the same one
 *   again allowed, through the counter action); {@link DrawCardsCost} (the draw action, payable unless the payer
 *   can't draw; a replaced draw still pays it, Psychic Vortex's ruling); {@link ExileTopCardOfLibraryCost} (while
 *   the library has that many cards); {@link PutCardsFromGraveyardOnBottomOfLibraryCost#fromSingleGraveyard} (each payment's cards
 *   chosen from one graveyard, Jötun Grunt's ruling); {@link OpponentGainsLifeCost} (the life-gain action, payable
 *   while the opponent can gain life); {@link GainControlOfPermanentsCost} (a different matching permanent the payer
 *   doesn't control for each counter, Herald of Leshrac's ruling, chosen one at a time).</li>
 * </ul>
 * A sacrifice is offered only the permanents the payer could sacrifice for that effect (CR 608.2d, 701.21a): none while
 * an effect of an opponent can't make them sacrifice (Sigarda, Host of Herons: "you can't take that option"), never one
 * that can't be sacrificed or chosen, nor a creature token the asking triggered ability can't make its controller
 * sacrifice (The Master, Multiplied).
 *
 * <p>A ransom paid together after everyone answered ({@code UnlessPaysEffect.payingTogether()}, CR 101.4) is chosen
 * first ({@link #choose}: the permanents or cards picked, {@link #completePick}) and paid once the last player answered
 * ({@link #payTogether}: one sacrifice, tap, damage, draw or discard step for every choice).
 * A payment with a choice ({@link Outcome#ASKING}) is finished by that prompt's completion, which ends through its own
 * epilogue and resumes the asking resolution ({@link #completePermanentChoice}, {@link #completeMultiPermanentChoice},
 * the evidence and discard completions); a life payment that a Lich's Duel Mastery sacrifice would follow asks that
 * sacrifice's death replacements first (CR 616.1) and completes the answer again once chosen.
 */
@Component
public class ResolutionCostPaymentService {

    /** How a {@link #pay} call ended. */
    public enum Outcome {
        /** The cost is paid in full. */
        PAID,
        /** The payer couldn't pay it in full; nothing was paid (CR 118.3). */
        NOT_PAID,
        /** A prompt (the card to discard, the permanent to sacrifice, a death replacement) finishes the payment. */
        ASKING
    }

    /**
     * Who and what a payment is for.
     *
     * @param sourceCard      the card whose effect asks for the payment, for log lines and prompts
     * @param sourceControllerId the controller of that effect: mana another player pays is a tax paid to them, and a
     *                        discard they make another player make is caused by an opponent
     * @param answering       the answer this payment completes, asked again after a death replacement question, or
     *                        {@code null} when the payment isn't an answer to a "may" prompt
     * @param entry           the resolving entry that asks for the payment: the dealer of a damage cost (CR 608.2h)
     *                        and the entry a blight's counters are put through, or {@code null}
     * @param replay          the answer this payment completes when it isn't a "may" answer (an X chosen while
     *                        paying), completed again after a death replacement question, or {@code null}
     */
    public record Payment(Card sourceCard, UUID sourceControllerId, PendingMayAbility answering, StackEntry entry,
                          GameData.DeathReplacementChoiceReplay replay) {

        public Payment(Card sourceCard, UUID sourceControllerId, PendingMayAbility answering, StackEntry entry) {
            this(sourceCard, sourceControllerId, answering, entry, null);
        }

        public Payment(Card sourceCard, UUID sourceControllerId, PendingMayAbility answering) {
            this(sourceCard, sourceControllerId, answering, null, null);
        }

        /** The answer {@code payer} completes again after a death replacement question, or {@code null} for none. */
        GameData.DeathReplacementChoiceReplay answerReplay(Player payer) {
            return answering != null ? new GameData.MayAnswerReplay(payer, answering, true) : replay;
        }
    }

    /**
     * How a {@link #choose} call ended: {@link Outcome#PAID} when the choice is made ({@code objectIds} the permanents
     * or cards chosen, none for a payment with nothing to pick), {@link Outcome#ASKING} while a pick finishes it
     * ({@link #completePick}), {@link Outcome#NOT_PAID} when the payer couldn't pay (CR 118.3).
     */
    public record Choice(Outcome outcome, List<UUID> objectIds) {

        public Choice {
            objectIds = List.copyOf(objectIds);
        }

        static Choice chosen(List<UUID> objectIds) {
            return new Choice(Outcome.PAID, objectIds);
        }
    }

    /** The plain "collect evidence" a ransom asks for; its completion needs no minimum, the choice checked it. */
    private static final CollectEvidenceCost PLAIN_EVIDENCE = new CollectEvidenceCost(0);

    private final GameQueryService gameQueryService;
    private final LifeSupport lifeSupport;
    @Autowired
    @Lazy
    private DrawService drawService;
    @Autowired
    @Lazy
    private PotentialManaService potentialManaService;
    @Autowired
    @Lazy
    private PermanentChoiceHandlerService permanentChoiceHandlerService;
    @Autowired
    @Lazy
    private PredicateEvaluationService predicateEvaluationService;
    /** The handlers that pay the costs that have one. */
    @Autowired
    @Lazy
    private CostHandlerRegistry costHandlerRegistry;
    @Autowired
    @Lazy
    private PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private PlayerInteractionSupport playerInteractionSupport;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    @Autowired
    @Lazy
    private PermanentCounterSupport permanentCounterSupport;
    @Autowired
    @Lazy
    private CounterPaymentSupport counterPaymentSupport;
    @Autowired
    @Lazy
    private DestructionSupport destructionSupport;
    @Autowired
    @Lazy
    private PermanentRemovalService permanentRemovalService;
    @Autowired
    @Lazy
    private ExileService exileService;
    @Autowired
    @Lazy
    private DamageSupport damageSupport;
    @Autowired
    @Lazy
    private GameOutcomeService gameOutcomeService;
    @Autowired
    @Lazy
    private GameLogService gameLogService;
    @Autowired
    @Lazy
    private AbilityActivationService abilityActivationService;
    @Autowired
    @Lazy
    private ActivationSources activationSources;
    @Autowired
    @Lazy
    private GraveyardReturnSupport graveyardReturnSupport;
    @Autowired
    @Lazy
    private SubjectResolutionService subjectResolutionService;
    @Autowired
    @Lazy
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Autowired
    @Lazy
    private CoinFlipCostSupport coinFlipCostSupport;
    @Autowired
    @Lazy
    private CoinFlipService coinFlipService;

    @Autowired
    public ResolutionCostPaymentService(GameQueryService gameQueryService, LifeSupport lifeSupport) {
        this.gameQueryService = gameQueryService;
        this.lifeSupport = lifeSupport;
    }

    /**
     * A service built outside Spring, paying the costs that have a handler through {@code costHandlerRegistry} (the
     * application's, or one a test builds).
     */
    public ResolutionCostPaymentService(GameQueryService gameQueryService, LifeSupport lifeSupport,
                                        CostHandlerRegistry costHandlerRegistry) {
        this(gameQueryService, lifeSupport);
        this.costHandlerRegistry = costHandlerRegistry;
    }

    /**
     * Whether "[a player] has you draw [N] cards" can be chosen for {@code entry}: its controller could draw all of them
     * after the {@code committedDraws} draws already chosen for them but not yet made. Drawing is impossible only under a
     * "can't draw" restriction, never for an empty library (CR 608.2d, 121.3).
     */
    public boolean canSourceControllerDraw(GameData gameData, StackEntry entry, SourceControllerDrawsCost draw,
                                           int committedDraws) {
        return entry.getControllerId() == null
                || !drawService.isDrawPrevented(gameData, entry.getControllerId(), committedDraws + draw.count() - 1);
    }

    /**
     * Whether {@code payerId} could pay {@code cost}, asked for by {@code sourceCard}'s effect, in full now (CR 118.3).
     *
     * @throws IllegalArgumentException for a cost type with no resolution-time payment yet
     */
    public boolean canPay(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard) {
        return canPay(gameData, payerId, cost, sourceCard, null);
    }

    /**
     * {@link #canPay(GameData, UUID, CostEffect, Card)} for the payment {@code entry} asks for as it resolves: the
     * costs about its source ({@link SacrificeSelfCost}, a tap leaving the source out), its cards
     * ({@link ExileCardsCost}) or a filter judged from its source need it.
     */
    public boolean canPay(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard, StackEntry entry) {
        return switch (cost) {
            case PayManaCost mana -> lifeForMana(gameData, payerId, mana, true) >= 0;
            case PayXManaCost xCost -> maximumX(xCost) >= 1
                    && lifeForMana(gameData, payerId, paidWith(xCost, 1), true) >= 0;
            case PayLifeCost life -> handlerCanPay(gameData, payerId, life, sourceCard, entry);
            case DiscardCardTypeCost discard -> handlerCanPay(gameData, payerId, discard, sourceCard, entry);
            case DiscardRandomCardCost discard -> handlerCanPay(gameData, payerId, discard, sourceCard, entry);
            case SacrificePermanentCost sacrifice -> handlerCanPay(gameData, payerId, sacrifice, sourceCard, entry);
            case DiscardHandCost discard -> handlerCanPay(gameData, payerId, discard, sourceCard, entry);
            case PutCounterOnControlledCreatureCost blight -> handlerCanPay(gameData, payerId, blight, sourceCard, entry);
            case CollectEvidenceCost evidence -> requirePlainEvidence(evidence)
                    && handlerCanPay(gameData, payerId, evidence, sourceCard, entry);
            case ExileCardsFromGraveyardCost exile when exile.allForm() -> true;
            case GetPoisonCountersCost ignored -> gameQueryService.canPlayerGetPoisonCounters(gameData, payerId);
            case DamageFromSourceCost ignored -> true;
            case WaterbendCost waterbend -> waterbendTaps(gameData, payerId, waterbend, sourceCard).isPresent();
            case SacrificeSelfCost self -> handlerCanPay(gameData, payerId, self, sourceCard, entry);
            case ExileCardsFromGraveyardCost exile -> handlerCanPay(gameData, payerId, exile, sourceCard, entry);
            case TapMultiplePermanentsCost tap -> tapHandler().canPay(
                    tapContext(gameData, payerId, sourceCard, entry), tap, tapX(entry));
            case ExileCardsCost exile -> exilesSpellCopy(entry, exile)
                    || !cardsToExile(gameData, entry, exile).isEmpty();
            case SourceControllerDrawsCost draw -> entry == null || canSourceControllerDraw(gameData, entry, draw, 0);
            case ReturnPermanentToHandCost toHand -> handlerCanPay(gameData, payerId, toHand, sourceCard, entry);
            case PutCardFromHandOnTopOfLibraryCost ignored -> handSize(gameData, payerId) >= 1;
            case PayEnergyCost energy -> handlerCanPay(gameData, payerId, energy, sourceCard, entry);
            case ExileTopCardOfGraveyardCost top -> handlerCanPay(gameData, payerId, top, sourceCard, entry);
            case RemoveCounterFromSourceCost counters -> handlerCanPay(gameData, payerId, counters, sourceCard, entry);
            case RemoveCounterFromControlledPermanentCost counters ->
                    handlerCanPay(gameData, payerId, counters, sourceCard, entry);
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom ->
                    handlerCanPay(gameData, payerId, bottom, sourceCard, entry);
            case ReturnCardFromGraveyardToHandCost toHand ->
                    !graveyardReturnIndices(gameData, payerId, toHand, entry).isEmpty();
            case MillControllerCost mill -> handlerCanPay(gameData, payerId, mill, sourceCard, entry);
            case PutCounterOnSourceCost counter -> handlerCanPay(gameData, payerId, counter, sourceCard, entry);
            case LandDropCost landDrop -> handlerCanPay(gameData, payerId, landDrop, sourceCard, entry);
            case SacrificeCreaturesWithTotalPowerCost power -> handlerCanPay(gameData, payerId, power, sourceCard, entry);
            case FlipCoinsCost ignored -> true;
            case OpponentCreatesTokensCost ignored -> !opponentsForPayment(gameData, payerId, ignored).isEmpty();
            case PutCounterOnOpponentCreatureCost counters ->
                    handlerCanPay(gameData, payerId, counters, sourceCard, entry);
            case DrawCardsCost ignored -> !drawService.isDrawPrevented(gameData, payerId);
            case ExileTopCardOfLibraryCost exile -> handlerCanPay(gameData, payerId, exile, sourceCard, entry);
            case OpponentGainsLifeCost ignored -> !opponentsForPayment(gameData, payerId, ignored).isEmpty();
            case GainControlOfPermanentsCost control ->
                    gainControlCandidates(gameData, payerId, control).size() >= control.count();
            case AnyOfCost anyOf -> anyOf.alternatives().stream()
                    .anyMatch(alternative -> canPay(gameData, payerId, alternative, sourceCard, entry));
            case AllOfCost allOf -> allOf.parts().stream()
                    .allMatch(part -> canPay(gameData, payerId, part, sourceCard, entry));
            default -> throw new IllegalArgumentException("No resolution-time payment for " + cost);
        };
    }

    /**
     * Whether {@code payerId} could pay {@code cost} in full from what they have this moment, their mana pool only:
     * an all-of cost is paid only when every part is (CR 601.2h, 118.3), and no part is paid before that is known.
     */
    public boolean canPayNow(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard, StackEntry entry) {
        return switch (cost) {
            case PayManaCost mana -> lifeForMana(gameData, payerId, mana, false) >= 0;
            case AllOfCost allOf -> allOf.parts().stream()
                    .allMatch(part -> canPayNow(gameData, payerId, part, sourceCard, entry));
            default -> canPay(gameData, payerId, cost, sourceCard, entry);
        };
    }

    /**
     * Whether {@code payerId} could possibly pay {@code cost} as it is asked for now, so is asked at all: {@code false}
     * only when it is certain they can't, as they have no way at all to pay it (CR 118.3, 608.2d). Where it can't be
     * sure, it answers {@code true} and the payer is asked; {@link #pay} still pays only what they then have.
     * <ul>
     *   <li>Life alone ({@link PayLifeCost}): {@link #canPayLife} (CR 119.4, 119.8). No mana is asked for, so no mana
     *   ability can be activated meanwhile to change the life total (CR 605.3a).</li>
     *   <li>Mana ({@link PayManaCost}, a {@link WaterbendCost}'s mana part): their pool pays it ({B} as 2 life under
     *   K'rrik, Son of Yawgmoth included), or they have any mana source at all ({@link #hasManaSource}), whatever it
     *   could make: with no activated mana ability, no triggered one can trigger either (CR 605.1b).</li>
     *   <li>Mana and life: a payer who can't lose life can't pay it (CR 119.8); otherwise the life falls short for
     *   certain only when no mana ability could be activated (a mana ability may gain life), so the mana decides.</li>
     *   <li>{@link AllOfCost}: every part. A part other than mana that can't be paid now proves it only when the
     *   payer has no mana source at all or the cost asks for no mana: activating a mana ability while asked may
     *   change the hand, graveyard or battlefield (Lotus Petal goes to the graveyard, Chromatic Sphere draws).</li>
     *   <li>Every other cost: {@link #canPay}, which no mana payment can change.</li>
     *   <li>{@link AnyOfCost}: any alternative.</li>
     * </ul>
     */
    public boolean couldPossiblyPay(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard) {
        return couldPossiblyPay(gameData, payerId, cost, sourceCard, null);
    }

    /** {@link #couldPossiblyPay(GameData, UUID, CostEffect, Card)} for the payment {@code entry} asks for. */
    public boolean couldPossiblyPay(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard,
                                    StackEntry entry) {
        return switch (cost) {
            case PayLifeCost life -> handlerCanPay(gameData, payerId, life, sourceCard, entry);
            case PayManaCost mana -> couldPossiblyPayMana(gameData, payerId, mana);
            case PayXManaCost xCost -> maximumX(xCost) >= 1 && couldPossiblyPayMana(gameData, payerId,
                    paidWith(xCost, 1));
            case WaterbendCost waterbend -> canPay(gameData, payerId, waterbend, sourceCard)
                    || hasManaSource(gameData, payerId);
            case AnyOfCost anyOf -> anyOf.alternatives().stream()
                    .anyMatch(alternative -> couldPossiblyPay(gameData, payerId, alternative, sourceCard, entry));
            case AllOfCost allOf -> {
                PayManaCost mana = allOf.manaPart();
                if (mana != null && !couldPossiblyPayMana(gameData, payerId, mana)) {
                    yield false;
                }
                boolean manaAbilitiesMayChangeTheRest = mana != null && hasManaSource(gameData, payerId);
                yield allOf.parts().stream().filter(part -> part != mana).allMatch(part ->
                        manaAbilitiesMayChangeTheRest || canPay(gameData, payerId, part, sourceCard, entry));
            }
            default -> canPay(gameData, payerId, cost, sourceCard, entry);
        };
    }

    private boolean couldPossiblyPayMana(GameData gameData, UUID payerId, PayManaCost mana) {
        if (mana.lifeAmount() > 0 && !gameQueryService.canPlayerLoseLife(gameData, payerId)) {
            return false;
        }
        if (lifeForMana(gameData, payerId, mana, false) >= 0) {
            return true;
        }
        return manaCostOf(mana) != null && hasManaSource(gameData, payerId);
    }

    /**
     * Whether {@code playerId} has any way at all to make mana: a permanent they control with a mana ability (an
     * intrinsic basic land type's, a printed or granted one, tapped or not, whatever its cost); another player's
     * permanent's mana ability any player may activate; a card they own in their hand, graveyard, exile or the command
     * zone with a mana ability that works there (Elvish Spirit Guide); or a permission to make mana (Channel's "pay 1
     * life: add {C}", tapping lands they don't control for mana). Counted generously: an answer of {@code false} is
     * a proof that no mana can be made.
     */
    public boolean hasManaSource(GameData gameData, UUID playerId) {
        if (abilityActivationService == null) {
            return false;
        }
        if (gameData.hasFloatingEffectOnPlayer(playerId, MayPayLifeForColorlessManaEffect.class)
                || gameData.hasFloatingEffectOnPlayer(playerId,
                MayTapLandsYouDontControlForSpellsEffect.class)) {
            return true;
        }
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            boolean own = battlefield.getKey().equals(playerId);
            for (Permanent permanent : battlefield.getValue()) {
                if (own && (!gameQueryService.intrinsicBasicLandManaColors(gameData, permanent).isEmpty()
                        || !gameQueryService.getOverriddenLandManaColors(gameData, permanent).isEmpty())) {
                    return true;
                }
                for (ActivatedAbility ability : abilityActivationService.getEffectiveActivatedAbilities(
                        gameData, permanent)) {
                    if ((own || ability.isActivatableByAnyPlayer()) && AbilityActivationService.isManaAbility(ability)) {
                        return true;
                    }
                }
            }
        }
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (hasManaAbility(activationSources.handAbilities(gameData, card, playerId))) {
                return true;
            }
        }
        for (Card card : gameData.playerGraveyards.getOrDefault(playerId, List.of())) {
            if (hasManaAbility(card.getActivatedAbilities(Zone.GRAVEYARD))) {
                return true;
            }
        }
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry exiled : gameData.exiledCards) {
                if (playerId.equals(exiled.ownerId()) && hasManaAbility(exiled.card().getActivatedAbilities(Zone.EXILE))) {
                    return true;
                }
            }
        }
        for (Card card : gameData.playerCommandZones.getOrDefault(playerId, List.of())) {
            if (hasManaAbility(card.getActivatedAbilities(Zone.COMMAND))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasManaAbility(List<ActivatedAbility> abilities) {
        return abilities.stream().anyMatch(AbilityActivationService::isManaAbility);
    }

    /**
     * Pays {@code cost} for {@code payer}, who chose to pay it, from what they have now; a cost they can't pay in full
     * isn't paid at all ({@link Outcome#NOT_PAID}, CR 118.3).
     */
    public Outcome pay(GameData gameData, Player payer, CostEffect cost, Payment payment) {
        UUID payerId = payer.getId();
        return switch (cost) {
            case PayManaCost mana -> payMana(gameData, payer, mana, payment);
            case PayXManaCost ignored -> throw new IllegalArgumentException(
                    "The X is chosen first, then the cost with it is paid (paidWith): " + cost);
            case PayLifeCost life -> payLife(gameData, payer, life, payment);
            case DiscardCardTypeCost discard -> {
                List<Integer> indices = discardableIndices(gameData, payerId, discard, payment.sourceCard());
                if (indices.size() < discard.count() || discardLocked(gameData, payerId, payment)) {
                    yield Outcome.NOT_PAID;
                }
                gameData.discardCausedByOpponent = causedByOpponent(payerId, payment);
                gameData.discardPaidAsCost = true;
                playerInputService.beginDiscardChoice(gameData, payerId, indices, discardPrompt(discard.count()),
                        discard.count());
                yield Outcome.ASKING;
            }
            case DiscardRandomCardCost discard -> {
                if (!payThroughHandler(gameData, payer, discard, payment)) {
                    yield Outcome.NOT_PAID;
                }
                yield Outcome.PAID;
            }
            case SacrificePermanentCost sacrifice when !sacrifice.exactCount() -> throw new IllegalStateException(
                    "A sacrifice count form is paid as a spell or activation cost only: " + sacrifice.form());
            case SacrificePermanentCost sacrifice when sacrifice.multiple() -> {
                List<UUID> candidates = sacrificeCandidates(gameData, payer, sacrifice, payment);
                if (candidates.size() < sacrifice.count()) {
                    yield Outcome.NOT_PAID;
                }
                if (candidates.size() == sacrifice.count()) {
                    List<Permanent> all = candidates.stream()
                            .map(id -> gameQueryService.findPermanentById(gameData, id))
                            .toList();
                    if (all.stream().noneMatch(permanent ->
                            permanentRemovalService.hasDeathReplacementQuestion(gameData, permanent))) {
                        // The one possible answer is made unasked (CR 608.2d), as for a single sacrifice; with a
                        // death replacement question the pick asks it first, before they leave together (CR 616.1).
                        paySacrifice(gameData, payer, sacrifice, payment.sourceCard(), payment.entry(), candidates);
                        yield afterImmediatePayment(gameData);
                    }
                }
                playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, sacrifice.count(),
                        new MultiPermanentChoiceContext.ResolutionCostPayment(sacrifice, payerId, payment.sourceCard(),
                                payment.sourceControllerId(), sacrifice.count()),
                        sacrificePrompt(sacrifice));
                yield Outcome.ASKING;
            }
            case SacrificePermanentCost sacrifice -> {
                List<UUID> candidates = sacrificeCandidates(gameData, payer, sacrifice, payment);
                if (candidates.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                Permanent only = candidates.size() == 1
                        ? gameQueryService.findPermanentById(gameData, candidates.getFirst()) : null;
                if (only != null && !permanentRemovalService.hasDeathReplacementQuestion(gameData, only)) {
                    // The one possible answer is made unasked (CR 608.2d); one with a death replacement question
                    // is picked, as the pick's completion asks the question before it leaves (CR 616.1).
                    if (payment.entry() != null) {
                        destructionSupport.recordSacrificedOn(gameData, payment.entry(), only);
                    }
                    paySacrifice(gameData, payer, sacrifice, payment.sourceCard(), payment.entry(), candidates);
                    yield afterImmediatePayment(gameData);
                }
                playerInputService.beginPermanentChoice(gameData, payerId, candidates,
                        new PermanentChoiceContext.SacrificePermanentThen(payerId, payment.sourceCard(), null),
                        sacrificePrompt(sacrifice));
                yield Outcome.ASKING;
            }
            case DiscardHandCost discard -> {
                if (!payThroughHandler(gameData, payer, discard, payment)) {
                    yield Outcome.NOT_PAID;
                }
                yield afterImmediatePayment(gameData);
            }
            case PutCounterOnControlledCreatureCost blight -> {
                List<UUID> candidates = handlerPermanentCandidates(gameData, payerId, blight, payment.sourceCard(),
                        payment.entry());
                if (candidates.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                playerInputService.beginPermanentChoice(gameData, payerId, candidates,
                        new PermanentChoiceContext.ResolutionCostPayment(blight, payerId, payment.sourceCard(),
                                payment.sourceControllerId()),
                        "Choose a creature to blight.");
                yield Outcome.ASKING;
            }
            case CollectEvidenceCost evidence -> {
                requirePlainEvidence(evidence);
                if (!handlerCanPay(gameData, payerId, evidence, payment.sourceCard(), payment.entry())) {
                    yield Outcome.NOT_PAID;
                }
                List<Card> candidates = handlerCandidates(gameData, payerId, evidence, payment);
                gameData.graveyardTargetOperation.resolutionTimeCollectEvidenceResume = true;
                gameData.graveyardTargetOperation.collectEvidenceAsResolutionCost = true;
                playerInputService.beginMultiGraveyardChoiceWithMinimumManaValue(gameData, payerId,
                        new ArrayList<>(candidates), candidates.size(), evidence.minimumManaValue(),
                        "Choose cards from your graveyard to collect evidence " + evidence.minimumManaValue() + ".");
                yield Outcome.ASKING;
            }
            case ExileCardsFromGraveyardCost exile when exile.allForm() -> {
                payThroughHandler(gameData, payer, exile, payment, CostObjects.NONE);
                yield afterImmediatePayment(gameData);
            }
            case GetPoisonCountersCost poison -> {
                if (!gameQueryService.canPlayerGetPoisonCounters(gameData, payerId)) {
                    yield Outcome.NOT_PAID;
                }
                // The payer performs the cost's action, so they put the counters (CR 118.12a).
                if (counterPaymentSupport.askOrder(gameData, List.of(ChoiceContext.PlannedCounters.onPlayer(payerId,
                                PlayerCounterType.POISON, poison.count(), payerId).putBy(CounterCause.COST)),
                        new ChoiceContext.AfterPlannedCounters.Resolution(payment.entry(), Map.of(), Map.of()))) {
                    yield Outcome.ASKING;
                }
                lifeSupport.applyPoisonCounters(gameData, payerId, poison.count(), payment.sourceCard().getName(),
                        payerId);
                yield afterImmediatePayment(gameData);
            }
            case DamageFromSourceCost damage -> {
                int amount = damage.amount() instanceof Fixed fixed ? fixed.value() : -1;
                if (amount < 0 || payment.entry() == null) {
                    throw new IllegalArgumentException("Read the damage and name its dealer before paying: " + damage);
                }
                // The object whose effect asks deals it, as it exists or last existed (CR 608.2h).
                damageSupport.dealDamageToPlayer(gameData, payment.entry(), payerId, amount);
                gameOutcomeService.checkWinCondition(gameData);
                yield afterImmediatePayment(gameData);
            }
            case WaterbendCost waterbend -> {
                int amount = waterbend.amount();
                WaterbendCostHandler.Taps taps =
                        waterbendTaps(gameData, payerId, waterbend, payment.sourceCard()).orElse(null);
                if (taps == null) {
                    yield Outcome.NOT_PAID;
                }
                if (!taps.forced()) {
                    // The payer decides which permanents to tap (CR 701.67a); the cost is paid once they choose.
                    playerInputService.beginMultiPermanentChoice(gameData, payerId, taps.candidates(), taps.most(),
                            new MultiPermanentChoiceContext.ResolutionCostPayment(waterbend, payerId,
                                    payment.sourceCard(), payment.sourceControllerId(), taps.least()),
                            payment.sourceCard().getName() + " — Choose artifacts and creatures to tap for waterbend {"
                                    + amount + "}; the rest is paid with mana.");
                    yield Outcome.ASKING;
                }
                payWaterbend(gameData, payer, waterbend, payment, taps.fewest());
                yield afterImmediatePayment(gameData);
            }
            case SacrificeSelfCost self -> {
                CostContext sacrificeContext = sacrificeContext(gameData, payer, payment.sourceCard(),
                        payment.entry());
                List<UUID> source = costHandlers().handlerFor(self).candidates(sacrificeContext, self, 0)
                        .permanentIds();
                if (source.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                destructionSupport.askDeathReplacementsBeforeSacrifice(gameData,
                        List.of(gameQueryService.findPermanentById(gameData, source.getFirst())));
                paySacrifice(gameData, payer, self, payment.sourceCard(), payment.entry(), source);
                yield afterImmediatePayment(gameData);
            }
            case ExileCardsFromGraveyardCost exile -> {
                List<Card> candidates = handlerCandidates(gameData, payerId, exile, payment);
                if (candidates.size() < exile.count()) {
                    yield Outcome.NOT_PAID;
                }
                if (candidates.size() > exile.count()) {
                    // The payer picks which cards (one at a time); the choice's completion resumes the resolution.
                    graveyardReturnSupport.beginGraveyardExileChoice(gameData, payerId, candidates, exile.count(),
                            null);
                    yield Outcome.ASKING;
                }
                payThroughHandler(gameData, payer, exile, payment, CostObjects.graveyardCards(candidates));
                if (payment.entry() != null) {
                    payment.entry().recordStep(StepKind.EXILE, StepOutcome.ofObjects(
                            candidates.stream().map(Card::getId).toList(), List.of(payerId)));
                }
                yield afterImmediatePayment(gameData);
            }
            case TapMultiplePermanentsCost tap -> {
                CostContext context = tapContext(gameData, payer, payment.sourceCard(), payment.entry());
                int x = tapX(payment.entry());
                if (!tapHandler().canPay(context, tap, x)) {
                    yield Outcome.NOT_PAID;
                }
                yield tapOrAsk(gameData, context, tap, x, tapHandler().count(context, tap, x), List.of());
            }
            case ExileCardsCost exile when exilesSpellCopy(payment.entry(), exile) -> {
                payment.entry().recordStep(StepKind.EXILE, StepOutcome.NONE);
                SpellDeparture.exileWhileResolving(gameData, gameLogService, payment.entry());
                yield afterImmediatePayment(gameData);
            }
            case ExileCardsCost exile -> {
                List<SubjectResolutionService.LocatedCard> cards = cardsToExile(gameData, payment.entry(), exile);
                if (cards.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                StackEntry entry = payment.entry();
                entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
                gameData.runAsSingleCardExileBatch(() -> {
                    for (SubjectResolutionService.LocatedCard located : cards) {
                        Card card = located.card();
                        if (located.zone() == Zone.STACK) {
                            gameData.spellLeavesStackWhileResolving(entry);
                            if (!SpellDeparture.replaceExile(gameData, gameLogService, entry)) {
                                gameData.addToExile(located.ownerId(), card);
                            }
                        } else {
                            permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, card.getId());
                            exileService.exileCard(gameData, located.ownerId(), card);
                        }
                        entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(card.getId()),
                                List.of(located.ownerId())));
                        gameLogService.append(gameData, GameLog.textCardText(payer.getUsername() + " exiles ", card,
                                "."));
                    }
                });
                yield afterImmediatePayment(gameData);
            }
            case SourceControllerDrawsCost draw -> {
                if (payment.sourceControllerId() != null) {
                    drawService.resolveDrawCards(gameData, payment.sourceControllerId(), draw.count());
                }
                yield afterImmediatePayment(gameData);
            }
            case ReturnPermanentToHandCost toHand when toHand.count() > 1 -> {
                List<UUID> candidates = returnCandidates(gameData, payerId, toHand, payment.entry());
                if (candidates.size() < toHand.count()) {
                    yield Outcome.NOT_PAID;
                }
                playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, toHand.count(),
                        new MultiPermanentChoiceContext.ResolutionCostPayment(toHand, payerId, payment.sourceCard(),
                                payment.sourceControllerId(), toHand.count()),
                        "Choose " + toHand.count() + " "
                                + (toHand.description() == null ? "permanents you control" : toHand.description())
                                + " to return to their owner's hand.");
                yield Outcome.ASKING;
            }
            case PayEnergyCost energy ->
                    payThroughHandler(gameData, payer, energy, payment) ? Outcome.PAID : Outcome.NOT_PAID;
            case ExileTopCardOfGraveyardCost top ->
                    payThroughHandler(gameData, payer, top, payment) ? afterImmediatePayment(gameData)
                            : Outcome.NOT_PAID;
            case RemoveCounterFromSourceCost counters ->
                    payCounterCost(gameData, payer, counters, payment, CostObjects.NONE)
                            ? afterImmediatePayment(gameData) : Outcome.NOT_PAID;
            case RemoveCounterFromControlledPermanentCost counters -> {
                if (!handlerCanPay(gameData, payerId, counters, payment.sourceCard(), payment.entry())) {
                    yield Outcome.NOT_PAID;
                }
                yield removeNextCounters(gameData, payerId, counters,
                        payment.entry() == null ? null : payment.entry().getSourcePermanentId(), counters.count(),
                        List.of());
            }
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom when bottom.fromSingleGraveyard() -> {
                if (!handlerCanPay(gameData, payerId, bottom, payment.sourceCard(), payment.entry())) {
                    yield Outcome.NOT_PAID;
                }
                gameData.graveyardTargetOperation.cumulativeUpkeepPayment =
                        new GraveyardTargetOperationState.CumulativeUpkeepPaymentContext(payerId,
                                bottom.count(), bottom.payments(), List.of());
                gameData.graveyardTargetOperation.singleGraveyard = true;
                playerInputService.beginMultiGraveyardChoice(gameData, payerId, graveyardCardsExcept(gameData, List.of()),
                        bottom.count(), bottom.count(), "Choose " + bottom.count()
                                + " cards from a single graveyard for the first cumulative upkeep payment.");
                yield Outcome.ASKING;
            }
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> {
                List<Card> graveyard = gameData.playerGraveyards.getOrDefault(payerId, List.of());
                if (graveyard.size() < bottom.count()) {
                    yield Outcome.NOT_PAID;
                }
                if (bottom.count() == 1) {
                    interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                            .builder(payerId, java.util.stream.IntStream.range(0, graveyard.size()).boxed().toList(),
                                    GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY,
                                    "Choose a card to put on the bottom of your library.")
                            .mandatory(true)
                            .build());
                    yield Outcome.ASKING;
                }
                gameData.graveyardTargetOperation.resolutionCostLibraryBottom =
                        new GraveyardTargetOperationState.ResolutionCostLibraryBottomContext(payerId, bottom.count());
                playerInputService.beginMultiGraveyardChoice(gameData, payerId, new ArrayList<>(graveyard),
                        bottom.count(), bottom.count(), "Choose " + bottom.count()
                                + " cards from your graveyard to put on the bottom of your library.");
                yield Outcome.ASKING;
            }
            case ReturnCardFromGraveyardToHandCost toHand -> {
                List<Integer> indices = graveyardReturnIndices(gameData, payerId, toHand, payment.entry());
                if (indices.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                interactionHandlerRegistry.begin(gameData, PendingInteraction.GraveyardChoice
                        .builder(payerId, indices, GraveyardChoiceDestination.HAND,
                                "Choose " + withArticle(CardPredicateUtils.describeFilter(toHand.predicate()))
                                        + " to return to your hand.")
                        .mandatory(true)
                        .build());
                yield Outcome.ASKING;
            }
            case MillControllerCost mill -> payThroughHandler(gameData, payer, mill, payment)
                    ? afterImmediatePayment(gameData) : Outcome.NOT_PAID;
            case PutCounterOnSourceCost counter -> payCounterCost(gameData, payer, counter, payment, CostObjects.NONE)
                    ? afterImmediatePayment(gameData) : Outcome.NOT_PAID;
            case ReturnPermanentToHandCost toHand -> {
                List<UUID> candidates = returnCandidates(gameData, payerId, toHand, payment.entry());
                if (candidates.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                playerInputService.beginPermanentChoice(gameData, payerId, candidates,
                        new PermanentChoiceContext.ResolutionCostPayment(toHand, payerId, payment.sourceCard(),
                                payment.sourceControllerId()),
                        "Choose "
                        + (toHand.description() == null ? "a permanent you control" : "a " + toHand.description())
                        + " to return to its owner's hand.");
                yield Outcome.ASKING;
            }
            case PutCardFromHandOnTopOfLibraryCost ignored -> {
                List<Card> hand = gameData.playerHands.get(payerId);
                if (hand == null || hand.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(1, payerId, hand,
                        PutOnLibraryContinuation.prompt(1, HandToLibraryPlacement.TOP),
                        new CardChoiceContext.PutOnLibrary(HandToLibraryPlacement.TOP)));
                yield Outcome.ASKING;
            }
            case LandDropCost landDrop -> payThroughHandler(gameData, payer, landDrop, payment)
                    ? Outcome.PAID : Outcome.NOT_PAID;
            case SacrificeCreaturesWithTotalPowerCost power -> {
                if (!handlerCanPay(gameData, payerId, power, payment.sourceCard(), payment.entry())) {
                    yield Outcome.NOT_PAID;
                }
                List<UUID> candidates = sacrificeCandidates(gameData, payer, power, payment);
                playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, candidates.size(),
                        new MultiPermanentChoiceContext.ResolutionCostPayment(power, payerId, payment.sourceCard(),
                                payment.sourceControllerId(), 1),
                        "Choose creatures with total power " + power.totalPower() + " or greater to sacrifice.");
                yield Outcome.ASKING;
            }
            case FlipCoinsCost flip -> flipCoins(gameData, payer, flip, payment);
            case OpponentCreatesTokensCost tokens -> payToOpponents(gameData, payerId, tokens, tokens.count(), payment);
            case PutCounterOnOpponentCreatureCost counters -> {
                List<UUID> candidates = handlerPermanentCandidates(gameData, payerId, counters, payment.sourceCard(),
                        payment.entry());
                if (candidates.isEmpty()) {
                    yield Outcome.NOT_PAID;
                }
                if (candidates.size() == 1) {
                    // One creature to choose for every counter (CR 608.2d): all of them go on it.
                    payCounterCost(gameData, payer, counters, payment, CostObjects.permanents(candidates));
                    yield afterImmediatePayment(gameData);
                }
                playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, 1,
                        new MultiPermanentChoiceContext.OpponentCreatureCounterPlacement(counters.counterType(),
                                counters.count(), payerId),
                        "Choose a creature to put a counter on.");
                yield Outcome.ASKING;
            }
            case DrawCardsCost draw -> {
                if (drawService.isDrawPrevented(gameData, payerId)) {
                    yield Outcome.NOT_PAID;
                }
                for (int i = 0; i < draw.count(); i++) {
                    drawService.resolveDrawCard(gameData, payerId);
                }
                yield afterImmediatePayment(gameData);
            }
            case ExileTopCardOfLibraryCost exile -> payThroughHandler(gameData, payer, exile, payment)
                    ? afterImmediatePayment(gameData) : Outcome.NOT_PAID;
            case OpponentGainsLifeCost life -> payToOpponents(gameData, payerId, life, life.payments(), payment);
            case GainControlOfPermanentsCost control -> {
                if (gainControlCandidates(gameData, payerId, control).size() < control.count()) {
                    yield Outcome.NOT_PAID;
                }
                yield gainControlOrAsk(gameData, payerId, control, control.count(), payment.sourceCard(),
                        payment.sourceControllerId());
            }
            case AllOfCost ignored -> throw new IllegalArgumentException(
                    "An all-of cost is paid one part at a time, after canPayNow: " + cost);
            default -> throw new IllegalArgumentException("No resolution-time payment for " + cost);
        };
    }

    /**
     * {@code payer}'s choice to pay {@code cost}, paid later with the other players' ({@link #payTogether}): nothing
     * changes now. The permanents of a sacrifice or tap and the cards of a discard are picked now, none of them one the
     * {@code earlier} choices already promise, unasked when only that many could be chosen (CR 608.2d); a pick asked
     * ({@link PermanentChoiceContext.AnyPlayerPaymentPick}, {@link MultiPermanentChoiceContext.AnyPlayerPaymentPick},
     * {@link DiscardFollowUp#ransomPick}) is kept on the resolving entry by {@link #completePick}. The other players
     * see that a card is picked, not which one (CR 101.4a). Damage and a draw have nothing to choose.
     */
    public Choice choose(GameData gameData, Player payer, CostEffect cost, Payment payment,
                         List<UnlessAnswer.Choice> earlier) {
        UUID payerId = payer.getId();
        return switch (cost) {
            case SacrificePermanentCost sacrifice -> pick(gameData, payerId,
                    unpromised(gameData, payer, cost, payment, earlier), sacrifice.count(), sacrificePrompt(sacrifice));
            case TapMultiplePermanentsCost tap -> {
                int count = pickCount(gameData, payer, cost, payment);
                String kind = tap.description() != null ? tap.description() : count == 1 ? "permanent" : "permanents";
                yield pick(gameData, payerId, unpromised(gameData, payer, cost, payment, earlier), count,
                        "Choose " + (count == 1 ? tap.excludeSource() ? "another " + kind : withArticle(kind)
                                : count + " " + kind) + " to tap.");
            }
            case DiscardCardTypeCost discard -> pickCards(gameData, payerId,
                    unpromised(gameData, payer, cost, payment, earlier), discard.count());
            case DamageFromSourceCost ignored -> Choice.chosen(List.of());
            case SourceControllerDrawsCost ignored -> Choice.chosen(List.of());
            default -> throw new IllegalArgumentException("No payment chosen now and paid later for " + cost);
        };
    }

    /**
     * {@link #couldPossiblyPay(GameData, UUID, CostEffect, Card, StackEntry)} for a ransom paid together, besides what
     * the {@code earlier} choices already promise: a permanent or card promised once can't be promised again, and a
     * draw is judged after the draws they commit the source's controller to (CR 608.2d, 121.3: "you can't draw more
     * than one card each turn" lets only one opponent have you draw).
     */
    public boolean couldPossiblyPay(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard,
                                    StackEntry entry, List<UnlessAnswer.Choice> earlier) {
        if (!couldPossiblyPay(gameData, payerId, cost, sourceCard, entry)) {
            return false;
        }
        if (earlier.isEmpty()) {
            return true;
        }
        if (cost instanceof SourceControllerDrawsCost draw) {
            return canSourceControllerDraw(gameData, entry, draw, draw.count() * UnlessAnswer.paymentCount(earlier));
        }
        if (cost instanceof SacrificePermanentCost || cost instanceof TapMultiplePermanentsCost
                || cost instanceof DiscardCardTypeCost) {
            Player payer = new Player(payerId, gameData.playerIdToName.get(payerId));
            Payment payment = new Payment(sourceCard, entry.getControllerId(), null, entry);
            return unpromised(gameData, payer, cost, payment, earlier).size()
                    >= pickCount(gameData, payer, cost, payment);
        }
        return true;
    }

    /** How many permanents or cards {@code cost} takes. */
    private int pickCount(GameData gameData, Player payer, CostEffect cost, Payment payment) {
        return switch (cost) {
            case SacrificePermanentCost sacrifice -> sacrifice.count();
            case DiscardCardTypeCost discard -> discard.count();
            case TapMultiplePermanentsCost tap -> tapHandler().count(
                    tapContext(gameData, payer, payment.sourceCard(), payment.entry()), tap, tapX(payment.entry()));
            default -> throw new IllegalArgumentException("Nothing is picked to pay " + cost);
        };
    }

    /** The permanents or hand cards {@code payer} could pay {@code cost} with that no {@code earlier} choice promises. */
    private List<UUID> unpromised(GameData gameData, Player payer, CostEffect cost, Payment payment,
                                  List<UnlessAnswer.Choice> earlier) {
        List<UUID> candidates = switch (cost) {
            case SacrificePermanentCost sacrifice -> sacrificeCandidates(gameData, payer, sacrifice, payment);
            case TapMultiplePermanentsCost tap -> tapHandler().candidates(
                    tapContext(gameData, payer, payment.sourceCard(), payment.entry()), tap, tapX(payment.entry()))
                    .permanentIds();
            case DiscardCardTypeCost discard -> {
                List<Card> hand = gameData.playerHands.getOrDefault(payer.getId(), List.of());
                yield discardableIndices(gameData, payer.getId(), discard, payment.sourceCard()).stream()
                        .map(index -> hand.get(index).getId()).toList();
            }
            default -> throw new IllegalArgumentException("Nothing is picked to pay " + cost);
        };
        Set<UUID> promised = UnlessAnswer.promised(earlier);
        return candidates.stream().filter(id -> !promised.contains(id)).toList();
    }

    /** {@link #pick} for the cards of a hand: the discard prompt, which only names them. */
    private Choice pickCards(GameData gameData, UUID payerId, List<UUID> candidates, int count) {
        if (candidates.size() < count) {
            return new Choice(Outcome.NOT_PAID, List.of());
        }
        if (candidates.size() == count) {
            return Choice.chosen(candidates);
        }
        List<Card> hand = gameData.playerHands.get(payerId);
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (candidates.contains(hand.get(i).getId())) {
                indices.add(i);
            }
        }
        playerInputService.beginDiscardChoice(gameData, payerId, indices, discardPrompt(count), count,
                DiscardFollowUp.ransomPick(List.of()));
        return new Choice(Outcome.ASKING, List.of());
    }

    private static String discardPrompt(int count) {
        return count == 1 ? "Choose a card to discard." : "Choose " + count + " cards to discard.";
    }

    private Choice pick(GameData gameData, UUID payerId, List<UUID> candidates, int count, String prompt) {
        if (candidates.size() < count) {
            return new Choice(Outcome.NOT_PAID, List.of());
        }
        if (candidates.size() == count) {
            return Choice.chosen(candidates);
        }
        if (count == 1) {
            playerInputService.beginPermanentChoice(gameData, payerId, candidates,
                    new PermanentChoiceContext.AnyPlayerPaymentPick(payerId), prompt);
        } else {
            playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, count,
                    new MultiPermanentChoiceContext.AnyPlayerPaymentPick(payerId), prompt);
        }
        return new Choice(Outcome.ASKING, List.of());
    }

    /**
     * Completes a pick {@link #choose} asked: the permanents or cards {@code payerId} picked are kept with their choice
     * on the waiting entry's {@link UnlessAnswer}, to be paid with the others once everyone answered. The caller ends
     * through the epilogue, which resumes the asking resolution.
     */
    public void completePick(GameData gameData, UUID payerId, List<UUID> objectIds) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            return;
        }
        UnlessAnswer state = entry.unlessAnswer(gameData.pendingEffectResolutionIndex);
        if (state != null && payerId.equals(state.currentPayer())) {
            entry.setUnlessAnswer(state.promising(objectIds));
        }
    }

    /**
     * The steps paying every one of {@code choices} together, after the last answer (CR 101.4, 608.2e), each choice
     * naming one of the ransom's {@code alternatives}: the chosen permanents sacrificed as one departure (death
     * replacements asked first, CR 616.1; they die together, CR 603.10a) or tapped as one tap step; the chosen cards of
     * every hand discarded at once, as costs (CR 118.12a), after the sacrifices, so a permanent leaving with them
     * doesn't see the discard; the source dealing the damage to every payer at once, dealt by the object as it is or
     * last was (CR 608.2h) and paid even if prevented (CR 118.12); the source's controller drawing once for the round,
     * however many chose it (Development's rulings), or once for each object of a "for each [object] … unless" paid for
     * (Decoy Gambit's ruling: the draws, then the branch). A chosen permanent that is gone or no longer its chooser's,
     * or a payer who left the game, is skipped: nothing else is done instead (CR 609.3), and the branch still follows
     * the choice (CR 118.12).
     */
    public List<CardEffect> payTogether(GameData gameData, StackEntry entry, List<CostEffect> alternatives,
                                        List<UnlessAnswer.Choice> choices) {
        List<UnlessAnswer.Choice> live = choices.stream()
                .filter(choice -> gameData.playerIds.contains(choice.payerId()))
                .toList();
        List<UUID> payers = live.stream().map(UnlessAnswer.Choice::payerId).distinct().toList();
        if (payers.isEmpty()) {
            return List.of();
        }
        return switch (alternatives.get(live.getFirst().alternative())) {
            case SacrificePermanentCost ignored -> sacrificeAndDiscard(gameData, entry, alternatives, live, payers);
            case DiscardCardTypeCost ignored -> sacrificeAndDiscard(gameData, entry, alternatives, live, payers);
            case TapMultiplePermanentsCost ignored -> {
                entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(chosenPermanents(gameData, live), payers));
                yield List.of(new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)));
            }
            case DamageFromSourceCost damage -> {
                entry.setAcceptedPlayerIds(payers);
                yield List.of(DealDamageEffect.to(Subjects.acceptedPlayers(), damage.amount()));
            }
            case SourceControllerDrawsCost draw -> List.of(new DrawCardEffect(
                    draw.count() * UnlessAnswer.paymentCount(live), Subjects.you()));
            case CostEffect cost -> throw new IllegalArgumentException("No payment made together for " + cost);
        };
    }

    private List<CardEffect> sacrificeAndDiscard(GameData gameData, StackEntry entry, List<CostEffect> alternatives,
                                                 List<UnlessAnswer.Choice> choices, List<UUID> payers) {
        Map<Boolean, List<UnlessAnswer.Choice>> byDiscard = choices.stream().collect(Collectors.partitioningBy(
                choice -> alternatives.get(choice.alternative()) instanceof DiscardCardTypeCost));
        entry.setAcceptedPlayerIds(payers);
        List<CardEffect> steps = new ArrayList<>();
        List<UUID> sacrificed = chosenPermanents(gameData, byDiscard.get(false));
        if (!sacrificed.isEmpty()) {
            steps.add(new DepartPermanentsEffect(StepDepartureSupport.sacrifices(sacrificed)));
        }
        List<MovedCard> discarded = byDiscard.get(true).stream()
                .flatMap(choice -> choice.objectIds().stream()
                        .map(cardId -> new MovedCard(cardId, cardId, Zone.HAND, choice.payerId())))
                .toList();
        if (!discarded.isEmpty()) {
            entry.recordStep(StepKind.CHOOSE_APART, StepOutcome.ofObjects(
                    discarded.stream().map(MovedCard::cardId).toList(),
                    discarded.stream().map(MovedCard::ownerId).distinct().toList(), discarded));
            steps.add(new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE_APART), true));
        }
        return steps;
    }

    /** The permanents of {@code choices} still controlled by the player who chose them. */
    private List<UUID> chosenPermanents(GameData gameData, List<UnlessAnswer.Choice> choices) {
        return choices.stream()
                .flatMap(choice -> choice.objectIds().stream()
                        .filter(id -> gameQueryService.findPermanentById(gameData, id) != null
                                && choice.payerId().equals(gameQueryService.findPermanentController(gameData, id))))
                .toList();
    }

    /**
     * Taps {@code required} more of the permanents the tap cost's handler offers besides {@code chosenSoFar}: all of
     * them unasked when only that many can be tapped (CR 608.2d), else the next one is asked
     * ({@link PermanentChoiceContext.ResolutionCostPayment}). Every permanent chosen is tapped together, once the last
     * is chosen, as one batch of taps.
     */
    private Outcome tapOrAsk(GameData gameData, CostContext context, TapMultiplePermanentsCost tap, int xValue,
                             int required, List<UUID> chosenSoFar) {
        TapMultiplePermanentsCostHandler handler = tapHandler();
        if (required <= 0 || handler.forced(context, tap, xValue, chosenSoFar, required)) {
            List<UUID> all = new ArrayList<>(chosenSoFar);
            if (required > 0) {
                all.addAll(handler.choosableNext(context, tap, xValue, chosenSoFar));
            }
            handler.pay(context, tap, xValue, CostObjects.permanents(all));
            return afterImmediatePayment(gameData);
        }
        playerInputService.beginPermanentChoice(gameData, context.payerId(),
                handler.choosableNext(context, tap, xValue, chosenSoFar),
                new PermanentChoiceContext.ResolutionCostPayment(tap, context.payerId(), context.source(),
                        context.causeControllerId(), context.sourcePermanentId(), required, chosenSoFar),
                handler.prompt(tap, chosenSoFar, required));
        return Outcome.ASKING;
    }

    /**
     * Completes a {@link PermanentChoiceContext.ResolutionCostPayment}: {@code payerId} chose {@code permanentId} to
     * pay the cost (a blight's creature), already checked with {@link #checkPermanentChoice}. The counters are put by
     * the payer through the counter action on the resolving entry; how many it ends up with doesn't matter, the cost is
     * paid (CR 118.12). The caller ends through the epilogue, which resumes the asking resolution.
     */
    public void completePermanentChoice(GameData gameData, UUID payerId, UUID permanentId,
                                        PermanentChoiceContext.ResolutionCostPayment context) {
        if (context.cost() instanceof TapMultiplePermanentsCost tap) {
            completeTapPick(gameData, payerId, permanentId, context, tap);
            return;
        }
        if (context.cost() instanceof ReturnPermanentToHandCost toHand) {
            completeReturnToHand(gameData, payerId, permanentId, context.sourceCard(), toHand);
            return;
        }
        if (context.cost() instanceof GainControlOfPermanentsCost control) {
            completeGainControlPick(gameData, payerId, permanentId, context, control);
            return;
        }
        if (context.cost() instanceof OpponentCreatesTokensCost || context.cost() instanceof OpponentGainsLifeCost) {
            completeOpponentPayment(gameData, payerId, permanentId, context);
            return;
        }
        PutCounterOnControlledCreatureCost blight = (PutCounterOnControlledCreatureCost) context.cost();
        CostContext blightContext = sacrificeContext(gameData, payerId, context.sourceCard(),
                gameData.pendingEffectResolutionEntry);
        costHandlers().handlerFor(blight).pay(blightContext, blight, 0, CostObjects.permanents(List.of(permanentId)));
    }

    /**
     * Refuses {@code permanentId} as {@code payerId}'s answer to a {@link PermanentChoiceContext.ResolutionCostPayment}
     * when the cost is one no permanent choice pays, or a blight's creature that can't be blighted now. Changes
     * nothing, so a refused answer leaves the prompt waiting.
     */
    public void checkPermanentChoice(GameData gameData, UUID payerId, UUID permanentId,
                                     PermanentChoiceContext.ResolutionCostPayment context) {
        if (context.cost() instanceof TapMultiplePermanentsCost || context.cost() instanceof ReturnPermanentToHandCost
                || context.cost() instanceof GainControlOfPermanentsCost
                || context.cost() instanceof OpponentCreatesTokensCost
                || context.cost() instanceof OpponentGainsLifeCost) {
            return;
        }
        if (!(context.cost() instanceof PutCounterOnControlledCreatureCost blight)) {
            throw new IllegalStateException("No permanent choice pays " + context.cost());
        }
        CostContext blightContext = sacrificeContext(gameData, payerId, context.sourceCard(),
                gameData.pendingEffectResolutionEntry);
        if (!costHandlers().handlerFor(blight).candidates(blightContext, blight, 0).permanentIds()
                .contains(permanentId)) {
            throw new IllegalStateException("That creature can't be blighted");
        }
    }

    /**
     * Flips the coins of a {@link FlipCoinsCost}: every coin first, then the results and their win and loss events
     * ({@link CoinFlipCostSupport#pay}). Flipping is the first thing the answer changes, so a Krark's Thumb choice on a
     * flip stops it ({@link Outcome#ASKING}) and the answer is completed again once the kept results are chosen.
     */
    private Outcome flipCoins(GameData gameData, Player payer, FlipCoinsCost flip, Payment payment) {
        Runnable pay = () -> coinFlipCostSupport.pay(gameData, payer.getId(), payment.sourceCard(), flip.count());
        if (payment.answering() == null) {
            pay.run();
            return afterImmediatePayment(gameData);
        }
        boolean stopped = coinFlipService.answerChoosingResultsFirst(gameData, pay,
                new GameData.MayAnswerReplay(payer, payment.answering(), true));
        return stopped ? Outcome.ASKING : afterImmediatePayment(gameData);
    }

    /** Every graveyard card but {@code chosen}, in turn order. */
    public static List<Card> graveyardCardsExcept(GameData gameData, List<UUID> chosen) {
        List<Card> cards = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(card -> !chosen.contains(card.getId()))
                    .forEach(cards::add);
        }
        return cards;
    }

    /**
     * Gains control of the next of {@code remaining} permanents for {@code control}: all of them unasked when only that
     * many are left to choose (CR 608.2d), else the payer picks the next one
     * ({@link PermanentChoiceContext.ResolutionCostPayment}).
     */
    private Outcome gainControlOrAsk(GameData gameData, UUID payerId, GainControlOfPermanentsCost control,
                                     int remaining, Card sourceCard, UUID sourceControllerId) {
        List<UUID> candidates = gainControlCandidates(gameData, payerId, control);
        if (candidates.size() <= remaining) {
            for (UUID id : candidates) {
                destructionSupport.gainPermanentControl(gameData, gameQueryService.findPermanentById(gameData, id),
                        payerId, sourceCard.getName());
            }
            return afterImmediatePayment(gameData);
        }
        playerInputService.beginPermanentChoice(gameData, payerId, candidates,
                new PermanentChoiceContext.ResolutionCostPayment(control, payerId, sourceCard, sourceControllerId, null,
                        remaining),
                "Choose a permanent to gain control of"
                + (remaining > 1 ? " (" + remaining + " remaining)." : "."));
        return Outcome.ASKING;
    }

    /** The permanents {@code payerId} could gain control of for {@code control}, without those that can't be chosen. */
    private List<UUID> gainControlCandidates(GameData gameData, UUID payerId, GainControlOfPermanentsCost control) {
        return gameQueryService.choosablePermanentIds(gameData,
                destructionSupport.collectPermanentIdsNotControlledBy(gameData, payerId, control.filter()));
    }

    /** One pick of a gain-control cost: the payer gains control of it, then the next pick is asked while more are due. */
    private void completeGainControlPick(GameData gameData, UUID payerId, UUID permanentId,
                                         PermanentChoiceContext.ResolutionCostPayment context,
                                         GainControlOfPermanentsCost control) {
        if (!destructionSupport.collectPermanentIdsNotControlledBy(gameData, payerId, control.filter())
                .contains(permanentId)) {
            throw new IllegalStateException("You can't gain control of that permanent for this cost");
        }
        destructionSupport.gainPermanentControl(gameData, gameQueryService.findPermanentById(gameData, permanentId),
                payerId, context.sourceCard().getName());
        if (context.remaining() > 1) {
            gainControlOrAsk(gameData, payerId, control, context.remaining() - 1, context.sourceCard(),
                    context.sourceControllerId());
        }
    }

    /** The payer returns the permanent they chose to its owner's hand (a {@link ReturnPermanentToHandCost} ransom). */
    private void completeReturnToHand(GameData gameData, UUID payerId, UUID permanentId, Card sourceCard,
                                      ReturnPermanentToHandCost toHand) {
        returnToHand(gameData, payerId, toHand, sourceCard, gameData.pendingEffectResolutionEntry,
                List.of(permanentId));
    }

    /**
     * The payer returns {@code permanentIds} to their owners' hands to pay {@code toHand}, checked and paid through its
     * handler: they leave as one event (CR 603.2c, 603.10a).
     */
    private void returnToHand(GameData gameData, UUID payerId, ReturnPermanentToHandCost toHand, Card sourceCard,
                              StackEntry entry, List<UUID> permanentIds) {
        CostContext context = sacrificeContext(gameData, payerId, sourceCard, entry);
        CostHandler<ReturnPermanentToHandCost> handler = costHandlers().handlerFor(toHand);
        CostObjects objects = CostObjects.permanents(permanentIds);
        validateReturn(context, toHand, objects);
        handler.pay(context, toHand, 0, objects);
    }

    /** Refuses {@code objects} unless they pay {@code toHand}: the cost's number of permanents the payer could return. */
    private void validateReturn(CostContext context, ReturnPermanentToHandCost toHand, CostObjects objects) {
        costHandlers().handlerFor(toHand).check(context, toHand, 0, objects).ifPresent(refusal -> {
            throw new GameActionException(GameText.builder().text("That permanent can't be returned for this cost: ")
                    .append(refusal).build());
        });
    }

    /**
     * One pick of a tap cost (CR 118.3: an untapped permanent of the payer's that matches): while more are needed the
     * next pick is asked, or the rest chosen unasked when only that many are left, and then every permanent chosen is
     * tapped together.
     */
    private void completeTapPick(GameData gameData, UUID payerId, UUID permanentId,
                                 PermanentChoiceContext.ResolutionCostPayment context, TapMultiplePermanentsCost tap) {
        Player payer = new Player(payerId, gameData.playerIdToName.get(payerId));
        CostContext costContext = new CostContext(gameData, payer, context.sourceCard(), context.sourcePermanentId(),
                CostPurpose.RESOLUTION, context.sourceControllerId(), null);
        TapMultiplePermanentsCostHandler handler = tapHandler();
        Permanent chosen = gameQueryService.findPermanentById(gameData, permanentId);
        if (chosen == null || !handler.choosableNext(costContext, tap, 0, context.chosenSoFar())
                .contains(permanentId)) {
            throw new IllegalStateException("That permanent can't be tapped for this cost");
        }
        GameActionException.throwIfPresent(handler.checkNext(costContext, tap, 0, context.chosenSoFar(), chosen));
        List<UUID> chosenSoFar = new ArrayList<>(context.chosenSoFar());
        chosenSoFar.add(permanentId);
        int remaining = context.remaining() - 1;
        if (remaining > 0 && !handler.canFinish(costContext, tap, 0, chosenSoFar, remaining)) {
            throw new IllegalStateException("Not enough permanents remaining");
        }
        tapOrAsk(gameData, costContext, tap, 0, remaining, chosenSoFar);
    }

    /**
     * Whether {@code permanentIds} answer {@code context}: exactly the cost's number of the payer's matching permanents
     * to sacrifice, or between its minimum and the waterbend amount of untapped artifacts and creatures to tap.
     *
     * @throws IllegalStateException when they don't
     */
    public void validateMultiPermanentChoice(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                             MultiPermanentChoiceContext.ResolutionCostPayment context) {
        if (!playerId.equals(context.payerId())) {
            throw new IllegalStateException("Not the payer's choice");
        }
        if (permanentIds.stream().distinct().count() != permanentIds.size()) {
            throw new IllegalStateException("A permanent was chosen twice");
        }
        switch (context.cost()) {
            case SacrificePermanentCost sacrifice -> GameActionException.throwIfPresent(
                    costHandlers().handlerFor(sacrifice).check(
                            sacrificeContext(gameData, playerId, context.sourceCard(),
                                    gameData.pendingEffectResolutionEntry),
                            sacrifice, 0, CostObjects.permanents(permanentIds)));
            // Not a partial payment: the selection reaches the total or it isn't one (CR 118.3).
            case SacrificeCreaturesWithTotalPowerCost power -> GameActionException.throwIfPresent(
                    costHandlers().handlerFor(power).check(
                            sacrificeContext(gameData, playerId, context.sourceCard(),
                                    gameData.pendingEffectResolutionEntry),
                            power, 0, CostObjects.permanents(permanentIds)));
            case ReturnPermanentToHandCost toHand -> validateReturn(sacrificeContext(gameData, playerId,
                    context.sourceCard(), gameData.pendingEffectResolutionEntry), toHand,
                    CostObjects.permanents(permanentIds));
            case WaterbendCost waterbend -> {
                if (permanentIds.size() < context.minimum()) {
                    throw new IllegalStateException("Must tap at least " + context.minimum()
                            + " permanents (the rest of the cost is paid with mana)");
                }
                GameActionException.throwIfPresent(costHandlers().handlerFor(waterbend).check(
                        tapContext(gameData, playerId, context.sourceCard(), null), waterbend, 0,
                        CostObjects.permanents(permanentIds)));
            }
            default -> throw new IllegalStateException("No multi-permanent choice pays " + context.cost());
        }
    }

    /**
     * Completes a {@link MultiPermanentChoiceContext.ResolutionCostPayment} with the chosen {@code permanentIds}
     * (validated by {@link #validateMultiPermanentChoice}): sacrifices them together, their death replacements asked
     * first (CR 616.1), or taps them for the waterbend and pays the rest with mana. The caller ends through the
     * epilogue, which resumes the asking resolution.
     */
    public void completeMultiPermanentChoice(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                             MultiPermanentChoiceContext.ResolutionCostPayment context) {
        switch (context.cost()) {
            case SacrificePermanentCost sacrifice -> sacrificeChosen(gameData, playerId, sacrifice,
                    context.sourceCard(), permanentIds);
            case SacrificeCreaturesWithTotalPowerCost power -> sacrificeChosen(gameData, playerId, power,
                    context.sourceCard(), permanentIds);
            case ReturnPermanentToHandCost toHand -> returnToHand(gameData, playerId, toHand, context.sourceCard(),
                    gameData.pendingEffectResolutionEntry, permanentIds);
            case WaterbendCost waterbend -> payWaterbend(gameData,
                    new Player(playerId, gameData.playerIdToName.get(playerId)), waterbend,
                    new Payment(context.sourceCard(), context.sourceControllerId(), null,
                            gameData.pendingEffectResolutionEntry), permanentIds);
            default -> throw new IllegalStateException("No multi-permanent choice pays " + context.cost());
        }
    }


    /** The graveyard indices of {@code payerId}'s cards {@code toHand} may return, judged from the entry's source. */
    private List<Integer> graveyardReturnIndices(GameData gameData, UUID payerId,
                                                 ReturnCardFromGraveyardToHandCost toHand, StackEntry entry) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(payerId, List.of());
        UUID sourceCardId = entry == null ? null : entry.getSourceObjectCardId();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < graveyard.size(); i++) {
            if (predicateEvaluationService.matchesCardPredicate(graveyard.get(i), toHand.predicate(), sourceCardId,
                    gameData, payerId)) {
                indices.add(i);
            }
        }
        return indices;
    }

    /**
     * Completes a {@link GraveyardTargetOperationState.ResolutionCostLibraryBottomContext}: the chosen cards, still in
     * the payer's graveyard, go to the bottom of their library. The caller ends through the epilogue, which resumes
     * the asking resolution.
     */
    public void completeLibraryBottom(GameData gameData, Player payer, List<UUID> cardIds) {
        GraveyardTargetOperationState.ResolutionCostLibraryBottomContext context =
                gameData.graveyardTargetOperation.resolutionCostLibraryBottom;
        gameData.graveyardTargetOperation.resolutionCostLibraryBottom = null;
        if (cardIds.size() != context.count()) {
            throw new IllegalStateException("Choose exactly " + context.count() + " cards");
        }
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(payer.getId(), List.of());
        PutCardsFromGraveyardOnBottomOfLibraryCost bottom = new PutCardsFromGraveyardOnBottomOfLibraryCost(
                context.count());
        costHandlers().handlerFor(bottom).pay(CostContext.resolution(gameData, payer, null, null), bottom, 0,
                CostObjects.graveyardCards(graveyard.stream().filter(card -> cardIds.contains(card.getId()))
                        .toList()));
    }

    /**
     * Completes a cumulative upkeep's "put {@code cardsPerPayment} cards from a single graveyard on the bottom of their
     * owner's library", once every payment's cards are chosen: they go to the bottoms of their owners' libraries
     * together, the whole cost paid at once (CR 702.24a). A card no longer in a graveyard is left out.
     */
    public void completeSingleGraveyardLibraryBottom(GameData gameData, Player payer, List<UUID> cardIds,
                                                     int cardsPerPayment) {
        List<Card> cards = cardIds.stream()
                .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                .filter(java.util.Objects::nonNull)
                .toList();
        PutCardsFromGraveyardOnBottomOfLibraryCost bottom = PutCardsFromGraveyardOnBottomOfLibraryCost
                .fromSingleGraveyard(cardsPerPayment, Math.max(1, cardIds.size() / cardsPerPayment));
        costHandlers().handlerFor(bottom).pay(CostContext.resolution(gameData, payer, null, null), bottom, 0,
                CostObjects.graveyardCards(cards));
    }

    /**
     * Asks for the next of {@code remaining} counters for {@code counters}, the counters {@code picked} so far taken
     * from what is left; when the first pick has one permanent with one allowed kind to choose (nothing to choose), all
     * of them are removed unasked. The counters are removed together through the cost's handler once the last is
     * picked ({@link ChoiceContext.ResolutionCostCounterRemoval}).
     */
    private Outcome removeNextCounters(GameData gameData, UUID payerId,
                                       RemoveCounterFromControlledPermanentCost counters, UUID sourceId,
                                       int remaining, List<ChoiceContext.CounterSelection> picked) {
        RemoveCounterFromControlledPermanentCostHandler handler =
                (RemoveCounterFromControlledPermanentCostHandler) costHandlers().handlerFor(counters);
        CostContext context = counterRemovalContext(gameData, payerId, sourceId);
        List<UUID> pickedIds = picked.stream().map(ChoiceContext.CounterSelection::permanentId).toList();
        List<CounterType> pickedKinds = picked.stream().map(ChoiceContext.CounterSelection::counterType).toList();
        List<Permanent> candidates = handler.choosableNext(context, counters, 0, pickedIds).stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .toList();
        if (picked.isEmpty() && candidates.size() == 1
                && handler.kindsLeft(context, counters, candidates.getFirst(), List.of(), List.of()).size() == 1) {
            handler.pay(context, counters, 0,
                    CostObjects.permanents(Collections.nCopies(remaining, candidates.getFirst().getId())));
            return afterImmediatePayment(gameData);
        }
        // Keyed by permanent and kind; a face-down permanent is named only to who may look at it (CR 708.6), and
        // labels that read the same are numbered apart for their reader.
        Map<String, ChoiceContext.CounterSelection> options = new java.util.LinkedHashMap<>();
        List<ChoiceOption> choices = new java.util.ArrayList<>();
        for (Permanent permanent : candidates) {
            GameText.ObjectRef name = FaceDownVisibility.ref(gameData, permanent);
            List<CounterType> kinds = handler.kindsLeft(context, counters, permanent, pickedIds, pickedKinds);
            for (CounterType kind : kinds) {
                String kindLabel = ChoiceContext.AdjustChosenCounterTypeChoice.counterLabel(kind);
                GameText label = kinds.size() == 1 ? GameText.of(name)
                        : candidates.size() == 1 ? GameText.plain(kindLabel)
                        : GameText.builder().ref(name).text(" - " + kindLabel).build();
                String key = permanent.getId() + ":" + kind.name();
                options.put(key, new ChoiceContext.CounterSelection(permanent.getId(), kind));
                choices.add(new ChoiceOption(key, label));
            }
        }
        var choice = new ChoiceContext.ResolutionCostCounterRemoval(payerId, counters, sourceId, remaining, options,
                picked);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(payerId, null, null, choice,
                choices, GameText.plain("Choose a permanent to remove a counter from (" + remaining
                        + " remaining).")));
        return Outcome.ASKING;
    }

    /**
     * Completes one pick of a {@link ChoiceContext.ResolutionCostCounterRemoval}: while more are to be removed the next
     * pick is asked; with the last one every counter picked is removed together through the cost's handler. Returns
     * whether the payment is complete, after which the caller ends through the epilogue that resumes the asking
     * resolution. {@code option} is one of the offered keys, already checked, and the pick's prompt is already
     * cleared.
     */
    public boolean completeCounterRemoval(GameData gameData, String option,
                                          ChoiceContext.ResolutionCostCounterRemoval context) {
        ChoiceContext.CounterSelection selection = context.permanentOptions().get(option);
        List<ChoiceContext.CounterSelection> picked = new ArrayList<>(context.picked());
        picked.add(selection);
        int remaining = context.remaining() - 1;
        if (remaining > 0) {
            return removeNextCounters(gameData, context.payerId(), context.cost(), context.sourcePermanentId(),
                    remaining, picked) != Outcome.ASKING;
        }
        costHandlers().handlerFor(context.cost()).pay(
                counterRemovalContext(gameData, context.payerId(), context.sourcePermanentId()), context.cost(), 0,
                CostObjects.counters(picked.stream().map(ChoiceContext.CounterSelection::permanentId).toList(),
                        picked.stream().map(ChoiceContext.CounterSelection::counterType).toList()));
        return true;
    }

    /** The context of a resolution's counter removal by {@code payerId}, for the entry being resolved. */
    private static CostContext counterRemovalContext(GameData gameData, UUID payerId, UUID sourceId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        Card source = entry == null ? null : entry.getCard();
        return new CostContext(gameData, new Player(payerId, gameData.playerIdToName.get(payerId)), source, sourceId,
                CostPurpose.RESOLUTION, entry == null ? null : entry.getControllerId(), entry, false);
    }

    /**
     * Completes one pick of an {@link MultiPermanentChoiceContext.OpponentCreatureCounterPlacement}: while more
     * counters are left the next creature is asked; with the last one every counter goes on the creatures chosen
     * together, through the cost's handler. Returns whether the payment is complete.
     */
    public boolean completeOpponentCreatureCounterPick(GameData gameData, List<UUID> permanentIds,
                                                       MultiPermanentChoiceContext.OpponentCreatureCounterPlacement context) {
        UUID payerId = context.placingPlayerId();
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        Card source = entry == null ? null : entry.getCard();
        List<UUID> candidates = handlerPermanentCandidates(gameData, payerId,
                new PutCounterOnOpponentCreatureCost(context.counterType(), context.remainingCount()), source, entry);
        List<UUID> chosen = new ArrayList<>(context.chosen());
        if (!permanentIds.isEmpty() && candidates.contains(permanentIds.getFirst())) {
            chosen.add(permanentIds.getFirst());
        }
        int remaining = context.remainingCount() - 1;
        if (remaining > 0 && !candidates.isEmpty()) {
            playerInputService.beginMultiPermanentChoice(gameData, payerId, candidates, 1,
                    new MultiPermanentChoiceContext.OpponentCreatureCounterPlacement(context.counterType(), remaining,
                            payerId, chosen),
                    "Choose a creature to put a counter on.");
            return false;
        }
        if (!chosen.isEmpty()) {
            PutCounterOnOpponentCreatureCost placed = new PutCounterOnOpponentCreatureCost(context.counterType(),
                    chosen.size());
            costHandlers().handlerFor(placed).pay(sacrificeContext(gameData, payerId, source, entry), placed, 0,
                    CostObjects.permanents(chosen));
        }
        return true;
    }

    /** Pays a counter cost for {@code payment} through its handler with {@code objects}; false when it can't. */
    private <C extends CostEffect> boolean payCounterCost(GameData gameData, Player payer, C cost, Payment payment,
                                                          CostObjects objects) {
        CostContext context = sacrificeContext(gameData, payer, payment.sourceCard(), payment.entry());
        CostHandler<C> handler = costHandlers().handlerFor(cost);
        if (!handler.canPay(context, cost, 0)) {
            return false;
        }
        handler.pay(context, cost, 0, objects);
        return true;
    }

    /** The permanents {@code cost}'s handler offers {@code payerId} for {@code entry}. */
    private <C extends CostEffect> List<UUID> handlerPermanentCandidates(GameData gameData, UUID payerId, C cost,
                                                                         Card sourceCard, StackEntry entry) {
        return costHandlers().handlerFor(cost).candidates(sacrificeContext(gameData, payerId, sourceCard, entry), cost,
                0).permanentIds();
    }

    /** The permanents {@code payerId} could return for {@code toHand}, as its handler offers them. */
    private List<UUID> returnCandidates(GameData gameData, UUID payerId, ReturnPermanentToHandCost toHand,
                                        StackEntry entry) {
        return costHandlers().handlerFor(toHand).candidates(sacrificeContext(gameData, payerId, null, entry), toHand, 0)
                .permanentIds();
    }


    /**
     * Completes the evidence collected for a {@link CollectEvidenceCost} ransom: the chosen cards, whose total mana value
     * the choice checked, are exiled as one graveyard-leave batch and the evidence-collected event raised (CR 701.59a);
     * the asking effect resumes where it waits.
     */
    public void completeCollectEvidence(GameData gameData, Player payer, List<Card> exiledCards) {
        costHandlers().handlerFor(PLAIN_EVIDENCE).pay(CostContext.resolution(gameData, payer, null, null),
                PLAIN_EVIDENCE, 0, CostObjects.graveyardCards(exiledCards));
    }

    /**
     * Only plain "collect evidence N" is asked for as a resolution cost: the choice it begins counts mana value with no
     * filter, and its completion collects evidence.
     */
    private static boolean requirePlainEvidence(CollectEvidenceCost evidence) {
        if (evidence.cardFilter() != null || evidence.manaSymbolColor() != null || evidence.usesTargetManaValue()
                || !evidence.triggersCollectEvidence()) {
            throw new IllegalArgumentException("Only plain collect evidence is a resolution-time cost: " + evidence);
        }
        return true;
    }

    /**
     * How many artifacts and creatures {@code payerId} may tap for {@code waterbend}, their mana pool paying the rest;
     * empty when they can't pay it.
     */
    private Optional<WaterbendCostHandler.Taps> waterbendTaps(GameData gameData, UUID payerId,
                                                              WaterbendCost waterbend, Card sourceCard) {
        return ((WaterbendCostHandler) (CostHandler<?>) costHandlers().handlerFor(waterbend)).taps(
                tapContext(gameData, payerId, sourceCard, null), waterbend, 0,
                taps -> taps == waterbend.amount() || canPayManaNow(gameData, payerId,
                        new ManaCost("{" + (waterbend.amount() - taps) + "}"), false));
    }

    /** Pays a waterbend: the artifacts and creatures {@code tapped} are tapped and the rest is paid with mana. */
    private void payWaterbend(GameData gameData, Player payer, WaterbendCost waterbend, Payment payment,
                              List<UUID> tapped) {
        int rest = waterbend.amount() - tapped.size();
        if (rest > 0 && payMana(gameData, payer, new PayManaCost("{" + rest + "}"), payment) == Outcome.NOT_PAID) {
            throw new IllegalStateException("Not enough mana to pay the remaining waterbend cost");
        }
        costHandlers().handlerFor(waterbend).pay(CostContext.resolution(gameData, payer, payment.sourceCard(),
                payment.sourceControllerId()), waterbend, 0, CostObjects.permanents(tapped));
    }

    /**
     * Pays a hand-card cost for {@code payer} through its {@link CostHandler}, caused by the spell or ability that
     * asks for the payment: "[do something] unless [a player does something else]" is that spell or ability offering
     * the payer the choice (CR 118.12a), so a hand discarded to an opponent's Perplex is discarded by a spell that
     * opponent controls (Obstinate Baloth, Wilt-Leaf Liege). False, paying nothing, when it can't be paid.
     */
    private <C extends CostEffect> boolean payThroughHandler(GameData gameData, Player payer, C cost,
                                                             Payment payment) {
        return payThroughHandler(gameData, payer, cost, payment, CostObjects.NONE);
    }

    /** As {@link #payThroughHandler(GameData, Player, CostEffect, Payment)}, with the objects the payer chose. */
    private <C extends CostEffect> boolean payThroughHandler(GameData gameData, Player payer, C cost,
                                                             Payment payment, CostObjects objects) {
        CostContext context = CostContext.resolution(gameData, payer, payment.sourceCard(),
                payment.sourceControllerId());
        CostHandler<C> handler = costHandlers().handlerFor(cost);
        if (!handler.canPay(context, cost, 0)) {
            return false;
        }
        handler.pay(context, cost, 0, objects);
        return true;
    }

    /** The graveyard cards {@code cost}'s {@link CostHandler} offers {@code payerId} for {@code payment}. */
    private <C extends CostEffect> List<Card> handlerCandidates(GameData gameData, UUID payerId, C cost,
                                                                Payment payment) {
        return costHandlers().handlerFor(cost).candidates(
                resolutionContext(gameData, payerId, payment.sourceCard(), payment.entry()), cost, 0).graveyardCards();
    }

    /** Whether {@code payerId} could pay {@code cost}, asked for by {@code entry}, through its {@link CostHandler}. */
    private <C extends CostEffect> boolean handlerCanPay(GameData gameData, UUID payerId, C cost, Card sourceCard,
                                                         StackEntry entry) {
        return costHandlers().handlerFor(cost).canPay(sacrificeContext(gameData, payerId, sourceCard, entry), cost, 0);
    }

    private static CostContext resolutionContext(GameData gameData, UUID payerId, Card sourceCard, StackEntry entry) {
        return CostContext.resolution(gameData, new Player(payerId, gameData.playerIdToName.get(payerId)), sourceCard,
                entry == null ? null : entry.getControllerId());
    }

    private CostHandlerRegistry costHandlers() {
        if (costHandlerRegistry == null) {
            throw new IllegalStateException("No cost handler registry to pay a cost with");
        }
        return costHandlerRegistry;
    }

    /**
     * Whether a discard paid for {@code payment} can't be made: its source's controller is an opponent of
     * {@code payerId} whose spells and abilities can't cause them to discard (Tamiyo, Collector of Tales' ruling).
     */
    private boolean discardLocked(GameData gameData, UUID payerId, Payment payment) {
        return discardLocked(gameData, payerId, payment.sourceControllerId());
    }

    private boolean discardLocked(GameData gameData, UUID payerId, UUID sourceControllerId) {
        return sourceControllerId != null && !sourceControllerId.equals(payerId)
                && !gameQueryService.canEffectCauseDiscard(gameData, payerId, sourceControllerId);
    }

    /** A payment made at once is paid, unless one of its actions stopped to ask (a replacement's choice). */
    /**
     * The opponents of {@code payerId} one payment of an "an opponent creates" / "an opponent gains" cost can go to:
     * every opponent still in the game, for a life gain only those who can gain life (CR 608.2d).
     */
    private List<UUID> opponentsForPayment(GameData gameData, UUID payerId, CostEffect cost) {
        return gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(payerId) && gameData.playerIds.contains(id))
                .filter(id -> !(cost instanceof OpponentGainsLifeCost) || gameQueryService.canPlayerGainLife(gameData, id))
                .toList();
    }

    /**
     * Pays {@code payments} payments of an opponent-paid cost (a token or a life gain each, one per age counter): with
     * one opponent all go to that player unasked; with more, the payer chooses the opponent for each payment in turn
     * (the Varchild's War-Riders and Wall of Shards rulings, CR 702.24a), finished by {@link #completePermanentChoice}.
     */
    private Outcome payToOpponents(GameData gameData, UUID payerId, CostEffect cost, int payments, Payment payment) {
        List<UUID> opponents = opponentsForPayment(gameData, payerId, cost);
        if (opponents.isEmpty()) {
            return Outcome.NOT_PAID;
        }
        if (opponents.size() == 1) {
            for (int i = 0; i < payments; i++) {
                payOneToOpponent(gameData, opponents.getFirst(), cost, payment.sourceCard(), payment.entry());
            }
            return afterImmediatePayment(gameData);
        }
        if (payments <= 0) {
            return Outcome.PAID;
        }
        askOpponentForPayment(gameData, payerId, cost, payment.sourceCard(), payment.sourceControllerId(), payments);
        return Outcome.ASKING;
    }

    private void askOpponentForPayment(GameData gameData, UUID payerId, CostEffect cost, Card sourceCard,
                                       UUID sourceControllerId, int remaining) {
        playerInputService.beginPlayerChoice(gameData, payerId, opponentsForPayment(gameData, payerId, cost),
                new PermanentChoiceContext.ResolutionCostPayment(cost, payerId, sourceCard, sourceControllerId, null,
                        remaining),
                sourceCard.getName() + " — choose an opponent for this payment (" + remaining + " left).");
    }

    private void payOneToOpponent(GameData gameData, UUID opponentId, CostEffect cost, Card sourceCard,
                                  StackEntry entry) {
        if (cost instanceof OpponentCreatesTokensCost tokens) {
            destructionSupport.createTokenForPlayer(gameData, opponentId, tokens.tokenTemplate(),
                    sourceCard.getName(), sourceCard.getSetCode());
        } else if (cost instanceof OpponentGainsLifeCost life) {
            lifeSupport.applyGainLife(gameData, opponentId, life.amountPerPayment(), null, sourceCard,
                    entry == null ? null : entry.getEntryType());
        }
    }

    /** One chosen opponent of an opponent-paid cost: that payment goes to them, and the next one is asked. */
    private void completeOpponentPayment(GameData gameData, UUID payerId, UUID opponentId,
                                         PermanentChoiceContext.ResolutionCostPayment context) {
        if (!opponentsForPayment(gameData, payerId, context.cost()).contains(opponentId)) {
            throw new IllegalStateException("That player can't take this payment");
        }
        payOneToOpponent(gameData, opponentId, context.cost(), context.sourceCard(),
                gameData.pendingEffectResolutionEntry);
        int remaining = context.remaining() - 1;
        if (remaining > 0 && !gameData.interaction.isAwaitingInput()
                && !opponentsForPayment(gameData, payerId, context.cost()).isEmpty()) {
            askOpponentForPayment(gameData, payerId, context.cost(), context.sourceCard(),
                    context.sourceControllerId(), remaining);
        }
    }

    private static Outcome afterImmediatePayment(GameData gameData) {
        return gameData.interaction.isAwaitingInput() ? Outcome.ASKING : Outcome.PAID;
    }

    /** "a creature", "an Island"; a description that reads with its determiner ("another creature") as it is. */
    /** "Choose a land to sacrifice.", "Choose 2 Mountains to sacrifice.": the prompt for {@code sacrifice}'s pick. */
    private static String sacrificePrompt(SacrificePermanentCost sacrifice) {
        if (sacrifice.multiple()) {
            return "Choose " + sacrifice.count() + " "
                    + (sacrifice.description() == null ? "permanents" : sacrifice.description()) + " to sacrifice.";
        }
        return "Choose " + (sacrifice.description() == null ? "a permanent" : withArticle(sacrifice.description()))
                + " to sacrifice.";
    }

    public static String withArticle(String noun) {
        if (noun.startsWith("another ") || noun.startsWith("a ") || noun.startsWith("an ") || noun.startsWith("that ")) {
            return noun;
        }
        return ("aeiou".indexOf(Character.toLowerCase(noun.charAt(0))) >= 0 ? "an " : "a ") + noun;
    }

    /**
     * Whether {@code playerId} could pay {@code amount} life: 0 always; more needs that much life and the ability to
     * lose life, as a player who can't lose life can't pay life (CR 119.4, 119.8). This is the check for every life
     * payment a resolving effect asks for; "can't pay life" prohibitions on casting and activating (Karn's Sylex) don't
     * apply to it.
     */
    public static boolean canPayLife(GameQueryService gameQueryService, GameData gameData, UUID playerId, int amount) {
        return amount <= 0 || gameQueryService.canPlayerLoseLife(gameData, playerId)
                && gameData.getLife(playerId) >= amount;
    }

    /** {@link #canPayLife(GameQueryService, GameData, UUID, int)} with this service's query service. */
    public boolean canPayLife(GameData gameData, UUID playerId, int amount) {
        return canPayLife(gameQueryService, gameData, playerId, amount);
    }

    /**
     * Whether {@code payerId} could pay {@code cost} from their pool or with the mana they could still make, a sacrifice
     * for mana included (they may activate any mana ability while asked, CR 605.3a).
     */
    public boolean canPayMana(GameData gameData, UUID payerId, ManaCost cost) {
        return cost.canPayResolutionCost(gameData.playerManaPools.get(payerId), resolutionCost(gameData, payerId))
                || potentialManaService != null && cost.canPayResolutionCost(
                potentialManaService.buildManaWindowPool(gameData, payerId), resolutionCost(gameData, payerId));
    }

    /**
     * Pays {@code cost} from {@code payerId}'s pool, raising the tax-paid event for the mana spent when the payment is
     * for {@code taxingPlayerId}'s spell or permanent; {@code false}, with nothing paid, when the pool can't pay it.
     */
    public boolean payManaFromPool(GameData gameData, UUID payerId, ManaCost cost, UUID taxingPlayerId) {
        ManaPool pool = gameData.playerManaPools.get(payerId);
        ManaSpendContext context = resolutionCost(gameData, payerId);
        if (pool == null || !cost.canPayResolutionCost(pool, context)) {
            return false;
        }
        int before = pool.getTotalAllMana();
        cost.payResolutionCost(pool, context, 0);
        ActionEvents.taxPaid(gameData, payerId, taxingPlayerId, before - pool.getTotalAllMana());
        return true;
    }

    /**
     * {@link #payManaFromPool(GameData, UUID, ManaCost, UUID)} for a cost with an {X}, paid with {@code xValue} for it;
     * {@code false}, with nothing paid, when the pool can't pay that much.
     */
    public boolean payManaFromPool(GameData gameData, UUID payerId, ManaCost cost, int xValue, UUID taxingPlayerId) {
        ManaPool pool = gameData.playerManaPools.get(payerId);
        if (pool == null || cost.calculateMaxXForResolutionCost(pool, resolutionCost(gameData, payerId)) < xValue) {
            return false;
        }
        int before = pool.getTotalAllMana();
        cost.payResolutionCost(pool, resolutionCost(gameData, payerId), xValue);
        ActionEvents.taxPaid(gameData, payerId, taxingPlayerId, before - pool.getTotalAllMana());
        return true;
    }

    /**
     * {@code cost} with {@code x} chosen for its X (CR 107.3f), as the mana cost then paid: mana spendable only on costs
     * with {X} may pay it, {B} with 2 life under K'rrik, and paying it records the {@code PAY_MANA} step and the tax as
     * any resolution-time mana payment ({@link #pay}).
     */
    public static PayManaCost paidWith(PayXManaCost cost, int x) {
        return new PayManaCost(cost.withX(x), null, null, false, 0, false, true);
    }

    /**
     * The most X {@code cost} allows, its limit read already ({@link Fixed}), or {@link Integer#MAX_VALUE} without
     * one.
     *
     * @throws IllegalArgumentException for a limit not read yet
     */
    public static int maximumX(PayXManaCost cost) {
        if (cost.maximumX() == null) {
            return Integer.MAX_VALUE;
        }
        if (cost.maximumX() instanceof Fixed fixed) {
            return Math.max(0, fixed.value());
        }
        throw new IllegalArgumentException("Read the limit of X before paying it: " + cost);
    }

    /**
     * The most X {@code payerId} could pay {@code cost} with, from their pool and the mana their untapped sources could
     * still add (they may activate mana abilities while asked, CR 605.3a), as a resolution-time cost: Powerstone mana
     * and mana spendable only on costs with {X} count. An estimate for the question's upper bound; the payment checks the
     * pool.
     */
    public int mostXPayable(GameData gameData, UUID payerId, PayXManaCost cost) {
        ManaCost mana = new ManaCost(cost.manaCost());
        ManaPool pool = gameData.playerManaPools.get(payerId);
        ManaSpendContext context = resolutionCost(gameData, payerId);
        int most = pool == null ? 0 : mana.calculateMaxXForResolutionCost(pool, context);
        if (potentialManaService != null) {
            ManaPool potential = potentialManaService.buildManaWindowPoolForSpecialAction(gameData, payerId);
            new ManaRestriction.XCosts().applyTo(potential, ManaColor.COLORLESS,
                    potentialManaService.potentialXCostOnlyMana(gameData, payerId));
            most = Math.max(most, mana.calculateMaxXForResolutionCost(potential, context));
        }
        return Math.min(most, maximumX(cost));
    }

    /**
     * Asks {@code payerId} for the X of {@code cost} (CR 107.3f): one number from 0 (not paying) to
     * {@link #mostXPayable}, at least 1 as they are asked only when they could possibly pay X = 1; a mana payment, so
     * they may activate mana abilities while asked (CR 605.3a). The answer resumes the waiting resolution. The prompt
     * and the source's name are rendered for the payer, so a face-down source is named only to a payer who may look at
     * it (CR 708.5, 708.6).
     */
    public void askX(GameData gameData, UUID payerId, PayXManaCost cost, GameText prompt, GameText sourceName) {
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(payerId, 0,
                Math.max(1, mostXPayable(gameData, payerId, cost)), prompt, sourceName, true, cost.manaCost()));
    }

    /** {@code mana}'s cost as a {@link ManaCost}, or {@code null} for a life-only payment. */
    public static ManaCost manaCostOf(PayManaCost mana) {
        if (mana.genericReduction() != null || mana.genericIncrease() != null || mana.useSourceManaCost()
                || mana.useObjectManaCost() || mana.timesPaid() != null) {
            throw new IllegalArgumentException("Read the mana cost before paying it: " + mana);
        }
        if (mana.manaCost() == null || mana.manaCost().isEmpty()) {
            return null;
        }
        ManaCost cost = new ManaCost(mana.manaCost(), mana.forCumulativeUpkeep());
        return mana.announcedX() ? cost.asAnnouncedXCost() : cost;
    }

    /**
     * The life {@code payerId} pays with {@code mana} (its life part plus 2 for each {B} paid with life under K'rrik), or
     * -1 when they can't pay it in full; {@code potential} counts the mana they could still make (the question), else
     * only their pool (the answer).
     */
    private int lifeForMana(GameData gameData, UUID payerId, PayManaCost mana, boolean potential) {
        ManaCost cost = phyrexianPayment(gameData, payerId, manaCostOf(mana), potential);
        if (cost == UNPAYABLE) {
            return -1;
        }
        int lifeForPhyrexian = cost != null && cost.hasPhyrexianMana()
                ? cost.payPhyrexianManaAuto(new ManaPool(gameData.playerManaPools.get(payerId)),
                resolutionCost(gameData, payerId), 0) : 0;
        int life = mana.lifeAmount() + lifeForPhyrexian;
        return canPayLife(gameData, payerId, life) ? life : -1;
    }

    /**
     * A mana payment {@code payerId} makes while a spell or ability resolves, which may spend the restricted mana units
     * of their pool that such a payment meets (CR 106.6).
     */
    private ManaSpendContext resolutionCost(GameData gameData, UUID payerId) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, payerId, new ManaPaidFor.ResolutionCost());
    }

    /** {@link #phyrexianPayment}'s answer for mana that can't be paid. */
    private static final ManaCost UNPAYABLE = new ManaCost("{0}");

    /**
     * {@code cost} as {@code payerId} pays it: its Phyrexian symbols with their colour, else 2 life each (the mana check
     * leaves them out; CR 107.4f), {B} with 2 life under K'rrik, Son of Yawgmoth when the mana falls short; {@link #UNPAYABLE} when the mana can't be paid,
     * {@code null} for no mana.
     */
    private ManaCost phyrexianPayment(GameData gameData, UUID payerId, ManaCost cost, boolean potential) {
        if (cost == null) {
            return null;
        }
        if (canPayManaNow(gameData, payerId, cost, potential)) {
            return cost;
        }
        ManaCost blackAsLife = cost.withBlackManaAsPhyrexian();
        if (blackAsLife == cost || !gameQueryService.canPayBlackManaWithLife(gameData, payerId)
                || !canPayManaNow(gameData, payerId, blackAsLife, potential)) {
            return UNPAYABLE;
        }
        return blackAsLife;
    }

    private boolean canPayManaNow(GameData gameData, UUID payerId, ManaCost cost, boolean potential) {
        return potential ? canPayMana(gameData, payerId, cost)
                : cost.canPayResolutionCost(gameData.playerManaPools.get(payerId), resolutionCost(gameData, payerId));
    }

    private Outcome payMana(GameData gameData, Player payer, PayManaCost mana, Payment payment) {
        UUID payerId = payer.getId();
        int life = lifeForMana(gameData, payerId, mana, false);
        if (life < 0) {
            return Outcome.NOT_PAID;
        }
        ManaCost toPay = phyrexianPayment(gameData, payerId, manaCostOf(mana), false);
        ManaPool pool = gameData.playerManaPools.get(payerId);
        Runnable payManaThenLife = () -> {
            if (toPay != null) {
                int before = pool.getTotalAllMana();
                Map<ManaColor, Integer> typesBefore = pool.getAllManaTotals();
                ManaSpendContext context = resolutionCost(gameData, payerId);
                if (toPay.hasPhyrexianMana()) {
                    toPay.payPhyrexianManaAuto(pool, context, 0);
                }
                toPay.payResolutionCost(pool, context, 0);
                ActionEvents.taxPaid(gameData, payerId, payment.sourceControllerId(), before - pool.getTotalAllMana());
                recordManaPaid(payment.entry(), payerId, typesBefore, pool.getAllManaTotals());
            }
            if (life > 0) {
                lifeSupport.applyLifePayment(gameData, payerId, life, payment.sourceCard().getName());
            }
        };
        return payAskingDeathReplacementsFirst(gameData, payer, life, payment, payManaThenLife);
    }

    /**
     * Records the mana {@code payerId} just spent as the resolving entry's {@code PAY_MANA} step, in all and of each type
     * ("for each {B} or {R} spent this way": Balduvian Fallen's cumulative upkeep), so a later step or the reflexive
     * ability the payment makes reads it.
     */
    private static void recordManaPaid(StackEntry entry, UUID payerId, Map<ManaColor, Integer> before,
                                       Map<ManaColor, Integer> after) {
        if (entry == null) {
            return;
        }
        Map<ManaColor, Integer> spent = new java.util.EnumMap<>(ManaColor.class);
        before.forEach((color, amount) -> {
            int paid = amount - after.getOrDefault(color, 0);
            if (paid > 0) {
                spent.put(color, paid);
            }
        });
        entry.recordStep(StepKind.PAY_MANA, StepOutcome.ofManaPaid(payerId, spent));
    }

    private Outcome payLife(GameData gameData, Player payer, PayLifeCost cost, Payment payment) {
        CostContext context = sacrificeContext(gameData, payer, payment.sourceCard(), payment.entry());
        PayLifeCostHandler handler = (PayLifeCostHandler) costHandlers().handlerFor(cost);
        if (!handler.canPay(context, cost, 0)) {
            return Outcome.NOT_PAID;
        }
        return payAskingDeathReplacementsFirst(gameData, payer, handler.amount(context, cost, 0), payment,
                () -> handler.pay(context, cost, 0, CostObjects.NONE));
    }

    /**
     * Runs {@code payment}; paying life is losing it (CR 119.4), so when the payment answers a prompt (a "may" or the
     * X chosen while paying), a Lich's Duel Mastery sacrifice it would cause has its death replacements asked first
     * (CR 616.1), and the answer is completed again once they are chosen ({@link Outcome#ASKING}).
     */
    private Outcome payAskingDeathReplacementsFirst(GameData gameData, Player payer, int life, Payment payment,
                                                    Runnable pay) {
        GameData.DeathReplacementChoiceReplay replay = payment.answerReplay(payer);
        if (life <= 0 || replay == null || permanentChoiceHandlerService == null) {
            pay.run();
            return Outcome.PAID;
        }
        boolean stopped = permanentChoiceHandlerService.runAskingDeathReplacementsFirst(gameData, () -> {
            lifeSupport.askBeforeLifeLossesThatFollowAChange(gameData, Map.of(payer.getId(), life));
            pay.run();
        }, replay);
        return stopped ? Outcome.ASKING : Outcome.PAID;
    }

    private static boolean causedByOpponent(UUID payerId, Payment payment) {
        return payment.sourceControllerId() != null && !payment.sourceControllerId().equals(payerId);
    }

    private static int handSize(GameData gameData, UUID playerId) {
        List<Card> hand = gameData.playerHands.get(playerId);
        return hand == null ? 0 : hand.size();
    }

    private List<Integer> discardableIndices(GameData gameData, UUID payerId, DiscardCardTypeCost discard,
                                             Card sourceCard) {
        List<Card> hand = gameData.playerHands.getOrDefault(payerId, List.of());
        List<Card> candidates = costHandlers().handlerFor(discard)
                .candidates(resolutionContext(gameData, payerId, sourceCard, null), discard, 0).handCards();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (candidates.contains(hand.get(i))) {
                indices.add(i);
            }
        }
        return indices;
    }

    /**
     * The payer's permanents they could sacrifice for {@code filter}, judged from the resolving {@code entry}'s source
     * ("an Aura attached to Three Dog") and without that source when the cost leaves it out: none while the entry's
     * controller, an opponent, can't make them sacrifice (Sigarda, Host of Herons' rulings); never one that can't be
     * sacrificed or chosen, nor a creature token the asking triggered ability can't make its controller sacrifice
     * (CR 608.2d, 701.21a).
     */
    /** The permanents {@code payer} could sacrifice for {@code cost}, as its handler offers them for {@code payment}. */
    private <C extends CostEffect> List<UUID> sacrificeCandidates(GameData gameData, Player payer, C cost,
                                                                  Payment payment) {
        return costHandlers().handlerFor(cost).candidates(
                sacrificeContext(gameData, payer, payment.sourceCard(), payment.entry()), cost, 0).permanentIds();
    }

    /**
     * Sacrifices {@code permanentIds} for {@code cost} through its handler, as one event (CR 603.10a), recorded on the
     * resolution's sacrifice step; a death replacement was asked before.
     */
    private <C extends CostEffect> void paySacrifice(GameData gameData, Player payer, C cost, Card sourceCard,
                                                     StackEntry entry, List<UUID> permanentIds) {
        costHandlers().handlerFor(cost).pay(sacrificeContext(gameData, payer, sourceCard, entry), cost, 0,
                CostObjects.permanents(permanentIds));
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    /**
     * Sacrifices the permanents {@code playerId} chose for {@code cost} that they still control, their death
     * replacements asked first (CR 616.1), at the same time (CR 603.10a): each sees the others leave with it.
     */
    private <C extends CostEffect> void sacrificeChosen(GameData gameData, UUID playerId, C cost, Card sourceCard,
                                                        List<UUID> permanentIds) {
        List<Permanent> chosen = permanentIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(permanent -> permanent != null && playerId.equals(
                        gameQueryService.findPermanentController(gameData, permanent.getId())))
                .toList();
        destructionSupport.askDeathReplacementsBeforeSacrifice(gameData, chosen);
        paySacrifice(gameData, new Player(playerId, gameData.playerIdToName.get(playerId)), cost, sourceCard,
                gameData.pendingEffectResolutionEntry, chosen.stream().map(Permanent::getId).toList());
    }

    private static CostContext sacrificeContext(GameData gameData, UUID payerId, Card sourceCard, StackEntry entry) {
        return sacrificeContext(gameData, new Player(payerId, gameData.playerIdToName.get(payerId)), sourceCard, entry);
    }

    /** A sacrifice cost's context: paid for {@code entry}, whose source and controller the cost reads. */
    private static CostContext sacrificeContext(GameData gameData, Player payer, Card sourceCard, StackEntry entry) {
        return CostContext.resolutionOf(gameData, payer, sourceCard, entry);
    }


    /** Any tap cost, to find the tap cost's handler by. */
    private static final TapMultiplePermanentsCost TAP_COST_KEY = new TapMultiplePermanentsCost(1, null);

    private TapMultiplePermanentsCostHandler tapHandler() {
        return (TapMultiplePermanentsCostHandler) costHandlers().handlerFor(TAP_COST_KEY);
    }

    /** A tap cost's context: paid for {@code entry}, whose source a tap may leave out. */
    private static CostContext tapContext(GameData gameData, UUID payerId, Card sourceCard, StackEntry entry) {
        return tapContext(gameData, new Player(payerId, gameData.playerIdToName.get(payerId)), sourceCard, entry);
    }

    private static CostContext tapContext(GameData gameData, Player payer, Card sourceCard, StackEntry entry) {
        return CostContext.resolutionOf(gameData, payer, sourceCard, entry);
    }

    /** The X a tap cost of "X permanents" reads: the resolving entry's. */
    private static int tapX(StackEntry entry) {
        return entry == null ? 0 : entry.getXValue();
    }

    /**
     * Whether {@code exile} is "exile this spell" of a copy still on the stack: it is no card but can be exiled all the
     * same, and then ceases to exist (CR 704.5e; Dragon's Approach's ruling).
     */
    private static boolean exilesSpellCopy(StackEntry entry, ExileCardsCost exile) {
        return exile.cards() instanceof CardSubject.SourceObjectCard && entry != null && entry.isCopy()
                && !entry.getEntryType().isAbility() && !entry.isSpellMovedDuringResolution();
    }

    /**
     * The cards {@code exile} names for {@code entry} where they are expected to be (CR 400.7): graveyard cards, and the
     * resolving spell's own card while it is still on the stack ("exile this spell", Sphinx's Approach).
     */
    private List<SubjectResolutionService.LocatedCard> cardsToExile(GameData gameData, StackEntry entry,
                                                                    ExileCardsCost exile) {
        if (entry == null || subjectResolutionService == null) {
            return List.of();
        }
        return subjectResolutionService.locatedCards(gameData, entry, null, exile.cards()).stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD
                        || (located.zone() == Zone.STACK && !entry.isSpellMovedDuringResolution()))
                .toList();
    }
}
