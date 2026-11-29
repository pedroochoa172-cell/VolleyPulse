const fs = require('node:fs');
const { test, before, after, beforeEach } = require('node:test');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-no-project';
const ALICE_UID = 'alice_coach_123';
const BOB_UID = 'bob_coach_456';

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync('./firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProfile(uid, now = new Date(Date.now() - 2000)) {
  return {
    uid,
    displayName: 'Coach Carlos',
    email: 'carlos@volleypulse.app',
    photoUrl: 'https://example.com/avatar.png',
    coachRole: 'Head Coach',
    phone: '+52 55 1234 5678',
    bio: 'FIVB Level 2',
    activeTeamName: 'Pulse Club',
    lastLoginAt: now,
    createdAt: now,
    updatedAt: now,
  };
}

function validBackup(uid, now = new Date(Date.now() - 2000)) {
  return {
    ownerUid: uid,
    title: 'Respaldo Temporada 2026',
    deviceLabel: 'Pixel 9 Pro',
    teamCount: 2,
    playerCount: 14,
    matchCount: 6,
    payloadJson: '{"app":"VolleyPulse","version":1,"teams":[]}',
    syncedAt: now,
  };
}

function validSessionLog(uid, eventType = 'SIGN_IN', now = new Date(Date.now() - 2000)) {
  return {
    ownerUid: uid,
    provider: 'google.com',
    deviceName: 'Pixel 9 Pro',
    appVersion: '1.0',
    eventType,
    createdAt: now,
  };
}

test('unauthenticated requests are denied across all collections', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).get());
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection('users').get());
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).collection('cloud_backups').doc('b1').get());
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).collection('cloud_backups').doc('b1').set(validBackup(ALICE_UID)));
  await assertFails(unauthDb.collection('users').doc(ALICE_UID).collection('session_logs').get());
});

test('owner can create, read, and partially update own coach profile while others are denied', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).get());

  // Cross-user isolation & top-level user listing disabled
  await assertFails(bobDb.collection('users').doc(ALICE_UID).get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(bobDb.collection('users').doc(ALICE_UID).update({
    displayName: 'Hacked',
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(bobDb.collection('users').doc(ALICE_UID).delete());
  await assertFails(aliceDb.collection('users').get());

  // Owner partial update preserving immutable uid & createdAt
  await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).update({
    displayName: 'Coach Carlos Pro',
    coachRole: 'Director Técnico',
    updatedAt: new Date(Date.now() - 500),
  }));

  // Immutable uid / createdAt mutation rejected
  await assertFails(aliceDb.collection('users').doc(ALICE_UID).update({
    uid: BOB_UID,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(aliceDb.collection('users').doc(ALICE_UID).update({
    createdAt: new Date(1000),
    updatedAt: new Date(Date.now() - 500),
  }));
});

test('rejects extra id field, unknown fields, oversized strings, and future timestamps on user profile', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(aliceDb.collection('users').doc(ALICE_UID).set({
    ...validProfile(ALICE_UID),
    id: ALICE_UID,
  }));

  await assertFails(aliceDb.collection('users').doc(ALICE_UID).set({
    ...validProfile(ALICE_UID),
    roleEscalation: 'ADMIN',
  }));

  await assertFails(aliceDb.collection('users').doc(ALICE_UID).set({
    ...validProfile(ALICE_UID),
    displayName: 'X'.repeat(101),
  }));

  await assertFails(aliceDb.collection('users').doc(ALICE_UID).set({
    ...validProfile(ALICE_UID),
    updatedAt: new Date(Date.now() + 120_000),
  }));
});

test('cloud backups enforce owner scope, ordered list queries, bounds, and payload validation', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceBackups = aliceDb.collection('users').doc(ALICE_UID).collection('cloud_backups');
  await assertSucceeds(aliceBackups.doc('backup_1').set(validBackup(ALICE_UID)));

  // Mirror Kotlin query: orderBy("syncedAt", DESC).limit(10)
  await assertSucceeds(aliceBackups.orderBy('syncedAt', 'desc').limit(10).get());

  // Cross-user isolation & invalid payloads
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('cloud_backups').doc('backup_1').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('cloud_backups').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('cloud_backups').doc('b2').set(validBackup(ALICE_UID)));
  await assertFails(aliceBackups.doc('b2').set(validBackup(BOB_UID)));
  await assertFails(aliceBackups.doc('b2').set({
    ...validBackup(ALICE_UID),
    teamCount: -1,
  }));
  await assertFails(aliceBackups.doc('b2').set({
    ...validBackup(ALICE_UID),
    payloadJson: '',
  }));
  await assertSucceeds(aliceBackups.doc('backup_1').delete());
});

test('session logs support owner append-only creation and ordered list queries while blocking tampering', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceLogs = aliceDb.collection('users').doc(ALICE_UID).collection('session_logs');
  const docRef = await assertSucceeds(aliceLogs.add(validSessionLog(ALICE_UID, 'SIGN_IN')));

  // Mirror Kotlin query: orderBy("createdAt", DESC).limit(12)
  await assertSucceeds(aliceLogs.orderBy('createdAt', 'desc').limit(12).get());

  await assertFails(docRef.update({ eventType: 'CLOUD_SYNC' }));
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('session_logs').get());
  await assertFails(aliceLogs.add(validSessionLog(ALICE_UID, 'UNKNOWN_EVENT')));
});
