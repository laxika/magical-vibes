package com.github.laxika.magicalvibes.ai;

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
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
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
        castPayment = new AiCastPayment(manaManager, harness.getCastingCostService(),
                harness.getGameActionAvailabilityService().additionalSpellCostService(), true);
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

        String answer = castPayment.answerPayment(gd, player.getId(), payment, () -> true, tap());

        assertThat(answer).isEqualTo(CastAnnouncer.PAY);
        assertThat(mountains()).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A cast not worth paying for taps nothing and isn't cast")
    void declinesACastNotWorthIt() {
        PendingInteraction.ColorChoice payment = taxedCascadeHitAtPayment();

        String answer = castPayment.answerPayment(gd, player.getId(), payment, () -> false, tap());

        assertThat(answer).isEqualTo(CastAnnouncer.DONT_PAY);
        assertThat(mountains()).noneMatch(Permanent::isTapped);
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
        manaManager.tapSourcesForCost(gd, player.getId(), "{R}{U}{B}", 0, new AiManaManager.ManaTapAction() {
            @Override
            public void tap(int permanentIndex, Integer abilityIndex) {
                tapping.tap(permanentIndex, abilityIndex);
            }

            @Override
            public void chooseManaColor(String key) {
                harness.getGameService().handleInteractionAnswer(gd, player,
                        new InteractionAnswer.ListOptionChosen(key));
            }
        }, new ManaPaidFor.Spell(new Divination()));

        ManaPool pool = gd.playerManaPools.get(player.getId());
        assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
