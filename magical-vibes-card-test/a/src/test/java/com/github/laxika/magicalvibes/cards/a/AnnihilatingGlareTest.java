package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ScrabblingClaws;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.model.AdditionalCostAlternativeView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnnihilatingGlare.class, GarrukWildspeaker.class, GrizzlyBears.class, ScrabblingClaws.class, Plains.class})
class AnnihilatingGlareTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices an artifact and destroys target creature")
    void sacrificesArtifactAndDestroysTargetCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorceryWithSacrifice(player1, 0, target.getId(), artifact.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Scrabbling Claws");
        harness.assertInGraveyard(player1, "Scrabbling Claws");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Pays {4} instead of sacrificing and destroys target planeswalker")
    void paysManaInsteadOfSacrificingAndDestroysTargetPlaneswalker() {
        harness.addToBattlefield(player1, new ScrabblingClaws());
        Permanent planeswalker = addReadyPlaneswalker(player2, 3);

        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorceryWithSacrifice(player1, 0, planeswalker.getId(), null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Scrabbling Claws");
        harness.assertNotOnBattlefield(player2, "Garruk Wildspeaker");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Announcing the published mana side pays {4} and keeps the artifact that could be sacrificed")
    void announcedManaSidePaysMana() {
        harness.addToBattlefield(player1, new ScrabblingClaws());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        CostKey manaSide = harness.publishedHand(player1).getFirst().additionalCostAlternatives().stream()
                .filter(alternative -> alternative.kind() == AdditionalCostAlternativeView.Kind.PAY_MANA)
                .findFirst().orElseThrow().key();

        gs.playCard(gd, player1, CastRequest.forCard(0).targetId(target.getId()).announce(manaSide).build());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Scrabbling Claws");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Announcing the mana side while naming a permanent to sacrifice is refused")
    void manaSideBesideSacrificeIsRefused() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        List<AdditionalCostAlternativeView> sides = harness.publishedHand(player1).getFirst()
                .additionalCostAlternatives();
        CostKey manaSide = sides.stream().filter(alternative -> alternative.kind()
                == AdditionalCostAlternativeView.Kind.PAY_MANA).findFirst().orElseThrow().key();
        CostKey sacrificeSide = sides.stream().filter(alternative -> alternative.kind()
                == AdditionalCostAlternativeView.Kind.SACRIFICE).findFirst().orElseThrow().key();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).targetId(target.getId())
                .announce(manaSide).pay(CostPayment.permanent(sacrificeSide, artifact.getId())).build()))
                .isInstanceOf(RuntimeException.class);
        harness.assertOnBattlefield(player1, "Scrabbling Claws");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(5);
    }

    @Test
    @DisplayName("Cannot cast without an artifact or creature or enough mana")
    void cannotCastWithoutPaymentOption() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sacrifice");
    }

    @Test
    @DisplayName("Rejects a noncreature, nonplaneswalker target")
    void rejectsLandTarget() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ScrabblingClaws());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());

        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        UUID landId = land.getId();
        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, landId, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void sacrificesCreatureBeforeResolution() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorceryWithSacrifice(player1, 0, target.getId(), sacrifice.getId());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void canPayManaWithoutAnyPermanentToSacrifice() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorceryWithSacrifice(player1, 0, target.getId(), null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void cannotSacrificeOpponentsPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void cannotSacrificeNonartifactLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AnnihilatingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), land.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Plains");
    }
    private Permanent addReadyPlaneswalker(Player player, int loyalty) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new GarrukWildspeaker());
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
        return permanent;
    }
}
