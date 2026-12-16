package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.AttachCreatedTokensToHostsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.rules.AttachmentEvent;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link AttachCreatedTokensToHostsEffect}: with at least as many Aura tokens as hosts, the {@code n} tokens
 * the creation made are split over the {@code h} hosts in order, token {@code i} going to host {@code i * h / n}, so
 * each host gets as many as a doubler made of its token. With fewer, the tokens' controller chooses which hosts get one
 * each (CR 303.4d), among those the tokens could enchant: the step inserts that choice and its own attaching after it,
 * unless no more hosts could take a token than there are tokens, which then go to those hosts unasked, or the step
 * runs outside an effect list, where it can't stop and splits the tokens in order. A token that can't enchant its host
 * (it left, or gained protection) is left unattached; a player host is enchanted as the token can enchant that player.
 */
@Component
@RequiredArgsConstructor
public class AttachCreatedTokensToHostsEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AuraAttachmentService auraAttachmentService;
    private final DurationClock durationClock;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AttachCreatedTokensToHostsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var attach = (AttachCreatedTokensToHostsEffect) effect;
        List<UUID> hostIds = attach.hostIds();
        List<UUID> created = entry.getCreatedPermanentIds();
        recordCreation(gameData, entry, attach.createdFrom());
        if (hostIds.isEmpty() || attach.createdFrom() >= created.size()) {
            return;
        }
        List<Permanent> auras = created.subList(attach.createdFrom(), created.size()).stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(permanent -> permanent != null && permanent.getCard().isAura()
                        && permanent.getAttachedTo() == null)
                .toList();
        if (auras.isEmpty()) {
            return;
        }
        // One token for each of these hosts in order; with as many tokens as hosts or more, the tokens split over them.
        boolean oneEach = true;
        if (attach.hostsChosen()) {
            hostIds = subjectResolutionService.permanentIds(gameData, entry, effect,
                    Subjects.thisWay(StepKind.CHOOSE));
        } else if (auras.size() < hostIds.size() && entry.getResolvingEffectIndex() >= 0) {
            Permanent firstAura = auras.getFirst();
            UUID chooserId = gameQueryService.findPermanentController(gameData, firstAura.getId());
            hostIds = chooserId == null ? List.of() : hostIds.stream()
                    .filter(hostId -> canEnchantHost(gameData, firstAura, chooserId, hostId))
                    .toList();
            if (hostIds.size() > auras.size()) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                        List.of(hostChoice(auras.size(), hostIds, chooserId),
                                new AttachCreatedTokensToHostsEffect(attach.createdFrom(), hostIds, true)));
                return;
            }
        } else {
            oneEach = false;
        }
        for (int i = 0; i < auras.size() && (!oneEach || i < hostIds.size()); i++) {
            Permanent aura = auras.get(i);
            UUID hostId = oneEach ? hostIds.get(i)
                    : hostIds.get((int) ((long) i * hostIds.size() / auras.size()));
            UUID auraControllerId = gameQueryService.findPermanentController(gameData, aura.getId());
            if (auraControllerId == null || !canEnchantHost(gameData, aura, auraControllerId, hostId)) {
                continue;
            }
            durationClock.sourceUnattached(gameData, aura.getId());
            aura.setAttachedTo(hostId);
            aura.setTimestamp(gameData.nextTimestamp());
            gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(aura, hostId));
        }
    }

    /**
     * The tokens' controller's choice of {@code count} of the {@code hostIds} to attach the tokens to, one each
     * (CR 303.4d): none of them is targeted.
     */
    private static ChoosePermanentsEffect hostChoice(int count, List<UUID> hostIds, UUID chooserId) {
        String label = count == 1 ? "the permanent the Aura token becomes attached to"
                : count + " permanents the Aura tokens become attached to";
        return ChoosePermanentsEffect.exactly(count,
                        new PermanentSubject.AllOf(hostIds.stream().map(Subjects::named).toList()), label)
                .chosenBy(Subjects.player(chooserId));
    }

    /** Whether {@code aura} can enchant the host {@code hostId} names: a player, else a permanent still there. */
    private boolean canEnchantHost(GameData gameData, Permanent aura, UUID auraControllerId, UUID hostId) {
        if (gameData.playerIds.contains(hostId)) {
            return auraAttachmentService.canEnchantPlayer(gameData, aura.getCard(), auraControllerId, hostId);
        }
        Permanent host = gameQueryService.findPermanentById(gameData, hostId);
        return host != null && auraAttachmentService.canEnchant(gameData, aura.getCard(), auraControllerId, host);
    }

    /**
     * The creation's CREATE_TOKEN result, the tokens it made from {@code createdFrom} on and their controllers, recorded
     * now that the creation has finished ("when you do", Curse of the Werefox): the creating step stopped for its
     * replacements' order before it knew them.
     */
    private void recordCreation(GameData gameData, StackEntry entry, int createdFrom) {
        List<UUID> all = entry.getCreatedPermanentIds();
        List<UUID> created = List.copyOf(all.subList(Math.min(createdFrom, all.size()), all.size()));
        List<UUID> controllers = new ArrayList<>();
        for (UUID tokenId : created) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, tokenId);
            if (controllerId != null) {
                controllers.add(controllerId);
            }
        }
        entry.recordStep(StepKind.CREATE_TOKEN, StepOutcome.ofObjects(created, controllers));
    }
}
