package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.m.MassacreGirl;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerAttackedBySubtypeControllerControlledThisTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RamsesAssassinLord.class, MassacreGirl.class, BirdsOfParadise.class})
class RamsesAssassinLordTest extends BaseCardTest {

    @Test
    @DisplayName("Other Assassins you control get +1/+1")
    void boostsOtherAssassinsYouControl() {
        Permanent assassin = addCreatureReady(player1, creature("Assassin", CardSubtype.ASSASSIN));
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());

        assertThat(gqs.getEffectivePower(gd, assassin)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, assassin)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, ramses)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, ramses)).isEqualTo(4);
    }

    @Test
    @DisplayName("The win trigger resolves only after an Assassin you control attacked the losing player")
    void winsOnlyForQualifyingAssassinAttack() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent assassin = addCreatureReady(player1, creature("Assassin", CardSubtype.ASSASSIN));
        CombatHistoryFixtures.attackedPlayerWith(gd, player1.getId(), player2.getId(), assassin);

        resolveLossTrigger(ramses);

        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A non-Assassin attack does not satisfy the win trigger")
    void nonAssassinAttackDoesNotWin() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent attacker = addCreatureReady(player1, creature("Rogue", CardSubtype.ROGUE));
        CombatHistoryFixtures.attackedPlayerWith(gd, player1.getId(), player2.getId(), attacker);

        resolveLossTrigger(ramses);

        assertThat(gd.gameResult).isNull();
    }

    @Test
    @DisplayName("The loss trigger carries the losing player as event context")
    void lossTriggerCarriesLosingPlayerContext() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        declareAttackersAndPrepareBlockers(List.of(0));
        harness.setLife(player2, 0);
        harness.runStateBasedActions();

        StackEntry trigger = gd.stack.stream()
                .filter(entry -> entry.getSourcePermanentId() != null
                        && entry.getSourcePermanentId().equals(ramses.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(trigger.getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    void doesNotTriggerWithoutQualifyingAttack() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        harness.setLife(player2, 0);

        harness.runStateBasedActions();

        assertThat(gd.stack).noneMatch(entry -> ramses.getId().equals(entry.getSourcePermanentId()));
    }

    @Test
    void anthemDoesNotBoostOpposingAssassinsOrOtherCreatureTypes() {
        addCreatureReady(player1, new RamsesAssassinLord());
        Permanent ownAssassin = addCreatureReady(player1, new MassacreGirl());
        Permanent opposingAssassin = addCreatureReady(player2, new MassacreGirl());
        Permanent bird = addCreatureReady(player1, new BirdsOfParadise());

        assertThat(gqs.getEffectivePower(gd, ownAssassin)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, ownAssassin)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, opposingAssassin)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, opposingAssassin)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bird)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, bird)).isEqualTo(1);
    }

    @Test
    void qualifyingAttackStillCountsAfterAssassinDies() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent assassin = addCreatureReady(player1, new MassacreGirl());
        declareAttackersAndPrepareBlockers(List.of(1));
        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, assassin));

        resolveLossTrigger(ramses);

        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    void qualifyingAttackStillCountsAfterAssassinChangesController() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent assassin = addCreatureReady(player1, new MassacreGirl());
        declareAttackersAndPrepareBlockers(List.of(1));
        gd.playerBattlefields.get(player1.getId()).remove(assassin);
        gd.playerBattlefields.get(player2.getId()).add(assassin);

        resolveLossTrigger(ramses);

        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    void qualifyingAttackStillCountsAfterCreatureStopsBeingAssassin() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent assassin = addCreatureReady(player1, new MassacreGirl());
        declareAttackersAndPrepareBlockers(List.of(1));
        grantSubtypeUntilEndOfTurn(assassin, CardSubtype.BEAR, true);

        resolveLossTrigger(ramses);

        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    void becomingAssassinAfterAttackDoesNotQualify() {
        Permanent ramses = addCreatureReady(player1, new RamsesAssassinLord());
        Permanent bird = addCreatureReady(player1, new BirdsOfParadise());
        declareAttackersAndPrepareBlockers(List.of(1));
        grantSubtypeUntilEndOfTurn(bird, CardSubtype.ASSASSIN, true);

        resolveLossTrigger(ramses);

        assertThat(gd.gameResult).isNull();
    }

    private void resolveLossTrigger(Permanent source) {
        StackEntry trigger = TestStackDoor.triggered(source.getCard(),
                player1.getId(),
                "Ramses, Assassin Lord's triggered ability",
                List.of(new ConditionalEffect(
                        new TargetPlayerAttackedBySubtypeControllerControlledThisTurn(CardSubtype.ASSASSIN),
                        new WinGameEffect())),
                player2.getId(),
                source.getId());
        trigger.setNonTargeting(true);
        gd.stack.add(trigger);

        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
    }

    private static Card creature(String name, CardSubtype subtype) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setColor(CardColor.BLACK);
        card.setPower(1);
        card.setToughness(1);
        card.setSubtypes(List.of(subtype));
        return card;
    }
}
