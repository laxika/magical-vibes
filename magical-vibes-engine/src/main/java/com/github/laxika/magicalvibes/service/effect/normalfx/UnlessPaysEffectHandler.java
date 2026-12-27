package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardsCost;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.FlipCoinsCost;
import com.github.laxika.magicalvibes.model.effect.GainControlOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.OpponentCreatesTokensCost;
import com.github.laxika.magicalvibes.model.effect.OpponentGainsLifeCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.PayEchoCost;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardToHandCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.UnlessAnswer;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AllOfCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardHandCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GetPoisonCountersCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PayXManaCost;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.LandDropCost;
import com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SourceControllerDrawsCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * "[Do something] unless [a player pays a cost]" (CR 118.12a). The payer is asked as the effect resolves, the
 * resolution waiting on this effect; the answer ({@code MayAbilityHandlerService}) pays the cost and records the
 * payer's choice on the resolving entry ({@link StackEntry#setProgress}), and the resolution runs this effect again,
 * which {@code EffectResolutionService} then resolves as the branch the choice made ({@code ifPaid} or
 * {@code ifNotPaid}, CR 118.12: the choice to pay, not what happened). The choice is the entry's, not the game's, so a
 * question another ability asks while a payment's own choice is made (which card to discard, which creature to blight)
 * can't take it. A payer who has no way at all to pay the cost isn't asked and {@code ifNotPaid} resolves at once
 * ({@link #cannotBePaid}, {@link ResolutionCostPaymentService#couldPossiblyPay}, CR 118.3, 608.2d); one who might
 * still make the mana is asked, and an answer to pay without the resources pays nothing (CR 118.3). "Do this only
 * once each turn" (CR 603.2h): once its action was taken this turn, the payment can't be made again, and a paid answer
 * takes it.
 *
 * <p>An any-of ransom ("discard a card or pay {2}") a payer could pay in more than one way is one question with a list
 * ({@link ChoiceContext.RansomChoice}): each alternative they could pay and not paying, named by what it brings; with
 * one way left to pay it is that way's yes/no question. An all-of ransom ("pay
 * {1} and discard a card") is one question; accepted, it is paid only when every part can be paid from what the payer
 * has (CR 601.2h, 118.3), the mana first, then the other parts in Oracle order, a part that asks finishing before the
 * next is paid ({@link UnlessAnswer#partsToPay}).
 *
 * <p>Every player the payer subject names is asked, in APNAP order, every one even after another paid (CR 101.4: "any
 * player may pay"); the state is the entry's {@link UnlessAnswer}, the branch is chosen once after the last answer
 * ({@link #nextStep}): {@code ifPaid} if any of them paid. Mana paid for another player's object is a tax paid to that
 * player, payer by payer.
 *
 * <p>Paid together ({@link UnlessPaysEffect#paidTogether()}): an accepting player's choice is made now
 * ({@link ResolutionCostPaymentService#choose}: the permanents or cards picked, unasked when only that many could be,
 * never offered what an earlier choice promised), kept on the {@link UnlessAnswer} with nothing changed while the
 * others decide, and after the last answer every chosen payment is made together, before the branch
 * ({@link #paymentMadeTogether}, CR 101.4, 608.2e). No player receives priority while the players answer and a triggered ability waits to be put on the stack until one would (CR 603.3),
 * so paying as each player accepts and countering after the last answer, as the plain loop does, can't be told apart
 * from countering at the first payment ("as soon as any player performs the action", the PLC punisher rulings).
 *
     * <p>"For each [object] … unless" ({@link UnlessPaysEffect#forEach}): the objects are found once and asked about one
 * at a time in the APNAP order of their payers ({@link UnlessAnswer#remainingObjects}), each by its own payers (its
 * controller or owner, or every player the subject names); an object that left before its turn is skipped, but one an
 * earlier step of the resolution removed ("for each land destroyed this way") is asked about as it last existed, its
 * payer its last controller or owner (CR 608.2h). After the last answer the objects nobody paid for are recorded as the
 * entry's {@code CHOOSE} step, how many of them each player was asked about as its amount by player
 * ({@code AmountThisWay.notPaidFor()}), and {@code ifNotPaid}, which acts on them, resolves once (CR 608.2c, 101.4),
 * after the payments chosen for the others when they are paid together. Cards ({@link UnlessPaysEffect#forEachCard}) the same way,
 * in the subject's order, a card that left the zone it was found in skipped (CR 400.7), the unpaid ones recorded
 * where they are.
 *
 * <p>What can pay: the payer's mana pool and the mana they could still make (they may activate mana abilities while
 * asked, CR 605.3a); mana that can be spent only on {X} for an announced-X ransom; an X chosen while paying
 * ({@link PayXManaCost}), asked as one number (0 is not paying) and made the ability's X (CR 107.3f); 2 life for each {B} under K'rrik,
 * Son of Yawgmoth; life only while the payer can lose life (CR 119.4, 119.8); the other costs as
 * {@link ResolutionCostPaymentService} judges and pays them, through the shared actions. An amount read from the source
 * reads the source on the battlefield, else as it last existed (CR 608.2h). An echo cost ({@link PayEchoCost}) is
 * asked and paid as the cost it names ({@link #alternatives}).
 */
@Slf4j
@Component
public class UnlessPaysEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ResolutionCostPaymentService costPayment;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Autowired
    public UnlessPaysEffectHandler(SubjectResolutionService subjectResolutionService,
                                   AmountEvaluationService amountEvaluationService,
                                   GameQueryService gameQueryService, GameLogService gameLogService,
                                   ResolutionCostPaymentService costPayment,
                                   InteractionHandlerRegistry interactionHandlerRegistry) {
        this.subjectResolutionService = subjectResolutionService;
        this.amountEvaluationService = amountEvaluationService;
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.costPayment = costPayment;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
    }

    /**
     * A handler outside a Spring context, paying through a {@link ResolutionCostPaymentService} of its own, which pays
     * the costs that have a handler through {@code costHandlerRegistry}: that one counts only the mana in the payer's
     * pool, as it has no mana abilities to look at. It asks no list question.
     */
    public UnlessPaysEffectHandler(SubjectResolutionService subjectResolutionService,
                                   AmountEvaluationService amountEvaluationService,
                                   GameQueryService gameQueryService, GameLogService gameLogService,
                                   LifeSupport lifeSupport, CostHandlerRegistry costHandlerRegistry) {
        this(subjectResolutionService, amountEvaluationService, gameQueryService, gameLogService,
                new ResolutionCostPaymentService(gameQueryService, lifeSupport, costHandlerRegistry), null);
    }

    /**
     * One way to pay the ransom as it is paid now (every amount read), with its words.
     *
     * @param cost     the cost {@link ResolutionCostPaymentService} pays
     * @param action   the imperative the prompt asks ("Pay {2}", "Discard a card", "Blight 2")
     * @param done     what the log says the payer does ("pays {2}", "discards a card")
     * @param declined what the log says the payer chooses or declines to do ("pay {2}", "discard a card")
     */
    public record Ransom(CostEffect cost, String action, String done, String declined, boolean unpayable) {

        public Ransom(CostEffect cost, String action, String done, String declined) {
            this(cost, action, done, declined, false);
        }

        /** A cost that can't be paid (CR 118.6): the mana cost of a spell that has none, or a face-down spell's. */
        static Ransom unpayableMana() {
            return new Ransom(new PayManaCost("{0}"), "Pay its mana cost", "pays its mana cost", "pay its mana cost",
                    true);
        }

        /** A mana and / or life ransom: {@code manaCost} ({@code null} for none), X-only mana, and the life. */
        static Ransom ofManaAndLife(String manaCost, boolean xCost, int life) {
            return ofManaAndLife(manaCost, xCost, life, false);
        }

        /**
         * {@link #ofManaAndLife(String, boolean, int)} for a cumulative upkeep when {@code cumulativeUpkeep}: mana spendable
         * only on cumulative upkeep costs may pay it (Snowfall, Adarkar Unicorn).
         */
        static Ransom ofManaAndLife(String manaCost, boolean xCost, int life, boolean cumulativeUpkeep) {
            String text = manaCost == null ? life + " life" : life > 0 ? manaCost + " and " + life + " life" : manaCost;
            CostEffect cost = manaCost == null ? new PayLifeCost(life)
                    : new PayManaCost(manaCost, null, null, cumulativeUpkeep, life, false, xCost);
            return new Ransom(cost, "Pay " + text, "pays " + text, "pay " + text);
        }

        /** The mana to pay (an all-of ransom's mana part), or {@code null} when the ransom isn't (or has no) mana. */
        public String manaCost() {
            PayManaCost mana = cost instanceof AllOfCost allOf ? allOf.manaPart()
                    : cost instanceof PayManaCost single ? single : null;
            return mana != null && mana.manaCost() != null && !mana.manaCost().isEmpty() ? mana.manaCost() : null;
        }

        /** Whether mana spendable only on {X} may pay it. */
        public boolean xCost() {
            return cost instanceof PayManaCost mana && mana.announcedX();
        }

        /** Whether mana spendable only on cumulative upkeep costs may pay it. */
        public boolean cumulativeUpkeep() {
            return cost instanceof PayManaCost mana && mana.forCumulativeUpkeep();
        }

        /** The life paid with or instead of mana. */
        public int life() {
            return switch (cost) {
                case PayManaCost mana -> mana.lifeAmount();
                case PayLifeCost life -> ((Fixed) life.amount()).value();
                default -> 0;
            };
        }

        /** Whether this is a mana or life payment, whose answer is read from the question as asked. */
        public boolean manaOrLife() {
            return cost instanceof PayManaCost || cost instanceof PayLifeCost;
        }

        /** The cost as the mana and life prompts and log lines read it: "{2}", "3 life", "{2} and 2 life". */
        public String text() {
            return manaOrLife() ? action.substring("Pay ".length()) : action;
        }
    }

    /** What the resolution does with an "unless" effect before it asks anyone ({@link #nextStep}). */
    public enum Step {
        /** The first remaining payer is asked ({@link #resolve}). */
        ASK,
        /** Every payer answered and one chose to pay: {@code ifPaid}. */
        PAID,
        /** Every payer answered (or could pay in no way at all) and none paid: {@code ifNotPaid}. */
        NOT_PAID,
        /**
         * Nothing happens: the spell the effect is about left the stack, or a payment was made for every object of
         * "for each [object] … unless".
         */
        NOTHING,
        /** A part of an all-of ransom asks the payer a choice; the resolution waits on this effect for it. */
        PAYING
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return UnlessPaysEffect.class;
    }

    /**
     * Asks the first remaining payer of {@code effect}, the payer list {@link #nextStep} prepared (APNAP order, every
     * payer who has no way at all to pay left out): yes or no to the one way they could pay, or which of several.
     */
    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var unless = (UnlessPaysEffect) effect;
        int index = entry.getResolvingEffectIndex();
        if (entry.unlessAnswer(index) == null && nextStep(gameData, entry, unless, index) != Step.ASK) {
            return;
        }
        UnlessAnswer state = entry.unlessAnswer(index);
        if (state == null || state.currentPayer() == null) {
            return;
        }
        UUID payerId = state.currentPayer();
        List<Ransom> alternatives = alternatives(gameData, entry, unless, payerId, state.currentObject());
        if (alternatives.getFirst().cost() instanceof PayXManaCost xCost) {
            // The X is chosen while paying (CR 107.3f): one number, 0 not paying; mana abilities may be activated
            // meanwhile (CR 605.3a). The answer resumes this resolution, which reads it in nextStep.
            GameText.ObjectRef source = FaceDownVisibility.ref(gameData, entry);
            costPayment.askX(gameData, payerId, xCost, unless.prompt() != null ? GameText.plain(unless.prompt())
                    : GameText.builder().text("You may pay " + xCost.manaCost() + " for ").ref(source)
                    .text(". Choose X (0 = don't pay).").build(), GameText.of(source));
            return;
        }
        UUID object = state.currentObject();
        StackEntry spell = spellAskedAbout(gameData, entry, unless, object);
        GameText about = GameText.builder().append(suffix(gameData, entry, unless, spell))
                .append(spell != null ? GameText.empty() : objectSuffix(gameData, entry, unless,
                        object != null ? object : entry.getBoundTargetId())).build();
        UUID aboutId = object != null ? object : spell == null ? entry.getTargetId() : spell.getTargetableId();
        List<ChoiceContext.RansomChoice.Alternative> offered = new ArrayList<>();
        for (int place : state.alternatives()) {
            Ransom ransom = alternatives.get(place);
            GameText prompt = unless.prompt() != null && alternatives.size() == 1 ? GameText.plain(unless.prompt())
                    : GameText.builder().text(ransom.action()).append(about).text("?").build();
            offered.add(new ChoiceContext.RansomChoice.Alternative(place, ransom.cost(), new PendingMayAbility(
                    entry.getCard(), payerId, List.of(unless), prompt, aboutId, ransom.manaCost(),
                    entry.getSourcePermanentId(), 0, ransom.life(), null, null, null,
                    entry.getSourcePermanentSnapshot(), entry.getControllerId())));
        }
        if (offered.size() == 1) {
            gameData.resolvingMayEffectFromStack = true;
            gameData.pendingMayAbilities.addFirst(offered.getFirst().question());
            return;
        }
        ChoiceContext.RansomChoice choice = new ChoiceContext.RansomChoice(offered);
        List<ChoiceOption> options = new ArrayList<>();
        offered.forEach(way -> options.add(new ChoiceOption(way.key(),
                GameText.plain(alternatives.get(way.place()).action()))));
        options.add(new ChoiceOption(ChoiceContext.RansomChoice.DECLINE,
                notPayingLabel(gameData, entry, unless, payerId, spell)));
        gameData.rerunCurrentEffectAfterInteraction = true;
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(payerId, null, null, choice,
                options, GameText.builder().ref(FaceDownVisibility.ref(gameData, entry)).text(": choose what to do")
                .append(about).text(".").build()));
    }

    /**
     * Not paying an any-of ransom, named by what it brings the payer ("Lose 3 life"), so the list reads as the choice
     * it is; "Don't pay" where nothing happens to them or their spell, or what does has no short name.
     */
    private GameText notPayingLabel(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID payerId,
                                    StackEntry spell) {
        if (unless.counters() && spell != null) {
            return GameText.builder().text("Let ").ref(FaceDownVisibility.ref(gameData, spell))
                    .text(" be countered").build();
        }
        return switch (unless.ifNotPaid()) {
            case LoseLifeEffect lose when happensTo(gameData, entry, unless, lose.player(), payerId) ->
                    GameText.plain("Lose " + amountEvaluationService.evaluate(gameData, lose.amount(),
                            amountContext(gameData, entry)) + " life");
            case DealDamageEffect damage when happensTo(gameData, entry, unless, damage.players(), payerId) ->
                    GameText.plain("Be dealt " + amountEvaluationService.evaluate(gameData, damage.damage(),
                            amountContext(gameData, entry)) + " damage");
            case SacrificeSelfEffect self when self.subject() instanceof PermanentSubject.Source ->
                    GameText.builder().text("Sacrifice ").ref(FaceDownVisibility.ref(gameData, entry)).build();
            case DrawCardEffect draw when draw.amount() instanceof Fixed(int cards)
                    && !payerId.equals(entry.getControllerId()) && draw.player() instanceof PlayerSubject.You ->
                    GameText.plain("Have " + gameData.playerIdToName.get(entry.getControllerId()) + " draw "
                            + (cards == 1 ? "a card" : cards + " cards"));
            case null, default -> GameText.plain("Don't pay");
        };
    }

    private boolean happensTo(GameData gameData, StackEntry entry, UnlessPaysEffect unless, PlayerSubject players,
                              UUID payerId) {
        return players != null && subjectResolutionService.players(gameData, entry, unless, players).contains(payerId);
    }

    /**
     * Where the "unless" effect at {@code index} goes next as the resolution reaches it: on with the parts of an
     * all-of ransom still to pay ({@link Step#PAYING} while one asks); then, the payers named once on the first run
     * ({@code players(payer)}, APNAP, CR 101.4), each player who left the game or has no way at all to pay
     * ({@link ResolutionCostPaymentService#couldPossiblyPay}, CR 118.3, 608.2d) dropped, the first remaining one
     * asked ({@link Step#ASK}); with nobody left, the branch: {@code ifPaid} when one of them chose to pay, else
     * {@code ifNotPaid} (CR 118.12). A "do this only once each turn" action already taken this turn makes the payment
     * impossible (CR 603.2h).
     */
    public Step nextStep(GameData gameData, StackEntry entry, UnlessPaysEffect unless, int index) {
        UnlessAnswer state = entry.unlessAnswer(index);
        if (state != null && state.partsToPay().isEmpty() && unless.ransom() instanceof AllOfCost allOf
                && exilesTogether(allOf.parts())) {
            // Its last part asked which cards to exile and they are exiled now.
            gameData.closeExileBatch();
        }
        if (state != null && !state.partsToPay().isEmpty()) {
            UUID payingId = state.payingPlayerId();
            Player payer = new Player(payingId, gameData.playerIdToName.get(payingId));
            if (payParts(gameData, entry, index, payer, state.partsToPay(), new ResolutionCostPaymentService.Payment(
                    entry.getCard(), entry.getControllerId(), null, entry))
                    == ResolutionCostPaymentService.Outcome.ASKING) {
                return Step.PAYING;
            }
            state = entry.unlessAnswer(index);
        }
        if (state != null && state.currentPayer() != null && gameData.chosenXValue != null
                && unless.ransom() instanceof PayXManaCost) {
            Step asked = answerX(gameData, entry, unless, state);
            if (asked != null) {
                return asked;
            }
            state = entry.unlessAnswer(index);
        }
        if (state == null && unless.asksForEachObject()) {
            List<UUID> objects = objectsToAskAbout(gameData, entry, unless);
            state = UnlessAnswer.askingAbout(index, objects,
                    objects.isEmpty() ? List.of() : objectPayers(gameData, entry, unless, objects.getFirst()));
        }
        if (state == null) {
            List<UUID> payers = payers(gameData, entry, unless);
            if (payers == null) {
                return Step.NOTHING;
            }
            int times = times(gameData, entry, unless);
            state = UnlessAnswer.asking(index, times == 1 ? payers : payers.stream()
                    .flatMap(payer -> Collections.nCopies(times, payer).stream()).toList());
        }
        boolean actionTaken = onceEachTurnActionTaken(gameData, entry);
        while (true) {
            while (state.currentPayer() != null) {
                UUID head = state.currentPayer();
                List<Integer> payable = actionTaken || !gameData.playerIds.contains(head) ? List.of()
                        : payable(gameData, entry, head,
                        alternatives(gameData, entry, unless, head, state.currentObject()),
                        state.alternatives(), unless.paidTogether() ? state.choices() : List.of());
                if (!payable.isEmpty()) {
                    state = state.offering(payable);
                    break;
                }
                state = state.answered(false);
            }
            if (state.currentPayer() != null || state.currentObject() == null) {
                break;
            }
            // Every payer answered for this object: on to the next one still on the battlefield.
            state = nextObject(gameData, entry, unless, state, false);
            while (state.currentObject() != null && objectGone(gameData, entry, unless, state.currentObject())) {
                state = nextObject(gameData, entry, unless, state, true);
            }
            if (state.currentObject() == null) {
                break;
            }
        }
        if (state.currentPayer() == null && unless.asksForEachObject()) {
            // The branch acts once on every object nobody paid for, together (CR 608.2c, 101.4).
            List<UUID> unpaid = state.unpaidObjectIds();
            entry.recordStep(StepKind.CHOOSE, unpaid.isEmpty() ? StepOutcome.NONE
                    : (unless.forEachCard() != null ? unpaidCards(gameData, entry, unless, unpaid)
                    : StepOutcome.ofObjects(unpaid, unpaid.stream()
                            .map(id -> subjectResolutionService.controllerOf(gameData, entry, unless, id))
                            .filter(java.util.Objects::nonNull).distinct().toList()))
                    .withAmountByPlayer(notPaidForByPlayer(gameData, entry, unless, unpaid)));
            if (unless.paidTogether() && !state.choices().isEmpty()) {
                // The choices wait on the entry for paymentMadeTogether, made before the branch.
                entry.setProgress(state);
            } else {
                entry.endProgress(index);
            }
            return unpaid.isEmpty() ? Step.NOTHING : Step.NOT_PAID;
        }
        if (state.currentPayer() == null) {
            // "Those who didn't pay" (eachUnless) reads the payers who chose to pay (CR 101.4). No other branch reads
            // them, so another "unless" keeps the accepted players of an earlier "each player may" choice of the entry.
            if (unless.perPayer()) {
                entry.setAcceptedPlayerIds(state.paidPlayerIds());
            }
            if (unless.paidTogether() && state.anyPaid()) {
                // The choices wait on the entry for paymentMadeTogether, which the resolution asks next.
                entry.setProgress(state);
                return Step.PAID;
            }
            entry.endProgress(index);
            return state.anyPaid() ? Step.PAID : Step.NOT_PAID;
        }
        entry.setProgress(state);
        return Step.ASK;
    }

    /** How many times each payer chooses before anything happens ({@link UnlessPaysEffect#repeated}). */
    private int times(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        return unless.times() == null ? 1 : Math.max(0,
                amountEvaluationService.evaluate(gameData, unless.times(), amountContext(gameData, entry)));
    }

    /**
     * What the answers bring once {@link #nextStep} found every payer answered: {@code ifPaid} when one {@code paid},
     * else {@code ifNotPaid}; {@code null} for nothing. When each payer chose several times
     * ({@link UnlessPaysEffect#repeated}), one branch for each time somebody didn't pay for, a payer's payments
     * counted for the first of their times ("loses 4 life the appropriate number of times"). It reads the choices, so
     * it is asked before {@link #paymentMadeTogether}.
     */
    public CardEffect branch(GameData gameData, StackEntry entry, UnlessPaysEffect unless, int index, boolean paid) {
        if (unless.times() == null) {
            return paid ? unless.ifPaid() : unless.ifNotPaid();
        }
        UnlessAnswer state = entry.unlessAnswer(index);
        Map<UUID, Long> payments = state == null ? Map.of() : state.choices().stream()
                .collect(Collectors.groupingBy(UnlessAnswer.Choice::payerId, Collectors.counting()));
        List<UUID> payers = payers(gameData, entry, unless);
        List<CardEffect> branches = new ArrayList<>();
        for (int time = 1; time <= times(gameData, entry, unless); time++) {
            int count = time;
            List<UUID> paying = payers.stream().filter(payer -> payments.getOrDefault(payer, 0L) >= count).toList();
            if (paying.size() < payers.size()) {
                branches.add(new RepeatEffect(new RepeatEffect.ForAccepted(paying), unless.ifPaid()));
            }
        }
        return branches.isEmpty() ? null : branches.size() == 1 ? branches.getFirst() : new SequenceEffect(branches);
    }

    /**
     * The payer's answer to an X chosen while paying ({@link PayXManaCost}, asked by {@link #resolve}): 0 is not paying;
     * an X above its limit or one their pool can't pay now is asked again, the payer having been able to tap for it
     * while asked (CR 605.3a, 118.3); otherwise the cost with that X is paid through the resolution-time payment (the
     * {@code PAY_MANA} step, K'rrik's life, Powerstone mana: not a spell) and that X becomes the ability's X (CR 107.3f),
     * read by the branch and by a reflexive "when you do" it makes (CR 603.12). Paying {B} with life is losing it
     * (CR 119.4): a Lich's Duel Mastery sacrifice it would cause has its death replacements chosen first (CR 616.1),
     * and the X answer is then completed again.
     *
     * @return {@link Step#ASK} when the payer is asked again, {@link Step#PAYING} while a death replacement is chosen
     *         first, {@code null} when the answer is recorded
     */
    private Step answerX(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UnlessAnswer state) {
        int x = gameData.chosenXValue;
        gameData.chosenXValue = null;
        UUID payerId = state.currentPayer();
        String payerName = gameData.playerIdToName.get(payerId);
        Ransom ransom = alternatives(gameData, entry, unless, payerId, null).getFirst();
        PayXManaCost xCost = (PayXManaCost) ransom.cost();
        if (x <= 0) {
            gameLogService.append(gameData, GameLog.text(payerName + " declines to " + ransom.declined() + "."));
            entry.setProgress(state.answered(false));
            return null;
        }
        PayManaCost paid = ResolutionCostPaymentService.paidWith(xCost, x);
        if (x > ResolutionCostPaymentService.maximumX(xCost)
                || !costPayment.canPayNow(gameData, payerId, paid, entry.getCard(), entry)) {
            gameLogService.append(gameData, GameLog.text(payerName + " can't pay " + xCost.withX(x)
                    + " (tap mana sources, then choose X again)."));
            return Step.ASK;
        }
        Player payer = new Player(payerId, payerName);
        GameData.InteractionAnswerReplay replay = new GameData.InteractionAnswerReplay(payer,
                new PendingInteraction.XValueChoice(payerId, 0, x, GameText.plain(""),
                        GameText.of(FaceDownVisibility.ref(gameData, entry)), true, xCost.manaCost()),
                new InteractionAnswer.NumberChosen(x));
        if (costPayment.pay(gameData, payer, paid, new ResolutionCostPaymentService.Payment(entry.getCard(),
                entry.getControllerId(), null, entry, replay)) == ResolutionCostPaymentService.Outcome.ASKING) {
            return Step.PAYING;
        }
        // The text defines no other X for the ability, so this one replaces what the entry kept there (an attack
        // trigger keeps the number of attackers).
        entry.setXValue(x);
        // Paying is taking the action of "do this only once each turn" (CR 603.2h).
        TriggeredAbilityStackService.markActionTaken(gameData, entry);
        gameLogService.append(gameData, GameLog.text(payerName + " pays " + xCost.withX(x) + "."));
        log.info("Game {} - {} pays {} ({})", gameData.id, payerName, xCost.withX(x), entry.getCard().getName());
        entry.setProgress(state.answered(true));
        return null;
    }

    /**
     * How many of the {@code unpaid} objects each player was asked about: each object counted for its payers
     * ({@code AmountThisWay.notPaidFor()}: "the unpaid lands that player controlled").
     */
    private java.util.Map<UUID, Integer> notPaidForByPlayer(GameData gameData, StackEntry entry, UnlessPaysEffect unless,
                                                            List<UUID> unpaid) {
        java.util.Map<UUID, Integer> byPlayer = new java.util.LinkedHashMap<>();
        for (UUID objectId : unpaid) {
            for (UUID payer : objectPayers(gameData, entry, unless, objectId)) {
                byPlayer.merge(payer, 1, Integer::sum);
            }
        }
        return byPlayer;
    }

    /**
     * The objects "for each [object] … unless" asks about, found once (CR 608.2h): those of {@code unless.forEach()} on
     * the battlefield, and those an earlier step of the resolution removed, as they last existed ("for each land
     * destroyed this way"), in the APNAP order of the player who answers for them (CR 101.4): their controller, or
     * their owner for "its owner", in the order the subject names them within one player's.
     */
    private List<UUID> objectsToAskAbout(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        if (unless.forEachCard() != null) {
            // The cards in the order the subject names them; every one is asked about by the same payers.
            return cardsToAskAbout(gameData, entry, unless).stream().map(located -> located.card().getId())
                    .distinct().toList();
        }
        List<UUID> apnap = subjectResolutionService.players(gameData, entry, unless, Subjects.eachPlayer());
        List<UUID> objects = new ArrayList<>(subjectResolutionService.permanentIds(gameData, entry, unless,
                unless.forEach()).stream()
                .distinct()
                .filter(id -> !objectGone(gameData, entry, unless, id))
                .toList());
        boolean byOwner = unless.payer() instanceof PlayerSubject.OwnerOf && unless.payerReadPerObject();
        objects.sort(Comparator.comparingInt(id -> {
            UUID player = byOwner ? subjectResolutionService.ownerOf(gameData, entry, unless, id)
                    : subjectResolutionService.controllerOf(gameData, entry, unless, id);
            int place = apnap.indexOf(player);
            return place < 0 ? Integer.MAX_VALUE : place;
        }));
        return objects;
    }

    /** The cards of {@code unless.forEachCard()} where it names them now (CR 400.7: a card that moved isn't named). */
    private List<SubjectResolutionService.LocatedCard> cardsToAskAbout(GameData gameData, StackEntry entry,
                                                                     UnlessPaysEffect unless) {
        return subjectResolutionService.locatedCards(gameData, entry, unless, unless.forEachCard());
    }

    /**
     * Whether the object asked about left before its turn came: a permanent no longer on the battlefield that no earlier
     * step of the resolution removed (one that did is asked about as it last existed), a spell or ability no longer on
     * the stack, a card no longer where the
     * subject found it (CR 400.7); nothing is done to it (CR 608.2h).
     */
    private boolean objectGone(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID objectId) {
        if (unless.forEachCard() != null) {
            return cardsToAskAbout(gameData, entry, unless).stream()
                    .noneMatch(located -> located.card().getId().equals(objectId));
        }
        return gameQueryService.findPermanentById(gameData, objectId) == null
                && spellOnStack(gameData, objectId) == null
                && !entry.getResolutionResults().removedThisResolution(objectId);
    }

    /**
     * The unpaid cards of "for each [card] … unless" as a {@code CHOOSE} step: each where it is, bound to that stay,
     * so {@code cardsThisWay(CHOOSE)} names it there (as {@code ChooseCardEffect} records its cards).
     */
    private StepOutcome unpaidCards(GameData gameData, StackEntry entry, UnlessPaysEffect unless, List<UUID> unpaid) {
        List<UUID> cardIds = new ArrayList<>();
        List<UUID> ownerIds = new ArrayList<>();
        List<com.github.laxika.magicalvibes.model.MovedCard> moved = new ArrayList<>();
        for (SubjectResolutionService.LocatedCard located : cardsToAskAbout(gameData, entry, unless)) {
            UUID cardId = located.card().getId();
            if (!unpaid.contains(cardId) || cardIds.contains(cardId)) {
                continue;
            }
            cardIds.add(cardId);
            if (located.ownerId() != null && !ownerIds.contains(located.ownerId())) {
                ownerIds.add(located.ownerId());
            }
            moved.add(gameData.boundToStay(new com.github.laxika.magicalvibes.model.MovedCard(cardId, cardId,
                    located.zone(), located.ownerId())));
        }
        return cardIds.isEmpty() ? StepOutcome.NONE : StepOutcome.ofObjects(cardIds, ownerIds, moved);
    }

    /**
     * The players asked to pay for {@code objectId}: its controller or owner as it is now, or as it last existed once
     * it left ({@code controllerOf} / {@code ownerOf} the objects, CR 608.2h), else every player the payer subject
     * names, in APNAP order.
     */
    private List<UUID> objectPayers(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID objectId) {
        if (!unless.payerReadPerObject()) {
            return subjectResolutionService.players(gameData, entry, unless, unless.payer());
        }
        UUID player = unless.payer() instanceof PlayerSubject.OwnerOf
                ? subjectResolutionService.ownerOf(gameData, entry, unless, objectId)
                : subjectResolutionService.controllerOf(gameData, entry, unless, objectId);
        return player == null ? List.of() : List.of(player);
    }

    /**
     * {@code state} after every payer answered for its object ({@code skipped}: the object was gone): the next object
     * is asked about, by its own payers.
     */
    private UnlessAnswer nextObject(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UnlessAnswer state,
                                    boolean skipped) {
        List<UUID> objects = state.remainingObjects();
        UUID next = objects.size() > 1 ? objects.get(1) : null;
        return state.nextObject(skipped, next == null || objectGone(gameData, entry, unless, next)
                ? List.of() : objectPayers(gameData, entry, unless, next));
    }

    /**
     * " for Lantern Kami": the object "for each [object] … unless" asks about, or the target a "for each of those
     * creatures" repetition is about ({@code RepeatEffect.forEachTarget}), as a reference, so the payer the
     * question is sent to reads a face-down permanent's name only if they may look at it (CR 708.5); a card by its
     * name, as the cards it asks about are revealed ({@link UnlessPaysEffect#forEachCard}).
     */
    private GameText objectSuffix(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID objectId) {
        if (objectId == null) {
            return GameText.empty();
        }
        if (unless.forEachCard() != null) {
            return cardsToAskAbout(gameData, entry, unless).stream()
                    .filter(located -> located.card().getId().equals(objectId))
                    .findFirst()
                    .map(located -> GameText.builder().text(" for ")
                            .ref(FaceDownVisibility.ref(gameData, located.card())).build())
                    .orElse(GameText.empty());
        }
        Permanent object = gameQueryService.findPermanentById(gameData, objectId);
        if (object == null) {
            object = ConditionEvaluationService.lastKnownPermanent(gameData, objectId);
        }
        return object == null ? GameText.empty()
                : GameText.builder().text(" for ").ref(FaceDownVisibility.ref(gameData, object)).build();
    }

    /**
     * The steps paying {@code unless}'s ransom for every player who chose to pay it, once {@link #nextStep} found every
     * payer answered with one paying ({@link Step#PAID}), or after the last object of "for each [object] … unless" with
     * one paid for, to be resolved before the branch: none unless it is paid together
     * ({@link UnlessPaysEffect#paidTogether()}), which each answer only chose
     * ({@link ResolutionCostPaymentService#payTogether}). The choices are taken off the entry.
     */
    public List<CardEffect> paymentMadeTogether(GameData gameData, StackEntry entry, UnlessPaysEffect unless,
                                                int index) {
        UnlessAnswer state = entry.unlessAnswer(index);
        if (!unless.paidTogether() || state == null) {
            return List.of();
        }
        entry.endProgress(index);
        return costPayment.payTogether(gameData, entry,
                alternatives(gameData, entry, unless).stream().map(Ransom::cost).toList(), state.choices());
    }

    /**
     * Whether none of {@code unless}'s payers could pay its ransom in any way now, so none would be asked and its
     * {@code ifNotPaid} happens (CR 118.3, 608.2d). It changes nothing; the resolution decides through
     * {@link #nextStep}.
     */
    public boolean cannotBePaid(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        List<UUID> payers = payers(gameData, entry, unless);
        if (payers == null) {
            return false;
        }
        if (onceEachTurnActionTaken(gameData, entry)) {
            return true;
        }
        return payers.stream().allMatch(payerId -> payable(gameData, entry, payerId,
                alternatives(gameData, entry, unless, payerId, null), List.of(), List.of()).isEmpty());
    }

    /**
     * Whether a player already chose to pay the "unless" payment the waiting resolution asks about: another payment by
     * the next player asked changes nothing (an AI declines it). Never for a branch decided by each payer's own choice
     * ({@link UnlessPaysEffect#perPayer()}).
     */
    public static boolean anotherPlayerAlreadyPaid(GameData gameData) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        int index = gameData.pendingEffectResolutionIndex;
        if (entry == null || index < 0 || index >= entry.getEffectsToResolve().size()
                || !(entry.getEffectsToResolve().get(index) instanceof UnlessPaysEffect)) {
            return false;
        }
        UnlessAnswer state = entry.unlessAnswer(index);
        // "Each of them … unless they pay": a payment pays only for its payer (eachUnless).
        return state != null && state.anyPaid()
                && !((UnlessPaysEffect) entry.getEffectsToResolve().get(index)).perPayer();
    }

    /** Whether the entry's "do this only once each turn" action was already taken this turn (CR 603.2h). */
    private static boolean onceEachTurnActionTaken(GameData gameData, StackEntry entry) {
        return entry.marksOnceEachTurnAction() && TriggeredAbilityStackService.actionTaken(gameData, entry);
    }

    /**
     * The players who may pay, in APNAP order (CR 101.4), or {@code null}: none when the spell or ability the branch
     * is about is no longer on the stack (an earlier instruction countered it "instead", Bring the Ending), as there
     * is nothing left to pay for.
     */
    private List<UUID> payers(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        if ((unless.counters() || unless.retargets()) && !unless.asksForEachObject()
                && spellAskedAbout(gameData, entry, unless, null) == null) {
            return null;
        }
        return subjectResolutionService.players(gameData, entry, unless, unless.payer());
    }

    /**
     * The spell or ability the counter or the retarget of {@code unless} acts on, while it is on the stack: the
     * {@code object} asked about for "each spell and ability … unless".
     */
    private StackEntry spellAskedAbout(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID object) {
        if (object != null) {
            return unless.counters() ? spellOnStack(gameData, object) : null;
        }
        PermanentSubject spell = unless.counters() ? unless.counteredSpell()
                : unless.retargets() ? Subjects.targetSpell() : null;
        return spell == null ? null : subjectResolutionService.spellOnStack(gameData, entry, spell);
    }

    /**
     * " to prevent Shock from being countered": the spell the question is about, as a reference, so a face-down spell
     * is named only to a payer who may look at it (CR 708.5).
     */
    private static GameText suffix(GameData gameData, StackEntry entry, UnlessPaysEffect unless, StackEntry spell) {
        if (spell == null) {
            if (unless.countersIfPaid()) {
                StackEntry triggering = triggeringSpell(gameData, entry);
                return triggering == null ? GameText.empty()
                        : GameText.builder().text(" to counter ").ref(FaceDownVisibility.ref(gameData, triggering))
                        .build();
            }
            return GameText.empty();
        }
        GameText.ObjectRef name = FaceDownVisibility.ref(gameData, spell);
        return unless.counters()
                ? GameText.builder().text(" to prevent ").ref(name).text(" from being countered").build()
                : GameText.builder().text(" to keep ").ref(name).text(" from being retargeted").build();
    }

    /** The spell whose casting triggered the entry: on the stack, else as it last was there. */
    private static StackEntry triggeringSpell(GameData gameData, StackEntry entry) {
        UUID triggeringCardId = entry.getTriggeringCardId();
        return gameData.stack.stream()
                .filter(stackEntry -> triggeringCardId != null && stackEntry.isIdentifiedBy(triggeringCardId))
                .findFirst()
                .orElse(entry.getTriggeringSpellSnapshot());
    }

    /**
     * The places of the {@code alternatives} that {@code payerId} could pay, of those still {@code offered} to them
     * (empty before they were asked: every one), besides what the {@code chosen} payments together already promise.
     */
    private List<Integer> payable(GameData gameData, StackEntry entry, UUID payerId, List<Ransom> alternatives,
                                  List<Integer> offered, List<UnlessAnswer.Choice> chosen) {
        List<Integer> payable = new ArrayList<>();
        for (int place = 0; place < alternatives.size(); place++) {
            Ransom ransom = alternatives.get(place);
            if (!offered.isEmpty() && !offered.contains(place) || ransom.unpayable()
                    || !costPayment.couldPossiblyPay(gameData, payerId, ransom.cost(), entry.getCard(), entry,
                    chosen)) {
                continue;
            }
            payable.add(place);
        }
        return payable;
    }

    /**
     * {@code unless}'s ransom with its amounts read as it resolves; an any-of ransom's alternatives in order. A life
     * payment is read for the effect's controller ({@link #alternatives(GameData, StackEntry, UnlessPaysEffect, UUID,
     * UUID)} reads it for another payer).
     */
    public List<Ransom> alternatives(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        return alternatives(gameData, entry, unless, entry.getControllerId(), null);
    }

    /**
     * {@code unless}'s ransom as {@code payerId} would pay it: a life amount is read against the payer ("half their
     * life, rounded up": Temporal Extortion), every other amount against the resolving entry; "that creature's mana
     * cost" ({@link PayManaCost#ofObjectAskedAbout()}) against {@code objectId}, the object a "for each [object] …
     * unless" asks about ({@code null} for none: then that mana cost can't be paid).
     */
    public List<Ransom> alternatives(GameData gameData, StackEntry entry, UnlessPaysEffect unless, UUID payerId,
                                     UUID objectId) {
        CostEffect asked = unless.ransom() instanceof PayEchoCost echo ? echoCost(gameData, entry, echo)
                : unless.ransom();
        if (asked instanceof AnyOfCost anyOf) {
            return anyOf.alternatives().stream().map(cost -> ransom(gameData, entry, cost, payerId, objectId))
                    .toList();
        }
        return List.of(ransom(gameData, entry, asked, payerId, objectId));
    }

    /**
     * Echo's cost as it is paid now (CR 702.30a): the cost it names, an {X} read as the ability resolves (Volcano
     * Hellion's ruling: the life total then). Under "you may pay {0} rather than pay the echo cost for permanents you
     * control" (Thick-Skinned Goblin) the payer may pay that, or the echo cost, or neither (its ruling): the
     * alternative first, then the echo cost.
     */
    private CostEffect echoCost(GameData gameData, StackEntry entry, PayEchoCost echo) {
        CostEffect printed = echo.handCardCost() != null ? echo.handCardCost()
                : echo.cost() != null ? echo.cost()
                : echo.dynamicEchoCost() != null ? PayManaCost.withGenericIncrease("{0}", echo.dynamicEchoCost())
                : new PayManaCost(echo.echoCost());
        String alternative = gameQueryService.findAlternativeEchoCost(gameData, entry.getControllerId());
        if (alternative == null
                || printed instanceof PayManaCost mana && mana.genericIncrease() == null
                && alternative.equals(mana.manaCost())) {
            return printed;
        }
        return AnyOfCost.of(new PayManaCost(alternative), printed);
    }

    /** {@code unless}'s ransom with its amounts read as it resolves (the first alternative of an any-of ransom). */
    public Ransom ransom(GameData gameData, StackEntry entry, UnlessPaysEffect unless) {
        return alternatives(gameData, entry, unless).getFirst();
    }

    private Ransom ransom(GameData gameData, StackEntry entry, CostEffect cost, UUID payerId, UUID objectId) {
        return switch (cost) {
            case PayManaCost mana when mana.useObjectManaCost() -> {
                Permanent object = objectId == null ? null : gameQueryService.findPermanentById(gameData, objectId);
                String manaCost = object == null ? null : permanentManaCost(gameData, object);
                if (manaCost != null && mana.genericReduction() != null) {
                    manaCost = reduceGenericCost(manaCost, amountEvaluationService.evaluate(gameData,
                            mana.genericReduction(), amountContext(gameData, entry)));
                }
                yield manaCost == null ? Ransom.unpayableMana() : Ransom.ofManaAndLife(manaCost, false, 0);
            }
            case PayManaCost mana when mana.useTriggeringSpellManaCost() -> {
                String manaCost = triggeringSpellManaCost(gameData, entry);
                yield manaCost == null ? Ransom.unpayableMana() : Ransom.ofManaAndLife(manaCost, false, 0);
            }
            case PayManaCost mana when mana.useSourceManaCost() -> {
                String manaCost = sourceManaCost(gameData, entry);
                yield manaCost == null ? Ransom.unpayableMana() : Ransom.ofManaAndLife(manaCost, false, 0);
            }
            case PayManaCost mana -> Ransom.ofManaAndLife(manaCost(gameData, entry, mana), mana.announcedX(),
                    mana.lifeAmount(), mana.forCumulativeUpkeep());
            case PayXManaCost xCost -> new Ransom(xCost.maximumX() == null ? xCost
                    : new PayXManaCost(xCost.manaCost(), new Fixed(Math.max(0, amountEvaluationService.evaluate(
                            gameData, xCost.maximumX(), amountContext(gameData, entry))))),
                    "Pay " + xCost.manaCost(), "pays " + xCost.manaCost(), "pay " + xCost.manaCost());
            case PayLifeCost life -> Ransom.ofManaAndLife(null, false, Math.max(0,
                    amountEvaluationService.evaluate(gameData, life.amount(),
                            amountContext(gameData, entry).withControllerId(payerId))));
            case DiscardCardTypeCost discard -> {
                String kind = discard.label() == null ? "" : discard.label() + " ";
                String card = discard.count() > 1 ? countWord(discard.count()) + " " + kind + "cards"
                        : discard.label() == null ? "a card" : article(discard.label()) + " card";
                yield new Ransom(cost, "Discard " + card, "discards " + card, "discard " + card);
            }
            case DiscardRandomCardCost ignored ->
                    new Ransom(cost, "Discard a card at random", "discards a card at random",
                            "discard a card at random");
            case DiscardHandCost ignored ->
                    new Ransom(cost, "Discard your hand", "discards their hand", "discard their hand");
            case SacrificePermanentCost sacrifice -> {
                String what = sacrifice.multiple()
                        ? countWord(sacrifice.count()) + " "
                                + (sacrifice.description() == null ? "permanents" : sacrifice.description())
                        : article(sacrifice.description() == null ? "permanent" : sacrifice.description());
                yield new Ransom(cost, "Sacrifice " + what, "sacrifices " + what, "sacrifice " + what);
            }
            case PutCounterOnControlledCreatureCost blight -> new Ransom(cost, "Blight " + blight.count(),
                    "blights " + blight.count(), "blight " + blight.count());
            case CollectEvidenceCost evidence -> new Ransom(cost, "Collect evidence " + evidence.minimumManaValue(),
                    "collects evidence " + evidence.minimumManaValue(),
                    "collect evidence " + evidence.minimumManaValue());
            case ExileCardsFromGraveyardCost exile when exile.allForm() -> new Ransom(cost,
                    "Exile all cards from your graveyard",
                    "exiles all cards from their graveyard", "exile all cards from their graveyard");
            case GetPoisonCountersCost poison -> {
                String counters = poison.count() + " poison counter" + (poison.count() == 1 ? "" : "s");
                yield new Ransom(cost, "Get " + counters, "gets " + counters, "get " + counters);
            }
            case DamageFromSourceCost damage -> {
                int amount = amountEvaluationService.evaluate(gameData, damage.amount(), amountContext(gameData, entry));
                String dealer = FaceDownVisibility.ref(gameData, entry).renderPublic();
                yield new Ransom(new DamageFromSourceCost(new Fixed(amount)),
                        "Have " + dealer + " deal " + amount + " damage to you",
                        "has " + dealer + " deal " + amount + " damage to them",
                        "have " + dealer + " deal " + amount + " damage to them");
            }
            case WaterbendCost waterbend -> {
                String text = "{" + waterbend.amount() + "} using waterbend";
                yield new Ransom(cost, "Pay " + text, "pays " + text, "pay " + text);
            }
            case SacrificeSelfCost ignored -> {
                String source = FaceDownVisibility.ref(gameData, entry).renderPublic();
                yield new Ransom(cost, "Sacrifice " + source, "sacrifices " + source, "sacrifice " + source);
            }
            case ExileCardsFromGraveyardCost exile -> {
                String cards = exile.count() == 1 ? "a card" : exile.count() + " cards";
                yield new Ransom(cost, "Exile " + cards + " from your graveyard",
                        "exiles " + cards + " from their graveyard", "exile " + cards + " from their graveyard");
            }
            case TapMultiplePermanentsCost tap -> {
                int count = tap.count() instanceof Fixed fixed ? fixed.value() : 1;
                String what = (count == 1 ? tap.excludeSource() ? "another " : "an " : countWord(count) + " ")
                        + "untapped "
                        + (tap.description() != null ? tap.description() : count == 1 ? "permanent" : "permanents");
                yield new Ransom(cost, "Tap " + what + " you control", "taps " + what,
                        "tap " + what);
            }
            case ExileCardsCost exile when exile.cards() instanceof CardSubject.SourceObjectCard ->
                    new Ransom(cost, "Exile this spell", "exiles this spell", "exile this spell");
            case ExileCardsCost ignored -> new Ransom(cost, "Exile that card", "exiles that card",
                    "exile that card");
            case SourceControllerDrawsCost draw -> {
                String drawer = gameData.playerIdToName.get(entry.getControllerId());
                String cards = draw.count() == 1 ? "a card" : draw.count() + " cards";
                yield new Ransom(cost, "Have " + drawer + " draw " + cards, "has " + drawer + " draw " + cards,
                        "have " + drawer + " draw " + cards);
            }
            case ReturnPermanentToHandCost toHand when toHand.count() > 1 -> {
                String what = countWord(toHand.count()) + " "
                        + (toHand.description() == null ? "permanents you control" : toHand.description());
                yield new Ransom(cost, "Return " + what + " to their owner's hand",
                        "returns " + what + " to their owner's hand", "return " + what + " to their owner's hand");
            }
            case ReturnPermanentToHandCost toHand -> {
                String what = article(toHand.description() == null ? "permanent you control" : toHand.description());
                yield new Ransom(cost, "Return " + what + " to its owner's hand",
                        "returns " + what + " to its owner's hand", "return " + what + " to its owner's hand");
            }
            case PayEnergyCost energy -> {
                int amount = Math.max(0, amountEvaluationService.evaluate(gameData, energy.amount(),
                        amountContext(gameData, entry)));
                String text = amount == 0 ? "0 {E}" : "{E}".repeat(amount);
                yield new Ransom(new PayEnergyCost(amount), "Pay " + text, "pays " + text, "pay " + text);
            }
            case ExileTopCardOfGraveyardCost top -> {
                String what = "the top " + (top.requiredType() == null ? ""
                        : top.requiredType().name().toLowerCase() + " ") + "card of ";
                yield new Ransom(cost, "Exile " + what + "your graveyard", "exiles " + what + "their graveyard",
                        "exile " + what + "their graveyard");
            }
            case RemoveCounterFromSourceCost counters -> {
                String what = counters(counters.count(), counters.counterType()) + " from "
                        + FaceDownVisibility.ref(gameData, entry).renderPublic();
                yield new Ransom(cost, "Remove " + what, "removes " + what, "remove " + what);
            }
            case RemoveCounterFromControlledPermanentCost counters -> {
                CounterType kind = counters.allowedCounterTypes().size() == 1
                        ? counters.allowedCounterTypes().getFirst() : CounterType.ANY;
                String what = counters(counters.count(), kind) + (counters.count() == 1
                        ? " from a permanent you control" : " from among permanents you control");
                yield new Ransom(cost, "Remove " + what, "removes " + what, "remove " + what);
            }
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom when bottom.fromSingleGraveyard() -> {
                String what = countWord(bottom.count()) + " cards from a single graveyard"
                        + (bottom.payments() == 1 ? "" : ", " + countWord(bottom.payments()) + " times,");
                yield new Ransom(cost, "Put " + what + " on the bottom of their owner's library",
                        "puts " + what + " on the bottom of their owner's library",
                        "put " + what + " on the bottom of their owner's library");
            }
            case PutCardsFromGraveyardOnBottomOfLibraryCost bottom -> {
                String cards = bottom.count() == 1 ? "a card" : countWord(bottom.count()) + " cards";
                yield new Ransom(cost, "Put " + cards + " from your graveyard on the bottom of your library",
                        "puts " + cards + " from their graveyard on the bottom of their library",
                        "put " + cards + " from their graveyard on the bottom of their library");
            }
            case ReturnCardFromGraveyardToHandCost toHand -> {
                String card = article(CardPredicateUtils.describeFilter(toHand.predicate()));
                yield new Ransom(cost, "Return " + card + " from your graveyard to your hand",
                        "returns " + card + " from their graveyard to their hand",
                        "return " + card + " from their graveyard to their hand");
            }
            case MillControllerCost mill -> {
                String cards = mill.count() == 1 ? "a card" : countWord(mill.count()) + " cards";
                yield new Ransom(cost, "Mill " + cards, "mills " + cards, "mill " + cards);
            }
            case PutCounterOnSourceCost counter -> {
                String what = counters(counter.count(), counter.counterType()) + " on "
                        + FaceDownVisibility.ref(gameData, entry).renderPublic();
                yield new Ransom(cost, "Put " + what, "puts " + what, "put " + what);
            }
            case PutCardFromHandOnTopOfLibraryCost ignored -> new Ransom(cost,
                    "Put a card from your hand on top of your library",
                    "puts a card from their hand on top of their library",
                    "put a card from their hand on top of their library");
            case LandDropCost ignored -> new Ransom(cost, "Pay {D}",
                    "pays {D}", "pay {D}");
            case SacrificeCreaturesWithTotalPowerCost power -> {
                String what = "creatures with total power " + power.totalPower() + " or greater";
                yield new Ransom(cost, "Sacrifice " + what, "sacrifices " + what, "sacrifice " + what);
            }
            case FlipCoinsCost flip -> {
                String coins = flip.count() == 1 ? "a coin" : countWord(flip.count()) + " coins";
                yield new Ransom(cost, "Flip " + coins, "flips " + coins, "flip " + coins);
            }
            case OpponentCreatesTokensCost tokens -> {
                String what = tokens.count() == 1 ? article(tokens.tokenTemplate().tokenName() + " token")
                        : countWord(tokens.count()) + " " + tokens.tokenTemplate().tokenName() + " tokens";
                yield new Ransom(cost, "Have an opponent create " + what, "has an opponent create " + what,
                        "have an opponent create " + what);
            }
            case PutCounterOnOpponentCreatureCost counters -> {
                String what = counters.count() == 1
                        ? counters(1, counters.counterType()) + " on a creature an opponent controls"
                        : counters(counters.count(), counters.counterType())
                                + " on creatures an opponent controls, one at a time";
                yield new Ransom(cost, "Put " + what, "puts " + what, "put " + what);
            }
            case DrawCardsCost draw -> {
                String cards = draw.count() == 1 ? "a card" : countWord(draw.count()) + " cards";
                yield new Ransom(cost, "Draw " + cards, "draws " + cards, "draw " + cards);
            }
            case ExileTopCardOfLibraryCost exile -> {
                String what = exile.count() == 1 ? "the top card" : "the top " + countWord(exile.count()) + " cards";
                yield new Ransom(cost, "Exile " + what + " of your library", "exiles " + what + " of their library",
                        "exile " + what + " of their library");
            }
            case OpponentGainsLifeCost life -> new Ransom(cost, "Have an opponent gain " + life.amount() + " life",
                    "has an opponent gain " + life.amount() + " life", "have an opponent gain " + life.amount()
                            + " life");
            case GainControlOfPermanentsCost control -> {
                String what = control.count() == 1 ? "a permanent" : countWord(control.count()) + " permanents";
                yield new Ransom(cost, "Gain control of " + what + " you don't control",
                        "gains control of " + what, "gain control of " + what);
            }
            case AllOfCost allOf -> {
                List<Ransom> parts = allOf.parts().stream()
                        .map(part -> ransom(gameData, entry, part, payerId, objectId)).toList();
                if (parts.stream().anyMatch(Ransom::unpayable)) {
                    yield Ransom.unpayableMana();
                }
                yield new Ransom(new AllOfCost(parts.stream().map(Ransom::cost).toList()),
                        joined(parts.stream().map(Ransom::action).toList()),
                        joined(parts.stream().map(Ransom::done).toList()),
                        joined(parts.stream().map(Ransom::declined).toList()));
            }
            default -> throw new IllegalStateException("No resolution-time payment for the ransom " + cost);
        };
    }

    /** "Pay {1}" and "Discard a card" as "Pay {1} and discard a card". */
    private static String joined(List<String> phrases) {
        StringBuilder text = new StringBuilder(phrases.getFirst());
        for (String phrase : phrases.subList(1, phrases.size())) {
            text.append(" and ").append(Character.toLowerCase(phrase.charAt(0))).append(phrase.substring(1));
        }
        return text.toString();
    }

    /**
     * "That spell's mana cost": the triggering spell's, on the stack or as it last was there, its announced X
     * included, no increase or reduction applied (Ice Cave's ruling), or {@code null} when it can't be paid: a spell
     * cast face down has no mana cost (CR 708.2), and no mana cost can't be paid (CR 118.6).
     */
    private static String triggeringSpellManaCost(GameData gameData, StackEntry entry) {
        StackEntry spell = triggeringSpell(gameData, entry);
        if (spell == null || spell.isCastFaceDown()) {
            return null;
        }
        String manaCost = manaCostString(gameData, spell.getCard(), spell.getCard().getId());
        return manaCost == null ? null : manaCost.replace("{X}", "{" + spell.getXValue() + "}");
    }

    /**
     * The mana cost of {@code values} with the perpetual changes of the card {@code cardId}, as a mana cost string, or
     * {@code null} when it has none; a cost no perpetual change touched keeps its printed string.
     */
    private static String manaCostString(GameData gameData, Card values, UUID cardId) {
        ManaCost cost = gameData.manaCostOf(values, cardId);
        if (cost == null) {
            return null;
        }
        if (cost == values.getParsedManaCost()) {
            return values.getManaCost().isEmpty() ? null : values.getManaCost();
        }
        return cost.toManaCostString();
    }

    /**
     * "Its mana cost" of the source ("sacrifice this artifact unless you pay its mana cost"): the source permanent's, on
     * the battlefield or as it last existed (CR 608.2h), an {X} in it being 0; {@code null} when it can't be paid: a
     * face-down permanent has no mana cost (CR 708.2), and no mana cost can't be paid (CR 118.6).
     */
    private String sourceManaCost(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        if (source != null) {
            return permanentManaCost(gameData, source);
        }
        String manaCost = manaCostString(gameData, entry.getCard(), entry.getCard().getId());
        return manaCost == null ? null : manaCost.replace("{X}", "{0}");
    }

    /**
     * The mana cost of {@code permanent} as it is (or last was) on the battlefield, an {X} in it being 0, or
     * {@code null} when it can't be paid: a face-down permanent has no mana cost (CR 708.2), and no mana cost can't be
     * paid (CR 118.6).
     */
    private static String permanentManaCost(GameData gameData, Permanent permanent) {
        if (permanent.isFaceDown()) {
            return null;
        }
        String manaCost = manaCostString(gameData, permanent.getCard(), permanent.getOriginalCard() != null
                ? permanent.getOriginalCard().getId() : permanent.getCard().getId());
        return manaCost == null ? null : manaCost.replace("{X}", "{0}");
    }

    /**
     * {@code manaCost} with its generic mana reduced by {@code reduction}, to 0 at the least; colored, hybrid and other
     * symbols stay, {@code "{0}"} when nothing does. What is left over once the plain generic part is used up applies to
     * monocolored hybrid symbols such as {@code {2/W}}, paid with generic mana for the reduced amount (Reaper King
     * ruling, 2008-05-01: a generic reduction applies to a monocolored hybrid symbol only when it is paid with generic
     * mana).
     */
    private static String reduceGenericCost(String manaCost, int reduction) {
        String cost = manaCost == null ? "" : manaCost;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\{([^}]+)}").matcher(cost);
        int generic = 0;
        List<Integer> monocoloredHybrids = new ArrayList<>();
        List<String> monocoloredHybridSymbols = new ArrayList<>();
        StringBuilder others = new StringBuilder();
        while (matcher.find()) {
            String symbol = matcher.group(1);
            try {
                generic += Integer.parseInt(symbol);
            } catch (NumberFormatException notGeneric) {
                if (symbol.matches("\\d+/[WUBRG]")) {
                    monocoloredHybrids.add(Integer.parseInt(symbol.substring(0, symbol.indexOf('/'))));
                    monocoloredHybridSymbols.add(symbol);
                } else {
                    others.append('{').append(symbol).append('}');
                }
            }
        }
        int remaining = reduction;
        int genericReduction = Math.min(generic, remaining);
        generic -= genericReduction;
        remaining -= genericReduction;
        for (int i = 0; i < monocoloredHybrids.size(); i++) {
            int hybridGeneric = monocoloredHybrids.get(i);
            if (remaining > 0 && hybridGeneric > 0) {
                int taken = Math.min(remaining, hybridGeneric);
                remaining -= taken;
                generic += hybridGeneric - taken;
            } else {
                others.append('{').append(monocoloredHybridSymbols.get(i)).append('}');
            }
        }
        StringBuilder result = new StringBuilder();
        if (generic > 0 || others.length() == 0) {
            result.append('{').append(generic).append('}');
        }
        result.append(others);
        return result.toString();
    }

    /** "two", "three" … for the small counts a ransom names, else the digits. */
    private static String countWord(int count) {
        return switch (count) {
            case 2 -> "two";
            case 3 -> "three";
            case 4 -> "four";
            case 5 -> "five";
            default -> String.valueOf(count);
        };
    }

    /** "a +1/+1 counter", "two oil counters", "a counter" (any kind). */
    private static String counters(int count, CounterType kind) {
        String name = switch (kind) {
            case ANY -> "";
            case PLUS_ONE_PLUS_ONE -> "+1/+1 ";
            case MINUS_ONE_MINUS_ONE -> "-1/-1 ";
            default -> kind.name().toLowerCase().replace('_', ' ') + " ";
        };
        if (count == 1) {
            return article(name + "counter");
        }
        return countWord(count) + " " + name + "counters";
    }

    /** "a creature", "an Island"; a description that already reads with its determiner ("another creature") as it is. */
    private static String article(String noun) {
        if (noun.startsWith("another ") || noun.startsWith("a ") || noun.startsWith("an ") || noun.startsWith("that ")) {
            return noun;
        }
        return ("aeiou".indexOf(Character.toLowerCase(noun.charAt(0))) >= 0 ? "an " : "a ") + noun;
    }

    private String manaCost(GameData gameData, StackEntry entry, PayManaCost mana) {
        if (mana.timesPaid() != null) {
            int times = amountEvaluationService.evaluate(gameData, mana.timesPaid(), amountContext(gameData, entry));
            return times <= 0 ? "{0}" : mana.manaCost().repeat(times);
        }
        if (mana.announcedX()) {
            return "{" + entry.getXValue() + "}";
        }
        if (mana.genericIncrease() == null && mana.genericReduction() == null) {
            return mana.manaCost();
        }
        AmountContext context = amountContext(gameData, entry);
        int delta = mana.genericIncrease() == null ? 0
                : amountEvaluationService.evaluate(gameData, mana.genericIncrease(), context);
        if (mana.genericReduction() != null) {
            delta -= amountEvaluationService.evaluate(gameData, mana.genericReduction(), context);
        }
        ManaCost base = new ManaCost(mana.manaCost());
        StringBuilder cost = new StringBuilder();
        int generic = Math.max(0, base.getGenericCost() + delta);
        if (generic > 0 || base.getColoredCosts().isEmpty()) {
            cost.append('{').append(generic).append('}');
        }
        base.getColoredCosts().forEach((color, count) -> cost.append(("{" + color.getCode() + "}").repeat(count)));
        return cost.toString();
    }

    /** An amount read from the source reads it on the battlefield, else as it last existed (CR 608.2h). */
    private AmountContext amountContext(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return AmountContext.forStackEntry(entry, source != null ? source : entry.getSourcePermanentSnapshot());
    }

    /** Whether {@code playerId} could pay {@code amount} life (CR 119.4, 119.8): {@link ResolutionCostPaymentService#canPayLife}. */
    public boolean canPayLife(GameData gameData, UUID playerId, int amount) {
        return costPayment.canPayLife(gameData, playerId, amount);
    }

    /**
     * {@code player}'s answer to {@code ability}, the question {@link #resolve} asked (or that of the alternative chosen
     * from its list, the first of {@link UnlessAnswer#alternatives}) for the resolution waiting in
     * {@code gameData.pendingEffectResolutionEntry}. Accepted, the choice to pay is recorded on that entry and the
     * ransom paid: at once (the mana from their pool, {B} with 2 life under K'rrik when the mana falls short, then the
     * life; a random discard; poison counters; the damage), or by a prompt whose completion resumes the resolution
     * (the card to discard, the permanents to sacrifice, the creature to blight, the evidence, the waterbend taps).
     * Accepted without the resources (CR 118.3), the other alternatives they were offered of an any-of ransom are asked
     * about; with none left, or declined, the choice not to pay is recorded. Paying life is losing it (CR 119.4): a Lich's Duel Mastery sacrifice it would
     * cause has its death replacements chosen first (CR 616.1), and the answer is then completed again.
     *
     * @return {@code true} when the resolution goes on now, {@code false} while a prompt finishes the payment
     */
    public boolean answer(GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
                          UnlessPaysEffect unless) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            throw new IllegalStateException("No resolution waits for the answer to "
                    + ability.description().renderPublic());
        }
        int index = gameData.pendingEffectResolutionIndex;
        UnlessAnswer state = entry.unlessAnswer(index);
        if (state == null || !player.getId().equals(state.currentPayer())) {
            throw new IllegalStateException(player.getUsername() + " isn't asked to pay for "
                    + ability.description().renderPublic());
        }
        List<Ransom> alternatives = alternatives(gameData, entry, unless, player.getId(), state.currentObject());
        Ransom ransom = alternatives.get(state.alternatives().getFirst());
        if (ransom.manaOrLife()) {
            // The mana and life as the question carried them: the payer may have tapped for it while asked.
            ransom = Ransom.ofManaAndLife(ability.manaCost(), ransom.xCost(), ability.additionalLifeCost(),
                    ransom.cumulativeUpkeep());
        }
        StackEntry spell = unless.counters() || unless.retargets()
                ? spellOnStack(gameData, ability.targetCardId()) : null;
        if (accepted && !ransom.unpayable()) {
            ResolutionCostPaymentService.Payment payment = new ResolutionCostPaymentService.Payment(
                    ability.sourceCard(), ability.sourceControllerId(), ability, entry);
            ResolutionCostPaymentService.Outcome outcome;
            if (unless.paidTogether()) {
                // Chosen now, paid with the others' choices after the last answer (CR 101.4).
                ResolutionCostPaymentService.Choice choice = costPayment.choose(gameData, player, ransom.cost(),
                        payment, state.choices());
                outcome = choice.outcome();
                if (outcome == ResolutionCostPaymentService.Outcome.PAID) {
                    entry.setProgress(state.promising(choice.objectIds()));
                }
                if (outcome != ResolutionCostPaymentService.Outcome.NOT_PAID) {
                    TriggeredAbilityStackService.markActionTaken(gameData, entry);
                    logPaid(gameData, player, "chooses to " + ransom.declined(), unless, spell, ability);
                    return outcome == ResolutionCostPaymentService.Outcome.PAID;
                }
            } else if (ransom.cost() instanceof AllOfCost allOf) {
                // All or nothing (CR 601.2h, 118.3): every part payable from what they have now, or nothing is paid.
                if (costPayment.canPayNow(gameData, player.getId(), allOf, ability.sourceCard(), entry)) {
                    entry.setProgress(state.answered(true));
                    outcome = payParts(gameData, entry, index, player, manaFirst(allOf), payment);
                } else {
                    outcome = ResolutionCostPaymentService.Outcome.NOT_PAID;
                }
            } else {
                outcome = costPayment.pay(gameData, player, ransom.cost(), payment);
                if (outcome == ResolutionCostPaymentService.Outcome.ASKING
                        && (ransom.manaOrLife() || ransom.cost() instanceof FlipCoinsCost)) {
                    // Lich's Duel Mastery's death replacements, or Krark's Thumb's kept results, are chosen first;
                    // this answer is completed again.
                    return false;
                }
                if (outcome != ResolutionCostPaymentService.Outcome.NOT_PAID) {
                    entry.setProgress(state.answered(true));
                }
            }
            if (outcome != ResolutionCostPaymentService.Outcome.NOT_PAID) {
                // Paying is taking the action of "do this only once each turn" (CR 603.2h).
                TriggeredAbilityStackService.markActionTaken(gameData, entry);
            }
            if (outcome == ResolutionCostPaymentService.Outcome.ASKING) {
                // Paid by the prompt's answer: the choice to pay is made now, the payment comes with the answer.
                logPaid(gameData, player, "chooses to " + ransom.declined(), unless, spell, ability);
                return false;
            }
            if (outcome == ResolutionCostPaymentService.Outcome.PAID) {
                logPaid(gameData, player, ransom.done(), unless, spell, ability);
                return true;
            }
        }
        String outcome = accepted ? " can't " + ransom.declined()
                : " declines to " + state.alternatives().stream().map(place -> alternatives.get(place).declined())
                .collect(Collectors.joining(" or "));
        if (!accepted && spell != null && unless.counters() && !counterable(gameData, spell, ability)) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + outcome + ". ",
                    spell.getCard(), " cannot be countered."));
        } else {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + outcome + "."));
        }
        log.info("Game {} - {}{} ({})", gameData.id, player.getUsername(), outcome, ability.sourceCard().getName());
        entry.setProgress(accepted ? state.withoutChosenAlternative() : state.answered(false));
        return true;
    }

    /** An all-of ransom's parts in payment order: the mana first, then the others as the text lists them. */
    private static List<CostEffect> manaFirst(AllOfCost allOf) {
        return allOf.parts().stream()
                .sorted(Comparator.comparingInt(part -> part instanceof PayManaCost ? 0 : 1))
                .toList();
    }

    /**
     * Pays {@code parts} for {@code payer} in order; a part that asks ({@link ResolutionCostPaymentService.Outcome#ASKING})
     * keeps the rest on the entry's {@link UnlessAnswer}, paid by {@link #nextStep} once its prompt is answered and the
     * resolution comes back to this effect.
     */
    private ResolutionCostPaymentService.Outcome payParts(GameData gameData, StackEntry entry, int index,
                                                          Player payer, List<CostEffect> parts,
                                                          ResolutionCostPaymentService.Payment payment) {
        List<CostEffect> rest = new ArrayList<>(parts);
        if (exilesTogether(parts)) {
            gameData.openExileBatch();
        }
        while (!rest.isEmpty()) {
            CostEffect part = rest.removeFirst();
            ResolutionCostPaymentService.Outcome outcome = costPayment.pay(gameData, payer, part, payment);
            if (outcome == ResolutionCostPaymentService.Outcome.ASKING) {
                UnlessAnswer state = entry.unlessAnswer(index);
                if (state != null) {
                    entry.setProgress(state.paying(payer.getId(), rest));
                }
                return outcome;
            }
        }
        UnlessAnswer state = entry.unlessAnswer(index);
        if (state != null) {
            entry.setProgress(state.paying(payer.getId(), List.of()));
        }
        gameData.closeExileBatch();
        return ResolutionCostPaymentService.Outcome.PAID;
    }

    /** Whether {@code parts} exile more than one thing ("exile this spell and four cards"), which is one event. */
    private static boolean exilesTogether(List<CostEffect> parts) {
        return parts.stream().filter(part -> part instanceof ExileCardsCost
                || part instanceof ExileCardsFromGraveyardCost).count() > 1;
    }

    private void logPaid(GameData gameData, Player player, String done, UnlessPaysEffect unless, StackEntry spell,
                         PendingMayAbility ability) {
        if (spell != null) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " " + done + ". ",
                    spell.getCard(), unless.counters() ? " is not countered." : " keeps its target."));
        } else {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " " + done + "."));
        }
        log.info("Game {} - {} {} ({})", gameData.id, player.getUsername(), done, ability.sourceCard().getName());
    }

    private static StackEntry spellOnStack(GameData gameData, UUID targetableId) {
        if (targetableId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(targetableId))
                .findFirst()
                .orElse(null);
    }

    /** Whether the spell the payer declined to pay for can be countered, for the decline's log line. */
    private boolean counterable(GameData gameData, StackEntry spell, PendingMayAbility ability) {
        if (spell.getEntryType().isAbility()) {
            return !gameQueryService.areAbilitiesUncounterable(gameData);
        }
        return !gameQueryService.isUncounterable(gameData, spell.getCard())
                && !gameQueryService.isProtectedFromCounterBySourceCard(
                gameData, spell.getControllerId(), ability.sourceCard());
    }
}
