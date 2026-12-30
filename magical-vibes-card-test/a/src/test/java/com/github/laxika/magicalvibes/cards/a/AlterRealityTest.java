package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BaskingRootwalla;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.g.Gainsay;
import com.github.laxika.magicalvibes.cards.m.MajorTeroh;
import com.github.laxika.magicalvibes.cards.n.NantukoShade;
import com.github.laxika.magicalvibes.cards.p.PaladinEnVec;
import com.github.laxika.magicalvibes.cards.p.Perish;
import com.github.laxika.magicalvibes.cards.s.StormscapeFamiliar;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlterReality.class, PaladinEnVec.class, MajorTeroh.class, BaskingRootwalla.class, NantukoShade.class,
        Gainsay.class, StormscapeFamiliar.class, Perish.class, Twincast.class, Counterspell.class, Zombify.class})
class AlterRealityTest extends BaseCardTest {

    @Test
    @DisplayName("Changes a color word on a target permanent indefinitely")
    void changesColorWordOnTargetPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.textReplacements(target.getId())).containsExactly(new TextReplacement("red", "green"));
    }

    @Test
    @DisplayName("Changes the color named by protection and lasts indefinitely")
    void changesColorWordInProtectionAbilityIndefinitely() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.GREEN)).isFalse();

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, "GREEN");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.RED)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.GREEN)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.RED)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, target, CardColor.GREEN)).isTrue();
    }

    @Test
    @DisplayName("Carries a text change from a target spell onto the permanent it becomes")
    void changesColorWordOnTargetSpellCarriesToPermanent() {
        harness.setHand(player1, List.of(new AlterReality(), new PaladinEnVec()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 1);
        UUID paladinSpellId = gd.stack.getFirst().getCard().getId();
        harness.castAndResolveInstant(player1, 0, paladinSpellId);

        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, "GREEN");
        harness.passBothPriorities();

        assertThat(gd.textReplacements(findPermanent(player1, "Paladin en-Vec").getId()))
                .containsExactly(new TextReplacement("red", "green"));
    }

    @Test
    @DisplayName("Flashback changes a permanent's text and exiles Alter Reality")
    void flashbackChangesPermanentTextAndExilesSpell() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setGraveyard(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveFlashback(player1, 0, target.getId());

        harness.handleListChoice(player1, "BLACK");
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.textReplacements(target.getId()))
                .containsExactly(new TextReplacement("black", "white"));
        harness.assertNotInGraveyard(player1, "Alter Reality");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Alter Reality"));
    }

    @Test
    @DisplayName("Changing black to green rewrites a permanent's activated exile ability")
    void changesColorWordInActivatedAbility() {
        Permanent teroh = harness.addToBattlefieldAndReturn(player1, new MajorTeroh());
        Permanent blackCreature = harness.addToBattlefieldAndReturn(player2, new NantukoShade());
        Permanent greenCreature = harness.addToBattlefieldAndReturn(player2, new BaskingRootwalla());
        harness.setHand(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, teroh.getId());
        harness.handleListChoice(player1, "BLACK");
        harness.handleListChoice(player1, "GREEN");

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(blackCreature).doesNotContain(greenCreature);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(greenCreature.getCard());
        harness.assertInGraveyard(player1, "Major Teroh");
    }

    @Test
    @DisplayName("A spell with no color words can be targeted without changing its behavior")
    void targetsSpellWithoutColorWords() {
        harness.setHand(player1, List.of(new AlterReality(), new BaskingRootwalla()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 1);
        UUID creatureSpellId = gd.stack.getFirst().getCard().getId();
        harness.castAndResolveInstant(player1, 0, creatureSpellId);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "BLUE");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Basking Rootwalla");
        harness.assertInGraveyard(player1, "Alter Reality");
    }

    @Test
    @DisplayName("A color word can't be replaced with the same word")
    void cannotReplaceColorWordWithItself() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.handleListChoice(player1, "RED");

        assertThatThrownBy(() -> harness.handleListChoice(player1, "RED"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Changing blue to red in Gainsay's text makes its blue target spell illegal")
    @CardUsed({AlterReality.class, Gainsay.class, StormscapeFamiliar.class})
    void changedSpellTargetRestrictionMakesTargetSpellIllegal() {
        StormscapeFamiliar familiar = new StormscapeFamiliar();
        Gainsay gainsay = new Gainsay();
        harness.setHand(player1, List.of(familiar, new AlterReality()));
        harness.setHand(player2, List.of(gainsay));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, familiar.getId());
        harness.castAndResolveInstant(player1, 0, gainsay.getId());
        harness.handleListChoice(player1, "BLUE");
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Gainsay");
        harness.assertNotInGraveyard(player1, "Stormscape Familiar");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Stormscape Familiar");
    }

    @Test
    @DisplayName("A copy of a spell doesn't copy the change made to the spell's text")
    @CardUsed({AlterReality.class, Perish.class, Twincast.class, BaskingRootwalla.class, NantukoShade.class})
    void copyOfSpellDoesNotCopyTextChange() {
        harness.addToBattlefield(player2, new BaskingRootwalla());
        harness.addToBattlefield(player2, new NantukoShade());
        Perish perish = new Perish();
        harness.setHand(player1, List.of(perish, new AlterReality(), new Twincast()));

        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castSorcery(player1, 0);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, perish.getId());
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "BLACK");
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, perish.getId());

        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Basking Rootwalla");
        harness.assertOnBattlefield(player2, "Nantuko Shade");

        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Nantuko Shade");
    }

    @Test
    @DisplayName("A creature spell countered after its text was changed returns from the graveyard with its printed text")
    @CardUsed({AlterReality.class, PaladinEnVec.class, Counterspell.class, Zombify.class})
    void textChangeEndsWhenSpellIsCountered() {
        PaladinEnVec paladin = new PaladinEnVec();
        harness.setHand(player1, List.of(paladin, new AlterReality(), new Counterspell(), new Zombify()));

        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, paladin.getId());
        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, "GREEN");
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveInstant(player1, 0, paladin.getId());
        harness.assertInGraveyard(player1, "Paladin en-Vec");

        harness.castAndResolveSorcery(player1, 0, paladin.getId());

        Permanent returned = findPermanent(player1, "Paladin en-Vec");
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, returned, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, returned, CardColor.GREEN)).isFalse();
    }
}
