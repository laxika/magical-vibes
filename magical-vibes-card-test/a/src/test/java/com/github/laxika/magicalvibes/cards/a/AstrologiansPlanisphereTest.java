package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AstrologiansPlanisphere.class, DoublingSeason.class, GrizzlyBears.class, Shock.class})
class AstrologiansPlanisphereTest extends BaseCardTest {

    @Test
    @DisplayName("Job select creates a Hero token, attaches the Equipment, and makes it a Wizard")
    void jobSelectCreatesAndEquipsWizardHero() {
        harness.castFromHand(player1, new AstrologiansPlanisphere(), "{1}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent planisphere = findPermanent(player1, "Astrologian's Planisphere");
        Permanent hero = findPermanent(player1, "Hero");

        assertThat(planisphere.getAttachedTo()).isEqualTo(hero.getId());
        assertThat(gqs.effectiveCreatureSubtypes(gd, hero)).contains(CardSubtype.WIZARD);
    }

    @Test
    @DisplayName("Casting a noncreature spell puts a +1/+1 counter on the equipped creature")
    void noncreatureSpellAddsCounter() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        planisphere.setAttachedTo(creature.getId());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The equipped creature gets a counter on its third draw of the turn only once")
    void thirdDrawAddsOneCounter() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        planisphere.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        draw(player1);
        resolveTopOfStack();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        draw(player1);
        assertThat(gd.stack).isEmpty();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The granted abilities stop when the Equipment is unattached")
    void noGrantedAbilitiesWhenUnattached() {
        addPlanisphereReady(player1);
        addCreatureReady(player1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        draw(player1);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attaching the Equipment after the third draw doesn't make the fourth draw trigger")
    void attachingAfterThirdDrawDoesNotTriggerOnFourthDraw() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        draw(player1);
        planisphere.setAttachedTo(creature.getId());
        draw(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The third draw triggers even if the Equipment was attached only after the second draw")
    void attachingAfterSecondDrawTriggersOnThirdDraw() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        planisphere.setAttachedTo(creature.getId());
        draw(player1);
        resolveTopOfStack();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two Planispheres on one creature each trigger on the third draw")
    void twoPlanispheresEachTriggerOnThirdDraw() {
        Permanent first = addPlanisphereReady(player1);
        Permanent second = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        first.setAttachedTo(creature.getId());
        second.setAttachedTo(creature.getId());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        draw(player1);

        assertThat(gd.stack).hasSize(2);
        resolveTopOfStack();
        resolveTopOfStack();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting a creature spell doesn't trigger the granted ability")
    void creatureSpellDoesNotAddCounter() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        planisphere.setAttachedTo(creature.getId());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A draw trigger on the stack still puts its counter on the original creature after the Equipment moves")
    void drawTriggerStillCountersOriginalCreatureAfterEquipmentMoves() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent original = addCreatureReady(player1);
        Permanent replacement = addCreatureReady(player1);
        planisphere.setAttachedTo(original.getId());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player1);
        draw(player1);
        draw(player1);
        planisphere.setAttachedTo(replacement.getId());
        resolveTopOfStack();

        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(replacement.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.effectiveCreatureSubtypes(gd, original)).doesNotContain(CardSubtype.WIZARD);
        assertThat(gqs.effectiveCreatureSubtypes(gd, replacement)).contains(CardSubtype.WIZARD);
    }

    @Test
    @DisplayName("Equip {2} attaches the Equipment and the creature keeps its other types")
    void equipAbilityAttachesForTwoMana() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(planisphere.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.effectiveCreatureSubtypes(gd, creature)).contains(CardSubtype.BEAR, CardSubtype.WIZARD);
    }

    @Test
    @DisplayName("The granted ability watches spells cast by the creature's controller, not the Equipment's controller")
    void grantedAbilityUsesCreatureControllerRatherThanEquipmentController() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player2);
        planisphere.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of(new Shock()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The noncreature spell trigger resolves before the spell that caused it")
    void spellTriggerResolvesBeforeSpell() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        planisphere.setAttachedTo(creature.getId());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An opponent's third draw doesn't trigger the granted ability")
    void opponentsThirdDrawDoesNotTrigger() {
        Permanent planisphere = addPlanisphereReady(player1);
        Permanent creature = addCreatureReady(player1);
        planisphere.setAttachedTo(creature.getId());
        harness.setLibrary(player2, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        draw(player2);
        draw(player2);
        draw(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The Equipment stays on the battlefield unattached when the Hero token dies")
    void equipmentStaysWhenHeroDies() {
        harness.castFromHand(player1, new AstrologiansPlanisphere(), "{1}{U}");
        resolveAllTriggers();
        Permanent hero = findPermanent(player1, "Hero");
        // The opponent casts Shock, so the Hero gets no counter that would let it survive.
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, hero.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Hero");
        assertThat(findPermanent(player1, "Astrologian's Planisphere").getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("When job select creates two Hero tokens, the Equipment is attached to only one of them")
    void doubledHeroOnlyOneEquipped() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.castFromHand(player1, new AstrologiansPlanisphere(), "{1}{U}");
        resolveAllTriggers();

        List<Permanent> heroes = findPermanents(player1, "Hero");
        Permanent planisphere = findPermanent(player1, "Astrologian's Planisphere");
        assertThat(heroes).hasSize(2);
        // Its controller chooses which of them it is attached to.
        harness.handlePermanentChosen(player1, heroes.getLast().getId());
        assertThat(planisphere.getAttachedTo()).isEqualTo(heroes.getLast().getId());
        assertThat(heroes)
                .filteredOn(hero -> gqs.effectiveCreatureSubtypes(gd, hero).contains(CardSubtype.WIZARD))
                .hasSize(1);
    }

    private Permanent addPlanisphereReady(Player player) {
        return harness.addToBattlefieldAndReturn(player, new AstrologiansPlanisphere());
    }

    private Permanent addCreatureReady(Player player) {
        return addCreatureReady(player, new GrizzlyBears());
    }

    private void draw(Player player) {
        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCard(gd, player.getId());
            harness.getPlayerInputService().processNextMayAbility(gd);
        });
    }

    private void resolveTopOfStack() {
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));
    }
}
