package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.e.EarthbendingLesson;
import com.github.laxika.magicalvibes.cards.f.FireSages;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.m.Moonmist;
import com.github.laxika.magicalvibes.cards.p.PorcelainLegionnaire;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.cards.s.StrionicResonator;
import com.github.laxika.magicalvibes.cards.w.WaterbendingLesson;
import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({
        AvatarAang.class,
        AangMasterOfElements.class,
        WaterbendingLesson.class,
        EarthbendingLesson.class,
        FireSages.class,
        AangTheLastAirbender.class,
        GrizzlyBears.class,
        Forest.class,
        StrionicResonator.class,
        PorcelainLegionnaire.class,
        SphereOfResistance.class,
        Blaze.class,
        MaskwoodNexus.class,
        Moonmist.class
})
class AvatarAangTest extends BaseCardTest {

    @Test
    @DisplayName("Avatar Aang draws when its controller waterbends")
    void drawsWhenControllerWaterbends() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        Permanent firstSource = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondSource = addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.castFromHand(player1, new WaterbendingLesson(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(firstSource.getId(), secondSource.getId()));
        resolveAllTriggers();

        assertThat(firstSource.isTapped()).isTrue();
        assertThat(secondSource.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(aang.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Avatar Aang transforms after its controller completes all four bends")
    void transformsAfterAllFourBends() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        Permanent firstSource = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondSource = addCreatureReady(player1, new GrizzlyBears());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent fireSages = addCreatureReady(player1, new FireSages());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.castFromHand(player1, new WaterbendingLesson(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(firstSource.getId(), secondSource.getId()));
        resolveAllTriggers();

        harness.setHand(player1, List.of(new EarthbendingLesson()));
        addMana(player1, ManaColor.GREEN, 1);
        addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0, forest.getId());
        resolveAllTriggers();

        declareAttacker(fireSages);
        harness.passUntil(TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        Permanent airbendTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AangTheLastAirbender()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addMana(player1, ManaColor.WHITE, 1);
        addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, 0, airbendTarget.getId());
        resolveAllTriggers();

        assertThat(aang.isTransformed()).isTrue();
        assertThat(aang.getCard()).isInstanceOf(AangMasterOfElements.class);
    }

    @Test
    @DisplayName("Aang, Master of Elements transforms back for its upkeep rewards")
    void backFaceUpkeepAbilityTransformsBackAndRewards() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(aang.isTransformed()).isFalse();
        assertThat(aang.getCard()).isInstanceOf(AvatarAang.class);
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        harness.assertLife(player1, 14);
        harness.assertLife(player2, 16);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        addMana(player1, ManaColor.GREEN, 1);
        addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Avatar Aang's own firebending draws a card but doesn't transform him by itself")
    void ownFirebendingDrawsWithoutTransforming() {
        Permanent aang = addCreatureReady(player1, new AvatarAang());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages()));

        declareAttacker(aang);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(aang.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("An opponent's firebending doesn't draw a card")
    void opponentsFirebendingDoesNotDraw() {
        harness.addToBattlefield(player1, new AvatarAang());
        addCreatureReady(player2, new FireSages());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages()));

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Aang, Master of Elements reduces both the colored and the generic mana of spells")
    void backFaceReducesColoredAndGenericSpellCostsToZero() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setHand(player1, List.of(new FireSages(), new AangTheLastAirbender()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Fire Sages");
        harness.assertOnBattlefield(player1, "Aang, the Last Airbender");
    }

    @Test
    @DisplayName("Declining to transform on an opponent's upkeep gives no rewards")
    void canDeclineTransformationOnOpponentsUpkeep() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages(), new FireSages(), new FireSages()));
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(aang.isTransformed()).isTrue();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 10);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The reduction covers a Phyrexian symbol its caster chose to pay with mana")
    void backFaceReducesPhyrexianManaWhenChoosingColoredPayment() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new PorcelainLegionnaire()));

        gs.playCard(gd, player1, CastRequest.forCard(0).phyrexianLifeCount(0).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Porcelain Legionnaire");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The reduction doesn't remove a Phyrexian symbol its caster chose to pay with life")
    void backFaceReductionCannotRemovePhyrexianSymbolChosenToBePaidWithLife() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new PorcelainLegionnaire()));

        gs.playCard(gd, player1, CastRequest.forCard(0).phyrexianLifeCount(1).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Porcelain Legionnaire");
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Transforming on an opponent's upkeep gives all the rewards")
    void rewardsAlsoApplyOnOpponentsUpkeep() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages(), new FireSages(), new FireSages()));
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(aang.isTransformed()).isFalse();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        harness.assertLife(player1, 14);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A copy of the upkeep ability can't transform Aang again or give the rewards twice")
    void copiedUpkeepAbilityCannotTransformAgainOrGiveRewardsTwice() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        Permanent resonator = harness.addToBattlefieldAndReturn(player1, new StrionicResonator());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new FireSages(), new FireSages(), new FireSages(), new FireSages(),
                new FireSages(), new FireSages(), new FireSages(), new FireSages(), new FireSages()));
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(resonator),
                null, gd.stack.getLast().getTargetableId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(aang.isTransformed()).isFalse();
        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        harness.assertLife(player1, 14);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Bends made before Avatar Aang entered count toward all four")
    void bendsBeforeEnteringCount() {
        bend(BendingType.WATERBEND, BendingType.EARTHBEND, BendingType.AIRBEND);
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages()));

        bend(BendingType.FIREBEND);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(aang.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Two pending bend triggers each draw a card and leave Aang on his back face")
    void twoPendingTriggersTransformOnlyOnce() {
        bend(BendingType.WATERBEND, BendingType.EARTHBEND, BendingType.AIRBEND);
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages(), new FireSages()));

        bend(BendingType.FIREBEND, BendingType.AIRBEND);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(aang.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("A bend trigger doesn't transform Aang if he transformed and transformed back while it was on the stack")
    void pendingTriggerDoesNotTransformAfterTransformingBothWays() {
        bend(BendingType.WATERBEND, BendingType.EARTHBEND, BendingType.AIRBEND);
        harness.addToBattlefield(player1, new MaskwoodNexus());
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        harness.setLibrary(player1, List.of(new FireSages(), new FireSages()));

        bend(BendingType.FIREBEND);
        assertThat(gd.stack).hasSize(1);
        harness.castFromHand(player1, new Moonmist(), "{1}{G}");
        harness.passBothPriorities();
        assertThat(aang.isTransformed()).isTrue();
        harness.castFromHand(player1, new Moonmist(), "{1}{G}");
        harness.passBothPriorities();
        assertThat(aang.isTransformed()).isFalse();
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(aang.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("The back face's unused colored reduction covers a generic cost increase")
    void backFaceReductionCoversCostIncrease() {
        addTransformedAang();
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The back face's unused colored reduction covers the generic mana of X")
    void backFaceReductionCoversX() {
        addTransformedAang();
        harness.setHand(player1, List.of(new Blaze()));
        harness.setLife(player2, 20);

        harness.castAndResolveSorcery(player1, 0, 4, player2.getId());

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("The back face doesn't reduce the cost of an opponent's spells")
    void backFaceDoesNotReduceOpponentsSpells() {
        addTransformedAang();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player2, "Grizzly Bears");
    }

    private void addTransformedAang() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AvatarAang());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
    }

    private void bend(BendingType... types) {
        harness.inMutationScope(() -> {
            for (BendingType type : types) {
                ActionEvents.bent(gd, player1.getId(), type);
            }
        });
    }

    private void addMana(com.github.laxika.magicalvibes.model.Player player, ManaColor color, int amount) {
        harness.addMana(player, color, amount);
    }

    private void declareAttacker(Permanent attacker) {
        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));
    }
}
