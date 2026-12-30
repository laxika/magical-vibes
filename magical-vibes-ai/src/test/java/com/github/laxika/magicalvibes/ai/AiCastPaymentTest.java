package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.a.AxebaneGuardian;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.b.BorosGuildgate;
import com.github.laxika.magicalvibes.cards.d.Dismember;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GatecreeperVine;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.SiegeWurm;
import com.github.laxika.magicalvibes.cards.v.VeinfireBorderpost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class AiCastPaymentTest {

    private GameTestHarness harness;
    private Player player;
    private GameData gd;
    private AiCastPayment castPayment;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player = harness.getPlayer1();
        gd = harness.getGameData();
        harness.skipMulligan();
        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService(),
                harness.getGameActionAvailabilityService().manaSpendRules());
        castPayment = new AiCastPayment(manaManager, harness.getGameQueryService(),
                harness.getCastingCostService());
    }

    private AiManaManager.ManaTapAction tap() {
        return (index, abilityIndex) -> {
            if (abilityIndex == null) {
                harness.getGameService().tapPermanent(gd, player, index, ManaPaymentIntent.unspecified());
            } else {
                harness.getGameService().activateAbility(gd, player, index, abilityIndex, null, null, null, null,
                        null, ManaPaymentIntent.unspecified());
            }
        };
    }

    /** Stops a cascade hit taxed by Thalia at its payment step, with a Mountain to pay the tax. */
    private PendingInteraction.ColorChoice taxedCascadeHitAtPayment() {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player, List.of());
        harness.addToBattlefield(harness.getPlayer2(), new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player, new Mountain());
        harness.setLibrary(player, List.of(new Divination()));
        harness.castFromHand(player, new BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.getGameService().handleInteractionAnswer(gd, player, new InteractionAnswer.LibraryCardChosen(0));
        gd.status = GameStatus.RUNNING;
        PendingInteraction.ColorChoice payment = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(payment.context()).isInstanceOfSatisfying(ChoiceContext.CastStepChoice.class,
                step -> assertThat(step.step()).isEqualTo(CastStep.PAYMENT));
        return payment;
    }

    private List<Permanent> mountains() {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Mountain"))
                .toList();
    }

    @Test
    @DisplayName("A cast worth paying for taps its caster's land for the cost and is paid")
    void tapsLandsAndPaysACastWorthIt() {
        PendingInteraction.ColorChoice payment = taxedCascadeHitAtPayment();

        String answer = castPayment.answerPayment(gd, player.getId(), payment, false, () -> true, tap());

        assertThat(answer).isEqualTo(CastAnnouncer.PAY);
        assertThat(mountains()).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A cast not worth paying for taps nothing and isn't cast")
    void declinesACastNotWorthIt() {
        PendingInteraction.ColorChoice payment = taxedCascadeHitAtPayment();

        String answer = castPayment.answerPayment(gd, player.getId(), payment, false, () -> false, tap());

        assertThat(answer).isEqualTo(CastAnnouncer.DONT_PAY);
        assertThat(mountains()).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A cast it must make that no plan pays is left uncast with nothing tapped or given up")
    void leavesACastItMustMakeButCantPayFor() {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Card mine = new HowlingMine();
        harness.setHand(player, List.of(mine));
        harness.addToBattlefield(player, new AshnodsAltar());
        harness.addToBattlefield(player, new GrizzlyBears());
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CastSessionService.class)
                .castFromHand(gd, player, player.getId(), mine.getId(),
                        new CastSource.ResolutionCast(true, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST)
                                .castIfAble(), false));
        gd.status = GameStatus.RUNNING;

        assertThat(answerPayment()).isEqualTo(CastAnnouncer.PAY);
        assertThat(answerPayment()).isEqualTo(CastAnnouncer.DONT_PAY);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player.getId())).containsExactly(mine);
        assertThat(gd.playerBattlefields.get(player.getId())).hasSize(2).noneMatch(Permanent::isTapped);
    }

    /** Answers the payment step as the AI does and returns that answer. */
    private String answerPayment() {
        PendingInteraction.ColorChoice payment = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        String answer = castPayment.answerPayment(gd, player.getId(), payment, false, () -> true, tap());
        harness.getGameService().handleInteractionAnswer(gd, player, new InteractionAnswer.ListOptionChosen(answer));
        return answer;
    }

    @Test
    @DisplayName("Only the Phyrexian symbols its mana sources can't pay are paid with life")
    void paysWithLifeOnlyThePhyrexianSymbolsItsManaCantPay() {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Card dismember = new Dismember();
        harness.setHand(player, List.of(dismember));
        harness.addToBattlefield(player, new Swamp());
        harness.addToBattlefield(player, new Mountain());
        harness.addToBattlefield(harness.getPlayer2(), new GrizzlyBears());
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CastSessionService.class)
                .castFromHand(gd, player, player.getId(), dismember.getId(),
                        new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST),
                        false));
        gd.status = GameStatus.RUNNING;
        PendingInteraction.XValueChoice phyrexian = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(phyrexian.castStep().step()).isEqualTo(CastStep.PHYREXIAN);

        // {1}{B/P}{B/P} with a Swamp and a Mountain: one {B/P} paid with the Swamp, the other with 2 life.
        assertThat(castPayment.phyrexianLifeSymbols(gd, player.getId(), phyrexian)).isOne();
    }

    @Test
    @DisplayName("Colored mana a cost increase adds counts toward the Phyrexian symbols paid with life")
    void countsColoredCostIncreaseWhenPayingPhyrexianSymbolsWithLife() {
        mainPhaseWith(3, Swamp::new);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player, new Island());
        }
        harness.addToBattlefield(player, new Derelor());
        Card krrik = new KrrikSonOfYawgmoth();
        harness.setHand(player, List.of(krrik));
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CastSessionService.class)
                .castFromHand(gd, player, player.getId(), krrik.getId(),
                        new CastSource.ResolutionCast(false, false, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST),
                        false));
        gd.status = GameStatus.RUNNING;
        PendingInteraction.XValueChoice phyrexian = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(phyrexian.castStep().step()).isEqualTo(CastStep.PHYREXIAN);

        assertThat(castPayment.phyrexianLifeSymbols(gd, player.getId(), phyrexian)).isEqualTo(2);
    }

    @Test
    @DisplayName("The colors of mana chosen as sources are tapped are those the payment was planned with")
    void choosesThePlannedManaColors() {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player, new BorosGuildgate());
        harness.addToBattlefieldAndReturn(player, new AxebaneGuardian()).setSummoningSick(false);
        harness.addToBattlefield(player, new GatecreeperVine());
        gd.status = GameStatus.RUNNING;
        AiManaManager manaManager = new AiManaManager(harness.getGameQueryService(),
                harness.getGameActionAvailabilityService().potentialManaService(),
                harness.getGameActionAvailabilityService().manaSpendRules());
        AiManaManager.ManaTapAction tapping = tap();

        // The Gate's {R} beside the Guardian's two mana in any combination of colors.
        ManaBill bill = new ManaBill(new ManaCost("{R}{U}{B}"), new ManaPaidFor.ResolutionCost(), PaymentWorth.ABILITY);
        manaManager.pay(gd, player.getId(), bill, new AiManaManager.ManaTapAction() {
            @Override
            public void tap(int permanentIndex, Integer abilityIndex) {
                tapping.tap(permanentIndex, abilityIndex);
            }

            @Override
            public void chooseManaColor(String key) {
                harness.getGameService().handleInteractionAnswer(gd, player,
                        new InteractionAnswer.ListOptionChosen(key));
            }
        });

        ManaPool pool = gd.playerManaPools.get(player.getId());
        assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private PendingInteraction.ColorChoice atPayment() {
        gd.status = GameStatus.RUNNING;
        PendingInteraction.ColorChoice payment = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(payment.context()).isInstanceOfSatisfying(ChoiceContext.CastStepChoice.class,
                step -> assertThat(step.step()).isEqualTo(CastStep.PAYMENT));
        return payment;
    }

    private void mainPhaseWith(int lands, Supplier<Card> land) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < lands; i++) {
            harness.addToBattlefield(player, land.get());
        }
    }

    private long tappedPermanents() {
        return gd.playerBattlefields.get(player.getId()).stream().filter(Permanent::isTapped).count();
    }

    private void payAndExpect(int tapped) {
        PendingInteraction.ColorChoice payment = atPayment();

        assertThat(castPayment.answerPayment(gd, player.getId(), payment, false, () -> true, tap()))
                .isEqualTo(CastAnnouncer.PAY);
        assertThat(tappedPermanents()).isEqualTo(tapped);
        harness.getGameService().handleInteractionAnswer(gd, player,
                new InteractionAnswer.ListOptionChosen(CastAnnouncer.PAY));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A flashback cast taps lands for its flashback cost, not its mana cost")
    void tapsForTheFlashbackCost() {
        mainPhaseWith(6, Mountain::new);
        harness.setGraveyard(player, List.of(new Firebolt()));
        harness.beginCast(player, CastStart.fromGraveyard(0));
        harness.handlePermanentChosen(player, harness.getPlayer2().getId());

        payAndExpect(5);
    }

    @Test
    @DisplayName("A foretold card's cast taps lands for its foretell cost, not its mana cost")
    void tapsForTheForetellCost() {
        mainPhaseWith(4, Island::new);
        Card raven = new AuguryRaven();
        harness.setHand(player, List.of(raven));
        harness.addMana(player, ManaColor.BLUE, 2);
        harness.foretell(player, 0);
        gd.turnNumber++;
        harness.beginCast(player, CastStart.fromExile(raven.getId()));

        payAndExpect(2);
    }

    @Test
    @DisplayName("A cast convoke helps pay taps lands only for the rest of its cost")
    void tapsForTheCostConvokeLeaves() {
        mainPhaseWith(7, Forest::new);
        Permanent bears = harness.addToBattlefieldAndReturn(player, new GrizzlyBears());
        harness.setHand(player, List.of(new SiegeWurm()));
        harness.beginCast(player, CastStart.fromHand(0));
        harness.handleMultiplePermanentsChosen(player, List.of(bears.getId()));

        payAndExpect(6);
    }

    @Test
    @DisplayName("A land an alternative cost returns to hand gives its mana for that cost first")
    void tapsTheLandAnAlternativeCostReturns() {
        mainPhaseWith(1, Swamp::new);
        harness.setHand(player, List.of(new VeinfireBorderpost()));
        harness.beginCast(player, CastStart.fromHand(0)
                .payingAlternativeCost(HandAlternativeCost.PRINTED_ID));
        PendingInteraction.ColorChoice payment = atPayment();

        assertThat(castPayment.answerPayment(gd, player.getId(), payment, false, () -> true, tap()))
                .isEqualTo(CastAnnouncer.PAY);
        harness.getGameService().handleInteractionAnswer(gd, player,
                new InteractionAnswer.ListOptionChosen(CastAnnouncer.PAY));

        assertThat(gd.stack).hasSize(1);
        harness.assertInHand(player, "Swamp");
        harness.assertNotOnBattlefield(player, "Swamp");
        assertThat(gd.playerManaPools.get(player.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A creature card face down as a Forest is tapped for mana to pay a cast")
    void tapsAFaceDownForest() {
        mainPhaseWith(1, Forest::new);
        harness.addToBattlefieldAndReturn(player, new BloodbraidElf())
                .setFaceDown(0, 0, Set.of(CardType.LAND), Set.of(CardSubtype.FOREST));
        harness.setHand(player, List.of(new GrizzlyBears()));
        harness.beginCast(player, CastStart.fromHand(0));

        payAndExpect(2);
    }
}
