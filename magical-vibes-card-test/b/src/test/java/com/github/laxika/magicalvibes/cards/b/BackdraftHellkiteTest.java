package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.FaithlessLooting;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.ManaDrain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;

@CardUsed({BackdraftHellkite.class, Shock.class, Divination.class, GrizzlyBears.class, FaithlessLooting.class,
        Banefire.class, AncestralVision.class, FireIce.class, ManaDrain.class})
class BackdraftHellkiteTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking grants flashback to instant and sorcery cards in its controller's graveyard")
    void attackingGrantsFlashbackToInstantAndSorceryCards() {
        Permanent hellkite = addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        Divination divination = new Divination();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(shock, divination, bears));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), hellkite.getId())).isTrue();
        assertThat(grantedCards(GrantedCardAbilityEffect.Ability.FLASHBACK))
                .containsExactlyInAnyOrder(shock.getId(), divination.getId())
                .doesNotContain(bears.getId());
    }

    @Test
    @DisplayName("Attacking lets its controller cast a graveyard instant with its mana cost as flashback")
    void attackingAllowsCastingGrantedFlashback() {
        addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(shock));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveFlashback(player1, 0, target.getId());

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        harness.assertNotInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(shock.getId()));
    }

    @Test
    @DisplayName("Attacking does not grant flashback to an opponent's graveyard")
    void attackingDoesNotGrantFlashbackToOpponentsGraveyard() {
        addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(grantedCards(GrantedCardAbilityEffect.Ability.FLASHBACK)).doesNotContain(shock.getId());
    }

    @Test
    @DisplayName("Cards with printed flashback also gain the option to pay their mana cost")
    void printedFlashbackDoesNotPreventManaCostFlashback() {
        addCreatureReady(player1, new BackdraftHellkite());
        FaithlessLooting looting = new FaithlessLooting();
        harness.setGraveyard(player1, List.of(looting));

        declareAttackers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromGraveyardThrough("granted-flashback",
                () -> harness.castFlashback(player1, 0));

        harness.assertNotInGraveyard(player1, "Faithless Looting");
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(looting.getId()));
    }

    @Test
    @DisplayName("Cards entering the graveyard after the trigger resolves do not gain flashback")
    void laterGraveyardCardsDoNotGainFlashback() {
        addCreatureReady(player1, new BackdraftHellkite());
        harness.setGraveyard(player1, List.of());
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.setGraveyard(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    @DisplayName("The trigger still grants flashback when Backdraft Hellkite left the battlefield before it resolved")
    void triggerResolvesWithoutHellkite() {
        Permanent hellkite = addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        declareAttackers(List.of(0));
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(hellkite);
        gd.playerGraveyards.get(player1.getId()).add(hellkite.getCard());

        harness.passBothPriorities();

        assertThat(grantedCards(GrantedCardAbilityEffect.Ability.FLASHBACK)).containsExactly(shock.getId());
    }

    @Test
    @DisplayName("A sorcery with granted flashback can be cast only when a sorcery could be cast")
    void grantedFlashbackFollowsSorceryTiming() {
        addCreatureReady(player1, new BackdraftHellkite());
        Divination divination = new Divination();
        harness.setGraveyard(player1, List.of(divination));
        attackAndResolveTrigger();
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(divination);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gd.playerManaPools.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.BLUE, 3);
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(divination);
    }

    @Test
    @CardUsed({BackdraftHellkite.class, Banefire.class})
    @DisplayName("X is chosen and paid for when a card with X in its mana cost is cast with the granted flashback")
    void grantedFlashbackLetsXBeChosen() {
        addCreatureReady(player1, new BackdraftHellkite());
        Banefire banefire = new Banefire();
        harness.setGraveyard(player1, List.of(banefire));
        attackAndResolveTrigger();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castFlashback(player1, 0, 3, player2.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(banefire);
    }

    @Test
    @CardUsed({BackdraftHellkite.class, AncestralVision.class})
    @DisplayName("A card with no mana cost can't be cast with the granted flashback")
    void cardWithoutManaCostCannotBeCast() {
        addCreatureReady(player1, new BackdraftHellkite());
        AncestralVision vision = new AncestralVision();
        harness.setGraveyard(player1, List.of(vision));
        attackAndResolveTrigger();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 5);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(vision);
    }

    @Test
    @CardUsed({BackdraftHellkite.class, FireIce.class, GrizzlyBears.class})
    @DisplayName("A split card cast with the granted flashback pays only the mana cost of the half being cast")
    void splitCardPaysCostOfHalfBeingCast() {
        addCreatureReady(player1, new BackdraftHellkite());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        FireIce fireIce = new FireIce();
        harness.setGraveyard(player1, List.of(fireIce));
        attackAndResolveTrigger();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        // Ice costs {1}{U}, Fire {1}{R}.
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castFlashback(player1, 0, 1, bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(fireIce.getId()));
    }

    @Test
    @CardUsed({BackdraftHellkite.class, Shock.class, ManaDrain.class})
    @DisplayName("A spell cast with the granted flashback is exiled when it is countered")
    void counteredFlashbackSpellIsExiled() {
        addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player2, List.of(new ManaDrain()));
        attackAndResolveTrigger();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castFlashback(player1, 0, player2.getId());
        harness.castAndResolveInstant(player2, 0, shock.getId());

        harness.assertLife(player2, 20);
        harness.assertNotInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(shock.getId()));
    }

    @Test
    @DisplayName("Granted flashback ends at end of turn")
    void grantedFlashbackEndsAtEndOfTurn() {
        addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        attackAndResolveTrigger();
        assertThat(grantedCards(GrantedCardAbilityEffect.Ability.FLASHBACK)).containsExactly(shock.getId());

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Shock");
    }

    /** Attacks with the first creature and resolves its trigger, staying in the declare attackers step. */
    private void attackAndResolveTrigger() {
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
        });
    }

    @Test
    @DisplayName("Granted flashback persists after Backdraft Hellkite leaves the battlefield")
    void grantedFlashbackPersistsWithoutHellkite() {
        Permanent hellkite = addCreatureReady(player1, new BackdraftHellkite());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(hellkite);
        gd.playerGraveyards.get(player1.getId()).add(hellkite.getCard());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveFlashback(player1, 0, player2.getId());

        harness.assertLife(player2, 18);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(shock.getId()));
    }
}
