package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceTheMindSculptor;
import com.github.laxika.magicalvibes.cards.p.PhantasmalImage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArthurMarigoldKnight.class, ArniMetalbrow.class, FountainOfYouth.class, GrizzlyBears.class,
        JaceTheMindSculptor.class, PhantasmalImage.class})
class ArthurMarigoldKnightTest extends BaseCardTest {

    @Test
    @DisplayName("Needs Arthur and another attacking creature")
    void requiresAnotherAttacker() {
        gd.playerAutoStopSteps.put(player1.getId(), EnumSet.of(TurnStep.DECLARE_BLOCKERS));
        addCreatureReady(player1, new ArthurMarigoldKnight());
        Card topCreature = new GrizzlyBears();
        Card otherCard = new FountainOfYouth();
        harness.setLibrary(player1, List.of(topCreature, otherCard));

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCreature, otherCard);
    }

    @Test
    @DisplayName("Puts a creature from the top six tapped and attacking, then returns it at end of combat")
    void putsCreatureTappedAndAttackingThenReturnsIt() {
        gd.playerAutoStopSteps.put(player1.getId(), EnumSet.of(
                TurnStep.DECLARE_ATTACKERS,
                TurnStep.DECLARE_BLOCKERS));
        addCreatureReady(player1, new ArthurMarigoldKnight());
        addCreatureReady(player1, new GrizzlyBears());
        GrizzlyBears creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(
                new FountainOfYouth(),
                creature,
                new FountainOfYouth(),
                new FountainOfYouth(),
                new FountainOfYouth(),
                new FountainOfYouth()));

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(creature.getId());

        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        resolveAllTriggers();

        Permanent entered = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(creature.getId()))
                .findFirst().orElseThrow();
        assertThat(entered.isTapped()).isTrue();
        assertThat(entered.isAttacking()).isTrue();
        assertThat(entered.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(creature);

        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerHands.get(player1.getId())).contains(creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(entered);
    }

    @Test
    @DisplayName("Two other creatures attacking without Arthur don't trigger the ability")
    void doesNotTriggerWhenArthurDoesNotAttack() {
        addCreatureReady(player1, new ArthurMarigoldKnight());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Card topCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCreature));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1, 2));
            resolveAllTriggers();

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCreature);
        });
    }

    @Test
    @DisplayName("Declining to put a creature onto the battlefield puts all six cards on the bottom of the library")
    void decliningPutsAllSixCardsOnTheBottom() {
        addCreatureReady(player1, new ArthurMarigoldKnight());
        addCreatureReady(player1, new GrizzlyBears());
        List<Card> lookedAt = List.of(new GrizzlyBears(), new FountainOfYouth(), new FountainOfYouth(),
                new FountainOfYouth(), new FountainOfYouth(), new FountainOfYouth());
        Card seventh = new GrizzlyBears();
        List<Card> library = new ArrayList<>(lookedAt);
        library.add(seventh);
        harness.setLibrary(player1, library);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
            harness.handleMultipleCardsChosen(player1, List.of());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(seventh);
            assertThat(gd.playerDecks.get(player1.getId()).subList(1, 7))
                    .containsExactlyInAnyOrderElementsOf(lookedAt);
        });
    }

    @Test
    @CardUsed({ArthurMarigoldKnight.class, GrizzlyBears.class, JaceTheMindSculptor.class})
    @DisplayName("The creature can attack a planeswalker while Arthur attacks the player")
    void creatureCanAttackAPlaneswalkerArthurIsNotAttacking() {
        Permanent arthur = addCreatureReady(player1, new ArthurMarigoldKnight());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceTheMindSculptor());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        GrizzlyBears creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(creature));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
            harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

            PendingInteraction.PermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.validPermanentIds()).contains(jace.getId());
            assertThat(choice.validPlayerIds()).contains(player2.getId());
            harness.handlePermanentChosen(player1, jace.getId());

            Permanent entered = permanentOf(creature);
            assertThat(entered.isTapped()).isTrue();
            assertThat(entered.isAttacking()).isTrue();
            assertThat(entered.getAttackTarget()).isEqualTo(jace.getId());
            assertThat(arthur.getAttackTarget()).isEqualTo(player2.getId());
        });
    }

    @Test
    @CardUsed({ArthurMarigoldKnight.class, GrizzlyBears.class, PhantasmalImage.class})
    @DisplayName("A Phantasmal Image that enters as a copy is tapped and attacking")
    void copyCreatureEntersTappedAndAttacking() {
        addCreatureReady(player1, new ArthurMarigoldKnight());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        PhantasmalImage image = new PhantasmalImage();
        harness.setLibrary(player1, List.of(image));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
            harness.handleMultipleCardsChosen(player1, List.of(image.getId()));
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2).allSatisfy(permanent -> {
                assertThat(permanent.isAttacking()).isTrue();
                assertThat(permanent.isTapped()).isTrue();
                assertThat(permanent.getAttackTarget()).isEqualTo(player2.getId());
            });
        });
    }

    @Test
    @CardUsed({ArthurMarigoldKnight.class, GrizzlyBears.class, ArniMetalbrow.class})
    @DisplayName("Arni Metalbrow put onto the battlefield attacking triggers its own enters-attacking ability")
    void creatureEntersAlreadyAttackingForEntersTriggers() {
        addCreatureReady(player1, new ArthurMarigoldKnight());
        addCreatureReady(player1, new GrizzlyBears());
        ArniMetalbrow arni = new ArniMetalbrow();
        harness.setLibrary(player1, List.of(arni));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
            harness.handleMultipleCardsChosen(player1, List.of(arni.getId()));
            assertThat(permanentOf(arni).isAttacking()).isTrue();
            resolveAllTriggers();

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        });
    }

    private Permanent permanentOf(Card card) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(card.getId()))
                .findFirst().orElseThrow();
    }
}
