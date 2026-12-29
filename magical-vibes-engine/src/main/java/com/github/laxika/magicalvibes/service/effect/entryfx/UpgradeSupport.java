package com.github.laxika.magicalvibes.service.effect.entryfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UpgradeEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Shared entry-choice and overlay logic for the upgrade mechanic. */
@Component
@RequiredArgsConstructor
public class UpgradeSupport {

    private final GameQueryService gameQueryService;

    public boolean isUpgrade(Card card) {
        return card != null && card.getStaticEffects().stream()
                .anyMatch(UpgradeEffect.class::isInstance);
    }

    public List<UUID> validArtifactIds(GameData gameData, UUID controllerId,
                                       Permanent enteringPermanent) {
        return controlledArtifacts(gameData, controllerId, enteringPermanent).stream()
                .map(Permanent::getId)
                .toList();
    }

    public boolean isValidCoveredArtifact(GameData gameData, UUID controllerId,
                                          Permanent enteringPermanent, Permanent covered) {
        return covered != null
                && !covered.getId().equals(enteringPermanent.getId())
                && gameData.playerBattlefields.getOrDefault(controllerId, List.of()).contains(covered)
                && !gameData.permanentsEnteringSimultaneously.contains(covered.getId())
                && gameQueryService.isArtifact(gameData, covered);
    }

    /** Overlays the entering card onto the covered permanent without creating an ETB event. */
    public void applyUpgrade(GameData gameData, UUID controllerId,
                             Permanent enteringPermanent, Permanent covered) {
        if (!isValidCoveredArtifact(gameData, controllerId, enteringPermanent, covered)) {
            throw new IllegalStateException("Chosen permanent is not a controlled artifact");
        }

        List<Card> coveredCards = new ArrayList<>(covered.cardsLeavingBattlefield());
        covered.getMeldComponentCards().clear();
        covered.getMeldComponentCards().add(enteringPermanent.getCard());
        covered.getMeldComponentCards().addAll(coveredCards);
        covered.setCard(enteringPermanent.getCard());
        gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, enteringPermanent).renderPublic(), null,
                controllerId,
                new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), covered.getId(), Duration.PERMANENT);

        gameData.playerBattlefields.get(controllerId).removeIf(
                permanent -> permanent.getId().equals(enteringPermanent.getId()));
        gameData.rulesEvents.retractEntry(enteringPermanent.getId());
    }

    /**
     * The artifacts the entering permanent may cover. The choice is made before it enters (CR 614.12a), so an artifact
     * entering together with it isn't on the battlefield yet and can't be covered.
     */
    private List<Permanent> controlledArtifacts(GameData gameData, UUID controllerId,
                                                Permanent enteringPermanent) {
        return gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> !permanent.getId().equals(enteringPermanent.getId()))
                .filter(permanent -> !gameData.permanentsEnteringSimultaneously.contains(permanent.getId()))
                .filter(permanent -> gameQueryService.isArtifact(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
    }
}
