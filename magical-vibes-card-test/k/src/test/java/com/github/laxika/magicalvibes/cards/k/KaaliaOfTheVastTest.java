package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AngelOfTheDawn;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.d.DemonOfDeathsGate;
import com.github.laxika.magicalvibes.cards.d.DragonlordDromoka;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KaaliaOfTheVast.class, DemonOfDeathsGate.class, GrizzlyBears.class, DragonlordDromoka.class, AngelOfTheDawn.class, ChandraNalaar.class})
class KaaliaOfTheVastTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking an opponent puts an Angel from hand onto the battlefield tapped and attacking")
    void putsEligibleCreatureTappedAndAttacking() {
        Permanent kaalia = addCreatureReady(player1, new KaaliaOfTheVast());
        harness.setHand(player1, List.of(new AngelOfTheDawn()));

        declareAttackers(player1, List.of(0), Map.of(0, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseFirstCardInHand();

        Permanent angel = findPermanent(player1, "Angel of the Dawn");
        assertThat(angel).isNotNull();
        assertThat(angel.isTapped()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), angel.getId())).isFalse();
        assertThat(angel.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(kaalia.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Only Angel, Demon, or Dragon creature cards are offered")
    void offersOnlyEligibleCreatureCards() {
        addCreatureReady(player1, new KaaliaOfTheVast());
        harness.setHand(player1, List.of(new GrizzlyBears(), new AngelOfTheDawn()));

        declareAttackers(player1, List.of(0), Map.of(0, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(gd.playerHands.get(player1.getId()).get(1));
    }

    @Test
    @DisplayName("Attacking a planeswalker does not trigger Kaalia")
    void doesNotTriggerWhenAttackingPlaneswalker() {
        addCreatureReady(player1, new KaaliaOfTheVast());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        harness.setHand(player1, List.of(new AngelOfTheDawn()));

        declareAttackers(player1, List.of(0), Map.of(0, planeswalker.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof AngelOfTheDawn);
    }

    private void declareAttackers(Player player, List<Integer> attackerIndices, Map<Integer, java.util.UUID> attackTargets) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player, attackerIndices, attackTargets);
    }
    @Test
    @DisplayName("Attacking puts an Angel, Demon, or Dragon from hand onto the battlefield tapped and attacking")
    void putsDragonTappedAndAttacking() {
        harness.setHand(player1, List.of(new DragonlordDromoka()));
        attackWithKaalia();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseFirstCardInHand();

        Permanent dragon = findPermanent(player1, "Dragonlord Dromoka");
        assertThat(dragon).isNotNull();
        assertThat(dragon.isTapped()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), dragon.getId())).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Only Angel, Demon, or Dragon creature cards are offered")
    void offersOnlyMatchingCreatures() {
        harness.setHand(player1, List.of(new GrizzlyBears(), new DragonlordDromoka()));
        attackWithKaalia();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(gd.playerHands.get(player1.getId()).get(1));
    }

    @Test
    @DisplayName("Declining leaves the matching card in hand")
    void decliningLeavesCardInHand() {
        harness.setHand(player1, List.of(new DragonlordDromoka()));
        attackWithKaalia();

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertNotOnBattlefield(player1, "Dragonlord Dromoka");
    }

    @Test
    @DisplayName("What the creature attacks isn't chosen: it attacks that opponent, not a planeswalker they control")
    void attacksThatOpponentWithAPlaneswalkerAround() {
        harness.addToBattlefield(player2, new ChandraNalaar());
        harness.setHand(player1, List.of(new DragonlordDromoka()));
        addCreatureReady(player1, new KaaliaOfTheVast());
        declareAttackers(player1, List.of(0), Map.of(0, player2.getId()));
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.END_OF_COMBAT, this::chooseFirstCardInHand);

        assertThat(findPermanent(player1, "Dragonlord Dromoka").getAttackTarget()).isEqualTo(player2.getId());
    }

    private void chooseFirstCardInHand() {
        harness.handleMultipleCardsChosen(player1,
                List.of(gd.playerHands.get(player1.getId()).getFirst().getId()));
    }

    private void attackWithKaalia() {
        addCreatureReady(player1, new KaaliaOfTheVast());
        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
    }

    @Test
    void putsDemonWithoutPayingItsAlternativeCost() {
        harness.setHand(player1, List.of(new DemonOfDeathsGate()));
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        attackWithKaalia();

        harness.withAutoStop(TurnStep.END_OF_COMBAT, this::chooseFirstCardInHand);

        Permanent demon = findPermanent(player1, "Demon of Death's Gate");
        assertThat(demon).isNotNull();
        assertThat(demon.isTapped()).isTrue();
        assertThat(demon.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
        harness.assertOnBattlefield(player1, "Kaalia of the Vast");
    }

    @Test
    void noEligibleCardLeavesHandUnchanged() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        attackWithKaalia();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void triggerStillPutsCreatureAttackingAfterKaaliaLeaves() {
        Permanent kaalia = addCreatureReady(player1, new KaaliaOfTheVast());
        harness.setHand(player1, List.of(new DragonlordDromoka()));
        declareAttackers(player1, List.of(0), Map.of(0, player2.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(kaalia);
        gd.playerGraveyards.get(player1.getId()).add(kaalia.getCard());
        resolveAllTriggers();

        harness.withAutoStop(TurnStep.END_OF_COMBAT, this::chooseFirstCardInHand);

        Permanent dragon = findPermanent(player1, "Dragonlord Dromoka");
        assertThat(dragon).isNotNull();
        assertThat(dragon.isTapped()).isTrue();
        assertThat(dragon.getAttackTarget()).isEqualTo(player2.getId());
    }
}
