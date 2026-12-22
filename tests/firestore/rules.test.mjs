import { before, after, beforeEach, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, deleteField, serverTimestamp, Timestamp,
  collection, getDocs, writeBatch } from 'firebase/firestore';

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
// ---- Handover of found items: "keep" (or missing) or "dropoff" with a place and an optional note. ----
const dropoff = () => ({ ...item(), type: 'found', handover: 'dropoff', dropoffPlace: 'library', dropoffNote: 'Ask at the desk' });
test('a found report can say it was left at a drop-off point or kept', async () => {
  await assertSucceeds(setDoc(ref('alice'), dropoff()));
  await env.clearFirestore();
  const { dropoffNote, ...noNote } = dropoff();
  await assertSucceeds(setDoc(ref('alice'), noNote));
  await env.clearFirestore();
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found', handover: 'keep' }));
});
test('handover is only for found reports and only "keep" or "dropoff"', async () => {
  await assertFails(setDoc(ref('alice'), { ...dropoff(), type: 'lost' }));
  await assertFails(setDoc(ref('alice'), { ...item(), handover: 'keep' }));
  await assertFails(setDoc(ref('alice'), { ...dropoff(), handover: 'mailbox' }));
});
test('drop-off place and note need handover "dropoff"', async () => {
  await assertFails(setDoc(ref('alice'), { ...item(), type: 'found', dropoffPlace: 'library' }));
  await assertFails(setDoc(ref('alice'), { ...item(), type: 'found', handover: 'keep', dropoffPlace: 'library' }));
  await assertFails(setDoc(ref('alice'), { ...item(), type: 'found', handover: 'keep', dropoffNote: 'At the desk' }));
  const { dropoffPlace, ...noPlace } = dropoff();
  await assertFails(setDoc(ref('alice'), noPlace));
});
test('drop-off place and note have length limits', async () => {
  await assertFails(setDoc(ref('alice'), { ...dropoff(), dropoffNote: 'a'.repeat(151) }));
  await assertFails(setDoc(ref('alice'), { ...dropoff(), dropoffNote: '' }));
  await assertFails(setDoc(ref('alice'), { ...dropoff(), dropoffPlace: 'a'.repeat(121) }));
  await assertSucceeds(setDoc(ref('alice'), { ...dropoff(), dropoffPlace: 'a'.repeat(120), dropoffNote: 'a'.repeat(150) }));
});
test('a drop-off cannot be turned back into "keep" while its place stays', async () => {
  await assertSucceeds(setDoc(ref('alice'), dropoff()));
  await assertFails(updateDoc(ref('alice'), { handover: 'keep' }));
  await assertSucceeds(updateDoc(ref('alice'), { handover: 'keep', dropoffPlace: deleteField(), dropoffNote: deleteField() }));
});
test('an old report without the new fields can still be updated and returned', async () => {
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found' }));
  await assertSucceeds(updateDoc(ref('alice'), { title: 'Blue notebook' }));
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned' }));
});

// ---- Privacy: a returned report holds no contact details. ----
test('a returned report cannot keep or get contactEmail', async () => {
  await assertSucceeds(setDoc(mail('alice', 'alice@example.com'), { ...item(), contactEmail: 'alice@example.com' }));
  await assertFails(updateDoc(mail('alice', 'alice@example.com'), { status: 'returned' }));
  await env.clearFirestore();
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned' }));
  await assertFails(updateDoc(mail('alice', 'alice@example.com'), { contactEmail: 'alice@example.com' }));
});
test('marking returned while deleting the contact fields in the same update passes', async () => {
  await assertSucceeds(setDoc(mail('alice', 'alice@example.com'),
    { ...item(), type: 'found', handover: 'keep', contactEmail: 'alice@example.com' }));
  await assertSucceeds(updateDoc(mail('alice', 'alice@example.com'),
    { status: 'returned', contactEmail: deleteField(), contactWhatsapp: deleteField() }));
});
// ---- Optional WhatsApp number, stored as "+<digits>" (data/PhoneNumbers). ----
const phone = '+905321234567';
test('a valid WhatsApp number is allowed on found and on lost reports', async () => {
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found', contactWhatsapp: phone }));
  await env.clearFirestore();
  await assertSucceeds(setDoc(ref('alice'), { ...item(), contactWhatsapp: '+963944123456' }));
});
test('an invalid WhatsApp number is rejected', async () => {
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: '05321234567' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: '+90 532 123 45 67' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: '+90abcdefghij' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: '+1234567' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: '+1234567890123456' }));
  await assertFails(setDoc(ref('alice'), { ...item(), contactWhatsapp: 905321234567 }));
});
test('a returned report cannot keep or get a WhatsApp number', async () => {
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found', contactWhatsapp: phone }));
  await assertFails(updateDoc(ref('alice'), { status: 'returned' }));
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned', contactEmail: deleteField(), contactWhatsapp: deleteField() }));
  await assertFails(updateDoc(ref('alice'), { contactWhatsapp: phone }));
});
test('owner can add and remove their WhatsApp number later', async () => {
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found' }));
  await assertSucceeds(updateDoc(ref('alice'), { contactWhatsapp: phone }));
  await assertSucceeds(updateDoc(ref('alice'), { contactWhatsapp: deleteField() }));
});
test('other users cannot add or remove a WhatsApp number on someone else\'s report', async () => {
  await assertSucceeds(setDoc(ref('alice'), { ...item(), type: 'found' }));
  await assertFails(updateDoc(ref('bob'), { contactWhatsapp: '+905559876543' }));
  await assertSucceeds(updateDoc(ref('alice'), { contactWhatsapp: phone }));
  await assertFails(updateDoc(ref('bob'), { contactWhatsapp: deleteField() }));
});
test('unreviewed collections remain private', async () => {
  const profile = doc(env.authenticatedContext('alice').firestore(), 'profiles/alice');
  await assertFails(setDoc(profile, { email: 'example@example.com' }));
  await assertFails(getDoc(profile));
});

