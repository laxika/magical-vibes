package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.t.TheForetoldSoldier;
import com.github.laxika.magicalvibes.cards.g.GoForTheThroat;
import com.github.laxika.magicalvibes.cards.m.MakeshiftMannequin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Ashnod's Intervention")
@CardUsed({AshnodsIntervention.class, ArgothianSprite.class, Clone.class, GoForTheThroat.class, MakeshiftMannequin.class,
        RestInPeace.class, TheForetoldSoldier.class})
class AshnodsInterventionTest extends BaseCardTest {

    @Test
    @DisplayName("Target creature gets +2/+0 until end of turn")
    void boostsTargetCreature() {
        Permanent creature = addCreature();

        castOn(creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature returns to its owner's hand when it dies")
    void returnsToHandOnDeath() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();

        castOn(creature);
        destroy(creature);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    @Test
    @DisplayName("Creature returns to its owner's hand when it is exiled")
    void returnsToHandOnExile() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();

        castOn(creature);
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.exiledCards).noneMatch(exiled -> exiled.card().getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("The granted abilities expire at end of turn")
    void grantedAbilitiesExpireAtEndOfTurn() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();

        castOn(creature);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        destroy(creature);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    @Test
    @DisplayName("An opposing creature returns to its owner's hand, not the spell caster's hand")
    void opposingCreatureReturnsToItsOwnersHand() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSprite());
        Card creatureCard = creature.getCard();

        castOn(creature);
        destroy(creature);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    @Test
    @DisplayName("Returning the creature to hand does not trigger the granted ability")
    void returningToHandDoesNotTrigger() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();
        castOn(creature);

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToHand(gd, creature));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opposing exiled creature returns to its owner's hand")
    void opposingExiledCreatureReturnsToItsOwnersHand() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSprite());
        Card creatureCard = creature.getCard();
        castOn(creature);

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
        assertThat(gd.exiledCards).noneMatch(exiled -> exiled.card().getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("The power boost expires at end of turn")
    void boostExpiresAtEndOfTurn() {
        Permanent creature = addCreature();
        castOn(creature);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Exile after the turn ends does not return the creature")
    void exileAbilityExpiresAtEndOfTurn() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();
        castOn(creature);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        harness.passBothPriorities();

        assertThat(gd.exiledCards).anyMatch(exiled -> exiled.card().getId().equals(creatureCard.getId()));
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    @Test
    @DisplayName("A death trigger cannot return a card that left the graveyard and died again")
    void deathTriggerDoesNotTrackCardThroughAnotherZoneChange() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();
        castOn(creature);
        destroy(creature);

        harness.setHand(player1, List.of(new MakeshiftMannequin()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveInstant(player1, 0, creatureCard.getId());
        Permanent returnedCreature = gd.playerBattlefields.get(player1.getId()).getLast();
        assertThat(returnedCreature.getCard().getId()).isEqualTo(creatureCard.getId());

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().sacrificePermanentToGraveyard(gd, returnedCreature));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    private Permanent addCreature() {
        return harness.addToBattlefieldAndReturn(player1, new ArgothianSprite());
    }

    private void castOn(Permanent creature) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new AshnodsIntervention()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
    }

    private void destroy(Permanent creature) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GoForTheThroat()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player2, 0, creature.getId());
    }

    @Test
    @DisplayName("A card that left exile and was exiled again is not returned")
    void doesNotReturnACardExiledAgain() {
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();

        castOn(creature);
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        gd.removeFromExile(creatureCard.getId());
        gd.addToExile(player1.getId(), creatureCard);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
        assertThat(gd.findExiledCard(creatureCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("A creature that would die but is exiled instead returns from exile to its owner's hand")
    void returnsWhenDeathIsReplacedWithExile() {
        harness.addToBattlefield(player2, new RestInPeace());
        Permanent creature = addCreature();
        Card creatureCard = creature.getCard();
        castOn(creature);

        destroy(creature);

        assertThat(gd.findExiledCard(creatureCard.getId())).isNotNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.findExiledCard(creatureCard.getId())).isNull();
    }

    @Test
    @DisplayName("A creature controlled by another player returns to its owner's hand when it dies")
    void stolenCreatureReturnsToItsOwnersHand() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSprite());
        Card creatureCard = creature.getCard();
        setOwnerAndController(creature, player2, player1);
        castOn(creature);

        destroy(creature);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId).contains(creatureCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).doesNotContain(creatureCard.getId());
    }

    @Test
    @DisplayName("A Clone that dies as a copy of another creature returns to its owner's hand")
    void cloneReturnsToHandOnDeath() {
        Clone cloneCard = new Clone();
        Permanent clone = castCloneOfSprite(cloneCard);
        castOn(clone);

        destroy(clone);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(cloneCard.getId());
        harness.assertNotInGraveyard(player1, "Clone");
    }

    @Test
    @DisplayName("A Clone exiled as a copy of another creature returns to its owner's hand")
    void cloneReturnsToHandOnExile() {
        Clone cloneCard = new Clone();
        Permanent clone = castCloneOfSprite(cloneCard);
        castOn(clone);

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, clone));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(cloneCard.getId());
        assertThat(gd.findExiledCard(cloneCard.getId())).isNull();
    }

    private Permanent castCloneOfSprite(Clone cloneCard) {
        Permanent sprite = harness.addToBattlefieldAndReturn(player2, new ArgothianSprite());
        harness.castFromHand(player1, cloneCard, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, sprite.getId());
        return findPermanent(player1, "Argothian Sprite");
    }

    @Test
    @DisplayName("A creature exiled face down returns to its owner's hand without the return naming it")
    void returnsACreatureExiledFaceDownWithoutNamingIt() {
        Permanent soldier = addCreatureReady(player1, new TheForetoldSoldier());
        Card card = soldier.getCard();
        castOn(soldier);
        soldier.setAttacking(true);
        int logged = gd.gameLog.size();

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(card.getId());
        assertThat(gd.findExiledCard(card.getId())).isNull();
        // The ability's own source, public as it left the battlefield, is all that may name it.
        assertThat(gd.gameLog.subList(logged, gd.gameLog.size())).extracting(GameLogEntry::plainText)
                .anyMatch(line -> line.endsWith("puts a face-down card from exile into their hand."))
                .noneMatch(line -> line.contains(" puts " + card.getName()));
    }
}
