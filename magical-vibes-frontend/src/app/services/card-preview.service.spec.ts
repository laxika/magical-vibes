import { CardPreviewService, previewTarget } from './card-preview.service';
import { Card, Permanent } from './websocket.service';

function card(id: string, name: string | null): Card {
  return { id, name, type: 'CREATURE', power: 2, toughness: 2 } as unknown as Card;
}

function permanent(id: string, shown: Card, hiddenCard?: Card | null): Permanent {
  return { id, card: shown, hiddenCard, effectivePower: 2, effectiveToughness: 2 } as unknown as Permanent;
}

describe('previewTarget', () => {
  it('shows the card a face-down permanent hides, on its own, to a player who was sent it', () => {
    const faceDown = card('perm-1', null);
    const angel = card('perm-1', 'Exalted Angel');

    const target = previewTarget(faceDown, permanent('perm-1', faceDown, angel));

    expect(target.card).toBe(angel);
    // The 2/2 and anything on it belong to the face-down permanent, not the card it hides.
    expect(target.permanent).toBeNull();
    expect(target.hiddenFace).toBe(true);
  });

  it('shows a face-down permanent as the face-down 2/2 to a player who was sent no card', () => {
    const faceDown = card('perm-1', null);
    const perm = permanent('perm-1', faceDown, null);

    const target = previewTarget(faceDown, perm);

    expect(target.card).toBe(faceDown);
    expect(target.permanent).toBe(perm);
    expect(target.hiddenFace).toBe(false);
  });

  it('shows a face-up permanent with its permanent state', () => {
    const bears = card('perm-2', 'Grizzly Bears');
    const perm = permanent('perm-2', bears);

    expect(previewTarget(bears, perm)).toEqual({ card: bears, permanent: perm, hiddenFace: false });
  });

  it('shows a card that is not a permanent as it is', () => {
    const bolt = card('card-3', 'Lightning Bolt');

    expect(previewTarget(bolt, null)).toEqual({ card: bolt, permanent: null, hiddenFace: false });
  });
});

describe('CardPreviewService', () => {
  it('long-press previews the hidden card of a face-down permanent and marks it as hidden', () => {
    const service = new CardPreviewService();
    const faceDown = card('perm-1', null);
    const angel = card('perm-1', 'Exalted Angel');

    service.show(faceDown, permanent('perm-1', faceDown, angel));

    expect(service.previewCard()).toBe(angel);
    expect(service.previewPermanent()).toBeNull();
    expect(service.previewHiddenFace()).toBe(true);
  });

  it('forgets the hidden-face mark when the preview is cleared', () => {
    const service = new CardPreviewService();
    const faceDown = card('perm-1', null);
    service.show(faceDown, permanent('perm-1', faceDown, card('perm-1', 'Exalted Angel')));

    service.clear();

    expect(service.previewCard()).toBeNull();
    expect(service.previewHiddenFace()).toBe(false);
  });
});