// ---- Secret ownership question and claims. alice found the item; bob claims it; carol is a stranger. ----
const found = () => ({ ...item(), type: 'found', ownershipQuestion: 'What sticker is on the back?' });
const db = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore();
const answerRef = (uid, itemId = 'report') => doc(db(uid), `items/${itemId}/private/answer`);
const claimRef = (uid, claimant = uid) => doc(db(uid), `items/report/claims/${claimant}`);
const claim = (uid) => ({ claimantId: uid, answer: 'A red star', status: 'pending', createdAt: serverTimestamp() });
/** alice posts the found item and its answer in one batch, as the app does. */
async function post(fields = found()) {
  const firestore = db('alice');
  const batch = writeBatch(firestore);
  batch.set(doc(firestore, 'items/report'), fields);
  batch.set(doc(firestore, 'items/report/private/answer'), { answer: 'A red star' });
  await assertSucceeds(batch.commit());
}

test('a question is allowed on found items only, up to 150 characters', async () => {
  await assertFails(setDoc(ref('alice'), { ...item(), ownershipQuestion: 'Which colour?' }));
  await assertFails(setDoc(ref('alice'), { ...found(), ownershipQuestion: '' }));
  await assertFails(setDoc(ref('alice'), { ...found(), ownershipQuestion: 'a'.repeat(151) }));
  await assertFails(setDoc(ref('alice'), { ...found(), answer: 'A red star' }));
  await assertSucceeds(setDoc(ref('alice'), { ...found(), ownershipQuestion: 'a'.repeat(150) }));
});
test('only the item owner can read or write the secret answer', async () => {
  await post();
  await assertSucceeds(getDoc(answerRef('alice')));
  await assertFails(getDoc(answerRef('bob')));
  await assertFails(getDoc(answerRef(null)));
  await assertFails(setDoc(answerRef('bob'), { answer: 'Mine' }));
  await assertFails(deleteDoc(answerRef('bob')));
  await assertFails(setDoc(answerRef('alice'), { answer: '' }));
  await assertFails(setDoc(answerRef('alice'), { answer: 'a'.repeat(101) }));
  await assertFails(setDoc(answerRef('alice'), { answer: 'ok', note: 'extra' }));
});
test('owning another item does not open this item\'s answer', async () => {
  await post();
  await assertSucceeds(setDoc(doc(db('bob'), 'items/other'), { ...found(), ownerId: 'bob' }));
  await assertFails(getDoc(answerRef('bob')));
  await assertFails(getDoc(claimRef('bob', 'carol')));
});
test('a user can claim under their own UID and see their claim, even before it exists', async () => {
  await post();
  await assertSucceeds(getDoc(claimRef('bob')));
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertSucceeds(getDoc(claimRef('bob')));
});
test('the owner cannot claim their own item', async () => {
  await post();
  await assertFails(setDoc(claimRef('alice'), claim('alice')));
});
test('a user cannot claim under someone else\'s UID', async () => {
  await post();
  await assertFails(setDoc(claimRef('bob', 'carol'), claim('carol')));
  await assertFails(setDoc(claimRef('bob', 'carol'), claim('bob')));
  await assertFails(setDoc(claimRef('bob'), claim('carol')));
  await assertFails(setDoc(claimRef(null, 'bob'), claim('bob')));
});
test('a claim must be pending, dated now and hold only the four fields', async () => {
  await post();
  await assertFails(setDoc(claimRef('bob'), { ...claim('bob'), status: 'accepted' }));
  await assertFails(setDoc(claimRef('bob'), { ...claim('bob'), createdAt: Timestamp.fromMillis(0) }));
  await assertFails(setDoc(claimRef('bob'), { ...claim('bob'), note: 'extra' }));
  await assertFails(setDoc(claimRef('bob'), { ...claim('bob'), answer: '' }));
  await assertFails(setDoc(claimRef('bob'), { ...claim('bob'), answer: 'a'.repeat(101) }));
});
test('claims need an open found item with a question', async () => {
  await post();
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned' }));
  await assertFails(setDoc(claimRef('bob'), claim('bob')));
  await env.clearFirestore();
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertFails(setDoc(claimRef('bob'), claim('bob')));
  await env.clearFirestore();
  const { ownershipQuestion, ...noQuestion } = found();
  await assertSucceeds(setDoc(ref('alice'), noQuestion));
  await assertFails(setDoc(claimRef('bob'), claim('bob')));
});
test('a claimant cannot change their own claim', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertFails(updateDoc(claimRef('bob'), { status: 'accepted' }));
  await assertFails(updateDoc(claimRef('bob'), { answer: 'A blue moon' }));
});
test('the item owner can accept or reject a claim but change nothing else', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertSucceeds(updateDoc(claimRef('alice', 'bob'), { status: 'accepted' }));
  await assertSucceeds(updateDoc(claimRef('alice', 'bob'), { status: 'rejected' }));
  await assertFails(updateDoc(claimRef('alice', 'bob'), { status: 'pending' }));
  await assertFails(updateDoc(claimRef('alice', 'bob'), { status: 'accepted', answer: 'edited' }));
  await assertFails(updateDoc(claimRef('carol', 'bob'), { status: 'accepted' }));
});
test('a stranger cannot read other users\' claims', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertFails(getDoc(claimRef('carol', 'bob')));
  await assertFails(getDocs(collection(db('carol'), 'items/report/claims')));
  await assertSucceeds(getDocs(collection(db('alice'), 'items/report/claims')));
});
test('only the claimant can withdraw a claim', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertFails(deleteDoc(claimRef('alice', 'bob')));
  await assertFails(deleteDoc(claimRef('carol', 'bob')));
  await assertSucceeds(deleteDoc(claimRef('bob')));
});
test('a decided claim cannot be withdrawn or sent again', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await assertSucceeds(updateDoc(claimRef('alice', 'bob'), { status: 'accepted' }));
  await assertFails(deleteDoc(claimRef('bob')));
  await assertSucceeds(updateDoc(claimRef('alice', 'bob'), { status: 'rejected' }));
  await assertFails(deleteDoc(claimRef('bob')));
  await assertFails(setDoc(claimRef('bob'), claim('bob')));
});
test('the question cannot be changed, and an item with one cannot be deleted', async () => {
  await post();
  await assertFails(updateDoc(ref('alice'), { ownershipQuestion: 'Another question?' }));
  await assertFails(updateDoc(ref('alice'), { ownershipQuestion: deleteField() }));
  await assertFails(deleteDoc(ref('alice')));
  await assertSucceeds(updateDoc(ref('alice'), { status: 'returned' }));
  await env.clearFirestore();
  const { ownershipQuestion, ...noQuestion } = found();
  await assertSucceeds(setDoc(ref('alice'), noQuestion));
  await assertFails(updateDoc(ref('alice'), { ownershipQuestion: 'Added later?' }));
});

