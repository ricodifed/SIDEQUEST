import { notificationLink } from './notification-links';
import { AppNotification } from './notification.service';

const base: AppNotification = {
  id: 1, type: 'MISSION_ACCEPTED', message: 'x', missionId: 7, participationId: 3, createdAt: '', read: false,
};

describe('notificationLink', () => {
  it('opens the review queue for new proofs', () => {
    expect(notificationLink({ ...base, type: 'PROOF_SUBMITTED' })).toEqual(['/my/reviews']);
  });

  it('opens the participation when there is one, otherwise the mission', () => {
    expect(notificationLink(base)).toEqual(['/participations', 3]);
    expect(notificationLink({ ...base, participationId: null })).toEqual(['/missions', 7]);
    expect(notificationLink({ ...base, participationId: null, missionId: null })).toEqual(['/notifications']);
  });
});
