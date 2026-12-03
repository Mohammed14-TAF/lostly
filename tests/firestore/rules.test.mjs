import { before, after, beforeEach, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, serverTimestamp, Timestamp } from 'firebase/firestore';

let env;
before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-lostly',
    firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 }
  });
});
after(async () => { if (env) await env.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); });
const item = () => ({ ownerId: 'alice', type: 'lost', title: 'Notebook', description: 'Black notebook', category: 'Books', location: 'Library', eventDate: '2026-12-03', status: 'open', createdAt: serverTimestamp() });
const ref = (uid) => doc(uid ? env.authenticatedContext(uid).firestore() : env.unauthenticatedContext().firestore(), 'items/report');
test('signed-out clients cannot create or read reports', async () => {
  await assertFails(setDoc(ref(null), item()));
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertFails(getDoc(ref(null)));
});
test('other users can read but cannot edit or delete', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(getDoc(ref('bob')));
  await assertFails(updateDoc(ref('bob'), { title: 'Changed' }));
  await assertFails(deleteDoc(ref('bob')));
});
test('owner may edit, mark returned and delete', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(updateDoc(ref('alice'), { title: 'Blue notebook' }));
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned' }));
  await assertSucceeds(deleteDoc(ref('alice')));
});
test('ownership, creation timestamp and report type are immutable', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertFails(updateDoc(ref('alice'), { ownerId: 'bob' }));
  await assertFails(updateDoc(ref('alice'), { createdAt: Timestamp.fromMillis(0) }));
  await assertFails(updateDoc(ref('alice'), { type: 'found' }));
});
test('creation cannot impersonate another user or backdate', async () => {
  await assertFails(setDoc(ref('bob'), item()));
  await assertFails(setDoc(ref('alice'), { ...item(), createdAt: Timestamp.fromMillis(0) }));
});
test('invalid fields and status are rejected', async () => {
  await assertFails(setDoc(ref('alice'), { ...item(), title: '' }));
  await assertFails(setDoc(ref('alice'), { ...item(), title: 'a'.repeat(101) }));
  await assertFails(setDoc(ref('alice'), { ...item(), status: 'returned' }));
  await assertFails(setDoc(ref('alice'), { ...item(), admin: true }));
  await assertFails(setDoc(ref('alice'), { ...item(), eventDate: 'yesterday' }));
});
test('unreviewed collections remain private', async () => {
  const profile = doc(env.authenticatedContext('alice').firestore(), 'users/alice');
  await assertFails(setDoc(profile, { email: 'example@example.com' }));
  await assertFails(getDoc(profile));
});
