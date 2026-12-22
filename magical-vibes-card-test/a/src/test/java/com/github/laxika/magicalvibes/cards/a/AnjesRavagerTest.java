package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.w.WindbornMuse;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnjesRavager.class, GrizzlyBears.class, RavensCrime.class, WindbornMuse.class})
class AnjesRavagerTest extends BaseCardTest {

    @Test
    @DisplayName("Must be declared as an attacker when it can attack")
    void mustAttackWhenAble() {
        addCreatureReady(player1, new AnjesRavager());

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("Attacking discards the whole hand, then draws three cards")
    void attackingDiscardsHandAndDrawsThree() {
        addCreatureReady(player1, new AnjesRavager());
        GrizzlyBears firstDraw = new GrizzlyBears();
        GrizzlyBears secondDraw = new GrizzlyBears();
        GrizzlyBears thirdDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstDraw, secondDraw, thirdDraw);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .hasSize(2)
                .allMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("Discarding it exiles it and offers to cast it for its madness cost")
    void discardingOffersMadness() {
        AnjesRavager ravager = discardViaRavensCrime();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(ravager.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Accepting madness casts it for {1}{R} on an opponent's turn")
    void acceptingMadnessCastsAnjesRavager() {
        AnjesRavager ravager = discardViaRavensCrime();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(ravager.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Isn't required to attack while tapped")
    void tappedRavagerIsNotRequiredToAttack() {
        addCreatureReady(player1, new AnjesRavager()).tap();

        declareAttackers(List.of());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Isn't required to attack while it has summoning sickness")
    void summoningSickRavagerIsNotRequiredToAttack() {
        harness.addToBattlefield(player1, new AnjesRavager());

        declareAttackers(List.of());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attacking with an empty hand still draws three cards")
    void attackingWithEmptyHandStillDrawsThree() {
        addCreatureReady(player1, new AnjesRavager());
        AnjesRavager firstDraw = new AnjesRavager();
        AnjesRavager secondDraw = new AnjesRavager();
        AnjesRavager thirdDraw = new AnjesRavager();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstDraw, secondDraw, thirdDraw);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining madness puts it from exile into its owner's graveyard")
    void decliningMadnessPutsRavagerIntoGraveyard() {
        AnjesRavager ravager = discardViaRavensCrime();
        resolveAllTriggers();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(ravager);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ravager);
        harness.assertNotOnBattlefield(player1, "Anje's Ravager");
    }

    @Test
    @DisplayName("The three cards are drawn before the madness choice for a card the attack trigger discarded")
    void attackDrawsBeforeDiscardedRavagersMadnessChoice() {
        addCreatureReady(player1, new AnjesRavager());
        AnjesRavager discarded = new AnjesRavager();
        AnjesRavager firstDraw = new AnjesRavager();
        AnjesRavager secondDraw = new AnjesRavager();
        AnjesRavager thirdDraw = new AnjesRavager();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstDraw, secondDraw, thirdDraw);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(discarded);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstDraw, secondDraw, thirdDraw);
    }

    @Test
    @DisplayName("Isn't required to attack when attacking would cost mana, even if its controller could pay")
    void attackTaxLiftsAttackRequirement() {
        Permanent ravager = addCreatureReady(player1, new AnjesRavager());
        harness.addToBattlefield(player2, new WindbornMuse());
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(List.of());

        assertThat(ravager.isAttacking()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Another Anje's Ravager discarded to the attack trigger can be cast for its madness cost during combat")
    void ravagerDiscardedToAttackTriggerCanBeCastDuringCombat() {
        addCreatureReady(player1, new AnjesRavager());
        AnjesRavager discarded = new AnjesRavager();
        GrizzlyBears firstDraw = new GrizzlyBears();
        GrizzlyBears secondDraw = new GrizzlyBears();
        GrizzlyBears thirdDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw));

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        // It enters without having attacked, so no second trigger discards the drawn cards.
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(discarded.getId())
                        && !permanent.isAttacking());
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(firstDraw, secondDraw, thirdDraw);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With two attacking, the second trigger discards the three cards the first one drew")
    void secondAttackTriggerDiscardsCardsDrawnByFirst() {
        addCreatureReady(player1, new AnjesRavager());
        addCreatureReady(player1, new AnjesRavager());
        List<GrizzlyBears> library = Stream.generate(GrizzlyBears::new).limit(6).toList();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.copyOf(library));

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(library.subList(0, 3));
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyElementsOf(library.subList(3, 6));
    }

    private AnjesRavager discardViaRavensCrime() {
        AnjesRavager ravager = new AnjesRavager();
        harness.setHand(player1, List.of(ravager));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castSorcery(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        return ravager;
    }
}
