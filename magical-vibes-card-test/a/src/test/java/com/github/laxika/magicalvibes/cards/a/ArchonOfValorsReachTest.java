package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.m.MorbidCuriosity;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchonOfValorsReach.class, GatherSpecimens.class, GrizzlyBears.class, Humility.class, MorbidCuriosity.class,
        Ornithopter.class, Shock.class, TurnToFrog.class, Zombify.class})
class ArchonOfValorsReachTest extends BaseCardTest {

    @Test
    @DisplayName("Offers only artifact, enchantment, instant, sorcery and planeswalker")
    void choosesOnlyPrintedCardTypes() {
        harness.castFromHand(player1, new ArchonOfValorsReach(), "{4}{G}{W}");
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).containsExactly(
                CardType.ENCHANTMENT.name(),
                CardType.SORCERY.name(),
                CardType.INSTANT.name(),
                CardType.ARTIFACT.name(),
                CardType.PLANESWALKER.name());
    }

    @Test
    @DisplayName("Neither player can cast spells of the chosen type")
    void playersCannotCastSpellsOfTheChosenType() {
        addReadyArchon(player1, CardType.INSTANT);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Spells without the chosen type can still be cast")
    void spellsOfOtherTypesRemainCastable() {
        addReadyArchon(player1, CardType.ARTIFACT);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An artifact creature spell can't be cast when artifact is chosen")
    void chosenArtifactSpellsAreAlsoRestricted() {
        addReadyArchon(player1, CardType.ARTIFACT);
        harness.setHand(player1, List.of(new Ornithopter()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @ParameterizedTest
    @EnumSource(value = CardType.class, names = {"ARTIFACT", "ENCHANTMENT", "INSTANT", "SORCERY", "PLANESWALKER"})
    @DisplayName("Each listed type can be chosen before the Archon enters")
    void storesEachChoiceAsItEnters(CardType chosenType) {
        harness.castFromHand(player1, new ArchonOfValorsReach(), "{4}{G}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Archon of Valor's Reach");
        harness.handleListChoice(player1, chosenType.name());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .singleElement().satisfies(archon -> assertThat(archon.getChosenCardType()).isEqualTo(chosenType));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A reanimated Archon chooses a type and stops spells of that type")
    void reanimatedArchonChoosesATypeAndRestrictsCasting() {
        ArchonOfValorsReach archon = new ArchonOfValorsReach();
        harness.setGraveyard(player1, List.of(archon));
        harness.setHand(player1, List.of(new Zombify()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0, archon.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, CardType.ARTIFACT.name());
        harness.setHand(player1, List.of(new Ornithopter()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("The restriction ends when the Archon leaves the battlefield")
    void restrictionEndsWhenArchonLeavesTheBattlefield() {
        Permanent archon = addReadyArchon(player1, CardType.ARTIFACT);
        gd.playerBattlefields.get(player1.getId()).remove(archon);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new Ornithopter(), "{0}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The restriction ends while the Archon has lost its abilities")
    void restrictionEndsWhileArchonHasNoAbilities() {
        Permanent archon = addReadyArchon(player1, CardType.ARTIFACT);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, archon.getId());

        harness.castFromHand(player1, new Ornithopter(), "{0}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A sorcery can't be cast by sacrificing the Archon that stops sorceries")
    void cannotSacrificeArchonToCastASpellOfTheChosenType() {
        Permanent archon = addReadyArchon(player1, CardType.SORCERY);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new MorbidCuriosity()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, archon.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        harness.assertOnBattlefield(player1, "Archon of Valor's Reach");
    }

    @Test
    @DisplayName("Two Archons each stop spells of their own chosen type")
    void twoArchonsRestrictBothChosenTypes() {
        addReadyArchon(player1, CardType.INSTANT);
        Permanent target = addReadyArchon(player2, CardType.ARTIFACT);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Ornithopter(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThatThrownBy(() -> harness.castInstant(player1, 1, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("The player the Archon enters under because of Gather Specimens chooses the type")
    void gatherSpecimensControllerChoosesTheType() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new ArchonOfValorsReach(), "{4}{G}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, CardType.SORCERY.name());

        harness.assertOnBattlefield(player1, "Archon of Valor's Reach");
        harness.assertNotOnBattlefield(player2, "Archon of Valor's Reach");
    }

    @Test
    @DisplayName("Enters without a type choice while Humility removes its abilities")
    void choosesNoTypeUnderHumility() {
        harness.addToBattlefield(player2, new Humility());

        harness.castFromHand(player1, new ArchonOfValorsReach(), "{4}{G}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        harness.assertOnBattlefield(player1, "Archon of Valor's Reach");
    }

    private Permanent addReadyArchon(Player controller, CardType chosenType) {
        Permanent archon = harness.addToBattlefieldAndReturn(controller, new ArchonOfValorsReach());
        archon.setSummoningSick(false);
        archon.setChosenCardType(chosenType);
        return archon;
    }
}
