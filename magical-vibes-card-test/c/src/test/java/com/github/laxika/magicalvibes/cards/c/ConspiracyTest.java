package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Conspiracy.class, CateranBrute.class, Forest.class})
class ConspiracyTest extends BaseCardTest {

    @Test
    void choosesCreatureTypeAndGrantsItToControlledCreatures() {
        harness.addToBattlefield(player1, new CateranBrute());
        harness.addToBattlefield(player2, new CateranBrute());

        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());

        Permanent controlledCreature = findPermanent(player1, "Cateran Brute");
        assertThat(gqs.computeStaticBonus(gd, controlledCreature).grantedSubtypes())
                .contains(CardSubtype.GOBLIN);
        assertThat(gqs.computeStaticBonus(gd, findPermanent(player2, "Cateran Brute")).grantedSubtypes())
                .doesNotContain(CardSubtype.GOBLIN);
    }

    @Test
    void grantsChosenTypeToOwnedCreatureCardsOutsideTheBattlefield() {
        CateranBrute handCreature = new CateranBrute();
        CateranBrute graveyardCreature = new CateranBrute();
        CateranBrute libraryCreature = new CateranBrute();
        CateranBrute exiledCreature = new CateranBrute();
        CateranBrute opponentCreature = new CateranBrute();
        harness.setHand(player1, List.of(handCreature));
        harness.setGraveyard(player1, List.of(graveyardCreature));
        harness.setLibrary(player1, List.of(libraryCreature));
        harness.setExile(player1, List.of(exiledCreature));
        harness.setHand(player2, List.of(opponentCreature));

        Permanent conspiracyPermanent = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracyPermanent.setChosenSubtype(CardSubtype.GOBLIN);

        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.GOBLIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(graveyardCreature, CardSubtype.GOBLIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(libraryCreature, CardSubtype.GOBLIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(exiledCreature, CardSubtype.GOBLIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(opponentCreature, CardSubtype.GOBLIN, gd, player2.getId())).isFalse();
    }

    @Test
    void grantsChosenTypeToCreatureSpellsYouControl() {
        Permanent conspiracyPermanent = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracyPermanent.setChosenSubtype(CardSubtype.GOBLIN);

        harness.castFromHand(player1, new CateranBrute(), "{2}{B}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.cardHasSubtype(gd.stack.getFirst().getCard(), CardSubtype.GOBLIN, gd, player1.getId()))
                .isTrue();
    }

    @Test
    void doesNotGrantChosenTypeToNoncreatures() {
        Permanent conspiracyPermanent = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracyPermanent.setChosenSubtype(CardSubtype.GOBLIN);

        Permanent forestPermanent = harness.addToBattlefieldAndReturn(player1, new Forest());
        Forest forestInHand = new Forest();
        harness.setHand(player1, List.of(forestInHand));

        assertThat(gqs.computeStaticBonus(gd, forestPermanent).grantedSubtypes())
                .doesNotContain(CardSubtype.GOBLIN);
        assertThat(gqs.cardHasSubtype(forestInHand, CardSubtype.GOBLIN, gd, player1.getId()))
                .isFalse();
    }

    @Test
    void doesNotGrantChosenTypeBeforeCreatureTypeIsChosen() {
        harness.addToBattlefield(player1, new CateranBrute());
        harness.addToBattlefield(player1, new Conspiracy());

        assertThat(gqs.computeStaticBonus(gd, findPermanent(player1, "Cateran Brute")).grantedSubtypes())
                .doesNotContain(CardSubtype.GOBLIN);
    }

    @Test
    void replacesExistingCreatureTypesInsteadOfAddingChosenType() {
        Permanent conspiracyPermanent = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracyPermanent.setChosenSubtype(CardSubtype.GOBLIN);

        Permanent battlefieldCreature = harness.addToBattlefieldAndReturn(player1, new CateranBrute());
        CateranBrute handCreature = new CateranBrute();
        harness.setHand(player1, List.of(handCreature));

        assertThat(gqs.hasEffectiveSubtype(gd, battlefieldCreature, CardSubtype.GOBLIN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, battlefieldCreature, CardSubtype.HORROR)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, battlefieldCreature, CardSubtype.MERCENARY)).isFalse();
        assertThat(gqs.getCardSubtypes(handCreature, gd, player1.getId()))
                .contains(CardSubtype.GOBLIN)
                .doesNotContain(CardSubtype.HORROR, CardSubtype.MERCENARY);
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.HORROR, gd, player1.getId())).isFalse();
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.MERCENARY, gd, player1.getId())).isFalse();
    }

    @Test
    void mostRecentConspiracyReplacesTheEarlierChoiceInAllZones() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new CateranBrute());

        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());

        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.ELF.name());

        CateranBrute handCreature = new CateranBrute();
        harness.setHand(player1, List.of(handCreature));
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.ELF)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.GOBLIN)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.MERCENARY)).isFalse();
        assertThat(gqs.getCardSubtypes(handCreature, gd, player1.getId()))
                .containsExactly(CardSubtype.ELF);

        harness.castFromHand(player1, new CateranBrute(), "{2}{B}");
        assertThat(gqs.getCardSubtypes(gd.stack.getFirst().getCard(), gd, player1.getId()))
                .containsExactly(CardSubtype.ELF);
    }

    @Test
    void originalCreatureTypesReturnWhenConspiracyLeavesTheBattlefield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new CateranBrute());
        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());

        CateranBrute graveyardCreature = new CateranBrute();
        harness.setGraveyard(player1, List.of(graveyardCreature));
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.GOBLIN)).isTrue();
        assertThat(gqs.getCardSubtypes(graveyardCreature, gd, player1.getId()))
                .containsExactly(CardSubtype.GOBLIN);

        Permanent conspiracy = findPermanent(player1, "Conspiracy");
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, conspiracy));

        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.GOBLIN)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.HORROR)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, creature, CardSubtype.MERCENARY)).isTrue();
        assertThat(gqs.getCardSubtypes(graveyardCreature, gd, player1.getId()))
                .containsExactlyInAnyOrder(CardSubtype.HORROR, CardSubtype.MERCENARY);
    }

    @Test
    @CardUsed({Conspiracy.class, Opalescence.class})
    @DisplayName("While it is a creature it is the chosen type itself")
    void isTheChosenTypeItselfWhileACreature() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        source.setChosenSubtype(CardSubtype.GOBLIN);
        assertThat(gqs.hasEffectiveSubtype(gd, source, CardSubtype.GOBLIN)).isFalse();

        harness.addToBattlefield(player1, new Opalescence());

        assertThat(gqs.hasEffectiveSubtype(gd, source, CardSubtype.GOBLIN)).isTrue();
    }

    @Test
    @DisplayName("A changeling you control or own is only the chosen type")
    void replacesTheTypesOfChangelings() {
        WoodlandChangeling handChangeling = new WoodlandChangeling();
        CateranBrute graveyardCreature = new CateranBrute();
        harness.setHand(player1, List.of(handChangeling));
        harness.setGraveyard(player2, List.of(graveyardCreature));
        Permanent changeling = harness.addToBattlefieldAndReturn(player1, new WoodlandChangeling());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CateranBrute());
        assertThat(gqs.shareCreatureType(gd, changeling, opponentCreature)).isTrue();
        assertThat(gqs.shareCreatureType(gd, opponentCreature, handChangeling, player1.getId())).isTrue();

        Permanent conspiracyPermanent = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracyPermanent.setChosenSubtype(CardSubtype.GOBLIN);

        assertThat(gqs.effectiveCreatureSubtypes(gd, changeling)).containsExactly(CardSubtype.GOBLIN);
        assertThat(gqs.getCardCreatureTypes(handChangeling, gd, player1.getId())).containsExactly(CardSubtype.GOBLIN);
        assertThat(gqs.shareCreatureType(gd, changeling, opponentCreature)).isFalse();
        assertThat(gqs.shareCreatureType(gd, opponentCreature, handChangeling, player1.getId())).isFalse();
        assertThat(gqs.shareCreatureType(gd, changeling, handChangeling, player1.getId())).isTrue();
    }
}
