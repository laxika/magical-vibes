package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.i.InvasionOfInnistrad;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchpriestOfShadows.class, GrizzlyBears.class, GiantGrowth.class, InvasionOfInnistrad.class, Unsummon.class})
class ArchpriestOfShadowsTest extends BaseCardTest {

    @Test
    @DisplayName("Backup puts a +1/+1 counter on another creature and grants deathtouch")
    void backsUpAnotherCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castArchpriest();

        resolveEtbTargeting(bears);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Backup targeting the source puts on the counter but does not grant deathtouch")
    void backingUpSourceDoesNotGrantDeathtouch() {
        castArchpriest();
        Permanent archpriest = findPermanent(player1, "Archpriest of Shadows");

        resolveEtbTargeting(archpriest);

        assertThat(archpriest.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(PermanentGrants.keywordsOf(gd, archpriest)).doesNotContain(Keyword.DEATHTOUCH);
    }

    @Test
    @DisplayName("Backup's granted deathtouch expires at the end of the turn")
    void grantedDeathtouchExpiresAtEndOfTurn() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castArchpriest();
        resolveEtbTargeting(bears);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.DEATHTOUCH)).isFalse();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Combat damage returns a creature card from the controller's graveyard to the battlefield")
    void combatDamageReturnsCreatureFromGraveyard() {
        Card bears = new GrizzlyBears();
        Card giantGrowth = new GiantGrowth();
        harness.setGraveyard(player1, List.of(bears, giantGrowth));
        Permanent archpriest = addCreatureReady(player1, new ArchpriestOfShadows());
        archpriest.setAttacking(true);

        dealCombatDamage();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(bears.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(bears.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Backup grants another creature the combat damage reanimation ability")
    void backedUpCreatureReturnsCreatureFromGraveyard() {
        Card creatureCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creatureCard));
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castArchpriest();
        resolveEtbTargeting(attacker);
        attacker.setAttacking(true);

        dealCombatDamage();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(creatureCard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(creatureCard.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("Backup can put its counter and grant deathtouch on an opponent's creature")
    void backsUpOpponentsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castArchpriest();

        resolveEtbTargeting(bears);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("Combat damage with no creature cards in the graveyard does not request a target")
    void noLegalGraveyardTarget() {
        Card instant = new GiantGrowth();
        harness.setGraveyard(player1, List.of(instant));
        Permanent archpriest = addCreatureReady(player1, new ArchpriestOfShadows());
        archpriest.setAttacking(true);

        dealCombatDamage();
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(instant);
    }

    @Test
    @DisplayName("Combat damage to a battle returns a creature card, and the target can't be declined")
    void combatDamageToBattleReturnsCreature() {
        Card creatureCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creatureCard));
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfInnistrad());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 5);
        Permanent archpriest = addCreatureReady(player1, new ArchpriestOfShadows());
        archpriest.setAttacking(true);
        archpriest.setAttackTarget(battle.getId());

        resolveCombat();
        resolveAllTriggers();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(1);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.minCount()).isEqualTo(1);
        harness.handleMultipleCardsChosen(player1, List.of(creatureCard.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature that died in the same combat damage can be returned, but not an opponent's creature card")
    void returnsCreatureThatDiedInSameCombat() {
        Permanent archpriest = addCreatureReady(player1, new ArchpriestOfShadows());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        archpriest.setAttacking(true);
        bears.setAttacking(true);

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(bears.getCard().getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getCard().getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent's backed-up creature returns a card from its own controller's graveyard")
    void opponentsBackedUpCreatureUsesItsControllersGraveyard() {
        Card ownCard = new GrizzlyBears();
        Card opposingCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opposingCard));
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        castArchpriest();
        resolveEtbTargeting(attacker);
        attacker.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).containsExactly(opposingCard.getId());
        harness.handleMultipleCardsChosen(player2, List.of(opposingCard.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(opposingCard.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ownCard);
    }

    @Test
    @DisplayName("Backup still grants its abilities when Archpriest leaves the battlefield before it resolves")
    void backupGrantsAbilitiesAfterSourceLeaves() {
        Card creatureCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creatureCard));
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        castArchpriest();
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Archpriest of Shadows").getId());
        harness.assertNotOnBattlefield(player1, "Archpriest of Shadows");

        resolveAllTriggers();

        assertThat(attacker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DEATHTOUCH)).isTrue();
        attacker.setAttacking(true);
        dealCombatDamage();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(creatureCard.getId());
    }

    private void castArchpriest() {
        harness.setHand(player1, List.of(new ArchpriestOfShadows()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private void resolveEtbTargeting(Permanent target) {
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
    }

    private void dealCombatDamage() {
        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
    }
}
