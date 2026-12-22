package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fireshrieker;
import com.github.laxika.magicalvibes.cards.f.FrontierMastodon;
import com.github.laxika.magicalvibes.cards.w.WindsOfQalSisma;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArashinWarBeast.class, Fireshrieker.class, FrontierMastodon.class, WindsOfQalSisma.class})
class ArashinWarBeastTest extends BaseCardTest {

    @Test
    @DisplayName("Dealing combat damage to a blocker manifests the top card of its controller's library")
    void attackingAndDamagingABlockerManifestsTheTopCard() {
        Permanent beast = addCreatureReady(player1, new ArashinWarBeast());
        beast.setAttacking(true);
        addCreatureReady(player2, new FrontierMastodon());
        Card topCard = new FrontierMastodon();
        harness.setLibrary(player1, List.of(topCard));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.isManifested()
                        && permanent.getCard().getId().equals(topCard.getId()));
    }

    @Test
    @DisplayName("Damaging two blockers at once manifests only one card")
    void multipleDamagedBlockersCauseOnlyOneManifestTrigger() {
        Permanent beast = addCreatureReady(player1, new ArashinWarBeast());
        beast.setAttacking(true);
        Permanent blocker1 = addCreatureReady(player2, new FrontierMastodon());
        Permanent blocker2 = addCreatureReady(player2, new FrontierMastodon());
        Card secondCard = new FrontierMastodon();
        harness.setLibrary(player1, List.of(new FrontierMastodon(), secondCard));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CombatDamageAssignment.class);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker1.getId(), 3,
                blocker2.getId(), 3));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isManifested).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
    }

    @Test
    @DisplayName("Dealing combat damage to an attacker while blocking doesn't manifest")
    void damagingAnAttackerWhileBlockingDoesNotTriggerManifest() {
        Permanent attacker = addCreatureReady(player1, new FrontierMastodon());
        attacker.setAttacking(true);
        addCreatureReady(player2, new ArashinWarBeast());
        harness.setLibrary(player2, List.of(new FrontierMastodon()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(Permanent::isManifested);
    }

    @Test
    @DisplayName("Dealing combat damage to a player doesn't manifest")
    void unblockedCombatDamageDoesNotManifest() {
        addCreatureReady(player1, new ArashinWarBeast()).setAttacking(true);
        Card topCard = new ArashinWarBeast();
        harness.setLibrary(player1, List.of(topCard));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isManifested);
    }

    @Test
    @DisplayName("Nothing is manifested from an empty library")
    void emptyLibraryDoesNotCreateAManifestedPermanent() {
        addCreatureReady(player1, new ArashinWarBeast()).setAttacking(true);
        addCreatureReady(player2, new ArashinWarBeast());
        harness.setLibrary(player1, List.of());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Manifests even if it dies in that combat, and the manifested creature card can be turned face up for its mana cost")
    void lethalCombatStillManifestsAndTheCreatureCanTurnFaceUp() {
        addCreatureReady(player1, new ArashinWarBeast()).setAttacking(true);
        addCreatureReady(player2, new ArashinWarBeast());
        Card topCard = new ArashinWarBeast();
        harness.setLibrary(player1, List.of(topCard));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Permanent manifested = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(manifested.getCard().getId()).isEqualTo(topCard.getId());
        assertThat(manifested.isManifested()).isTrue();
        assertThat(manifested.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(2);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.turnFaceUp(player1, 0);

        assertThat(manifested.isFaceDown()).isFalse();
        assertThat(manifested.isManifested()).isFalse();
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(6);
    }

    @Test
    @DisplayName("With double strike, manifests once in each combat damage step in which it damages a blocker")
    void doubleStrikeManifestsInEachCombatDamageStep() {
        Permanent beast = addCreatureReady(player1, new ArashinWarBeast());
        beast.setAttacking(true);
        Permanent fireshrieker = harness.addToBattlefieldAndReturn(player1, new Fireshrieker());
        fireshrieker.setAttachedTo(beast.getId());
        Permanent blocker = addCreatureReady(player2, new ArashinWarBeast());
        blocker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 7);
        Card thirdCard = new FrontierMastodon();
        harness.setLibrary(player1, List.of(new FrontierMastodon(), new FrontierMastodon(), thirdCard));

        prepareDeclareBlockers();
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () ->
                gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))));
        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(blocker.getMarkedDamage()).isEqualTo(12);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(Permanent::isManifested).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(thirdCard);
    }

    @Test
    @DisplayName("Doesn't manifest when all of its combat damage to the blocker is prevented")
    void preventedCombatDamageDoesNotManifest() {
        Permanent beast = addCreatureReady(player1, new ArashinWarBeast());
        Permanent blocker = addCreatureReady(player2, new FrontierMastodon());
        Card topCard = new FrontierMastodon();
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player2, List.of(new WindsOfQalSisma()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0);
        resolveAllTriggers();

        beast.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blocker);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(beast);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("A manifested instant card is a 2/2 creature that can't be turned face up for its mana cost")
    void manifestedInstantCannotBeTurnedFaceUp() {
        Permanent beast = addCreatureReady(player1, new ArashinWarBeast());
        beast.setAttacking(true);
        addCreatureReady(player2, new FrontierMastodon());
        harness.setLibrary(player1, List.of(new WindsOfQalSisma()));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        Permanent manifested = gd.playerBattlefields.get(player1.getId()).get(1);
        assertThat(manifested.isManifested()).isTrue();
        assertThat(gqs.isCreature(gd, manifested)).isTrue();
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(2);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not a creature card");
        assertThat(manifested.isFaceDown()).isTrue();
    }
}
