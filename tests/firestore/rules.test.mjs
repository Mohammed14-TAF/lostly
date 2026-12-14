import { before, after, beforeEach, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, deleteField, serverTimestamp, Timestamp } from 'firebase/firestore';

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
const mail = (uid, email, verified = true) =>
  doc(env.authenticatedContext(uid, { email, email_verified: verified }).firestore(), 'items/report');
test('owner with a verified email can create a report with their own contactEmail', async () => {
  await assertSucceeds(setDoc(mail('alice', 'alice@example.com'), { ...item(), contactEmail: 'alice@example.com' }));
  await assertSucceeds(getDoc(ref('bob')));
});
test('contactEmail must be the owner\'s own verified email on create', async () => {
  await assertFails(setDoc(mail('alice', 'alice@example.com'), { ...item(), contactEmail: 'bob@example.com' }));
  await assertFails(setDoc(mail('alice', 'alice@example.com', false), { ...item(), contactEmail: 'alice@example.com' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactEmail: 'alice@example.com' }));
});
test('owner can add contactEmail later and remove it again', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(updateDoc(mail('alice', 'alice@example.com'), { contactEmail: 'alice@example.com' }));
  await assertSucceeds(updateDoc(mail('alice', 'alice@example.com'), { title: 'Blue notebook' }));
  await assertSucceeds(updateDoc(mail('alice', 'alice@example.com'), { contactEmail: deleteField() }));
});
test('owner cannot add contactEmail with an unverified or different email', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertFails(updateDoc(mail('alice', 'alice@example.com', false), { contactEmail: 'alice@example.com' }));
  await assertFails(updateDoc(mail('alice', 'alice@example.com'), { contactEmail: 'bob@example.com' }));
});
test('other users cannot add or remove contactEmail on someone else\'s report', async () => {
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertFails(updateDoc(mail('bob', 'bob@example.com'), { contactEmail: 'bob@example.com' }));
  await assertSucceeds(updateDoc(mail('alice', 'alice@example.com'), { contactEmail: 'alice@example.com' }));
  await assertFails(updateDoc(mail('bob', 'bob@example.com'), { contactEmail: deleteField() }));
});
test('unreviewed collections remain private', async () => {
  const profile = doc(env.authenticatedContext('alice').firestore(), 'users/alice');
  await assertFails(setDoc(profile, { email: 'example@example.com' }));
  await assertFails(getDoc(profile));
});