// ---- Moderators. dana is listed in admins/; the list is written only with the rules turned off (the Console). ----
async function makeAdmin(uid) {
  await env.withSecurityRulesDisabled((context) => setDoc(doc(context.firestore(), `admins/${uid}`), { note: 'moderator' }));
}
test('a moderator can delete any report, with its answer and claims, but cannot edit it', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await makeAdmin('dana');
  await assertFails(updateDoc(ref('dana'), { title: 'Changed' }));
  await assertFails(getDoc(answerRef('dana')));
  const firestore = db('dana');
  const claims = await assertSucceeds(getDocs(collection(firestore, 'items/report/claims')));
  const batch = writeBatch(firestore);
  claims.docs.forEach((c) => batch.delete(c.ref));
  batch.delete(doc(firestore, 'items/report/private/answer'));
  batch.delete(doc(firestore, 'items/report'));
  await assertSucceeds(batch.commit());
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(deleteDoc(ref('dana')));
});
test('non-moderators still cannot delete others\' reports, answers or claims', async () => {
  await post();
  await assertSucceeds(setDoc(claimRef('bob'), claim('bob')));
  await makeAdmin('dana');
  await assertFails(deleteDoc(ref('carol')));
  await assertFails(deleteDoc(answerRef('carol')));
  await assertFails(deleteDoc(claimRef('carol', 'bob')));
  await assertFails(getDocs(collection(db('carol'), 'items/report/claims')));
});
test('the moderator list cannot be written from the app, and users only see their own entry', async () => {
  await makeAdmin('dana');
  await assertSucceeds(getDoc(doc(db('dana'), 'admins/dana')));
  await assertSucceeds(getDoc(doc(db('bob'), 'admins/bob')));
  await assertFails(getDoc(doc(db('bob'), 'admins/dana')));
  await assertFails(getDoc(doc(db(null), 'admins/dana')));
  await assertFails(getDocs(collection(db('dana'), 'admins')));
  await assertFails(setDoc(doc(db('bob'), 'admins/bob'), { note: 'me' }));
  await assertFails(setDoc(doc(db('dana'), 'admins/bob'), { note: 'friend' }));
  await assertFails(deleteDoc(doc(db('dana'), 'admins/dana')));
});

