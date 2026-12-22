package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.f.FaerieTrickery;
import com.github.laxika.magicalvibes.cards.g.GoblinSledder;
import com.github.laxika.magicalvibes.cards.w.WirewoodPride;
import com.github.laxika.magicalvibes.cards.w.WirewoodSavage;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtificialEvolution.class, AvenBrigadier.class, ElvishWarrior.class})
class ArtificialEvolutionTest extends BaseCardTest {

    @Test
    @DisplayName("Changes the creature type named in a permanent's static ability")
    void changesCreatureTypeTextOnPermanent() {
        harness.addToBattlefield(player1, new AvenBrigadier());
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        UUID targetId = harness.getPermanentId(player1, "Aven Brigadier");

        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        harness.handleListChoice(player1, "BIRD");
        harness.handleListChoice(player1, "ELF");

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(4);
    }

    @Test
    @DisplayName("Changes the chosen creature type on a permanent's type line and keeps the others")
    void changesCreatureTypeOnPermanentTypeLine() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, warrior.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ELF");
        harness.handleListChoice(player1, "BIRD");

        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.BIRD)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.ELF)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.WARRIOR)).isTrue();
    }

    @Test
    @DisplayName("A creature type changed on a creature spell stays changed on the permanent it becomes")
    void changedSpellTypeLineCarriesToPermanent() {
        harness.setHand(player1, List.of(new ElvishWarrior(), new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.castInstant(player1, 0, spellId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ELF");
        harness.handleListChoice(player1, "BIRD");
        harness.passBothPriorities();

        Permanent warrior = findPermanent(player1, "Elvish Warrior");
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.BIRD)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.ELF)).isFalse();
    }

    @Test
    @DisplayName("Changes the creature type an instant on the stack counts")
    @CardUsed(WirewoodPride.class)
    void changesCreatureTypeInSpellCountingEffect() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        harness.setHand(player1, List.of(new WirewoodPride(), new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, warrior.getId());
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.castInstant(player1, 0, spellId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ELF");
        harness.handleListChoice(player1, "BIRD");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(3);
    }

    @Test
    @DisplayName("Changing Wall on another Artificial Evolution lets that spell choose Wall as the new type")
    void canReplaceWallRestrictionOnAnotherArtificialEvolution() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        harness.setHand(player1, List.of(new ArtificialEvolution(), new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0, warrior.getId());
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.castInstant(player1, 0, spellId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WALL");
        harness.handleListChoice(player1, "BIRD");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ELF");
        harness.handleListChoice(player1, "WALL");

        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.WALL)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.ELF)).isFalse();
    }

    @Test
    @DisplayName("The new creature type can't be Wall")
    void cannotChooseWallAsReplacementCreatureType() {
        harness.addToBattlefield(player1, new AvenBrigadier());
        UUID targetId = harness.getPermanentId(player1, "Aven Brigadier");

        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BIRD");

        assertThatThrownBy(() -> harness.handleListChoice(player1, "WALL"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A color word can't be chosen as the word to replace")
    void onlyCreatureTypesCanBeChosen() {
        harness.addToBattlefield(player1, new AvenBrigadier());
        UUID targetId = harness.getPermanentId(player1, "Aven Brigadier");

        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleListChoice(player1, "BLUE"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A static ability changed on a creature spell stays changed on the permanent it becomes")
    void creatureTypeChangeOnSpellCarriesToPermanent() {
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.setHand(player1, List.of(new AvenBrigadier()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castCreature(player1, 0);
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, spellId);
        harness.passBothPriorities();

        harness.handleListChoice(player1, "BIRD");
        harness.handleListChoice(player1, "ELF");
        harness.passBothPriorities();

        Permanent warrior = findPermanent(player1, "Elvish Warrior");
        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(4);
    }

    @Test
    @DisplayName("The new creature type must differ from the replaced one")
    void cannotReplaceCreatureTypeWithItself() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, warrior.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ELF");

        assertThatThrownBy(() -> harness.handleListChoice(player1, "ELF"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Replacing a creature type an opponent's permanent doesn't have leaves its types unchanged")
    void replacingAbsentCreatureTypeChangesNothing() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player2, new ElvishWarrior());

        changeCreatureType(warrior.getId(), "GOBLIN", "BIRD");

        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.ELF)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.WARRIOR)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.BIRD)).isFalse();
    }

    @Test
    @DisplayName("A second Artificial Evolution can replace the creature type the first one introduced")
    void laterChangeReplacesIntroducedCreatureType() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());

        changeCreatureType(warrior.getId(), "ELF", "BIRD");
        changeCreatureType(warrior.getId(), "BIRD", "GOBLIN");

        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.GOBLIN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.BIRD)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, warrior, CardSubtype.ELF)).isFalse();
    }

    @Test
    @DisplayName("A creature spell changed from Elf to Faerie is a Faerie spell while it is on the stack")
    @CardUsed(FaerieTrickery.class)
    void changedCreatureTypeAppliesToSpellOnStack() {
        ElvishWarrior warrior = new ElvishWarrior();
        harness.castFromHand(player1, warrior, "{G}{G}");
        harness.setHand(player2, List.of(new FaerieTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        changeCreatureType(warrior.getId(), "ELF", "FAERIE");
        assertThat(gd.stack).hasSize(1);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, warrior.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Wirewood Savage changed from Beast to Elf triggers when an Elf enters")
    @CardUsed(WirewoodSavage.class)
    void changesCreatureTypeInTriggerEvent() {
        Permanent savage = harness.addToBattlefieldAndReturn(player1, new WirewoodSavage());
        changeCreatureType(savage.getId(), "BEAST", "ELF");
        harness.setLibrary(player1, List.of(new AvenBrigadier()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new ElvishWarrior(), "{G}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertInHand(player1, "Aven Brigadier");
    }

    @Test
    @DisplayName("Goblin Sledder changed from Goblin to Elf has an Elf sacrificed for its cost")
    @CardUsed(GoblinSledder.class)
    void changesCreatureTypeInActivationCost() {
        Permanent sledder = addCreatureReady(player1, new GoblinSledder());
        Permanent warrior = addCreatureReady(player1, new ElvishWarrior());
        changeCreatureType(sledder.getId(), "GOBLIN", "ELF");

        harness.activateAbility(player1, 0, null, sledder.getId());
        harness.handlePermanentChosen(player1, warrior.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Elvish Warrior");
        assertThat(gqs.getEffectivePower(gd, sledder)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, sledder)).isEqualTo(2);
    }

    private void changeCreatureType(UUID targetId, String from, String to) {
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, from);
        harness.handleListChoice(player1, to);
    }

    @Test
    @DisplayName("The change lasts beyond the end of the turn")
    void creatureTypeChangeLastsBeyondEndOfTurn() {
        harness.addToBattlefield(player1, new AvenBrigadier());
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new ElvishWarrior());
        UUID targetId = harness.getPermanentId(player1, "Aven Brigadier");

        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BIRD");
        harness.handleListChoice(player1, "ELF");

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, warrior)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warrior)).isEqualTo(4);
    }
}
