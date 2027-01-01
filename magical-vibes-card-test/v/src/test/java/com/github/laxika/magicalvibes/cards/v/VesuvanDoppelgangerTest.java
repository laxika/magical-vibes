package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.k.KozileksSentinel;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Nyxathid;
import com.github.laxika.magicalvibes.cards.q.QuirionElves;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VesuvanDoppelganger.class, AirElemental.class, Forest.class, GrizzlyBears.class, VoiceOfAll.class,
        QuirionElves.class, Nyxathid.class})
class VesuvanDoppelgangerTest extends BaseCardTest {

    @Test
    @DisplayName("Retains blue while copying creatures on entry and during upkeep")
    void copiesCreaturesWithoutTheirColors() {
        Permanent airElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addToBattlefield(player2, new Forest());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(airElemental.getId(), bears.getId())
                .doesNotContain(findPermanent(player2, "Forest").getId());
        harness.handlePermanentChosen(player1, airElemental.getId());

        Permanent doppelganger = findDoppelganger();
        assertThat(doppelganger.getCard().getName()).isEqualTo("Air Elemental");
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(doppelganger.getId(), bears.getId())
                .doesNotContain(findPermanent(player2, "Forest").getId());
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(doppelganger.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Retains its upkeep copy ability after changing copies")
    void retainsUpkeepCopyAbilityAfterChangingCopies() {
        Permanent airElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, airElemental.getId());
        Permanent doppelganger = findDoppelganger();

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(doppelganger.getCard().getName()).isEqualTo("Grizzly Bears");

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, airElemental.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(doppelganger.getCard().getName()).isEqualTo("Air Elemental");
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Declining the entry copy leaves a zero-toughness creature that dies")
    void decliningEntryCopyDies() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof VesuvanDoppelganger);
    }

    @Test
    @DisplayName("Entering without any creature to copy dies")
    void noCreatureToCopyDies() {
        harness.addToBattlefield(player2, new Forest());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof VesuvanDoppelganger);
    }

    @Test
    @DisplayName("Declining an upkeep copy preserves the current creature and its abilities")
    void decliningUpkeepCopyPreservesCurrentCopy() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, elemental.getId());
        Permanent doppelganger = findDoppelganger();

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(doppelganger.getCard().getName()).isEqualTo("Air Elemental");
        assertThat(gqs.hasKeyword(gd, doppelganger, Keyword.FLYING)).isTrue();

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(doppelganger.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, doppelganger, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Its upkeep ability can target itself")
    void canCopyItselfDuringUpkeep() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        Permanent doppelganger = findDoppelganger();

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, doppelganger.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(doppelganger);
        assertThat(doppelganger.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);
    }

    @Test
    @DisplayName("Its upkeep ability can target only a creature")
    void upkeepAbilityTargetsOnlyCreatures() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        Permanent doppelganger = findDoppelganger();

        advanceToUpkeep(player1);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(bears.getId(), doppelganger.getId())
                .doesNotContain(forest.getId());
    }

    @Test
    @DisplayName("A color chosen as it entered as another creature is undefined for a copied chosen-color mana ability")
    void colorChosenUnderEarlierCopyIsUndefinedForLaterCopy() {
        Permanent voice = harness.addToBattlefieldAndReturn(player2, new VoiceOfAll());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new QuirionElves());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, voice.getId());
        harness.handleListChoice(player1, "BLUE");
        Permanent doppelganger = findDoppelganger();
        assertThat(doppelganger.getChosenColor()).isEqualTo(CardColor.BLUE);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, elves.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(doppelganger.getCard().getName()).isEqualTo("Quirion Elves");

        gd.playerManaPools.get(player1.getId()).clear();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(doppelganger), 1, null,
                null);

        assertThat(doppelganger.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A player chosen as it entered as a copy is undefined once it becomes a new copy of that creature")
    void playerChosenUnderEarlierCopyIsUndefinedForLaterCopy() {
        harness.setHand(player2, new ArrayList<>());
        Permanent nyxathid = harness.enterBattlefieldAndReturn(player2, new Nyxathid());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, nyxathid.getId());
        Permanent doppelganger = findDoppelganger();
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears())));
        assertThat(gqs.getEffectiveToughness(gd, doppelganger)).isEqualTo(4);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, nyxathid.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears())));

        assertThat(doppelganger.getCard().getName()).isEqualTo("Nyxathid");
        assertThat(gqs.getEffectivePower(gd, doppelganger)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, doppelganger)).isEqualTo(7);
    }

    private Permanent findDoppelganger() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Vesuvan Doppelganger"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @CardUsed({KozileksSentinel.class})
    @DisplayName("Stays blue as a copy of a creature with devoid, which it doesn't copy, on entry and during upkeep")
    void staysBlueAsACopyOfADevoidCreature() {
        Permanent sentinel = harness.addToBattlefieldAndReturn(player2, new KozileksSentinel());
        harness.castFromHand(player1, new VesuvanDoppelganger(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, sentinel.getId());

        Permanent doppelganger = findDoppelganger();
        assertThat(doppelganger.getCard().getName()).isEqualTo("Kozilek's Sentinel");
        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, sentinel.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectiveColors(gd, doppelganger)).containsExactly(CardColor.BLUE);
        assertThat(gqs.getEffectiveColors(gd, sentinel)).isEmpty();
    }
}
