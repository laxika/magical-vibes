package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MarchesaResoluteMonarch;
import com.github.laxika.magicalvibes.cards.z.ZurgoHelmsmasher;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({
        GrizzlyBears.class,
        InvasionOfFiora.class,
        MarchesaResoluteMonarch.class,
        ZurgoHelmsmasher.class
})
class InvasionOfFioraTest extends BaseCardTest {

    private static final String LEGENDARY_MODE = "Destroy all legendary creatures";
    private static final String NONLEGENDARY_MODE = "Destroy all nonlegendary creatures";

    @Test
    @DisplayName("Choosing both modes destroys legendary and nonlegendary creatures")
    void choosingBothModesDestroysAllCreatures() {
        Permanent legendary = harness.addToBattlefieldAndReturn(player2, new ZurgoHelmsmasher());
        Permanent nonlegendary = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castInvasion();

        harness.passBothPriorities();
        harness.handleListChoice(player1, LEGENDARY_MODE);
        harness.handleListChoice(player1, NONLEGENDARY_MODE);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(legendary.getId())
                        || permanent.getId().equals(nonlegendary.getId()));
    }

    @Test
    @DisplayName("Choosing only the legendary mode leaves nonlegendary creatures alive")
    void choosingLegendaryModeOnly() {
        Permanent legendary = harness.addToBattlefieldAndReturn(player2, new ZurgoHelmsmasher());
        Permanent nonlegendary = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castInvasion();

        harness.passBothPriorities();
        harness.handleListChoice(player1, LEGENDARY_MODE);
        harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(legendary.getId()))
                .anyMatch(permanent -> permanent.getId().equals(nonlegendary.getId()));
    }

    @Test
    @DisplayName("Marchesa removes all counters from up to one permanent when she attacks")
    void marchesaRemovesCountersWhenAttacking() {
        Permanent marchesa = addCreatureReady(player1, new MarchesaResoluteMonarch());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        declareAttackers(player1, List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(marchesa.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Marchesa draws and loses 1 life at upkeep when no combat damage was dealt")
    void marchesaUpkeepTriggersWithoutCombatDamage() {
        harness.addToBattlefield(player1, new MarchesaResoluteMonarch());
        Card drawn = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Marchesa does not trigger at upkeep after combat damage was dealt")
    void marchesaUpkeepDoesNotTriggerAfterCombatDamage() {
        harness.addToBattlefield(player1, new MarchesaResoluteMonarch());
        addCreatureReady(player2, new GrizzlyBears());
        Card cardInLibrary = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(cardInLibrary));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player2, List.of(0));
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());
        harness.passUntil(player1, TurnStep.UPKEEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Choosing only nonlegendary creatures destroys creatures on both sides")
    void choosingNonlegendaryModeOnly() {
        Permanent legendary = harness.addToBattlefieldAndReturn(player2, new MarchesaResoluteMonarch());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castInvasion();
        harness.passBothPriorities();
        harness.handleListChoice(player1, NONLEGENDARY_MODE);
        harness.handleListChoice(player1, ChooseOneEffect.FINISH_MODE_SELECTION);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(legendary);
        harness.assertOnBattlefield(player1, "Invasion of Fiora");
    }

    @Test
    @DisplayName("Entering without being cast still lets the controller choose the entry modes")
    void enteringWithoutCastingOffersModeChoice() {
        harness.enterBattlefieldAndReturn(player1, new InvasionOfFiora());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Marchesa removes different counter types from an opponent's permanent")
    void marchesaRemovesEveryCounterTypeFromOpponentPermanent() {
        addCreatureReady(player1, new MarchesaResoluteMonarch());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        target.setCounterCount(CounterType.OIL, 3);
        target.setCounterCount(CounterType.FLYING, 1);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(target.getCounterCount(CounterType.OIL)).isZero();
        assertThat(target.getCounterCount(CounterType.FLYING)).isZero();
    }

    @Test
    @DisplayName("Removing a Siege's last defense counters with Marchesa triggers its defeat")
    void marchesaCounterRemovalDefeatsSiege() {
        addCreatureReady(player1, new MarchesaResoluteMonarch());
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfFiora());
        battle.setCounterCount(CounterType.DEFENSE, 4);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(battle.getId()));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Invasion of Fiora");
        assertThat(gd.stack).isNotEmpty();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.findExiledCard(battle.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("The controller may decline casting Marchesa after the Siege is exiled")
    void defeatedSiegeMayRemainExiled() {
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfFiora());
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.findExiledCard(battle.getCard().getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Marchesa, Resolute Monarch");
    }

    @Test
    @DisplayName("Marchesa does not draw or lose life during the opponent's upkeep")
    void marchesaDoesNotTriggerDuringOpponentUpkeep() {
        harness.addToBattlefield(player1, new MarchesaResoluteMonarch());
        harness.setHand(player1, List.of());
        Card cardInLibrary = new GrizzlyBears();
        harness.setLibrary(player1, List.of(cardInLibrary));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    private void castInvasion() {
        Card invasion = new InvasionOfFiora();
        harness.setHand(player1, List.of(invasion));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(player2.getId()).build());
    }
}
