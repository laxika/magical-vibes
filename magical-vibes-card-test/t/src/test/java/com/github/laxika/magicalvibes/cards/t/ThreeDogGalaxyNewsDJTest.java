package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.l.LiquimetalCoating;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ThreeDogGalaxyNewsDJ.class, GrizzlyBears.class, HolyStrength.class, LiquimetalCoating.class,
        DoublingSeason.class, TippyToeTerrificPartner.class})
class ThreeDogGalaxyNewsDJTest extends BaseCardTest {

    @Test
    @DisplayName("Pays and sacrifices an Aura to copy it onto each other attacking creature")
    void copiesSacrificedAuraOntoOtherAttackingCreatures() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent firstAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(0, 1, 2));
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Holy Strength");
        List<Permanent> copiedAuras = findPermanents(player1, "Holy Strength");
        assertThat(copiedAuras).hasSize(2);
        assertThat(copiedAuras).extracting(Permanent::getAttachedTo)
                .containsExactlyInAnyOrder(firstAttacker.getId(), secondAttacker.getId());
    }

    @Test
    @DisplayName("With two Auras on Three Dog, the payer picks one: \"Choose an Aura attached to Three Dog to sacrifice.\"")
    void picksAmongTwoAurasWithAnAuraPrompt() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        first.setAttachedTo(dog.getId());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        second.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice pick = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(harness.promptText(player1)).isEqualTo("Choose an Aura attached to Three Dog to sacrifice.");
        assertThat(pick.validPermanentIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
        harness.handlePermanentChosen(player1, first.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(second).doesNotContain(first);
        assertThat(findPermanents(player1, "Holy Strength")).extracting(Permanent::getAttachedTo)
                .contains(attacker.getId());
    }

    @Test
    @DisplayName("Declining leaves the Aura and attackers unchanged")
    void decliningDoesNothing() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).doesNotContain(aura.getId());
    }

    @Test
    void copiesAuraWhenThreeDogDoesNotAttack() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of(1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Holy Strength"))
                .singleElement().extracting(Permanent::getAttachedTo).isEqualTo(attacker.getId());
        harness.assertInGraveyard(player1, "Holy Strength");
    }

    @Test
    void attackingWithOnlyThreeDogCanSacrificeAuraWithoutCreatingCopies() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Holy Strength");
        harness.assertNotOnBattlefield(player1, "Holy Strength");
    }

    @Test
    void cannotSacrificeAuraAttachedToAnotherCreature() {
        addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(attacker.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
        harness.assertNotInGraveyard(player1, "Holy Strength");
    }

    @Test
    void cannotSacrificeOpponentsAuraAttachedToThreeDog() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(aura);
        harness.assertNotOnBattlefield(player1, "Holy Strength");
    }

    @Test
    void cannotSacrificeWithoutEnoughMana() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
        assertThat(findPermanents(player1, "Holy Strength")).hasSize(1);
        harness.assertNotInGraveyard(player1, "Holy Strength");
    }

    @Test
    void copiesDoNotInheritTemporaryArtifactType() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addToBattlefield(player1, new LiquimetalCoating());
        harness.activateAbility(player1, 3, null, aura.getId());
        harness.passBothPriorities();
        assertThat(gqs.isArtifact(gd, aura)).isTrue();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        Permanent copy = findPermanents(player1, "Holy Strength").getFirst();
        assertThat(copy.getAttachedTo()).isEqualTo(attacker.getId());
        assertThat(gqs.isArtifact(gd, copy)).isFalse();
    }

    @Test
    @DisplayName("With Doubling Season and Tippy-Toe, the copies wait for the order of the replacements")
    void asksToOrderReplacementsForAuraCopies() {
        attackAndSacrificeWithDoublingSeasonAndTippyToe();

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(findPermanents(player1, "Holy Strength")).isEmpty();
    }

    @Test
    @DisplayName("Applying Tippy-Toe before Doubling Season doubles every copy and the added Food")
    void tippyToeFirstDoublesCopiesAndFood() {
        Permanent[] attackers = attackAndSacrificeWithDoublingSeasonAndTippyToe();
        chooseReplacement("Tippy-Toe");

        assertThat(findPermanents(player1, "Holy Strength")).extracting(Permanent::getAttachedTo)
                .containsExactlyInAnyOrder(attackers[0].getId(), attackers[0].getId(),
                        attackers[1].getId(), attackers[1].getId());
        assertThat(countPermanents(player1, "Food")).isEqualTo(2);
    }

    @Test
    @DisplayName("The copies for every attacker are one creation event, so Tippy-Toe adds a single Food")
    void doublingSeasonFirstAddsOneFoodForAllCopies() {
        Permanent[] attackers = attackAndSacrificeWithDoublingSeasonAndTippyToe();
        chooseReplacement("Doubling Season");

        assertThat(findPermanents(player1, "Holy Strength")).extracting(Permanent::getAttachedTo)
                .containsExactlyInAnyOrder(attackers[0].getId(), attackers[0].getId(),
                        attackers[1].getId(), attackers[1].getId());
        assertThat(countPermanents(player1, "Food")).isOne();
    }

    @Test
    @DisplayName("\"When you sacrifice an Aura this way\" is a reflexive trigger: the copies wait on the stack (CR 603.12)")
    void copiesComeFromAReflexiveTrigger() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Holy Strength");
        assertThat(findPermanents(player1, "Holy Strength")).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Holy Strength")).extracting(Permanent::getAttachedTo)
                .containsExactly(attacker.getId());
    }

    private Permanent[] attackAndSacrificeWithDoublingSeasonAndTippyToe() {
        Permanent dog = addCreatureReady(player1, new ThreeDogGalaxyNewsDJ());
        Permanent firstAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(dog.getId());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new TippyToeTerrificPartner());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        declareAttackers(player1, List.of(0, 1, 2));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        return new Permanent[] {firstAttacker, secondAttacker};
    }

    private void chooseReplacement(String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }
}