// ---- Admins, the users directory and promotions. erin is the admin (role "admin", set in the Console). ----
async function setRole(uid, role) {
  await env.withSecurityRulesDisabled((context) => setDoc(doc(context.firestore(), `admins/${uid}`), { role }));
}
const person = (uid) => env.authenticatedContext(uid, { email: `${uid}@example.com`, email_verified: true }).firestore();
const visit = (uid) => ({ email: `${uid}@example.com`, lastSeen: serverTimestamp() });
const promotion = (by) => ({ role: 'moderator', promotedBy: by, promotedAt: serverTimestamp() });
test('each user writes only their own directory entry, with their own email', async () => {
  await assertSucceeds(setDoc(doc(person('bob'), 'users/bob'), visit('bob')));
  await assertSucceeds(setDoc(doc(person('bob'), 'users/bob'), visit('bob')));
  await assertSucceeds(getDoc(doc(person('bob'), 'users/bob')));
  await assertFails(setDoc(doc(person('bob'), 'users/carol'), visit('carol')));
  await assertFails(setDoc(doc(person('bob'), 'users/bob'), { email: 'other@example.com', lastSeen: serverTimestamp() }));
  await assertFails(setDoc(doc(person('bob'), 'users/bob'), { ...visit('bob'), role: 'admin' }));
  await assertFails(setDoc(doc(person('bob'), 'users/bob'), { email: 'bob@example.com', lastSeen: Timestamp.fromMillis(0) }));
});
test('only an admin can list users and roles; moderators and students cannot', async () => {
  await assertSucceeds(setDoc(doc(person('bob'), 'users/bob'), visit('bob')));
  await setRole('erin', 'admin');
  await setRole('dana', 'moderator');
  await assertSucceeds(getDocs(collection(person('erin'), 'users')));
  await assertSucceeds(getDocs(collection(person('erin'), 'admins')));
  await assertFails(getDocs(collection(person('dana'), 'users')));
  await assertFails(getDocs(collection(person('dana'), 'admins')));
  await assertFails(getDoc(doc(person('carol'), 'users/bob')));
  await assertFails(getDoc(doc(person('carol'), 'admins/erin')));
});
test('an admin can make a user a moderator and take it back', async () => {
  await setRole('erin', 'admin');
  await assertSucceeds(setDoc(doc(person('erin'), 'admins/bob'), promotion('erin')));
  await assertSucceeds(getDoc(doc(person('bob'), 'admins/bob')));
  await assertSucceeds(setDoc(ref('alice'), item()));
  await assertSucceeds(deleteDoc(ref('bob')));
  await assertSucceeds(deleteDoc(doc(person('erin'), 'admins/bob')));
});
test('promotions are limited: no new admins, no self-promotion, no edits, admins stay', async () => {
  await setRole('erin', 'admin');
  await setRole('frank', 'admin');
  await setRole('dana', 'moderator');
  await assertFails(setDoc(doc(person('erin'), 'admins/bob'), { ...promotion('erin'), role: 'admin' }));
  await assertFails(setDoc(doc(person('erin'), 'admins/bob'), promotion('frank')));
  await assertFails(setDoc(doc(person('erin'), 'admins/bob'), { ...promotion('erin'), promotedAt: Timestamp.fromMillis(0) }));
  await assertFails(setDoc(doc(person('erin'), 'admins/erin'), promotion('erin')));
  await assertFails(deleteDoc(doc(person('erin'), 'admins/frank')));
  await assertFails(updateDoc(doc(person('erin'), 'admins/dana'), { role: 'admin' }));
  await assertFails(setDoc(doc(person('dana'), 'admins/bob'), promotion('dana')));
  await assertFails(deleteDoc(doc(person('dana'), 'admins/dana')));
  await assertFails(setDoc(doc(person('bob'), 'admins/bob'), promotion('bob')));
});
